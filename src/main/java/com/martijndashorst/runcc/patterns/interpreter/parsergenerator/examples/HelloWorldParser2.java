package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedParser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.SLRParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.semantics.PrintSemantic;

/**
 * "Hello World" example 2. Checks if "Hello" is followed by "World", arbitrary
 * whitespaces. Shows how to use the serialization parser builder (quick loading
 * for big syntaxes).
 * 
 * @author Fritz Ritzberger
 */

public class HelloWorldParser2 {
	private static final String[][] syntax = {
			{ "Start", "\"Hello\"", "\"World\"" },
			{ Token.IGNORED, "`whitespaces`" }, };

	public static void main(String[] args) throws Exception {
		Parser parser = new SerializedParser().get(SLRParserTables.class,
				syntax, "HelloWorld2"); // generates
										// "$HOME/.friware/parsers/HelloWorld2Parser.ser"
		// parse some very complex input :-) with a print-semantic
		parser.parse("\tHello \r\n\tWorld\n", new PrintSemantic()).orElseThrow();
	}

}
