package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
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

	private static final String[][] CALLS_OF_CALLS = {
			{ "S", "E" },
			{ "S", "N", "C" },
			{ "N", "'n'" },
			{ "E", "C", "'('", "')'" },
			{ "E", "'x'" },
			{ "C", "E" }, };

	private static final String[][] REPEATED_OPTIONAL_PREFIX = {
			{ "S", "M", "S" },
			{ "S", "'a'" },
			{ "M" },
			{ "M", "'m'" }, };

	/** The reduce/reduce conflict is solved in favour of the endless rule. */
	private static final String[][] BECOMES_ITSELF = {
			{ "E", "E" },
			{ "E", "'a'" },
			{ "S", "E" }, };

	/** The stack grows with every empty "A". */
	private static final String[][] STARTS_WITH_EMPTY = {
			{ "S", "A", "S", "'c'" },
			{ "A" },
			{ "S" }, };

	private static final String[][] NEVER_FINISHES = {
			{ "S", "'a'" },
			{ "S", "'b'", "X" },
			{ "X", "'x'", "X" }, };

	private static final String[][] EMPTY_BEFORE_EMPTY = {
			{ "S", "A", "C", "'x'" },
			{ "S", "B", "C", "'y'" },
			{ "A" },
			{ "B" },
			{ "C" }, };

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
	void nonterminalsReferToEachOther() throws Exception {
		assertTrue(parse(CALLS_OF_CALLS, "x()").accepted());
		assertTrue(parse(CALLS_OF_CALLS, "nx()()").accepted());
		assertFalse(parse(CALLS_OF_CALLS, "n").accepted());
	}

	@Test
	@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
	void incompleteInputAfterRepeatedOptionalPrefix() throws Exception {
		assertTrue(parse(REPEATED_OPTIONAL_PREFIX, "mma").accepted());
		assertFalse(parse(REPEATED_OPTIONAL_PREFIX, "m").accepted());
	}

	@Test
	void grammarsHaveNoConflicts() throws Exception {
		assertEquals("", conflicts(EMPTY_BETWEEN_SAME_TERMINALS));
		assertEquals("", conflicts(EMPTY_AT_START_OF_NONTERMINAL));
		assertEquals("", conflicts(ENDS_IN_OWN_NONTERMINAL));
		assertEquals("", conflicts(EMPTY_BEFORE_EMPTY));
	}

	@Test
	void errorNamesOnlyTerminalsThatCanFollow() throws Exception {
		String messages = parse(WITHOUT_EMPTY, "aa").messages();

		assertTrue(messages.contains("Wrong symbol: 'a'"), messages);
		assertTrue(messages.contains("Expected was (one of): 'b'" + System.lineSeparator()), messages);
	}

	@Test
	@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
	void endlessDerivation() throws Exception {
		for (Result result : List.of(parse(BECOMES_ITSELF, "a"), parse(STARTS_WITH_EMPTY, "c"))) {
			assertFalse(result.accepted());
			assertTrue(result.messages().contains("ERROR: Endless derivation"), result.messages());
		}
	}

	@Test
	void nonterminalThatNeverFinishes() throws Exception {
		assertEquals("WARNING: Nonterminals that can never finish: [X]", conflicts(NEVER_FINISHES));
		assertTrue(parse(NEVER_FINISHES, "a").accepted());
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
