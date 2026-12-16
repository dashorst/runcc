package com.martijndashorst.runcc.patterns.interpreter.parsergenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Failed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Parsed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedParser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxException;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxBuilder;

/** Parsing gives either a value or a description of what is wrong. */
class ParserTest {
	private static final String[][] SUM = {
			{ "SUM", "SUM", "'+'", "`number`" },
			{ "SUM", "`number`" },
			{ Token.IGNORED, "`whitespaces`" }, };

	private Parser parser;

	@BeforeEach
	void buildParser() throws Exception {
		parser = new SerializedParser(false).get(SUM);
	}

	@Test
	void value() throws Exception {
		Semantic add = (rule, values, ranges) -> values.size() == 1 ? Integer.valueOf((String) values.get(0))
				: (Integer) values.get(0) + Integer.valueOf((String) values.get(2));

		assertEquals(new Parsed(6), parser.parse("1 + 2 + 3", add));
		assertEquals(6, parser.parse("1 + 2 + 3", add).orElseThrow());
		assertEquals(new Parsed(null), parser.parse("1 + 2 + 3"));
	}

	@Test
	void unexpectedSymbol() throws Exception {
		ParseError error = error("1 +\n 2 3");

		assertEquals(ParseError.Kind.UNEXPECTED_SYMBOL, error.kind());
		assertEquals("2/3-2/4", error.range().toString());
		assertEquals("3", error.found());
		assertEquals(List.of(Token.EPSILON, "'+'"), error.expected());
		assertEquals("Line 2, column 4: found \"3\", expected end of input or '+'", error.message());
	}

	@Test
	void unknownText() throws Exception {
		ParseError error = error("1 +\n ? 2");

		assertEquals(ParseError.Kind.UNKNOWN_TEXT, error.kind());
		assertEquals(new Token.Range(new Token.Address(2, 1, 5), new Token.Address(2, 2, 6)), error.range());
		assertEquals("Line 2, column 2: unknown text \"?\", expected `number`", error.message());
	}

	@Test
	void inputEndsTooEarly() throws Exception {
		ParseError error = error("1 +");

		assertEquals(ParseError.Kind.UNEXPECTED_SYMBOL, error.kind());
		assertEquals("Line 1, column 4: found end of input, expected `number`", error.message());
	}

	@Test
	void parsesAgainAfterAnError() throws Exception {
		error("1 + 2 3");
		assertEquals(new Parsed(null), parser.parse("1 + 2"));
	}

	@Test
	void exceptionContainsTheErrors() throws Exception {
		Failed result = assertInstanceOf(Failed.class, parser.parse("1 +"));

		ParseException exception = assertThrows(ParseException.class, result::orElseThrow);
		assertEquals(result.errors(), exception.getErrors());
		assertEquals("Line 1, column 4: found end of input, expected `number`", exception.getMessage());
	}

	@Test
	void wrongSyntaxText() {
		SyntaxException exception = assertThrows(SyntaxException.class, () -> new SyntaxBuilder("a ::= ( 'b' ;"));

		assertEquals("Failed building Syntax: Line 1, column 13: found \";\", expected ')' or '|'", exception.getMessage());
		assertEquals(";", exception.getErrors().getFirst().found());
	}

	@Test
	void openCommentInSyntaxText() {
		String open = "/* open\n" + "a ::= 'b' ;\n".repeat(10);

		SyntaxException exception = assertThrows(SyntaxException.class, () -> new SyntaxBuilder("a ::= 'b' ; " + open));

		assertEquals(open, exception.getErrors().getFirst().found());
		assertEquals("Failed building Syntax: Line 1, column 13: unknown text \"/* open\\na ::= 'b' ;\\na ::= 'b' ;\\na ::=...\""
				+ ", expected end of input or `identifier`", exception.getMessage());
	}

	private ParseError error(String input) throws Exception {
		return assertInstanceOf(Failed.class, parser.parse(input)).errors().getFirst();
	}
}
