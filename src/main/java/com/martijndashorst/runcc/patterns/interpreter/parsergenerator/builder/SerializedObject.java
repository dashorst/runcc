package com.martijndashorst.runcc.patterns.interpreter.parsergenerator.builder;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Rule;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.Syntax;
import com.martijndashorst.runcc.patterns.interpreter.parsergenerator.syntax.builder.SyntaxBuilder;
import com.martijndashorst.runcc.util.props.ConfigDir;

/**
 * Base class for serialization and deserialisation of Java-objects.
 * 
 * @author (c) 2000, Fritz Ritzberger
 */

class SerializedObject {
	/** Do-nothing constructor. */
	public SerializedObject() {
	}

	/**
	 * Deserializes an object from filesystem.
	 * 
	 * @param source
	 *            what the object must have been built from, see
	 *            <i>source()</i>.
	 * @return deserialized object, or null when there is none that was built
	 *         from the same source.
	 */
	protected Object read(String fileName, List<?> source) {
		fileName = makeFilePath(fileName);
		System.err.println("deserializing object from " + fileName);
		ObjectInputStream oin = null;
		try {
			FileInputStream in = new FileInputStream(fileName);
			oin = new ObjectInputStream(in);
			if (source.equals(oin.readObject()))
				return oin.readObject();
			System.err.println("stored object has another source");
			return null;
		} catch (Exception e) {
			System.err.println(e.getMessage()); // tolerate non-existing object
			return null;
		} finally {
			try {
				oin.close();
			} catch (Exception e) {
			}
		}
	}

	/**
	 * Serializes an object to filesystem, after the source it was built from.
	 * 
	 * @return true on success.
	 */
	protected boolean write(String fileName, List<?> source, Object o) {
		fileName = makeFilePath(fileName);
		System.err.println("serializing object to " + fileName);
		ObjectOutputStream oout = null;
		try {
			ensureDirectory(fileName);
			FileOutputStream out = new FileOutputStream(fileName);
			oout = new ObjectOutputStream(out);
			oout.writeObject(source);
			oout.writeObject(o);
			return true;
		} catch (IOException e) {
			e.printStackTrace();
			return false;
		} finally {
			try {
				oout.flush();
				oout.close();
			} catch (Exception e) {
			}
		}
	}

	/**
	 * Returns everything that determines the built object: the RunCC version,
	 * the grammar and the passed settings. Lists are copied, as not every List
	 * can be serialized.
	 */
	static List<?> source(Object syntaxInput, Object... settings) {
		List<Object> source = new ArrayList<>();
		for (Object setting : settings)
			source.add(setting instanceof List ? new ArrayList<>(
					(List<?>) setting) : setting);
		source.add(SerializedObject.class.getPackage().getImplementationVersion());
		source.add(isRules(syntaxInput) ? copyRules(syntaxInput) : syntaxInput);
		return source;
	}

	/**
	 * Reads a grammar text completely, because a Reader or InputStream can be
	 * read only once, and the text is needed for <i>source()</i> and for
	 * building. Other input is returned unchanged.
	 */
	static Object readText(Object syntaxInput) throws IOException {
		if (syntaxInput instanceof StringBuffer)
			return syntaxInput.toString();

		if (syntaxInput instanceof InputStream) {
			// the lexer takes every byte as one character
			try (InputStream in = (InputStream) syntaxInput) {
				return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
			}
		}

		if (syntaxInput instanceof File || syntaxInput instanceof Reader) {
			try (Reader reader = syntaxInput instanceof File ? new FileReader(
					(File) syntaxInput) : (Reader) syntaxInput) {
				StringWriter text = new StringWriter();
				reader.transferTo(text);
				return text.toString();
			}
		}

		return syntaxInput;
	}

	private static boolean isRules(Object syntaxInput) {
		return syntaxInput instanceof Syntax
				|| syntaxInput instanceof String[][]
				|| syntaxInput instanceof List;
	}

	private static List<List<String>> copyRules(Object syntaxInput) {
		Syntax syntax;
		if (syntaxInput instanceof Syntax)
			syntax = (Syntax) syntaxInput;
		else if (syntaxInput instanceof String[][])
			syntax = new Syntax((String[][]) syntaxInput);
		else
			syntax = new Syntax((List<?>) syntaxInput);

		List<List<String>> rules = new ArrayList<>(syntax.size());
		for (int i = 0; i < syntax.size(); i++) {
			Rule rule = syntax.getRule(i);
			List<String> symbols = new ArrayList<>(rule.rightSize() + 1);
			symbols.add(rule.getNonterminal());
			for (int j = 0; j < rule.rightSize(); j++)
				symbols.add(rule.getRightSymbol(j));
			rules.add(symbols);
		}
		return rules;
	}

	/**
	 * When syntaxInput is a File, the name of the serialization file is created
	 * from its basename (without any extension), else "Unknown" is assumed as
	 * basename. The returned name has no path.
	 */
	public static String baseNameFromSyntax(Object syntaxInput) {
		String name;
		if (syntaxInput instanceof File) {
			File f = (File) syntaxInput;
			name = f.getName();
			int i = name.indexOf(".");
			if (i > 0)
				name = name.substring(0, i);
		} else {
			name = "Unknown";
		}
		return name;
	}

	/**
	 * Converts a File, InputStream, Reader, String, StringBuffer, List of Lists
	 * or String[][] to a Syntax. Rules are copied, as building changes them and
	 * the caller must be able to use the same rules again.
	 */
	public static Syntax toSyntax(Object syntaxInput) throws Exception {
		Syntax syntax = isRules(syntaxInput) ? new Syntax(
				copyRules(syntaxInput)) : new SyntaxBuilder(syntaxInput)
				.getSyntax();
		syntax.resolveSingulars();
		return syntax;
	}

	/** Puts the file into ".friware/parsers" directory in "user.home". */
	protected String makeFilePath(String fileName) {
		return ConfigDir.dir() + "parsers" + File.separator + fileName;
	}

	/**
	 * Creates the directory of passed filename if it does not exist. @return
	 * the directory name.
	 */
	protected String ensureDirectory(String fileName) {
		File file = new File(fileName);
		String dir = file.getParent();

		if (dir != null) {
			File directory = new File(dir);
			if (directory.exists() == false)
				directory.mkdirs();
		}

		return dir;
	}

}