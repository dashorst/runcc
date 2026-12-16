package com.martijndashorst.runcc.patterns.interpreter.parsergenerator;

import java.io.IOException;
import java.io.PrintStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Stack;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Rule;

/**
 * The universal bottom-up parser algorithm. Runs with a Lexer (containing the
 * input), ParserTables (containing the syntax), and a Semantic (optional).
 * 
 * <pre>
 * private static final String[][] syntax = {
 * 		{ &quot;Start&quot;, &quot;\&quot;Hello\&quot;&quot;, &quot;\&quot;World\&quot;&quot; },
 * 		{ Token.IGNORED, &quot;`whitespaces`&quot; }, };
 * 
 * SyntaxSeparation separation = new SyntaxSeparation(new Syntax(syntax));
 * LexerBuilder builder = new LexerBuilder(separation.getLexerSyntax(),
 * 		separation.getIgnoredSymbols());
 * Lexer lexer = builder.getLexer();
 * ParserTables parserTables = new SLRParserTables(separation.getParserSyntax());
 * Parser parser = new Parser(parserTables, lexer);
 * ParseResult result = parser.parse(&quot;\tHello \r\n\tWorld\n&quot;, new PrintSemantic());
 * </pre>
 * 
 * @author (c) 2000, Fritz Ritzberger
 */

public class Parser implements Serializable {
	private final Lexer lexer;
	private final ParserTables tables;
	private transient Semantic semantic;
	protected Stack<Integer> stateStack = new Stack<>();
	protected Stack<Object> valueStack = new Stack<>();
	protected Stack<Token.Range> rangeStack = new Stack<>();
	private transient Object result;
	private transient List<Object> inputTokens;
	private transient List<Token.Range> rangeList;
	private transient Token.Range range = new Token.Range(null, null);
	private transient PrintStream out;
	private boolean passExpectedToLexer = true;
	// private boolean showConflicts;
	private boolean DEBUG;

	/**
	 * Create a generic bottom-up Parser with passed ParserTables (representing
	 * the current syntax to apply).
	 * 
	 * @param tables
	 *            ParserTables representing the syntax.
	 * @param lexer
	 *            Lexer that reads the input, gets the terminals of the syntax.
	 */
	public Parser(ParserTables tables, Lexer lexer) {
		this.tables = tables;
		this.lexer = lexer;
		lexer.setTerminals(tables.getTerminals());
	}

	// /** Sets if SHIFT/REDUCE or REDUCE/REDUCE conflicts wil be shown on
	// System.err. */
	// public void setShowConflicts(boolean showConflicts) {
	// this.showConflicts = showConflicts;
	// }

	/** Returns the lexer of this parser, for example to add a listener. */
	public Lexer getLexer() {
		return lexer;
	}

	/** Returns current ParserTables. */
	public ParserTables getParserTables() {
		return tables;
	}

	/**
	 * Default is true. When true, the Parser will pass a Map of expected
	 * symbols to Lexer at every token request.
	 */
	public void setPassExpectedToLexer(boolean passExpectedToLexer) {
		this.passExpectedToLexer = passExpectedToLexer;
	}

	// bottom-up state machine methods

	private Integer top() {
		return stateStack.peek();
	}

	private void push(Integer state, Object result, Token.Range range) {
		stateStack.push(state);
		semanticPush(result, range);
	}

	private void pop(int pops) {
		inputTokens = new ArrayList<>();
		rangeList = new ArrayList<>();

		for (int i = 0; i < pops; i++) {
			stateStack.pop();
			semanticPop(i, pops);
		}
	}

	private void semanticPush(Object result, Token.Range range) {
		if (semantic != null) { // when a semantic is present
			valueStack.push(result); // we need to know parse result
			rangeStack.push(range); // and its start-end positions within input
									// text
		}
	}

	private void semanticPop(int popIndex, int countOfPops) {
		if (semantic != null) {
			// the value pop
			inputTokens.add(0, valueStack.pop());

			// the range pop
			Token.Range currentRange = rangeStack.pop();
			rangeList.add(0, currentRange);

			if (popIndex == 0) // first pop of right side holds last token value
				this.range = new Token.Range(null, currentRange.end); // helper
																		// to
																		// remember
																		// end
																		// address

			if (popIndex == countOfPops - 1) // if it is the last pop, make a
												// valid range for next push()
				this.range = new Token.Range(currentRange.start, this.range.end);
		}
	}

	/**
	 * Reduce a rule when input satisfied it. Pop the stack n times, n is the
	 * number of right symbols of the rule. Semantic gets called with all input
	 * tokens corresponding to the rule, if not null. A new state gets pushed,
	 * determined by the new state (after pops) and the nonterminal of the rule
	 * (left side).
	 */
	protected void reduce(Integer ruleIndex) {
		if (DEBUG)
			dump("reduce " + ruleIndex);

		Rule rule = getParserTables().getSyntax().getRule(ruleIndex.intValue());
		pop(rule.rightSize()); // pop count of elements on right side

		semanticReduce(rule);

		String nonterminal = rule.getNonterminal();
		push(getParserTables().getGotoState(top(), nonterminal), result, range);

		dumpStack();
	}

	private void semanticReduce(Rule rule) {
		if (semantic != null) {
			result = semantic.doSemantic(rule, inputTokens, rangeList);
		}
	}

	/**
	 * Push a new state upon state stack, determined by the GOTO table with
	 * current state and the received token symbol. Then read a new token from
	 * Lexer, trying to evaluate a rule.
	 */
	protected Token shift(Token token) throws IOException {
		if (DEBUG)
			dump("shift from token symbol >" + token.symbol + "<");

		push(getParserTables().getGotoState(top(), token.symbol), token.text,
				token.range);
		dumpStack();

		Token newToken = getNextToken();
		if (DEBUG)
			dump("next token " + newToken.symbol + " >" + newToken.text + "<");

		return newToken;
	}

	/**
	 * Delivers the next token from lexer to parser. Override to convert the
	 * Token value.
	 */
	protected Token getNextToken() throws IOException {
		Map<String, Integer> expected = passExpectedToLexer
				&& top().intValue() >= 0 ? getParserTables().getExpected(top())
				: null;
		Token token = lexer.getNextToken(expected);
		return token;
	}

	// public parsing methods

	/**
	 * Parse the input without a semantic, to check if it is correct.
	 * 
	 * @param input
	 *            the input to parse, as File, InputStream, Reader, String or
	 *            StringBuffer.
	 * @return <i>Parsed</i> with null as value when the input is correct, else
	 *         <i>Failed</i> with what is wrong.
	 */
	public ParseResult parse(Object input) throws IOException {
		return parse(input, null);
	}

	/**
	 * Parse the input and call the semantic for every rule that was recognized.
	 * <p>
	 * Init the parser, read first token and push state 0. Within loop, get next
	 * action from PARSE-ACTION table using current state and token symbol. When
	 * action greater than zero, call reduce(), else when action is SHIFT, call
	 * shift(). Stop when the action is ACCEPT or ERROR, when the lexer does not
	 * recognize the input, or when reducing repeats itself without reading
	 * input, which is possible when the grammar has an endless derivation.
	 * 
	 * @param input
	 *            the input to parse, as File, InputStream, Reader, String or
	 *            StringBuffer.
	 * @param semantic
	 *            the semantic to apply to parser results, can be null.
	 * @return <i>Parsed</i> with the value the semantic returned for the last
	 *         rule when the input is correct, else <i>Failed</i> with what is
	 *         wrong.
	 */
	public ParseResult parse(Object input, Semantic semantic) throws IOException {
		clear();
		lexer.setInput(input);
		this.semantic = semantic;

		stateStack.push(Integer.valueOf(0)); // push first state on stack
		Token token = getNextToken(); // start reading input
		if (DEBUG)
			dump("initial token symbol >" + token.symbol + "<, text >"
					+ token.text + "<");

		List<Top> tops = new ArrayList<>(); // since input was read
		addTop(tops);

		while (true) {
			if (token.symbol == null) // lexer error
				return failed(ParseError.Kind.UNKNOWN_TEXT, token);

			Integer action = getParserTables().getParseAction(top(), token.symbol);

			boolean accepted = action.equals(ParserTables.ACCEPT);
			if (accepted && Token.isEpsilon(token))
				return new ParseResult.Parsed(result);

			if (accepted || action.equals(ParserTables.ERROR)) // text "EoI" is not the end of input
				return failed(ParseError.Kind.UNEXPECTED_SYMBOL, token);

			if (action.equals(ParserTables.SHIFT)) {
				if (Token.isEpsilon(token) == false) // else nothing was read
					tops.clear();
				token = shift(token);
			} else {
				reduce(action);
			}

			if (addTop(tops) == false)
				return failed(ParseError.Kind.ENDLESS_DERIVATION, token);
		}
	}

	private ParseResult failed(ParseError.Kind kind, Token token) {
		Map<String, Integer> actions = getParserTables().getExpected(top()); // null when nothing can follow
		List<String> expected = kind == ParseError.Kind.ENDLESS_DERIVATION || actions == null ? List.of()
				: actions.keySet().stream().sorted().toList();
		String found = token.text == null ? "" : token.text.toString();
		return new ParseResult.Failed(List.of(new ParseError(kind, token.range, found, expected)));
	}

	/** A state that was on top of the stack, when the stack had this size. */
	private record Top(int size, Integer state) {
	}

	/**
	 * Adds the top of the stack to the tops since input was read.
	 * <p>
	 * The same input symbol leads to the same actions again when the state was
	 * already on top, and the stack still has that state in the same place.
	 * 
	 * @return false when the parser repeats itself.
	 */
	private boolean addTop(List<Top> tops) {
		Top top = new Top(stateStack.size(), top());

		// what was on top of a larger stack has been removed
		while (tops.isEmpty() == false
				&& tops.get(tops.size() - 1).size() > top.size())
			tops.remove(tops.size() - 1);

		for (Top earlier : tops)
			if (earlier.state().equals(top.state())
					&& stateStack.get(earlier.size() - 1).equals(top.state()))
				return false;

		tops.add(top);
		return true;
	}

	private void clear() {
		stateStack.removeAllElements();
		valueStack.removeAllElements();
		rangeStack.removeAllElements();
		range = new Token.Range(null, null);
		inputTokens = null;
		result = null;
		lexer.clear();
	}

	private void dumpStack() {
		if (DEBUG) {
			ensureOut().print("stack: ");
			for (int i = 0; i < stateStack.size(); i++)
				ensureOut().print(stateStack.elementAt(i) + " ");
			ensureOut().println();
		}
	}

	private void dump(String s) {
		ensureOut().println(s);
	}

	private PrintStream ensureOut() {
		if (out == null)
			out = System.err;
		return out;
	}

	/** Debug output will go to passed stream. */
	public void setPrintStream(PrintStream out) {
		this.out = (out != null) ? out : System.err;
	}

	/** Set the debug mode. */
	public void setDebug(boolean debug) {
		DEBUG = debug;
	}

}
