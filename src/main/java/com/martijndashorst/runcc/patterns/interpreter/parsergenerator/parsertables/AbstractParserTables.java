package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.parsertables;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Serializable;
import java.io.Writer;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.ParserTables;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.Token;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Rule;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.SyntaxUtil;

/**
 * Base class for all parser tables. Default implementations.
 * <p>
 * Source generation method: <i>toSourceFile()</i>. Used by
 * <i>SourceGenerator</i>.
 * <p>
 * Dump methods to print human readable table contents. Dumping does not work on
 * buffered table objects (needs scratch build by constructor).
 * 
 * @author (c) 2000, 2001, 2002 Fritz Ritzberger
 */

public abstract class AbstractParserTables implements ParserTables,
		Serializable {
	/** The raw syntax to apply on parsing. */
	protected Syntax syntax;

	/**
	 * The GOTO-table with all possible follow states. As much lines as states
	 * and columns as terminals and nonterminals are present.
	 */
	protected List<Map<String, Integer>> gotoTable;

	/**
	 * The PARSE-ACTION table with SHIFT and REDUCE entries. As much lines as
	 * states and as much columns as terminals are present.
	 */
	protected List<Map<String, Integer>> parseTable;

	/**
	 * Non-terminals and terminals, without EPSILON, with START-symbol: column
	 * header of GOTO-table.
	 */
	protected transient List<String> symbols = new ArrayList<>();

	/** Terminals, with EPSILON: column header of PARSE-ACTION table. */
	protected transient List<String> terminals = new ArrayList<>();

	/** Terminals, without EPSILON: tokens for the Lexer. */
	protected List<String> terminalsWithoutEpsilon = new ArrayList<>();

	/** Non-terminals, with START-symbol. */
	protected transient List<String> nonterminals = new ArrayList<>();

	/**
	 * Helper for the cell width of printed tables. Can be set manually if
	 * automatic result does not fit.
	 */
	public transient static int CELLWIDTH = 0;

	/** Serializable constructor. */
	protected AbstractParserTables() {
	}

	/**
	 * Implements ParserTables: returns the next state from GOTO-table.
	 * 
	 * @param currentState
	 *            curent state
	 * @param symbol
	 *            current terminal or nonterminal
	 * @return new state
	 */
	@Override
	public Integer getGotoState(Integer currentState, String symbol) {
		Integer state = null;
		Map<String, Integer> map = gotoTable.get(currentState.intValue());
		if (map != null)
			state = map.get(symbol);
		return state == null ? ParserTables.ERROR : state;
	}

	/**
	 * Implements ParserTables: returns the next action from PARSE-ACTION-table.
	 * 
	 * @param currentState
	 *            curent state
	 * @param symbol
	 *            current terminal
	 * @return new action
	 */
	@Override
	public Integer getParseAction(Integer currentState, String terminal) {
		Integer action = null;
		Map<String, Integer> map = parseTable.get(currentState.intValue());
		if (map != null)
			action = map.get(terminal);
		return action == null ? ParserTables.ERROR : action;
	}

	/**
	 * Implements ParserTables: returns String List of terminals, without
	 * EPSILON.
	 */
	@Override
	public List<String> getTerminals() {
		return terminalsWithoutEpsilon;
	}

	/** Implements ParserTables: returns Syntax. */
	@Override
	public Syntax getSyntax() {
		return syntax;
	}

	/**
	 * Implements ParserTables: Returns a Map of the expected tokens for current
	 * state, contained in keySet iterator.
	 */
	@Override
	public Map<String, Integer> getExpected(Integer state) {
		return parseTable.get(state.intValue());
	}

	/**
	 * Factory to build precompiled parser tables, or construct them from
	 * scratch. Used by <i>SerializedTables</i>.
	 * 
	 * @param parserType
	 *            LALRParserTables, SLRParserTables, LRParserTables class.
	 * @param syntax
	 *            can be null for precompiled tables, else the syntax to build.
	 */
	public static AbstractParserTables construct(
			Class<? extends AbstractParserTables> parserType, Syntax syntax)
			throws Exception {
		Constructor<? extends AbstractParserTables> constr;
		if (syntax == null) { // load compiled table
			constr = parserType.getConstructor();
			return constr.newInstance();
		} else { // build tables from scratch
			try { // if this fails
				constr = parserType.getConstructor(syntax.getClass());
			} catch (Exception e) { // try Object as parameter for Constructor
				constr = parserType.getConstructor(Object.class);
			}
			return constr.newInstance(syntax);
		}
	}

	// dump methods, display rules and tables

	/**
	 * Implements ParserTables: prints rules, FIRST/FOLLOW sets, syntax nodes
	 * (states), GOTO-table, PARSE-ACTION-table.
	 */
	@Override
	public void dump(PrintStream out) {
		dumpSyntax(out);
		dumpTables(out);
	}

	public void dumpTables(PrintStream out) {
		dumpGoto(out);
		dumpParseAction(out);
	}

	public void dumpSyntax(PrintStream out) {
		for (int i = 0; i < syntax.size(); i++)
			out.println(dumpRule(syntax.getRule(i), i));
		out.println();
	}

	protected String dumpRule(Rule rule, int i) {
		StringBuffer sb = new StringBuffer("(Rule " + i + ")  "
				+ rule.getNonterminal() + " : ");
		for (int j = 0; j < rule.rightSize(); j++)
			sb.append(rule.getRightSymbol(j) + " ");
		return sb.toString();
	}

	protected void dumpGoto(PrintStream out) {
		if (symbols.size() > 0)
			dumpTable("GOTO TABLE", symbols, gotoTable, out);
	}

	protected void dumpParseAction(PrintStream out) {
		if (terminals.size() > 0)
			dumpTable("PARSE-ACTION TABLE", terminals, parseTable, out);
	}

	protected void dumpTable(String title, List<String> head,
			List<Map<String, Integer>> table, PrintStream out) {
		out.println(title);
		out.println(dummy(title.length(), "="));

		// if no CELLWIDTH is set, estimate maximum cell width
		if (CELLWIDTH <= 0) {
			for (Iterator<String> it = head.iterator(); it.hasNext();) {
				String s = it.next();
				if (s.length() > CELLWIDTH && it.hasNext()) // not last
					CELLWIDTH = s.length() + 1;
			}
		}

		// print table header
		dumpCell(" | ", CELLWIDTH, false, out);
		for (Iterator<String> it = head.iterator(); it.hasNext();) {
			String s = it.next();
			if (Token.isEpsilon(s))
				s = "<EOF>";
			dumpCell(s, CELLWIDTH, !it.hasNext(), out);
		}

		out.println();
		out.println(dummy(CELLWIDTH * (head.size() + 1), "_"));

		int i = 0;
		for (Iterator<Map<String, Integer>> it = table.iterator(); it.hasNext(); i++) {
			Map<String, Integer> h = it.next();

			dumpCell(Integer.toString(i) + " | ", CELLWIDTH, false, out);
			for (Iterator<String> it2 = head.iterator(); it2.hasNext();) {
				String symbol = it2.next();

				Integer intg = h != null ? h.get(symbol) : null;
				String digit = intg == null ? "-" : intg
						.equals(ParserTables.SHIFT) ? "SH" : intg
						.equals(ParserTables.ACCEPT) ? "AC" : intg.toString();

				dumpCell(digit, CELLWIDTH, !it2.hasNext(), out);
			}
			out.println();
		}

		out.println();
	}

	private void dumpCell(String digit, int width, boolean isLast,
			PrintStream out) {
		StringBuffer tab = new StringBuffer(" ");
		for (int i = 0; i < width - 1 - digit.length(); i++)
			tab.append(' ');

		String s = tab + digit;
		if (!isLast && s.length() > width && width > 2)
			s = s.substring(0, width);

		out.print(s);
	}

	private String dummy(int width, String ch) {
		StringBuffer sb = new StringBuffer();
		for (int i = 0; i < width; i++)
			sb.append(ch);
		return sb.toString();
	}

	/** Reports count of rules, ternminals and nonterminals. */
	public void report(PrintStream out) {
		out.println("rules: " + syntax.size());
		out.println("terminals: " + terminals.size());
		out.println("nonterminals: " + nonterminals.size());
	}

	// Java source generation methods

	private transient Writer f = null;

	private void fwrite(String line) throws IOException {
		f.write(line, 0, line.length());
	}

	/**
	 * Generates a compilable source file "parserClassName.java". If the class
	 * name contains package path, the file will be generated within the
	 * corresponding directory, else within working directory.
	 * 
	 * @param parserClassName
	 *            name of class to generate: "Java" will generate "Java.java" in
	 *            current directory, "my.pkg.PT" will generate "my/pkg/PT.java"
	 *            in current directory.
	 * @return fileName if File could be written, else null.
	 */
	public String toSourceFile(String parserClassName) throws IOException {
		// the tables refer to rules by position, and the generated Syntax
		// would ignore an equal rule and move all rules after it
		Set<Rule> rules = new HashSet<>();
		for (int i = 0; i < syntax.size(); i++)
			if (rules.add(syntax.getRule(i)) == false)
				throw new IllegalStateException(
						"Can not generate source, rule is contained twice: "
								+ syntax.getRule(i));

		if (parserClassName.endsWith("ParserTables") == false)
			parserClassName = parserClassName + "ParserTables";

		String fileName = parserClassName.replace('.', File.separatorChar)
				+ ".java";
		System.err.println("Writing Java Source to " + fileName);

		File file = new File(fileName);
		String path = file.getParent();
		if (path != null && new File(path).exists() == false)
			new File(path).mkdirs();

		// begin file writing
		f = new BufferedWriter(new FileWriter(file));

		// header of Java source
		if (path != null) {
			if (path.endsWith(File.separator))
				path = path.substring(0, path.length() - 1);

			fwrite("package " + path.replace(File.separatorChar, '.') + ";\n\n");

			parserClassName = parserClassName.substring(parserClassName
					.lastIndexOf(".") + 1);
		}

		fwrite("import java.util.*;\n");
		fwrite("import " + Syntax.class.getPackageName() + ".*;\n");
		fwrite("import " + AbstractParserTables.class.getName() + ";\n\n");
		fwrite("/**\n");
		fwrite(" * DO NOT EDIT - ParserTables generated\n");
		fwrite(" * at " + new Date() + "\n");
		fwrite(" * by " + AbstractParserTables.class.getName() + ".\n");
		fwrite(" */\n\n");
		fwrite("public final class " + parserClassName
				+ " extends AbstractParserTables\n");
		fwrite("{\n");

		// begin constructor
		fwrite("	public " + parserClassName + "()	{\n");

		fwrite("		syntax = new Syntax(" + syntax.size() + ");\n");
		fwrite("\n");
		for (int i = 0; i < syntax.size(); i++) {
			Rule s = syntax.getRule(i);
			fwrite("		syntax.addRule(new Rule(new String[] { \""
					+ s.getNonterminal() + "\"");
			for (int j = 0; j < s.rightSize(); j++)
				fwrite(", \"" + sub(s.getRightSymbol(j)) + "\"");
			fwrite(" }));	// rule " + i + "\n");
		}
		fwrite("\n");

		// call methods to build tables
		fwrite("		loadGotoTable();\n");
		fwrite("		loadParseActionTable();\n");
		fwrite("\n");

		// load terminal list that gets passed to Lexer
		fwrite("		terminalsWithoutEpsilon = new ArrayList<>("
				+ terminalsWithoutEpsilon.size() + ");\n");
		for (int i = 0; i < terminalsWithoutEpsilon.size(); i++)
			fwrite("		terminalsWithoutEpsilon.add(\""
					+ sub(terminalsWithoutEpsilon.get(i)) + "\");\n");

		fwrite("	}\n");
		// end constructor

		// method to load Goto table
		fwrite("	private void loadGotoTable()	{\n");
		fwrite("		gotoTable = new ArrayList<>(" + gotoTable.size() + ");\n");
		fwrite("\n");
		for (int i = 0; i < gotoTable.size(); i++) {
			Map<String, Integer> g = gotoTable.get(i);
			if (g == null)
				fwrite("		gotoTable.add(null);  // state " + i);
			else
				fwrite("		loadGoto_" + i + "();");
			fwrite("\n");
		}
		fwrite("	}\n");

		// every goto state is a method as Java can not load methods bigger than
		// 65563 Bytes
		for (int i = 0; i < gotoTable.size(); i++) {
			Map<String, Integer> g = gotoTable.get(i);
			if (g != null) {
				fwrite("	private void loadGoto_" + i + "()	{\n");
				fwrite("		Hashtable<String, Integer> g = new Hashtable<>("
						+ g.size() + ", 1);\n");
				fwrite("		gotoTable.add(g);\n");
				for (Iterator<String> it = g.keySet().iterator(); it.hasNext();) {
					String key = it.next();
					Integer value = g.get(key);
					fwrite("		g.put(\"" + sub(key) + "\", Integer.valueOf(" + value
							+ "));\n");
				}
				fwrite("	}\n");
			}
		}

		// method to load Parse-Action table
		fwrite("	private void loadParseActionTable()	{\n");
		fwrite("		parseTable = new ArrayList<>(" + parseTable.size() + ");\n");
		fwrite("\n");
		for (int i = 0; i < parseTable.size(); i++) {
			Map<String, Integer> p = parseTable.get(i);
			if (p == null)
				fwrite("		parseTable.add(null);  // state " + i);
			else
				fwrite("		loadParseAction_" + i + "();");
			fwrite("\n");
		}
		fwrite("	}\n");

		// every action state is a method as Java can not load methods bigger
		// than 65563 Bytes
		for (int i = 0; i < parseTable.size(); i++) {
			Map<String, Integer> p = parseTable.get(i);
			if (p != null) {
				fwrite("	private void loadParseAction_" + i + "()	{\n");
				fwrite("		Hashtable<String, Integer> p = new Hashtable<>("
						+ p.size() + ", 1);\n");
				fwrite("		parseTable.add(p);\n");
				for (Iterator<String> it = p.keySet().iterator(); it.hasNext();) {
					String key = it.next();
					Integer value = p.get(key);
					fwrite("		p.put(\"" + sub(key) + "\", Integer.valueOf(" + value
							+ "));\n");
				}
				fwrite("	}\n");
			}
		}

		fwrite("}");

		// end file writing
		f.flush();
		f.close();
		f = null;

		return fileName;
	}

	private String sub(String s) {
		return SyntaxUtil.maskQuoteAndBackslash(s);
	}

}