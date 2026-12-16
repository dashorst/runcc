package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.ObjectOutputStream;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Lexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Parsed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerBuilder;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.LexerException;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.LALRParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.SLRParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxException;

/** A stored object may only be used for the grammar and table type it was built from. */
class StoredObjectsTest {
	private static final String[][] X = { { "S", "'x'" } };
	private static final String[][] Y = { { "S", "'y'" } };

	@TempDir
	Path directory;

	private int parsersBuilt;

	@Test
	void otherGrammarWithoutName() throws Exception {
		assertTrue(accepts(parsers().get(X), "x"));
		assertTrue(accepts(parsers().get(Y), "y"));
	}

	@Test
	void editedGrammarFile() throws Exception {
		File file = grammarFile("a", "S ::= 'x' ;");
		assertTrue(accepts(parsers().get(file), "x"));
		grammarFile("a", "S ::= 'y' ;");
		assertTrue(accepts(parsers().get(file), "y"));
	}

	@Test
	void sameFileNameInOtherDirectory() throws Exception {
		assertTrue(accepts(parsers().get(grammarFile("a", "S ::= 'x' ;")), "x"));
		assertTrue(accepts(parsers().get(grammarFile("b", "S ::= 'y' ;")), "y"));
	}

	@Test
	void otherTableType() throws Exception {
		assertEquals(LALRParserTables.class, parsers().get(X).getParserTables().getClass());
		assertEquals(SLRParserTables.class, parsers().get(SLRParserTables.class, X).getParserTables().getClass());
	}

	@Test
	void parserStoredWithoutItsGrammar() throws Exception {
		try (ObjectOutputStream out = new ObjectOutputStream(
				Files.newOutputStream(directory.resolve("UnknownParser.ser")))) {
			out.writeObject(new SerializedParser(false).get(X));
		}
		assertTrue(accepts(parsers().get(Y), "y"));
	}

	@Test
	void unchangedGrammarIsBuiltOnce() throws Exception {
		Syntax syntax = new Syntax(new String[][] { { "S", "`identifier`", "'x'" }, { "ignored", "`spaces`" } });
		for (int i = 0; i < 2; i++)
			assertTrue(accepts(parsers().get(syntax, "Syntax"), "a x"));
		assertEquals(1, parsersBuilt);

		for (int i = 0; i < 2; i++)
			assertTrue(accepts(parsers().get(new StringReader("S ::= 'x' ;"), "Reader"), "x"));
		assertEquals(2, parsersBuilt);

		for (int i = 0; i < 2; i++)
			assertTrue(accepts(parsers().get(new ByteArrayInputStream("S ::= 'x' ;".getBytes()), "Stream"), "x"));
		assertEquals(3, parsersBuilt);

		for (int i = 0; i < 2; i++)
			assertTrue(accepts(parsers().get(grammarFile("a", "S ::= 'x' ;")), "x"));
		assertEquals(4, parsersBuilt);
	}

	@Test
	void lexerOfOtherGrammar() throws Exception {
		SerializedLexer lexers = new SerializedLexer() {
			@Override
			protected String makeFilePath(String fileName) {
				return directory.resolve(fileName).toString();
			}
		};
		Lexer lexer = lexers.get(new String[][] { { "token", "`identifier`" } });
		lexer.setInput("a");
		assertEquals("`identifier`", lexer.getNextToken(null).symbol);

		lexer = lexers.get(new String[][] { { "token", "`number`" } });
		lexer.setInput("1");
		assertEquals("`number`", lexer.getNextToken(null).symbol);
	}

	@Test
	void ignoredSymbolsAreASublist() throws Exception {
		List<String> symbols = new ArrayList<>(List.of("spaces", "other"));
		String[][] rules = { { "spaces", "' '" }, { "num", "'1'" } };
		List<Syntax> built = new ArrayList<>();
		SerializedLexer lexers = new SerializedLexer() {
			@Override
			protected String makeFilePath(String fileName) {
				return directory.resolve(fileName).toString();
			}

			@Override
			protected LexerBuilder newLexerBuilder(Syntax syntax, List<String> ignoredSymbols) throws LexerException, SyntaxException {
				built.add(syntax);
				return super.newLexerBuilder(syntax, ignoredSymbols);
			}
		};
		Lexer lexer = lexers.get(rules, "Sublist", List.of("`num`"), symbols.subList(0, 1));
		lexers.get(rules, "Sublist", List.of("`num`"), symbols.subList(0, 1));
		assertEquals(1, built.size());

		symbols.set(0, "changed");
		lexer.setInput(" 1");
		assertEquals("`num`", lexer.getNextToken(null).symbol);
	}

	@Test
	void tablesOfOtherGrammarOrType() throws Exception {
		SerializedTables tables = new SerializedTables() {
			@Override
			protected String makeFilePath(String fileName) {
				return directory.resolve(fileName).toString();
			}
		};
		assertEquals(List.of("'x'"), tables.get(X).getTerminals());
		assertEquals(List.of("'y'"), tables.get(Y).getTerminals());
		assertEquals(LALRParserTables.class, tables.get(Y).getClass());
		assertEquals(SLRParserTables.class, tables.get(SLRParserTables.class, Y, null).getClass());
	}

	private SerializedParser parsers() {
		return new SerializedParser() {
			@Override
			protected String makeFilePath(String fileName) {
				return directory.resolve(fileName).toString();
			}

			@Override
			protected SerializedLexer newSerializedLexer() throws Exception {
				parsersBuilt++;
				return super.newSerializedLexer();
			}
		};
	}

	private File grammarFile(String subdirectory, String grammar) throws Exception {
		Path file = Files.createDirectories(directory.resolve(subdirectory)).resolve("G.syntax");
		return Files.writeString(file, grammar).toFile();
	}

	private static boolean accepts(Parser parser, String input) throws Exception {
		return parser.parse(input) instanceof Parsed;
	}
}
