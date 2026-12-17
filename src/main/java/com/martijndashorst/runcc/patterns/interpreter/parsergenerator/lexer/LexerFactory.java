package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer;

import java.util.List;
import java.util.Map;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Lexer;

/** Creates the lexer for built lexer rules, for example a subclass of <i>LexerImpl</i>. */
@FunctionalInterface
public interface LexerFactory {
	Lexer create(List<String> ignoredSymbols, Map<String, Consumer> charConsumers);
}
