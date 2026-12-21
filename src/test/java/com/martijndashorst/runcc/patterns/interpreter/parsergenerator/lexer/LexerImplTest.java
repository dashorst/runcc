package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Grammar;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Lexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxBuilder;

class LexerImplTest {
	/**
	 * A choice and a sequence both start with '(', so they compete for the same
	 * input. The optional space is there as in Dtd.syntax.
	 */
	private static final String GROUPS = """
			group ::= choice | seq | name ;
			choice ::= "(" " "? group "|" group ")" ;
			seq ::= "(" " "? group "," group ")" ;
			name ::= 'a' .. 'z' ;
			""";

	@Test
	void ruleThatRefersToItself() throws Exception {
		String[][] rules = { { "token", "nested" }, { "nested", "'('", "nested", "')'" }, { "nested", "'x'" } };
		Lexer lexer = Grammar.of(rules).lexer();
		lexer.setInput("((x))");
		Token token = lexer.getNextToken(null);
		assertEquals("`nested`", token.symbol);
		assertEquals("((x))", token.text);
	}

	@Test
	void nestedAlternativesKeepTheirOwnText() throws Exception {
		LexerImpl lexer = groups().getLexer();
		lexer.setTerminals(List.of("`group`"));
		for (String input : List.of("((b|c)|d)", "((b,c)|d)", "(b|(c,d))", "((b|c),(d|e))"))
			assertEquals(input, scan(lexer, input));
	}

	@Test
	void lexersThatShareRulesScanAtTheSameTime() throws Exception {
		LexerBuilder builder = groups();
		List<String> inputs = List.of("(a|b)", "(a,b)", "((b|c)|d)", "(b,(c|d))", "x");
		ExecutorService threads = Executors.newFixedThreadPool(8);
		try {
			List<Callable<List<String>>> scans = IntStream.range(0, 8).<Callable<List<String>>>mapToObj(i -> () -> {
				LexerImpl lexer = builder.getLexer();
				lexer.setTerminals(List.of("`group`"));
				List<String> wrong = new ArrayList<>();
				for (int j = 0; j < 500; j++) {
					String input = inputs.get((i + j) % inputs.size());
					String scanned = scan(lexer, input);
					if (scanned.equals(input) == false)
						wrong.add(input + " -> " + scanned);
				}
				return wrong;
			}).toList();
			for (Future<List<String>> wrong : threads.invokeAll(scans))
				assertEquals(List.of(), wrong.get());
		} finally {
			threads.shutdown();
		}
	}

	private static LexerBuilder groups() throws Exception {
		Syntax syntax = new SyntaxBuilder(GROUPS).getSyntax();
		syntax.resolveSingulars();
		return new LexerBuilder(syntax, List.of());
	}

	private static String scan(LexerImpl lexer, String input) {
		try {
			lexer.setInput(input);
			return String.valueOf(lexer.getNextToken((LexerSemantic) null).text);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
}
