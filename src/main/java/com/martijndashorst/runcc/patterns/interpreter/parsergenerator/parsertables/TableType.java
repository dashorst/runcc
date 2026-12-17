package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;

/** The kinds of parser tables. LALR is the default, LR accepts the most grammars, SLR the fewest. */
public enum TableType {
	SLR, LALR, LR;

	/** Builds parser tables of this kind from parser rules. The passed syntax does not change. */
	public AbstractParserTables build(Syntax parserSyntax) throws ParserBuildException {
		return switch (this) {
		case SLR -> new SLRParserTables(parserSyntax);
		case LALR -> new LALRParserTables(parserSyntax);
		case LR -> new LRParserTables(parserSyntax);
		};
	}
}
