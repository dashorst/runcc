package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Lexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerBuilder;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.SLRParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.semantics.PrintSemantic;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxSeparation;

/**
 * "Hello World" example. Checks if "Hello" is followed by "World", arbitrary
 * whitespaces. This example shows how to build parser and lexer from scratch.
 * 
 * @author Fritz Ritzberger
 */

public class HelloWorldParser {
	private static final String[][] syntax = {
			{ "Start", "\"Hello\"", "\"World\"" },
			{ Token.IGNORED, "`whitespaces`" }, };

	public static void main(String[] args) throws Exception {
		SyntaxSeparation separation = new SyntaxSeparation(new Syntax(syntax)); // separate
																				// lexer
																				// and
																				// parser
																				// syntax
		LexerBuilder builder = new LexerBuilder(separation.getLexerSyntax(),
				separation.getIgnoredSymbols()); // build a Lexer
		Lexer lexer = builder.getLexer();
		ParserTables parserTables = new SLRParserTables(
				separation.getParserSyntax());
		Parser parser = new Parser(parserTables, lexer);
		// parse some very complex input :-) with a print-semantic
		parser.parse("\tHello \r\n\tWorld\n", new PrintSemantic()).orElseThrow();
	}

}
