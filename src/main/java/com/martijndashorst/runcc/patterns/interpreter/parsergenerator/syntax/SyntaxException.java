package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax;

import java.util.List;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseError;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseException;

public class SyntaxException extends Exception {
	private final List<ParseError> errors;

	public SyntaxException(String msg) {
		super(msg);
		this.errors = List.of();
	}

	/** The text of the syntax could not be parsed. */
	public SyntaxException(ParseException cause) {
		super("Failed building Syntax: " + cause.getMessage(), cause);
		this.errors = cause.getErrors();
	}

	/**
	 * Returns what is wrong in the text of the syntax, or an empty list when
	 * the text could be parsed, but its rules are not correct.
	 */
	public List<ParseError> getErrors() {
		return errors;
	}

}
