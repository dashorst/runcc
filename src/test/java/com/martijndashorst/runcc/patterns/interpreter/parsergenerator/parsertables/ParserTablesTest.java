package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.ValueSource;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseError;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Failed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Parsed;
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
			{ "X", "X", "'x'" }, };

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
		assertTrue(accepts(EMPTY_BETWEEN_SAME_TERMINALS, "aa"));
		assertFalse(accepts(EMPTY_BETWEEN_SAME_TERMINALS, "a"));
		assertFalse(accepts(EMPTY_BETWEEN_SAME_TERMINALS, "aaa"));
	}

	@Test
	void emptyNonterminalAtStartOfPendingNonterminal() throws Exception {
		assertTrue(accepts(EMPTY_AT_START_OF_NONTERMINAL, "ax"));
		assertTrue(accepts(EMPTY_AT_START_OF_NONTERMINAL, "acx"));
		assertFalse(accepts(EMPTY_AT_START_OF_NONTERMINAL, "ac"));
	}

	@Test
	void ruleEndsInItsOwnNonterminal() throws Exception {
		assertTrue(accepts(ENDS_IN_OWN_NONTERMINAL, "--1"));
		assertTrue(accepts(ENDS_IN_OWN_NONTERMINAL, "-1+--1"));
		assertFalse(accepts(ENDS_IN_OWN_NONTERMINAL, "1-"));
	}

	@Test
	void nonterminalsReferToEachOther() throws Exception {
		assertTrue(accepts(CALLS_OF_CALLS, "x()"));
		assertTrue(accepts(CALLS_OF_CALLS, "nx()()"));
		assertFalse(accepts(CALLS_OF_CALLS, "n"));
	}

	@Test
	@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
	void incompleteInputAfterRepeatedOptionalPrefix() throws Exception {
		assertTrue(accepts(REPEATED_OPTIONAL_PREFIX, "mma"));
		assertFalse(accepts(REPEATED_OPTIONAL_PREFIX, "m"));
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
		assertEquals(List.of("'b'"), error(WITHOUT_EMPTY, "aa").expected());
	}

	@Test
	@Timeout(value = 5, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
	void endlessDerivation() throws Exception {
		assertEquals(ParseError.Kind.ENDLESS_DERIVATION, error(BECOMES_ITSELF, "a").kind());
		assertEquals(ParseError.Kind.ENDLESS_DERIVATION, error(STARTS_WITH_EMPTY, "c").kind());
	}

	@Test
	void nonterminalThatNeverFinishes() throws Exception {
		assertEquals("WARNING: Nonterminals that can never finish: [X]", conflicts(NEVER_FINISHES));
		assertTrue(accepts(NEVER_FINISHES, "a"));
		assertEquals(List.of(), error(NEVER_FINISHES, "bx").expected());
	}

	private boolean accepts(String[][] rules, String input) throws Exception {
		return parse(rules, input) instanceof Parsed;
	}

	private ParseError error(String[][] rules, String input) throws Exception {
		return assertInstanceOf(Failed.class, parse(rules, input)).errors().getFirst();
	}

	private ParseResult parse(String[][] rules, String input) throws Exception {
		return new SerializedParser(false).get(tables, rules).parse(input);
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
