package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples;

import java.io.FileReader;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.List;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Lexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseError;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Failed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Parsed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedParser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.semantics.PrintSemantic;
import com.martijndashorst.runcc.util.TimeStopper;

/**
 * Example Java parser.
 * 
 * @author Fritz Ritzberger, 2000
 */

public class JavaParser {
	private static String testText = "Test";

	public static void main(String[] args) throws Exception {
		if (args.length <= 0) {
			System.err.println("SYNTAX: java " + JavaParser.class.getName()
					+ " file.java [file.java ...]");
			System.err.println("	Example Java Parser");
		} else {
			TimeStopper timer = new TimeStopper();

			// read the syntax from EBNF file
			Reader syntaxInput = new InputStreamReader(
					JavaParser.class.getResourceAsStream("Java.syntax"));

			/*
			 * building from scratch, takes 4200 millis SyntaxBuilder builder =
			 * new SyntaxBuilder(syntaxInput); Lexer lexer = builder.getLexer();
			 * lexer.setDebug(true); ParserTables tables = new
			 * LALRParserTables(builder.getParserSyntax()); Parser parser = new
			 * Parser(tables, lexer);
			 */

			/* building serialized parser, takes 740 millis */
			Parser parser = new SerializedParser().get(null, syntaxInput,
					"Java");
			System.err.println("time to build Java file parser was "
					+ timer.getInterval());

			// parser.getParserTables().dumpSyntaxNodes(System.out);
			// parser.getParserTables().dump(System.err);

			// we want to receive Java comments and spaces/newlines
			parser.getLexer().addTokenListener(new Lexer.TokenListener() {
				@Override
				public void tokenReceived(Token token, boolean ignored) {
					if (ignored) {
						System.err
								.println("------------- Ignored Token Received -------------------");
						System.err.println(token.text);
						System.err
								.println("--------------------------------------------------------");
					}
				}
			});

			for (int i = 0; i < args.length; i++) {
				String fileToParse = args[i];
				FileReader parseInput = new FileReader(fileToParse);
				System.err
						.println("========================================================");
				System.err.println("Parsing: " + fileToParse);

				String result = switch (parser.parse(parseInput, new PrintSemantic())) {
				case Parsed parsed -> "correct";
				case Failed(List<ParseError> errors) -> errors.getFirst().message();
				};

				System.err
						.println("========================================================");
				System.err.println("Parsing result from " + fileToParse
						+ " is: " + result + ", parsing took "
						+ timer.getInterval() + " millis");
			}
		}
	}

}
