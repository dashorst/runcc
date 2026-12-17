package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxException;

/** The parser rules of a syntax can not be turned into parser tables. */
public class ParserBuildException extends SyntaxException {
	public ParserBuildException(String msg) {
		super(msg);
	}
}
