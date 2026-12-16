package com.martijndashorst.runcc.patterns.interpreter.parsergenerator;

import java.util.List;

/**
 * The outcome of parsing: either a value or errors.
 * 
 * <pre>
 * switch (parser.parse(input, semantic)) {
 * case Parsed(Object value) -&gt; System.out.println(value);
 * case Failed(List&lt;ParseError&gt; errors) -&gt; errors.forEach(error -&gt; System.err.println(error.message()));
 * }
 * </pre>
 */
public sealed interface ParseResult {
	/**
	 * The input is correct.
	 * 
	 * @param value
	 *            what the semantic returned for the last rule, null when there
	 *            was no semantic.
	 */
	record Parsed(Object value) implements ParseResult {
	}

	/**
	 * The input is not correct.
	 * 
	 * @param errors
	 *            at least one error, in the order of the input. The parser
	 *            currently stops at the first error.
	 */
	record Failed(List<ParseError> errors) implements ParseResult {
		public Failed {
			errors = List.copyOf(errors);
		}
	}

	/** Returns the value, for callers that prefer an exception to errors. */
	default Object orElseThrow() throws ParseException {
		return switch (this) {
			case Parsed(Object value) -> value;
			case Failed(List<ParseError> errors) -> throw new ParseException(errors);
		};
	}
}
