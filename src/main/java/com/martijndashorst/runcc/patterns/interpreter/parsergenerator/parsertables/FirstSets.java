package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import java.util.ArrayList;
import java.util.List;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Rule;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.util.collections.UniqueAggregatingHashtable;

/**
 * Map of all FOLLOW-sets of a SLR syntax. Key is nonterminal.
 * <p>
 * The FIRST-set for a nonterminal is the collection of terminals that appear on
 * first position of the right side of all rules where that nonterminal appears
 * on the left side.
 * <p>
 * <b>Algorithm:</b><br>
 * Scan the right side of every rule until a terminal or a non-nullable
 * nonterminal appears. The terminal goes to FIRST, the FIRST sets of all
 * scanned nonterminals go to FIRST. As a FIRST set can depend on sets that are
 * not complete yet, repeat this for all rules until no set changes any more.
 * 
 * @author (c) 2000, Fritz Ritzberger
 */

class FirstSets extends UniqueAggregatingHashtable<String, String> {
	/**
	 * Calculate Map of FIRST sets of all nonterminals contained in syntax. The
	 * FIRST sets will then be lists within this Map that provides the
	 * nonterminal as key.
	 * 
	 * @param syntax
	 *            the grammar to scan.
	 * @param nullAble
	 *            Map containing Boolean true or false for nullability of every
	 *            nonterminal.
	 */
	public FirstSets(Syntax syntax, Nullable nullAble) {
		for (int i = 0; i < syntax.size(); i++)
			put(syntax.getRule(i).getNonterminal(), new ArrayList<>());

		boolean changed;
		do {
			changed = false;
			for (int i = 0; i < syntax.size(); i++)
				if (addFirstSymbols(syntax.getRule(i), nullAble))
					changed = true;
		} while (changed);
	}

	/** Returns true when the FIRST set of the rule's nonterminal has changed. */
	private boolean addFirstSymbols(Rule rule, Nullable nullAble) {
		String nonterm = rule.getNonterminal();
		int size = get(nonterm).size();

		if (rule.rightSize() <= 0)
			add(nonterm, Nullable.NULL);

		// while nullable, add the symbol and shift to the next
		boolean nullable = true;
		for (int i = 0; nullable && i < rule.rightSize(); i++) {
			String symbol = rule.getRightSymbol(i);

			if (Token.isTerminal(symbol)) {
				add(nonterm, symbol);
				nullable = false;
			} else {
				List<String> list = get(symbol);
				for (int j = 0; j < list.size(); j++)
					add(nonterm, list.get(j));
				nullable = nullAble.isNullable(symbol);
			}
		}
		return get(nonterm).size() > size;
	}

	/** Test main */
	public static void main(String[] args) {
		// rules
		List<List<String>> sx = new ArrayList<>();

		List<String> r = new ArrayList<>();
		r.add("S");
		r.add("T");
		r.add("'*'");
		r.add("F");
		sx.add(r);

		r = new ArrayList<>();
		r.add("S");
		r.add("T");
		sx.add(r);

		r = new ArrayList<>();
		r.add("T");
		r.add("F");
		sx.add(r);

		/* test empty derivation */
		r = new ArrayList<>();
		r.add("F");
		sx.add(r);

		r = new ArrayList<>();
		r.add("F");
		r.add("'1'");
		sx.add(r);

		Syntax syntax = new Syntax(sx);
		try {
			FirstSets f = new FirstSets(syntax, new Nullable(syntax));
			String s = "S";
			System.err.println("FIRST(" + s + ") = " + f.get(s));
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

}