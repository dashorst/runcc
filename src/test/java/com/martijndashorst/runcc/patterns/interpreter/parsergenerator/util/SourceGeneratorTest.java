package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.tools.ToolProvider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Parsed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Semantic;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedLexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables.LALRParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxBuilder;

/** Generated source must compile as it is and do the same as what it was generated from. */
class SourceGeneratorTest {
	/** Has rules with zero to three symbols, and an empty rule that is not the last one of its nonterminal. */
	private static final String GRAMMAR = "start ::= sign rule ; sign ::= | '-' ; rule ::= 'x' | 'y' | '(' rule ')' ;";

	@TempDir
	Path directory;

	@Test
	void parserTables() throws Exception {
		ParserTables built = new LALRParserTables(new SyntaxBuilder(GRAMMAR).getParserSyntax());
		ParserTables generated = (ParserTables) generate("LALR", "ExampleParserTables");

		for (String input : List.of("x", "-y", "-((x))"))
			assertEquals(reducedRules(built, input), reducedRules(generated, input));
	}

	@Test
	void syntax() throws Exception {
		Syntax generated = (Syntax) generate("syntax", "ExampleSyntax");

		assertEquals(new SyntaxBuilder(GRAMMAR).getSyntax().toString(), generated.toString());
	}

	@Test
	void semanticSkeleton() throws Exception {
		Semantic generated = (Semantic) generate("semantic", "ExampleSemantic");

		Parser parser = new Parser(new LALRParserTables(new SyntaxBuilder(GRAMMAR).getParserSyntax()),
				new SerializedLexer(false).get(GRAMMAR));
		assertEquals(new Parsed("start(2)"), parser.parse("-(x)", generated));
	}

	private static List<String> reducedRules(ParserTables tables, String input) throws Exception {
		List<String> rules = new ArrayList<>();
		Parser parser = new Parser(tables, new SerializedLexer(false).get(GRAMMAR));
		rules.add("result " + parser.parse(input, (rule, results, ranges) -> {
			rules.add(rule.toString());
			return null;
		}));
		return rules;
	}

	/** Runs the generator like a user does, as it writes to the working directory. */
	private Object generate(String type, String className) throws Exception {
		Files.writeString(directory.resolve("Example.syntax"), GRAMMAR);
		Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
				System.getProperty("java.class.path"), SourceGenerator.class.getName(), type, "Example.syntax")
				.directory(directory.toFile()).redirectErrorStream(true).start();
		String output = new String(process.getInputStream().readAllBytes());
		Path source = directory.resolve(className + ".java");
		assertTrue(Files.exists(source), output);

		ByteArrayOutputStream errors = new ByteArrayOutputStream();
		int result = ToolProvider.getSystemJavaCompiler().run(null, null, errors, "-cp",
				System.getProperty("java.class.path"), "-d", directory.toString(), source.toString());
		assertEquals(0, result, errors.toString());

		try (URLClassLoader loader = new URLClassLoader(new URL[] { directory.toUri().toURL() })) {
			return loader.loadClass(className).getConstructor().newInstance();
		}
	}
}
