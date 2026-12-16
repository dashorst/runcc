package com.martijndashorst.runcc.patterns.interpreter.parsergenerator;

import java.util.List;
import java.util.stream.Collectors;

/** Thrown by <i>ParseResult.orElseThrow()</i> when the input is not correct. */
public class ParseException extends Exception {
	private static final long serialVersionUID = 1L;

	private final List<ParseError> errors;

	public ParseException(List<ParseError> errors) {
		super(errors.stream().map(ParseError::message).collect(Collectors.joining("\n")));
		this.errors = List.copyOf(errors);
	}

	/** Returns at least one error, in the order of the input. */
	public List<ParseError> getErrors() {
		return errors;
	}
}
