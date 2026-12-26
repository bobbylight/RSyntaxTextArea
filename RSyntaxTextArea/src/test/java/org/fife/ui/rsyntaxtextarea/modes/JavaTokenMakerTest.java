/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenMaker;
import org.fife.ui.rsyntaxtextarea.TokenTypes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link JavaTokenMaker} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class JavaTokenMakerTest extends AbstractCDerivedTokenMakerTest {


	@Override
	protected TokenMaker createTokenMaker() {
		return new JavaTokenMaker();
	}


	@Test
	@Override
	public void testCommon_GetLineCommentStartAndEnd() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(0);
		Assertions.assertEquals("//", startAndEnd[0]);
		Assertions.assertNull(null, startAndEnd[1]);
	}


	@Test
	@Override
	public void testCommon_getMarkOccurrencesOfTokenType() {
		TokenMaker tm = createTokenMaker();
		for (int i = 0; i < TokenTypes.DEFAULT_NUM_TOKEN_TYPES; i++) {
			boolean expected = i == TokenTypes.IDENTIFIER || i == TokenTypes.FUNCTION;
			Assertions.assertEquals(expected, tm.getMarkOccurrencesOfTokenType(i));
		}
	}


	@Test
	void testAnnotations() {

		String code = "@Test @Foo @Foo_Bar_Bas @Number7";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		String[] keywords = code.split(" +");
		for (int i = 0; i < keywords.length; i++) {
			Assertions.assertEquals(keywords[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.ANNOTATION, token.getType(), "Unexpected token type for token: " + token);
			if (i < keywords.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
			}
			token = token.getNextToken();
		}

		Assertions.assertEquals(TokenTypes.NULL, token.getType());

	}


	@Test
	void testBinaryLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_DECIMAL_INT,
			"0b0",
			"0b1",
			"0B0",
			"0B1",
			"0b010",
			"0B010",
			"0b0_10",
			"0B0_10"
		);
	}


	@Test
	void testBooleanLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_BOOLEAN,
			"true",
			"false"
		);
	}


	@Test
	void testCharLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			"'a'",
			"'\\b'",
			"'\\s'",
			"'\\t'",
			"'\\r'",
			"'\\f'",
			"'\\n'",
			"'\\u00fe'",
			"'\\u00FE'",
			"'\\111'",
			"'\\222'",
			"'\\333'",
			"'\\11'",
			"'\\22'",
			"'\\33'",
			"'\\1'"
		);
	}


	@Test
	void testCharLiterals_error() {
		assertAllTokensOfType(TokenTypes.ERROR_CHAR,
			"'\\x'",
			"'unterminated" // unterminated
		);
	}


	@Test
	void testClassNames_java_lang() {

		assertAllTokensOfType(TokenTypes.FUNCTION,
			"Appendable",
			"AutoCloseable",
			"CharSequence",
			"Cloneable",
			"Comparable",
			"Iterable",
			"ProcessHandle",
			"ProcessHandle.Info",
			"Readable",
			"Runnable",
			"StackWalker.StackFrame",
			"System.Logger",
			"Thread.UncaughtExceptionHandler",

			"Boolean",
			"Byte",
			"Character",
			"Character.Subset",
			"Character.UnicodeBlock",
			"Class",
			"ClassLoader",
			"ClassValue",
			"Compiler",
			"Double",
			"Enum",
			"Enum.EnumDesc",
			"Float",
			"InheritableThreadLocal",
			"Integer",
			"Long",
			"Math",
			"Module",
			"ModuleLayer",
			"ModuleLayer.Controller",
			"Number",
			"Object",
			"Package",
			"Process",
			"ProcessBuilder",
			"ProcessBuilder.Redirect",
			"Record",
			"Runtime",
			"RuntimePermission",
			"Runtime.Version",
			"SecurityManager",
			"Short",
			"StackTraceElement",
			"StackWalker",
			"StrictMath",
			"String",
			"StringBuffer",
			"StringBuilder",
			"System",
			"Thread",
			"ThreadGroup",
			"ThreadLocal",
			"Throwable",
			"Void",
			"Character.UnicodeScript",
			"ProcessBuilder.Redirect.Type",
			"Thread.State",
			"ArithmeticException",
			"ArrayIndexOutOfBoundsException",
			"ArrayStoreException",
			"ClassCastException",
			"ClassNotFoundException",
			"CloneNotSupportedException",
			"EnumConstantNotPresentException",
			"Exception",
			"IllegalAccessException",
			"IllegalArgumentException",
			"IllegalMonitorStateException",
			"IllegalStateException",
			"IllegalThreadStateException",
			"IndexOutOfBoundsException",
			"InstantiationException",
			"InterruptedException",
			"NegativeArraySizeException",
			"NoSuchFieldException",
			"NoSuchMethodException",
			"NullPointerException",
			"NumberFormatException",
			"RuntimeException",
			"SecurityException",
			"StringIndexOutOfBoundsException",
			"TypeNotPresentException",
			"UnsupportedOperationException",
			"AbstractMethodError",
			"AssertionError",
			"BootstrapMethodError",
			"ClassCircularityError",
			"ClassFormatError",
			"Error",
			"ExceptionInInitializerError",
			"IllegalAccessError",
			"IncompatibleClassChangeError",
			"InstantiationError",
			"InternalError",
			"LinkageError",
			"NoClassDefFoundError",
			"NoSuchFieldError",
			"NoSuchMethodError",
			"OutOfMemoryError",
			"StackOverflowError",
			"ThreadDeath",
			"UnknownError",
			"UnsatisfiedLinkError",
			"UnsupportedClassVersionError",
			"VerifyError",
			"VirtualMachineError",

			"Deprecated",
			"FunctionalInterface",
			"Override",
			"SafeVarargs",
			"SuppressWarnings"
		);
	}


	@Test
	void testClassNames_java_io() {

		assertAllTokensOfType(TokenTypes.FUNCTION,
			"Closeable",
			"DataInput",
			"DataOutput",
			"Externalizable",
			"FileFilter",
			"FilenameFilter",
			"Flushable",
			"ObjectInput",
			"ObjectInputFilter",
			"ObjectInputFilter.FilterInfo",
			"ObjectInputValidation",
			"ObjectOutput",
			"ObjectStreamConstants",
			"Serializable",

			"BufferedInputStream",
			"BufferedOutputStream",
			"BufferedReader",
			"BufferedWriter",
			"ByteArrayInputStream",
			"ByteArrayOutputStream",
			"CharArrayReader",
			"CharArrayWriter",
			"Console",
			"DataInputStream",
			"DataOutputStream",
			"File",
			"FileDescriptor",
			"FileInputStream",
			"FileOutputStream",
			"FilePermission",
			"FileReader",
			"FileWriter",
			"FilterInputStream",
			"FilterOutputStream",
			"FilterReader",
			"FilterWriter",
			"InputStream",
			"InputStreamReader",
			"LineNumberInputStream",
			"LineNumberReader",
			"ObjectInputStream",
			"ObjectInputStream.GetField",
			"ObjectOutputStream",
			"ObjectOutputStream.PutField",
			"ObjectStreamClass",
			"ObjectStreamField",
			"OutputStream",
			"OutputStreamWriter",
			"PipedInputStream",
			"PipedOutputStream",
			"PipedReader",
			"PipedWriter",
			"PrintStream",
			"PrintWriter",
			"PushbackInputStream",
			"PushbackReader",
			"RandomAccessFile",
			"Reader",
			"SequenceInputStream",
			"SerializablePermission",
			"StreamTokenizer",
			"StringBufferInputStream",
			"StringReader",
			"StringWriter",
			"Writer",

			"CharConversionException",
			"EOFException",
			"FileNotFoundException",
			"InterruptedIOException",
			"InvalidClassException",
			"InvalidObjectException",
			"IOException",
			"NotActiveException",
			"NotSerializableException",
			"ObjectStreamException",
			"OptionalDataException",
			"StreamCorruptedException",
			"SyncFailedException",
			"UncheckedIOException",
			"UnsupportedEncodingException",
			"UTFDataFormatException",
			"WriteAbortedException",

			"IOError",

			"Serial"
		);
	}


	@Test
	void testClassNames_java_util() {

		assertAllTokensOfType(TokenTypes.FUNCTION,
			"Collection",
			"Comparator",
			"Deque",
			"Enumeration",
			"EventListener",
			"Formattable",
			"Iterator",
			"List",
			"ListIterator",
			"Map",
			"Map.Entry",
			"NavigableMap",
			"NavigableSet",
			"Observer",
			"PrimitiveIterator",
			"PrimitiveIterator.OfDouble",
			"PrimitiveIterator.OfInt",
			"PrimitiveIterator.OfLong",
			"Queue",
			"RandomAccess",
			"Set",
			"SortedMap",
			"SortedSet",
			"Spliterator",
			"Spliterator.OfDouble",
			"Spliterator.OfInt",
			"Spliterator.OfLong",
			"Spliterator.OfPrimitive",

			"AbstractCollection",
			"AbstractList",
			"AbstractMap",
			"AbstractMap.SimpleEntry",
			"AbstractMap.SimpleImmutableEntry",
			"AbstractQueue",
			"AbstractSequentialList",
			"AbstractSet",
			"ArrayDeque",
			"ArrayList",
			"Arrays",
			"Base64",
			"Base64.Decoder",
			"Base64.Encoder",
			"BitSet",
			"Calendar",
			"Calendar.Builder",
			"Collections",
			"Currency",
			"Date",
			"Dictionary",
			"DoubleSummaryStatistics",
			"EnumMap",
			"EnumSet",
			"EventListenerProxy",
			"EventObject",
			"FormattableFlags",
			"Formatter",
			"GregorianCalendar",
			"HashMap",
			"HashSet",
			"Hashtable",
			"IdentityHashMap",
			"IntSummaryStatistics",
			"LinkedHashMap",
			"LinkedHashSet",
			"LinkedList",
			"ListResourceBundle",
			"Locale",
			"Locale.Builder",
			"Locale.LanguageRange",
			"LongSummaryStatistics",
			"Objects",
			"Observable",
			"Optional",
			"OptionalDouble",
			"OptionalInt",
			"OptionalLong",
			"PriorityQueue",
			"Properties",
			"PropertyPermission",
			"PropertyResourceBundle",
			"Random",
			"ResourceBundle",
			"ResourceBundle.Control",
			"Scanner",
			"ServiceLoader",
			"SimpleTimeZone",
			"Spliterators",
			"Spliterators.AbstractDoubleSpliterator",
			"Spliterators.AbstractIntSpliterator",
			"Spliterators.AbstractLongSpliterator",
			"Spliterators.AbstractSpliterator",
			"SpliteratorRandom",
			"Stack",
			"StringJoiner",
			"StringTokenizer",
			"Timer",
			"TimerTask",
			"TimeZone",
			"TreeMap",
			"TreeSet",
			"UUID",
			"Vector",
			"WeakHashMap",

			"Formatter.BigDecimalLayoutForm",
			"Locale.Category",
			"Locale.FilteringMode",

			"ConcurrentModificationException",
			"DuplicateFormatFlagsException",
			"EmptyStackException",
			"FormatFlagsConversionMismatchException",
			"FormatterClosedException",
			"IllegalFormatCodePointException",
			"IllegalFormatConversionException",
			"IllegalFormatException",
			"IllegalFormatFlagsException",
			"IllegalFormatPrecisionException",
			"IllegalFormatWidthException",
			"IllformedLocaleException",
			"InputMismatchException",
			"InvalidPropertiesFormatException",
			"MissingFormatArgumentException",
			"MissingFormatWidthException",
			"MissingResourceException",
			"NoSuchElementException",
			"TooManyListenersException",
			"UnknownFormatConversionException",
			"UnknownFormatFlagsException",

			"ServiceConfigurationError"
		);
	}


	@Test
	void testDataTypes() {
		assertAllTokensOfType(TokenTypes.DATA_TYPE,
			"boolean",
			"byte",
			"char",
			"double",
			"float",
			"int",
			"long",
			"short"
		);
	}


	@Test
	void testDocComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_DOCUMENTATION,
			"/** Hello world */");
	}


	@Test
	void testDocComments_continuedFromPreviousLine() {
		assertAllTokensOfType(TokenTypes.COMMENT_DOCUMENTATION,
			TokenTypes.COMMENT_DOCUMENTATION,
			"continued from a previous line */"
		);
	}


	@Test
	void testDocComments_keywords() {
		assertAllTokensOfType(TokenTypes.COMMENT_KEYWORD,
			TokenTypes.COMMENT_DOCUMENTATION,

				// current block tags
				"@author",
				"@deprecated",
				"@exception",
				"@param",
				"@return",
				"@see",
				"@serial",
				"@serialData",
				"@serialField",
				"@since",
				"@throws",
				"@version",

				// proposed doc tags
				"@category",
				"@example",
				"@tutorial",
				"@index",
				"@exclude",
				"@todo",
				"@internal",
				"@obsolete",
				"@threadsafety",

				// inline tag
				"{@code }",
				"{@docRoot }",
				"{@inheritDoc }",
				"{@link }",
				"{@linkplain }",
				"{@literal }",
				"{@value }"
		);
	}


	@Test
	void testDocComments_markup() {
		assertAllTokensOfType(TokenTypes.COMMENT_DOCUMENTATION,
			TokenTypes.COMMENT_DOCUMENTATION,
			false,
			"<code>",
			"</code>");
	}


	@Test
	void testDocComments_URL() {

		String[] docCommentLiterals = {
			"file://test.txt",
			"ftp://ftp.google.com",
			"https://www.google.com",
			"https://www.google.com",
			"www.google.com"
		};

		for (String literal : docCommentLiterals) {

			Segment segment = createSegment(literal);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, TokenTypes.COMMENT_DOCUMENTATION, 0);
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());
			Assertions.assertEquals(literal, token.getLexeme());
		}

	}


	@Test
	void testDocComments_URL_onlyUrlRegionIsHyperlinked() {

		String text = "The URL https://www.google.com is the place";
		Segment segment = createSegment(text);
		TokenMaker tm = createTokenMaker();

		Token token = tm.getTokenList(segment, TokenTypes.COMMENT_DOCUMENTATION, 0);
		Assertions.assertFalse(token.isHyperlink());
		Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());
		Assertions.assertEquals("The URL ", token.getLexeme());

		token = token.getNextToken();
		Assertions.assertTrue(token.isHyperlink());
		Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());
		Assertions.assertEquals("https://www.google.com", token.getLexeme());

		token = token.getNextToken();
		Assertions.assertFalse(token.isHyperlink());
		Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());
		Assertions.assertEquals(" is the place", token.getLexeme());
	}


	@Test
	void testEolComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL,
			"// Hello world");
	}


	@Test
	void testEolComments_URL() {

		String[] eolCommentLiterals = {
			"// Hello world https://www.sas.com",
		};

		for (String code : eolCommentLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());
			Assertions.assertEquals("https://www.sas.com", token.getLexeme());

		}

	}


	@Test
	void testFloatingPointLiterals() {

		String code =
			// Basic doubles
			"3.0 4.2 3.0 4.2 .111 " +
			// Basic floats ending in f, F, d, or D
			"3f 3F 3d 3D 3.f 3.F 3.d 3.D 3.0f 3.0F 3.0d 3.0D .111f .111F .111d .111D " +
			// lower-case exponent, no sign
			"3e7f 3e7F 3e7d 3e7D 3.e7f 3.e7F 3.e7d 3.e7D 3.0e7f 3.0e7F 3.0e7d 3.0e7D .111e7f .111e7F .111e7d .111e7D " +
			// Upper-case exponent, no sign
			"3E7f 3E7F 3E7d 3E7D 3.E7f 3.E7F 3.E7d 3.E7D 3.0E7f 3.0E7F 3.0E7d 3.0E7D .111E7f .111E7F .111E7d .111E7D " +
			// Lower-case exponent, positive
			"3e+7f 3e+7F 3e+7d 3e+7D 3.e+7f 3.e+7F 3.e+7d 3.e+7D 3.0e+7f 3.0e+7F 3.0e+7d 3.0e+7D .111e+7f .111e+7F .111e+7d .111e+7D " +
			// Upper-case exponent, positive
			"3E+7f 3E+7F 3E+7d 3E+7D 3.E+7f 3.E+7F 3.E+7d 3.E+7D 3.0E+7f 3.0E+7F 3.0E+7d 3.0E+7D .111E+7f .111E+7F .111E+7d .111E+7D " +
			// Lower-case exponent, negative
			"3e-7f 3e-7F 3e-7d 3e-7D 3.e-7f 3.e-7F 3.e-7d 3.e-7D 3.0e-7f 3.0e-7F 3.0e-7d 3.0e-7D .111e-7f .111e-7F .111e-7d .111e-7D " +
			// Upper-case exponent, negative
			"3E-7f 3E-7F 3E-7d 3E-7D 3.E-7f 3.E-7F 3.E-7d 3.E-7D 3.0E-7f 3.0E-7F 3.0E-7d 3.0E-7D .111E-7f .111E-7F .111E-7d .111E-7D";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		String[] keywords = code.split(" +");
		for (int i = 0; i < keywords.length; i++) {
			Assertions.assertEquals(keywords[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_FLOAT, token.getType());
			if (i < keywords.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
			}
			token = token.getNextToken();
		}

		Assertions.assertEquals(TokenTypes.NULL, token.getType());

	}


	@Test
	void testHexLiterals() {

		String code = "0x1 0xfe 0x333333333333 0X1 0Xfe 0X33333333333 0xFE 0XFE " +
				"0x1l 0xfel 0x333333333333l 0X1l 0Xfel 0X33333333333l 0xFEl 0XFEl " +
				"0x1L 0xfeL 0x333333333333L 0X1L 0XfeL 0X33333333333L 0xFEL 0XFEL " +
				"0x1_1 0xf_e 0x33_3333_333333 0X1_1 0Xf_e 0X333_333_33333 0xF_E 0XF_E " +
				"0x1_1l 0xf_el 0x333_33333_3333l 0X1_1l 0Xf_el 0X333_3333_3333l 0xF_El 0XF_El " +
				"0x1_1L 0xf_eL 0x333_33333_3333L 0X1_1L 0Xf_eL 0X333_3333_3333L 0xF_EL 0XF_EL";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		String[] keywords = code.split(" +");
		for (int i = 0; i < keywords.length; i++) {
			Assertions.assertEquals(keywords[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_HEXADECIMAL, token.getType());
			if (i < keywords.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
			}
			token = token.getNextToken();
		}

		Assertions.assertEquals(TokenTypes.NULL, token.getType());

	}


	@Test
	void testIdentifiers() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			"foo",
			// Cyrillic chars - most Unicode chars are valid identifier chars
			"\u0438\u0439" // ий
		);
	}


	@Test
	void testIdentifiers_error() {
		assertAllTokensOfType(TokenTypes.ERROR_IDENTIFIER,
			"foo\\bar"
		);
	}


	@Test
	void testIntegerLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_DECIMAL_INT,
			"0",
			"0l",
			"0L",
			"42",
			"42l",
			"42L",
			"123_456",
			"123_456l",
			"123456L"
		);
	}

	@Test
	void testIntegerLiterals_error() {
		assertAllTokensOfType(TokenTypes.ERROR_NUMBER_FORMAT,
			"42rst"
		);
	}


	@Test
	void testContextualKeywordsCanBeIdentifiers() {
		for (String word : new String[] { "exports", "module", "open", "opens", "permits",
				"provides", "record", "requires", "sealed", "to", "transitive", "uses", "var", "with", "yield" }) {
			assertTokenType(word, "private int " + word + ";", TokenTypes.IDENTIFIER);
			assertTokenType(word, "private int " + word, TokenTypes.IDENTIFIER);
			assertTokenType(word, "int " + word + "() { return this." + word + "; }", TokenTypes.IDENTIFIER);
			assertTokenType(word, "return object." + word + "(1);", TokenTypes.IDENTIFIER);
			assertTokenType(word, "int value = switch (x) { case 0 -> " + word + "; default -> 0; };",
				TokenTypes.IDENTIFIER);
		}
	}


	@Test
	void testContextualKeywordsInLanguageConstructs() {
		assertTokenType("open", "@Deprecated open module demo.sample {", TokenTypes.RESERVED_WORD);
		assertTokenType("module", "@Deprecated open module demo.sample {", TokenTypes.RESERVED_WORD);
		assertTokenType("requires", "    requires static transitive demo.api;", TokenTypes.RESERVED_WORD);
		assertTokenType("transitive", "    requires static transitive demo.api;", TokenTypes.RESERVED_WORD);
		assertTokenType("transitive", "    requires transitive;", TokenTypes.IDENTIFIER);
		assertTokenType("to", "exports demo.api to demo.client;", TokenTypes.RESERVED_WORD);
		assertTokenType("with", "provides demo.Service with demo.Implementation;", TokenTypes.RESERVED_WORD);
		assertTokenType("sealed", "sealed @Flag(value = (1 + 2)) interface Shape permits Circle {",
			TokenTypes.RESERVED_WORD);
		assertTokenType("permits", "sealed interface Shape permits Circle {", TokenTypes.RESERVED_WORD);
		assertTokenType("non-sealed", "non-sealed class Circle implements Shape {", TokenTypes.RESERVED_WORD);
		assertTokenType("record", "record Coordinate<T>(T value) {", TokenTypes.RESERVED_WORD);
		assertTokenType("var", "var value = make();", TokenTypes.DATA_TYPE);
		assertTokenType("yield", "if (condition) yield /* value */ (x + 1);", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "else yield x;", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "case 0: yield .5;", TokenTypes.RESERVED_WORD_2);
	}


	@Test
	void testContextualKeywordsInModuleDirectives() {
		assertTokenType("module", "import module java.base;", TokenTypes.RESERVED_WORD);
		assertTokenType("requires", "module sample { requires transitive sample.api; }", TokenTypes.RESERVED_WORD);
		assertTokenType("transitive", "requires transitive sample.api;", TokenTypes.RESERVED_WORD);
		assertTokenType("transitive", "requires sample.transitive", TokenTypes.IDENTIFIER);
		assertTokenType("requires", "requires = 1;", TokenTypes.IDENTIFIER);
		assertTokenType("opens", "opens sample.api to sample.client;", TokenTypes.RESERVED_WORD);
		assertTokenType("to", "opens sample.api to sample.client;", TokenTypes.RESERVED_WORD);
		assertTokenType("to", "exports to", TokenTypes.IDENTIFIER);
		assertTokenType("with", "provides with", TokenTypes.IDENTIFIER);
		assertTokenType("to", "return this.to", TokenTypes.IDENTIFIER);
		assertTokenType("with", "return this.with", TokenTypes.IDENTIFIER);
	}


	@Test
	void testContextualKeywordsInMultilineDeclarations() {
		assertTokenType("open", "@Deprecated open", TokenTypes.RESERVED_WORD);
		assertTokenType("module", "@Flag(1) module sample {", TokenTypes.RESERVED_WORD);
		assertTokenType("record", "public record", TokenTypes.RESERVED_WORD);
		assertTokenType("record", "class Outer { record Inner(int value) {} }", TokenTypes.RESERVED_WORD);
		assertTokenType("sealed", "sealed abstract class Shape", TokenTypes.RESERVED_WORD);
		assertTokenType("sealed", "sealed @Deprecated class Shape", TokenTypes.RESERVED_WORD);
		assertTokenType("sealed", "sealed @Flag(value = (1 +", TokenTypes.RESERVED_WORD);
		assertTokenType("permits", "permits Circle, Square", TokenTypes.RESERVED_WORD);
		assertTokenType("var", "var", TokenTypes.DATA_TYPE);
	}


	@Test
	void testContextualKeywordsWithQualifiedAnnotations() {
		assertTokenType("sealed", "sealed @com.example.Marker interface Shape {", TokenTypes.RESERVED_WORD);
		assertTokenType("sealed", "@com.example.Marker sealed class Shape {", TokenTypes.RESERVED_WORD);
		assertTokenType("module", "@com.example.Marker module demo {}", TokenTypes.RESERVED_WORD);
		assertTokenType("record", "@com.example.Marker record Point(int x) {}", TokenTypes.RESERVED_WORD);
		assertTokenType("sealed", "sealed @com.example.Marker(1) abstract class Shape {", TokenTypes.RESERVED_WORD);
		assertTokenType("sealed", "sealed @com.example.Marker int value;", TokenTypes.IDENTIFIER);
		assertTokenType("open", "@com.example.Marker open", TokenTypes.RESERVED_WORD);
		assertTokenType("open", "this.open", TokenTypes.IDENTIFIER);
		assertTokenType("sealed", "sealed @", TokenTypes.IDENTIFIER);
		assertTokenType("sealed", "sealed @com.", TokenTypes.IDENTIFIER);
		assertTokenType("sealed", "sealed @com. /* comment */ 1", TokenTypes.IDENTIFIER);
	}


	@Test
	void testContextualKeywordsBeforeUnfinishedCommentsAndTextBlocks() {
		assertTokenType("record", "public record /* incomplete comment", TokenTypes.RESERVED_WORD);
		assertTokenType("record", "public record /** incomplete documentation", TokenTypes.RESERVED_WORD);
		assertTokenType("var", "var text = \"\"\"", TokenTypes.DATA_TYPE);
	}


	@Test
	void testYieldInStatementsAndAssignments() {
		assertTokenType("yield", "do yield value; while (condition);", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "yield -value;", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "yield ++value;", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "yield -- /* operand */ value;", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "yield ++this.value;", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "yield ++(value);", TokenTypes.RESERVED_WORD_2);
		assertTokenType("yield", "yield++", TokenTypes.IDENTIFIER);
		assertTokenType("yield", "yield++;", TokenTypes.IDENTIFIER);
		assertTokenType("yield", "yield--;", TokenTypes.IDENTIFIER);
		assertTokenType("yield", "yield = 1;", TokenTypes.IDENTIFIER);
		assertTokenType("yield", "yield += 1;", TokenTypes.IDENTIFIER);
	}


	@Test
	void testNonSealedCanBeAnExpressionWithoutSpaces() {
		TokenMaker maker = createTokenMaker();
		Token token = maker.getTokenList(createSegment("non-sealed"), TokenTypes.NULL, 12);
		Assertions.assertTrue(token.is(TokenTypes.RESERVED_WORD, "non-sealed"));

		token = maker.getTokenList(createSegment("non-sealed;"), TokenTypes.NULL, 12);
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "non"));
		Assertions.assertEquals(12, token.getOffset());
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, "-"));
		Assertions.assertEquals(15, token.getOffset());
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "sealed"));
		Assertions.assertEquals(16, token.getOffset());
	}


	private void assertTokenType(String word, String line, int expectedType) {
		TokenMaker maker = createTokenMaker();
		Token token = maker.getTokenList(createSegment(line), TokenTypes.NULL, 0);
		boolean found = false;
		for (; token != null && token.isPaintable(); token = token.getNextToken()) {
			if (word.equals(token.getLexeme())) {
				Assertions.assertEquals(expectedType, token.getType(), line);
				found = true;
			}
		}
		Assertions.assertTrue(found, line);
	}


	@Test
	void testKeywords() {

		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			"_",
			"abstract",
			"assert",
			"break",
			"case",
			"catch",
			"class",
			"const",
			"continue",
			"default",
			"do",
			"else",
			"enum",
			"exports",
			"extends",
			"final",
			"finally",
			"for",
			"goto",
			"if",
			"implements",
			"import",
			"instanceof",
			"interface",
			"module",
			"native",
			"new",
			"non-sealed",
			"null",
			"open",
			"opens",
			"package",
			"permits",
			"private",
			"protected",
			"provides",
			"public",
			"record",
			"requires",
			"sealed",
			"static",
			"strictfp",
			"super",
			"switch",
			"synchronized",
			"this",
			"throw",
			"throws",
			"to",
			"transient",
			"transitive",
			"try",
			"uses",
			"void",
			"volatile",
			"while",
			"with"
		);
	}


	@Test
	void testKeywords_exitingMethod() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD_2,
			"return",
			"yield"
		);
	}


	@Test
	void testMultiLineComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			"/* Hello world unterminated",
			"/* Hello world */",
			"/**/"
		);
	}


	@Test
	void testMultiLineComments_fromPreviousLine() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			TokenTypes.COMMENT_MULTILINE,
			"continued from a previous ine and unterminated",
			"continued from a previous line */"
		);
	}


	@Test
	void testMultiLineComments_URL() {

		String[] mlcLiterals = {
			"/* Hello world https://www.sas.com */",
		};

		for (String code : mlcLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());
			Assertions.assertEquals("https://www.sas.com", token.getLexeme());

			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());
			Assertions.assertEquals(" */", token.getLexeme());

		}

	}


	@Test
	void testOctalLiterals() {

		// Note that octal tokens use the token type for hex literals.

		String code = "01 073 0333333333333 01 073 033333333333 073 073 " +
				"01l 073l 0333333333333l 01l 073l 033333333333l 073l 073l " +
				"01L 073L 0333333333333L 01L 073L 033333333333L 073L 073L " +
				"01_1 07_3 033_3333_333333 01_1 07_3 0333_333_33333 07_3 07_3 " +
				"01_1l 07_3l 0333_33333_3333l 01_1l 07_3l 0333_3333_3333l 07_3l 07_3l " +
				"01_1L 07_3L 0333_33333_3333L 01_1L 07_3L 0333_3333_3333L 07_3L 07_3L";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		String[] keywords = code.split(" +");
		for (int i = 0; i < keywords.length; i++) {
			Assertions.assertEquals(keywords[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_HEXADECIMAL, token.getType());
			if (i < keywords.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
			}
			token = token.getNextToken();
		}

		Assertions.assertEquals(TokenTypes.NULL, token.getType());

	}


	@Test
	void testOperators() {

		String assignmentOperators = "+ - <= ^ ++ < * >= % -- > / != ? >> ! & == : >> ~ | && >>>";
		String nonAssignmentOperators = "= -= *= /= |= &= ^= += %= <<= >>= >>>=";
		String code = assignmentOperators + " " + nonAssignmentOperators;

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		String[] keywords = code.split(" +");
		for (int i = 0; i < keywords.length; i++) {
			Assertions.assertEquals(keywords[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.OPERATOR, token.getType());
			if (i < keywords.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "), "Not a single space: " + token);
			}
			token = token.getNextToken();
		}

		Assertions.assertEquals(TokenTypes.NULL, token.getType());

	}


	@Test
	void testSeparators() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			"(",
			")",
			"[",
			"]",
			"{",
			"}"
		);
	}


	@Test
	void testStringLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			"\"\"",
			"\"hi\"",
			"\"\\u00fe\"",
			"\"\\\"\""
		);
	}


	@Test
	void testStringLiterals_validEscapeSequences() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			"\"\\b\\s\\t\\n\\f\\r\\n\\\"\\'\\\\\""
		);
	}


	@Test
	void testStringLiteral_error() {
		assertAllTokensOfType(TokenTypes.ERROR_STRING_DOUBLE,
			"\"unterminated string",
			"\"string with an invalid \\x escape in it\""
		);
	}


	@Test
	void testTextBlock_allOnOneLine() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			"\"\"\"this is a text block\"\"\""
		);
	}


	@Test
	void testTextBlock_continuingToAnotherLine() {
		assertAllLinesEndInState(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, TokenTypes.NULL, TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			"\"\"\"this is a text block"
		);
	}


	@Test
	void testTextBlock_continuedFromAnotherLine() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			"continued from another line and unterminated",
			"continued from another line and terminated\"\"\""
		);
	}


	@Test
	void testTextBlock_notContinuedFromAnotherLineWithEmbeddedEscapedTextBlockTerminators() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			"\"\"\"this is a \\\"\"\" text block\"\"\"",
			"\"\"\"this is a \\\"\"\" text block"
		);
	}


	@Test
	void testTextBlock_continuedFromAnotherLineWithEmbeddedEscapedTextBlockTerminators() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			"continued from another \\\"\"\" line and unterminated",
			"continued from another \\\"\"\" line and terminated\"\"\""
		);
	}


	@Test
	void testWhiteSpace() {
		assertAllTokensOfType(TokenTypes.WHITESPACE,
			" ",
			"   ",
			"\t",
			"\t\t",
			"\t  \n",
			"\f"
		);
	}


	@Test
	void testTrailingLineTerminators() {
		String code = "int a = 1;";
		Token expected = createTokenMaker().getTokenList(createSegment(code), TokenTypes.NULL, 0);
		for (String terminator : new String[] { "\n", "\r", "\r\n" }) {
			Token actual = Assertions.assertDoesNotThrow(() -> createTokenMaker()
				.getTokenList(createSegment(code + terminator), TokenTypes.NULL, 0),
				"Unexpected error for line terminator: " + terminator);
			assertTokenListsEqual(expected, actual);
		}
	}


	private static void assertTokenListsEqual(Token expected, Token actual) {
		while (expected != null && actual != null) {
			Assertions.assertEquals(expected, actual);
			expected = expected.getNextToken();
			actual = actual.getNextToken();
		}
		Assertions.assertNull(expected);
		Assertions.assertNull(actual);
	}
}
