package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.ValueSource;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedParser;

/** Every kind of parser tables must accept the same language. */
@ParameterizedClass
@ValueSource(classes = { SLRParserTables.class, LALRParserTables.class, LRParserTables.class })
class ParserTablesTest {
	private static final String[][] EMPTY_BETWEEN_SAME_TERMINALS = {
			{ "S", "'a'", "B", "'a'" },
			{ "B" }, };

	private static final String[][] EMPTY_AT_START_OF_NONTERMINAL = {
			{ "S", "'a'", "B" },
			{ "B", "C", "'x'" },
			{ "C" },
			{ "C", "'c'" }, };

	private static final String[][] WITHOUT_EMPTY = {
			{ "S", "'a'", "B" },
			{ "B", "'b'" }, };

	private static final String[][] ENDS_IN_OWN_NONTERMINAL = {
			{ "S", "F" },
			{ "S", "S", "'+'", "F" },
			{ "F", "'1'" },
			{ "F", "'-'", "F" }, };

	private final Class<? extends AbstractParserTables> tables;

	ParserTablesTest(Class<? extends AbstractParserTables> tables) {
		this.tables = tables;
	}

	@Test
	void emptyNonterminalBetweenSameTerminals() throws Exception {
		assertTrue(parse(EMPTY_BETWEEN_SAME_TERMINALS, "aa").accepted());
		assertFalse(parse(EMPTY_BETWEEN_SAME_TERMINALS, "a").accepted());
		assertFalse(parse(EMPTY_BETWEEN_SAME_TERMINALS, "aaa").accepted());
	}

	@Test
	void emptyNonterminalAtStartOfPendingNonterminal() throws Exception {
		assertTrue(parse(EMPTY_AT_START_OF_NONTERMINAL, "ax").accepted());
		assertTrue(parse(EMPTY_AT_START_OF_NONTERMINAL, "acx").accepted());
		assertFalse(parse(EMPTY_AT_START_OF_NONTERMINAL, "ac").accepted());
	}

	@Test
	void ruleEndsInItsOwnNonterminal() throws Exception {
		assertTrue(parse(ENDS_IN_OWN_NONTERMINAL, "--1").accepted());
		assertTrue(parse(ENDS_IN_OWN_NONTERMINAL, "-1+--1").accepted());
		assertFalse(parse(ENDS_IN_OWN_NONTERMINAL, "1-").accepted());
	}

	@Test
	void grammarsHaveNoConflicts() throws Exception {
		assertEquals("", conflicts(EMPTY_BETWEEN_SAME_TERMINALS));
		assertEquals("", conflicts(EMPTY_AT_START_OF_NONTERMINAL));
		assertEquals("", conflicts(ENDS_IN_OWN_NONTERMINAL));
	}

	@Test
	void errorNamesOnlyTerminalsThatCanFollow() throws Exception {
		String messages = parse(WITHOUT_EMPTY, "aa").messages();

		assertTrue(messages.contains("Wrong symbol: 'a'"), messages);
		assertTrue(messages.contains("Expected was (one of): 'b'" + System.lineSeparator()), messages);
	}

	private record Result(boolean accepted, String messages) {
	}

	private Result parse(String[][] rules, String input) throws Exception {
		Parser parser = new SerializedParser(false).get(tables, rules);
		ByteArrayOutputStream messages = new ByteArrayOutputStream();
		parser.setPrintStream(new PrintStream(messages));
		boolean accepted = parser.parse((Object) input);
		return new Result(accepted, messages.toString());
	}

	/** Conflicts are only reported on System.err. */
	private String conflicts(String[][] rules) throws Exception {
		PrintStream err = System.err;
		ByteArrayOutputStream messages = new ByteArrayOutputStream();
		System.setErr(new PrintStream(messages));
		try {
			new SerializedParser(false).get(tables, rules);
		} finally {
			System.setErr(err);
		}
		return String.join("\n", messages.toString().lines().filter(line -> line.contains("WARNING")).toList());
	}
}
