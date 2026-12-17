package com.martijndashorst.runcc.patterns.interpreter.parsergenerator;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerBuilder;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerFactory;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerImpl;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.TableType;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Rule;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxException;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxBuilder;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxSeparation;

/**
 * Parser and lexer rules, from which you get a parser or a standalone lexer.
 * 
 * <pre>
 * Parser parser = Grammar.of(rules).parser();
 * LexerImpl lexer = Grammar.parse(ebnfText).lexer();
 * </pre>
 * 
 * Every call returns a new parser or lexer. A Grammar does not change the
 * rules it was made from, and changing those rules later does not change the
 * Grammar.
 */
public final class Grammar {
	private final SyntaxSeparation separation;

	private Grammar(Syntax syntax) throws SyntaxException {
		Syntax rules = new Syntax(syntax);
		rules.resolveSingulars();
		this.separation = new SyntaxSeparation(rules);
	}

	/**
	 * Takes rules in Java notation: every rule is a nonterminal followed by
	 * the symbols on its right side.
	 * 
	 * @throws SyntaxException
	 *             when the rules are not complete, for example a nonterminal
	 *             has no rule.
	 */
	public static Grammar of(String[][] rules) throws SyntaxException {
		return new Grammar(new Syntax(rules));
	}

	/** Takes the rules of a Syntax, see <i>of(String[][])</i>. */
	public static Grammar of(Syntax syntax) throws SyntaxException {
		return new Grammar(syntax);
	}

	/**
	 * Takes rules in EBNF, see <i>SyntaxBuilder</i>.
	 * 
	 * @throws SyntaxException
	 *             when the text is not correct EBNF, or the rules are not
	 *             complete.
	 */
	public static Grammar parse(String ebnf) throws SyntaxException {
		try {
			return of(new SyntaxBuilder(ebnf).getSyntax());
		} catch (IOException e) {
			throw new UncheckedIOException(e); // a String is not read from a device
		}
	}

	/** Reads rules in EBNF, see <i>parse(String)</i>. */
	public static Grammar parse(Reader ebnf) throws SyntaxException, IOException {
		return of(new SyntaxBuilder(ebnf).getSyntax());
	}

	/** Returns a parser with LALR tables. */
	public Parser parser() throws SyntaxException {
		return parser(TableType.LALR);
	}

	/** Returns a parser with the passed kind of tables. */
	public Parser parser(TableType type) throws SyntaxException {
		return parser(type, LexerImpl::new);
	}

	/**
	 * Returns a parser with the passed kind of tables and a lexer from the
	 * passed factory, for example a subclass of <i>LexerImpl</i>.
	 * 
	 * @throws SyntaxException
	 *             when the grammar has no parser rules, or its rules can not
	 *             be turned into a lexer or parser tables.
	 */
	public Parser parser(TableType type, LexerFactory lexerFactory) throws SyntaxException {
		Syntax parserSyntax = separation.getParserSyntax();
		if (parserSyntax.size() == 0)
			throw new SyntaxException("The grammar has no parser rules, use lexer() to get a lexer");
		return new Parser(type.build(parserSyntax), lexerBuilder().getLexer(lexerFactory));
	}

	/**
	 * Returns a parser with tables that were built before, for example tables
	 * that <i>SourceGenerator</i> generated from this grammar.
	 */
	public Parser parser(ParserTables tables) throws SyntaxException {
		return new Parser(tables, lexerBuilder().getLexer());
	}

	/**
	 * Returns a lexer that is used without a parser. It reads the tokens of
	 * the grammar and, when the grammar has parser rules, the literal
	 * terminals in those rules.
	 */
	public LexerImpl lexer() throws SyntaxException {
		List<String> terminals = new ArrayList<>(separation.getTokenSymbols());
		Syntax parserSyntax = separation.getParserSyntax();
		for (int i = 0; i < parserSyntax.size(); i++) {
			Rule rule = parserSyntax.getRule(i);
			for (int j = 0; j < rule.rightSize(); j++) {
				String symbol = rule.getRightSymbol(j);
				if (Token.isTerminal(symbol) && terminals.contains(symbol) == false)
					terminals.add(symbol);
			}
		}

		LexerImpl lexer = lexerBuilder().getLexer();
		lexer.setTerminals(terminals);
		return lexer;
	}

	private LexerBuilder lexerBuilder() throws SyntaxException {
		return new LexerBuilder(separation.getLexerSyntax(), separation.getIgnoredSymbols());
	}
}
