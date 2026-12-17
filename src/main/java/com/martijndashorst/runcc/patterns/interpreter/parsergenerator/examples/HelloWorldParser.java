package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Grammar;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.TableType;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.semantics.PrintSemantic;

/**
 * "Hello World" example. Checks if "Hello" is followed by "World", arbitrary
 * whitespaces. SLR tables are the simplest kind, and enough for this grammar.
 * 
 * @author Fritz Ritzberger
 */

public class HelloWorldParser {
	private static final String[][] syntax = {
			{ "Start", "\"Hello\"", "\"World\"" },
			{ Token.IGNORED, "`whitespaces`" }, };

	public static void main(String[] args) throws Exception {
		Parser parser = Grammar.of(syntax).parser(TableType.SLR);
		// parse some very complex input :-) with a print-semantic
		parser.parse("\tHello \r\n\tWorld\n", new PrintSemantic()).orElseThrow();
	}

}
