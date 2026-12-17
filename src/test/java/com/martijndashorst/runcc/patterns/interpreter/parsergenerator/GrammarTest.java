package com.martijndashorst.runcc.patterns.interpreter.parsergenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Parsed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.Consumer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerImpl;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.TableType;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxException;

/** A grammar gives a parser or lexer that is ready for use. */
class GrammarTest {
	private static final String[][] SUM = {
			{ "sum", "`number`" },
			{ "sum", "sum", "'+'", "`number`" },
			{ "ignored", "`spaces`" }, };

	private static final Semantic VALUE = (rule, values, ranges) -> values.size() == 1 ? values.getFirst()
			: Integer.parseInt(values.get(0).toString()) + Integer.parseInt(values.get(2).toString());

	@Test
	void parsesEbnf() throws Exception {
		Grammar grammar = Grammar.parse("sum ::= `number` | sum '+' `number` ; ignored ::= `spaces` ;");
		assertEquals(new Parsed(6), grammar.parser().parse("1 + 2 + 3", VALUE));
	}

	@Test
	void doesNotChangeTheRules() throws Exception {
		Syntax syntax = new Syntax(SUM);
		String before = syntax.toString();

		Grammar grammar = Grammar.of(syntax);
		String tableRules = grammar.parser().getParserTables().getSyntax().toString();
		grammar.parser(TableType.SLR);
		grammar.lexer();
		assertEquals(before, syntax.toString());

		Parser parser = grammar.parser();
		assertEquals(tableRules, parser.getParserTables().getSyntax().toString());
		assertEquals(new Parsed(3), parser.parse("1 + 2", VALUE));
		assertEquals("`number` 1, '+' +, `number` 2", tokens(grammar.lexer(), "1 + 2"));
	}

	@Test
	void standaloneLexer() throws Exception {
		String[][] rules = { { "token", "`identifier`" }, { "token", "`number`" }, { "ignored", "`spaces`" } };
		assertEquals("`identifier` a, `number` 1", tokens(Grammar.of(rules).lexer(), "a 1"));
	}

	@Test
	void standaloneLexerOfMixedGrammarReadsDeclaredTokens() throws Exception {
		String[][] rules = { { "S", "`identifier`" }, { "token", "`number`" }, { "ignored", "`spaces`" } };
		assertEquals("`identifier` a, `number` 1", tokens(Grammar.of(rules).lexer(), "a 1"));
	}

	@Test
	void customLexer() throws Exception {
		class CustomLexer extends LexerImpl {
			CustomLexer(List<String> ignoredSymbols, Map<String, Consumer> charConsumers) {
				super(ignoredSymbols, charConsumers);
			}
		}
		Parser parser = Grammar.of(SUM).parser(TableType.LALR, CustomLexer::new);
		assertInstanceOf(CustomLexer.class, parser.getLexer());
		assertEquals(new Parsed(3), parser.parse("1 + 2", VALUE));
	}

	@Test
	void errorsInTheRules() {
		assertThrows(SyntaxException.class, () -> Grammar.of(new String[][] { { "S", "missing" } }));
		assertThrows(SyntaxException.class, () -> Grammar.of(new String[][] { { "S", "'a'" }, { "R", "'b'" } }).parser());
		assertThrows(SyntaxException.class, () -> Grammar.of(new String[][] { { "token", "`identifier`" } }).parser());
	}

	@Test
	void parserCanBeSerialized() throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
			out.writeObject(Grammar.of(SUM).parser());
		}
		try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
			assertEquals(new Parsed(3), ((Parser) in.readObject()).parse("1 + 2", VALUE));
		}
	}

	private static String tokens(Lexer lexer, String input) throws Exception {
		lexer.setInput(input);
		List<String> tokens = new ArrayList<>();
		for (Token token = lexer.getNextToken(null); Token.isEpsilon(token) == false; token = lexer.getNextToken(null)) {
			assertNotNull(token.symbol, "no token at " + token.text);
			tokens.add(token.symbol + " " + token.text);
		}
		return String.join(", ", tokens);
	}
}
