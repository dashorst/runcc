package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxException;

/** The lexer rules of a syntax can not be turned into a lexer. */
public class LexerException extends SyntaxException {
	private static final long serialVersionUID = 1L;

	public LexerException(String msg) {
		super(msg);
	}
}
