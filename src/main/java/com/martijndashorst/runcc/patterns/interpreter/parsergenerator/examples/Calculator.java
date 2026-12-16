package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples;

import java.util.List;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseError;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Failed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParseResult.Parsed;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder.SerializedParser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.semantics.ReflectSemantic;

/**
 * Calculator for arithmetic expressions, showing the elegance of
 * ReflectSemantic.
 * <p>
 * Syntax: java com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples.Calculator
 * '(4+2.3) *(2 - -6) + 3*2'
 * 
 * @author Fritz Ritzberger
 */
public class Calculator extends ReflectSemantic {
	private static String[][] rules = { // arithmetic sample
	{ "EXPRESSION", "TERM" }, //
			{ "EXPRESSION", "EXPRESSION", "'+'", "TERM" }, //
			{ "EXPRESSION", "EXPRESSION", "'-'", "TERM" }, //
			{ "TERM", "FACTOR", }, //
			{ "TERM", "TERM", "'*'", "FACTOR" }, //
			{ "TERM", "TERM", "'/'", "FACTOR" }, //
			{ "FACTOR", "`number`", }, //
			{ "FACTOR", "'-'", "FACTOR" }, //
			{ "FACTOR", "'('", "EXPRESSION", "')'" }, //
			{ Token.IGNORED, "`whitespaces`" }, };

	public Object EXPRESSION(Object TERM) {
		// do not really need this method as ReflectSemantic.fallback() does
		// this
		return TERM;
	}

	public Object EXPRESSION(Object EXPRESSION, Object operator, Object TERM) {
		if (operator.equals("+"))
			return Double.valueOf(((Double) EXPRESSION).doubleValue()
					+ ((Double) TERM).doubleValue());
		return Double.valueOf(((Double) EXPRESSION).doubleValue()
				- ((Double) TERM).doubleValue());
	}

	public Object TERM(Object FACTOR) {
		// do not really need this method as ReflectSemantic.fallback() does
		// this
		return FACTOR;
	}

	public Object TERM(Object TERM, Object operator, Object FACTOR) {
		if (operator.equals("*"))
			return Double.valueOf(((Double) TERM).doubleValue()
					* ((Double) FACTOR).doubleValue());
		return Double.valueOf(((Double) TERM).doubleValue()
				/ ((Double) FACTOR).doubleValue());
	}

	public Object FACTOR(Object number) {
		return Double.valueOf((String) number);
	}

	public Object FACTOR(Object minus, Object FACTOR) {
		return Double.valueOf(-((Double) FACTOR).doubleValue());
	}

	public Object FACTOR(Object leftParenthesis, Object EXPRESSION,
			Object rightParenthesis) {
		return EXPRESSION;
	}

	/**
	 * SYNTAX: java com.martijndashorst.runcc.patterns.interpreter.parsergenerator.examples.Calculator
	 * '(4+2.3) *(2 - -6) + 3*2' ... 56.4.
	 */
	public static void main(String[] args) throws Exception {
		if (args.length <= 0) {
			System.err.println("SYNTAX: java " + Calculator.class.getName()
					+ " \"(4+2.3) *(2 - -6) + 3*2\"");
			System.exit(1);
		}

		String input = args[0];
		for (int i = 1; i < args.length; i++)
			input = input + " " + args[i];

		System.err.println("Calculating input >" + input + "<");

		Parser parser = new SerializedParser().get(rules, "Calculator");
		switch (parser.parse(input, new Calculator())) {
		case Parsed(Object value) -> System.err.println("Result: " + value);
		case Failed(List<ParseError> errors) -> errors.forEach(error -> System.err.println(error.message()));
		}

		/*
		 * Variant without SerializedParser: SyntaxSeparation separation = new
		 * SyntaxSeparation(new Syntax(rules)); // takes away IGNORED
		 * LexerBuilder builder = new LexerBuilder(separation.getLexerSyntax(),
		 * separation.getIgnoredSymbols()); Lexer lexer =
		 * builder.getLexer(); ParserTables parserTables = new
		 * LALRParserTables(separation.getParserSyntax()); Parser parser = new
		 * Parser(parserTables, lexer); parser.parse(input, new Calculator());
		 */
	}
}
