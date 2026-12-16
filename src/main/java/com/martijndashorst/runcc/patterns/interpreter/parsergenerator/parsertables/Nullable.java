package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Rule;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;

/**
 * Nullability of a nonterminal means that it can be "nothing", i.e. there is a
 * rule that contains the nonterminal on the left side and no symbol on the
 * right side (empty right side), expressing an optional rule.
 * <p>
 * <b>Algorithm:</b><br>
 * Assume that no nonterminal is nullable. A nonterminal is nullable when all
 * symbols on the right side of one of its rules are nullable, which is always
 * so for an empty right side. Repeat this for all rules until no further
 * nullable nonterminal is found.
 * 
 * @author (c) 2000, Fritz Ritzberger
 */

class Nullable extends Hashtable<String, Boolean> {
	/** The special empty symbol. */
	public static final String NULL = "";

	/**
	 * Explores the nullability of all nonterminals in syntax. Provides
	 * nullability as Boolean within this Map, key is nonterminal.
	 * 
	 * @param syntax
	 *            the grammar to scan for nonterminals and their nullability.
	 */
	public Nullable(Syntax syntax) {
		for (int i = 0; i < syntax.size(); i++)
			put(syntax.getRule(i).getNonterminal(), Boolean.FALSE);

		boolean changed;
		do {
			changed = false;
			for (int i = 0; i < syntax.size(); i++) {
				Rule rule = syntax.getRule(i);
				if (isNullable(rule.getNonterminal()) == false
						&& isRightSideNullable(rule)) {
					put(rule.getNonterminal(), Boolean.TRUE);
					changed = true;
				}
			}
		} while (changed);
	}

	/** Returns true if passed nonterminal is nullable, else false. */
	public boolean isNullable(String nonterminal) {
		Boolean nullable = get(nonterminal);
		return nullable.booleanValue();
	}

	private boolean isRightSideNullable(Rule rule) {
		for (int i = 0; i < rule.rightSize(); i++) {
			String symbol = rule.getRightSymbol(i);
			if (Token.isTerminal(symbol) || isNullable(symbol) == false)
				return false;
		}
		return true;
	}

	/**
	 * Detect an empty terminal in input grammar: length == 0, '', "", ``.
	 * 
	 * @return true when symbol is empty.
	 */
	public static boolean isNull(String symbol) {
		return symbol.length() <= 0
				|| symbol.equals("" + Token.STRING_QUOTE + Token.STRING_QUOTE)
				|| symbol
						.equals("" + Token.COMMAND_QUOTE + Token.COMMAND_QUOTE)
				|| symbol.equals("" + Token.CHAR_QUOTE + Token.CHAR_QUOTE);
	}

	// test main

	public static void main(String[] args) {
		List<List<String>> sx = new ArrayList<>();

		List<String> r = new ArrayList<>();
		r.add("S");
		r.add("T");
		r.add("L");
		r.add("F");
		sx.add(r);

		r = new ArrayList<>();
		r.add("S");
		r.add("T");
		r.add("F");
		sx.add(r);

		r = new ArrayList<>();
		r.add("T");
		sx.add(r);

		r = new ArrayList<>();
		r.add("F");
		// r.add("S");
		sx.add(r);

		r = new ArrayList<>();
		r.add("L");
		r.add("'l'");
		sx.add(r);

		try {
			Nullable n = new Nullable(new Syntax(sx));
			String s = "S";
			System.err.println("nullable " + s + ": " + n.isNullable(s));
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

}