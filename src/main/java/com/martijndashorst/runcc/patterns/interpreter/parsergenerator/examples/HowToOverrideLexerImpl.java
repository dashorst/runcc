package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples;

import java.util.List;
import java.util.Map;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Grammar;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.Consumer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerImpl;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.TableType;

/**
 * This sample shows how to give a parser another Lexer implementation.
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

			/** Could convert the text of a token to another object. */
			@Override
			protected Token createToken(String tokenIdentifier, String text, Token.Range range) {
				return super.createToken(tokenIdentifier, text, range);
			}
		}
		;

		String[][] syntaxInput = { { "Start", "\"Hello\"", "\"World\"" },
				{ Token.IGNORED, "`whitespaces`" }, };

		Parser parser = Grammar.of(syntaxInput).parser(TableType.LALR, OverrideLexer::new);
		parser.parse("Hello World").orElseThrow();
		System.err.println("Parsing succeeded with " + parser.getLexer().getClass().getSimpleName());
	}

}
