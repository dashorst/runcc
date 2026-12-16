package com.martijndashorst.runcc.patterns.interpreter.parsergenerator;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Describes what went wrong during parsing, and where.
 * 
 * @param kind
 *            what went wrong.
 * @param range
 *            the place of the found text within the input.
 * @param found
 *            the text that was found, empty at the end of the input.
 * @param expected
 *            the sorted terminals that were possible here, as they are written
 *            in the syntax, with <i>Token.EPSILON</i> for the end of the input.
 *            Empty for an endless derivation, or when nothing is possible here
 *            because a nonterminal can never finish.
 */
public record ParseError(Kind kind, Token.Range range, String found, List<String> expected) implements Serializable {
	private static final int MAX_LENGTH = 40; // of found text within the message

	public enum Kind {
		/** The lexer does not recognize the text. */
		UNKNOWN_TEXT,
		/** The text is not possible here, or the input ends too early. */
		UNEXPECTED_SYMBOL,
		/**
		 * The parser would reduce forever without reading input. This is caused
		 * by the syntax, the input can be correct.
		 */
		ENDLESS_DERIVATION
	}

	public ParseError {
		expected = List.copyOf(expected);
	}

	/**
	 * Returns the description as text, for example
	 * <i>Line 2, column 4: found "3", expected end of input or '+'</i>. Both
	 * line and column start at 1. Long text is cut off, as an open comment
	 * contains the whole rest of the input.
	 */
	public String message() {
		String text = found.isEmpty() ? "end of input" : '"' + shortened() + '"';
		return "Line " + range.start.line + ", column " + (range.start.column + 1) + ": " + switch (kind) {
			case UNKNOWN_TEXT -> "unknown text " + text;
			case UNEXPECTED_SYMBOL -> "found " + text;
			case ENDLESS_DERIVATION -> "endless derivation in the syntax, at " + text;
		} + (expected.isEmpty() ? "" : ", expected " + alternatives());
	}

	private String shortened() {
		String line = found.replace("\r", "\\r").replace("\n", "\\n");
		return line.length() <= MAX_LENGTH ? line : line.substring(0, MAX_LENGTH) + "...";
	}

	private String alternatives() {
		List<String> names = expected.stream().map(s -> s.equals(Token.EPSILON) ? "end of input" : s).toList();
		int last = names.size() - 1;
		return last == 0 ? names.get(0)
				: names.stream().limit(last).collect(Collectors.joining(", ")) + " or " + names.get(last);
	}
}
