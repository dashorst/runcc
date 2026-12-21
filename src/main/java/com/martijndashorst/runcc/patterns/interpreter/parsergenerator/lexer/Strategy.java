package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.lexer;

import java.io.IOException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.util.collections.AggregatingHashtable;

/**
 * Strategy is the way how alternative concurrent character consumers are
 * applied to input. It is used by <i>LexerImpl</i> and
 * <i>ConsumerAlternatives</i>. There are consumers that have a fixed start
 * character and others that have not. Consumers have different length of fixed
 * start sequences. Some consumers have a fixed length to scan, others (with
 * repeatable rules) have not. Consumers differ in their character sets, some
 * having many possible characters, others lesser, some sets might overlap those
 * of other consumers. Last but not least the Parser gives hints about currently
 * expected tokens.
 * <p />
 * Following is the strategy implemented here:
 * <ul>
 * <li>Divide consumers in two groups: those with fixed start character and
 * those without.</li>
 * <li>Sort both consumers groups by
 * <ol>
 * <li>by the variance of their start character (which may be a set), the less
 * the better</li>
 * <li>their start sequence length (ends before first repeatable character), the
 * longer the better</li>
 * <li>by their fixed start length (ends before first character set), the longer
 * the better This is done by <i>Consumer implements Comparable</i>.</li>
 * </ol>
 * </li>
 * <li>The lookahead character chooses consumers with fixed start character.</li>
 * <li>If one matches, overlapping consumers without fixed start character are
 * tried, when one scans longer, it wins.</li>
 * <li>If none matches, consumers without fixed start character are tried, by
 * sort order.</li>
 * <li>If one matches, overlapping consumers without fixed start character are
 * tried, when one scans longer, it wins.</li>
 * </ul>
 * A Strategy does not change while it scans, so several scans can use it at
 * the same time.
 * 
 * @author Fritz Ritzberger
 */

public class Strategy implements Serializable {
	// sorted once, like before: sorting again can change the order of equal items
	private volatile boolean inited;
	private AggregatingHashtable<Character, Item> itemsWithStartChar = new AggregatingHashtable<>();
	private List<Item> itemsWithoutStartChar = new ArrayList<>();
	private transient volatile Map<Item, List<Item>> competitiveGroups;
	private boolean competeForLongestInput = true;

	/** An item and what it scanned. */
	public record Match(Item item, ResultTree result) {
	}

	public void setCompeteForLongestInput(boolean competeForLongestInput) {
		this.competeForLongestInput = competeForLongestInput;
	}

	/**
	 * Adds a Consumer to list of possible consumers. This consumer will read
	 * input to be ignored by the parser.
	 */
	public void addIgnoringConsumer(String symbol, Consumer cc) {
		addConsumer(symbol, cc);
	}

	/** Adds a Consumer to list of possible consumers producing valid tokens. */
	public void addTokenConsumer(String symbol, Consumer cc) {
		addConsumer(symbol, cc);
	}

	/** Returns true if the passed terminal is already in list. */
	public boolean hasTerminal(String terminal) {
		for (Enumeration<Item> e = new ItemEnumerator(); e.hasMoreElements();)
			if (e.nextElement().getSymbol().equals(terminal))
				return true;
		return false;
	}

	private synchronized void addConsumer(String symbol, Consumer cc) {
		competitiveGroups = null;
		Item item = new Item(symbol, cc);
		Character c = item.consumer.getStartCharacter();
		if (c != null)
			itemsWithStartChar.add(c, item);
		else
			itemsWithoutStartChar.add(item);
	}

	/**
	 * Liefert die Items, die dem uebergebenen Start-Zeichen entsprechen
	 * wuerden.
	 */
	private List<Item> getItemsWithStartCharacter(int c) {
		init();
		return itemsWithStartChar.get(Character.valueOf((char) c));
	}

	/** Liefert die Items, die kein bestimmtes Start-Zeichen definieren. */
	private List<Item> getItemsWithoutStartCharacter() {
		init();
		return itemsWithoutStartChar;
	}

	// sort the items and find their competitors before the first scan
	private void init() {
		if (competitiveGroups != null)
			return;
		synchronized (this) {
			if (competitiveGroups != null)
				return;
			if (inited == false) {
				for (List<Item> items : itemsWithStartChar.values())
					Collections.sort(items);
				Collections.sort(itemsWithoutStartChar);
				inited = true;
			}

			Map<Item, List<Item>> competitiveGroups = new HashMap<>();
			for (Enumeration<Item> e = new ItemEnumerator(); e.hasMoreElements();) {
				Item candidate = e.nextElement();
				List<Item> competitors = new ArrayList<>();
				for (Enumeration<Item> c = new ItemEnumerator(); c.hasMoreElements();) {
					Item item = c.nextElement();
					if (item != candidate && item.consumer.overlaps(candidate.consumer))
						competitors.add(item);
				}
				competitiveGroups.putIfAbsent(candidate, competitors);
			}
			this.competitiveGroups = competitiveGroups;
		}
	}

	/**
	 * Liefert null wenn kein consumer den input lesen kann, sonst den
	 * laengstmoeglichen gescannten Text.
	 * 
	 * @param input
	 *            the input to read from
	 * @param lookahead
	 *            the first byte or character from input
	 * @param expectedTokenSymbols
	 *            expected token symbols (in key enumeration), can be null
	 */
	public Match consume(InputText input, int lookahead,
			Map<String, ?> expectedTokenSymbols) throws IOException {
		// try all scan-items by sort order, indexed ones first
		List<List<Item>> allItems = Arrays.asList(
				getItemsWithStartCharacter(lookahead),
				getItemsWithoutStartCharacter());

		for (int j = 0; j < allItems.size(); j++) {
			List<Item> items = allItems.get(j);

			if (items != null) {
				for (int i = 0; i < items.size(); i++) {
					Item item = items.get(i);

					if (expectedTokenSymbols == null
							|| expectedTokenSymbols.get(item.getSymbol()) != null) {
						int startMark = input.getMark(); // save start position
															// for concurrent
															// consumers
						ResultTree result = item.consume(input);

						if (result != null) { // consumer succeeded
							Match match = new Match(item, result);
							List<Item> competitors = competitiveGroups.get(item);
							if (competeForLongestInput && competitors.isEmpty() == false) {
								int bestMark = input.getMark();
								input.setMark(startMark);
								match = checkCompetitiveGroups(match, input,
										competitors, bestMark, expectedTokenSymbols);
							}
							return match;
						}
					}
				} // end for all items
			} // end if item != null
		} // end for both item groups

		if (expectedTokenSymbols != null) // when this was a run with hints,
			return consume(input, lookahead, null); // now try without hints

		return null;
	}

	// loop competitive group of the matched Item, return the given match or one
	// that scans longer
	private Match checkCompetitiveGroups(Match match, InputText input,
			List<Item> competitors, int bestMark,
			Map<String, ?> expectedTokenSymbols) throws IOException {
		int max = bestMark - input.getMark();

		for (int i = 0; i < competitors.size(); i++) {
			Item competitor = competitors.get(i);

			// let take part only if no expected symbols or is in expected
			// symbols
			if (expectedTokenSymbols != null
					&& expectedTokenSymbols.get(competitor.getSymbol()) == null)
				continue;

			int mark = input.getMark(); // memorize current input mark

			ResultTree r = competitor.consume(input); // consume
			int len = input.getMark() - mark;

			if (r != null && len > max) { // scanned longer
				bestMark = input.getMark();
				max = len;
				match = new Match(competitor, r);
			}

			input.setMark(mark); // reset for next candidate
		}

		input.setMark(bestMark); // set mark forward to best scan result

		return match;
	}

	/**
	 * Returns a human readable representation of the lists and maps within this
	 * strategy.
	 */
	@Override
	public String toString() {
		init();
		StringBuffer sb = new StringBuffer();
		sb.append("  Indexed list is: " + itemsWithStartChar.size() + "\n");
		for (Map.Entry<Character, List<Item>> entry : itemsWithStartChar.entrySet()) {
			sb.append("    " + entry.getKey() + "	->	" + entry.getValue()
					+ "\n");
		}
		sb.append("  Sorted unindexed list is: " + itemsWithoutStartChar.size()
				+ "\n");
		for (int i = 0; i < itemsWithoutStartChar.size(); i++) {
			sb.append("    " + itemsWithoutStartChar.get(i) + "\n");
		}
		return sb.toString();
	}

	/**
	 * The List item wrapper for toplevel consumers. Items can be sorted by
	 * their relevance. They encapsulate a consumer and its token symbol.
	 */
	public static class Item implements Comparable<Item>, Serializable {
		private String symbol;
		private Consumer consumer;

		public Item(String symbol, Consumer consumer) {
			if (consumer == null)
				throw new IllegalArgumentException(
						"Got no character consumer for symbol " + symbol);
			if (symbol == null)
				throw new IllegalArgumentException(
						"Got no symbol for consumer " + consumer);

			this.symbol = symbol;
			this.consumer = consumer;
		}

		/** Consumes from input by delegating to contained consumer. */
		public ResultTree consume(InputText input) throws IOException {
			return consumer.consume(input);
		}

		/**
		 * Returns the lexer item symbol, enclosed in `backquotes` when not a
		 * literal.
		 */
		public String getSymbol() {
			return symbol;
		}

		/** Returns the token symbol, always enclosed in some quotes. */
		public String getTokenIdentifier() {
			return Token.isTerminal(symbol) ? symbol : Token.COMMAND_QUOTE
					+ symbol + Token.COMMAND_QUOTE;
		}

		@Override
		public String toString() {
			return "{" + symbol + "} " + consumer.toString();
		}

		/**
		 * Implements Comparable: delegates to character consumer. If they are
		 * equal, "terminals" are preferred.
		 */
		@Override
		public int compareTo(Item o) {
			Consumer cc1 = consumer;
			Consumer cc2 = o.consumer;
			int i;
			if ((i = cc1.compareTo(cc2)) != 0)
				return i;
			return Token.isTerminal(symbol) ? -1 : 1;
		}

		/** Compares the contained consumer with other via "==". */
		@Override
		public boolean equals(Object o) {
			return ((Item) o).consumer == consumer;
		}

		/** Returns the consumers hashcode. */
		@Override
		public int hashCode() {
			return consumer.hashCode();
		}
	}

	// enumeration over all strategy items (toplevel consumers)
	private class ItemEnumerator implements Enumeration<Item> {
		private Iterator<List<Item>> it;
		private Iterator<Item> it1, it2;

		public ItemEnumerator() {
			it = itemsWithStartChar.values().iterator();
			it1 = it.hasNext() ? it.next().iterator() : null;
			it2 = itemsWithoutStartChar.iterator();
		}

		@Override
		public boolean hasMoreElements() {
			return it.hasNext() || it1 != null && it1.hasNext()
					|| it2.hasNext();
		}

		@Override
		public Item nextElement() {
			if (it1 != null)
				if (it1.hasNext())
					return it1.next();
				else if (it.hasNext())
					return (it1 = it.next().iterator()).next();

			if (it2.hasNext())
				return it2.next();

			throw new IllegalStateException(
					"Do not call nextElement() when hasMoreElements() returned false!");
		}
	}

}
