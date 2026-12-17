package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.semantics.examples;

import java.io.InputStreamReader;
import java.io.Reader;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Grammar;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Parser;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer.StandardLexerRules;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.semantics.TreeBuilderSemantic;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxBuilderParserTables;

/**
 * TreeBuilderSemantic example that shows the instance tree of the EBNF file
 * <i>syntax/builder/examples/SyntaxBuilder.syntax</i<.
 */

public class TreeBuilderExample {
	/** Test output of SyntaxBuilder syntax tree. */
	public static void main(String[] args) {
		try {
			Reader input = new InputStreamReader(
					Parser.class
							.getResourceAsStream("syntax/builder/examples/SyntaxBuilder.syntax"));
			Parser p = Grammar.of(StandardLexerRules.lexerSyntax).parser(new SyntaxBuilderParserTables());
			TreeBuilderSemantic.Node n = (TreeBuilderSemantic.Node) p.parse(input, new TreeBuilderSemantic())
					.orElseThrow();
			System.err.println("got result: " + n);
			System.out.println(n.toString(0));
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

}
