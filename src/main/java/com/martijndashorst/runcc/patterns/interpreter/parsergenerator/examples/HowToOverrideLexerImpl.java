package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples;

import java.util.List;
import java.util.Map;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Lexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedLexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedParser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.Consumer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerBuilder;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerException;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerImpl;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.Strategy;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxException;

/**
 * This sample shows how to set another Lexer implementation into the
 * Parser-builder.
 * 
 * @author Fritz Ritzberger
 */
public class HowToOverrideLexerImpl {
	public static void main(String args[]) throws Exception {
		// a Lexer derivate class that prints a message
		class OverrideLexer extends LexerImpl {
			public OverrideLexer(List<String> ignoredSymbols,
					Map<String, Consumer> charConsumers) {
				super(ignoredSymbols, charConsumers);
			}

			/** Could provide another lexing Strategy. */
			@Override
			public Strategy newStrategy() {
				return super.newStrategy();
			}
		}
		;

		// override the Parser builder to install the new Lexer implementation
		SerializedParser builder = new SerializedParser() {
			@Override
			protected SerializedLexer newSerializedLexer() // override
															// SerializedLexer
															// factory method
					throws Exception {
				return new SerializedLexer() {
					@Override
					protected LexerBuilder newLexerBuilder(Syntax syntax,
							List<String> ignoredSymbols) // override LexerBuilder
													// factory method
							throws LexerException, SyntaxException {
						return new LexerBuilder(syntax, ignoredSymbols) {
							@Override
							public Lexer getLexer() { // override Lexer factory
														// method
								return new OverrideLexer(ignoredSymbols,
										charConsumers);
							}
						};
					}
				};
			}
		};

		String[][] syntaxInput = { { "Start", "\"Hello\"", "\"World\"" },
				{ Token.IGNORED, "`whitespaces`" }, };

		Parser parser = builder.get(syntaxInput);
		parser.parse("Hello World").orElseThrow();
		System.err.println("Parsing succeeded");
	}

}
