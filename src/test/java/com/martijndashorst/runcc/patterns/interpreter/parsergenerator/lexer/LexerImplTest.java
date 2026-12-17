package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Lexer;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedLexer;

class LexerImplTest {
	@Test
	void ruleThatRefersToItself() throws Exception {
		String[][] rules = { { "token", "nested" }, { "nested", "'('", "nested", "')'" }, { "nested", "'x'" } };
		Lexer lexer = new SerializedLexer(false).get(rules);
		lexer.setInput("((x))");
		Token token = lexer.getNextToken(null);
		assertEquals("`nested`", token.symbol);
		assertEquals("((x))", token.text);
	}
}
