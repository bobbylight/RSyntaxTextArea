/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenMaker;
import org.fife.ui.rsyntaxtextarea.TokenTypes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;


/**
 * Unit tests for the {@link CssNesting} class, and for nested rules in each
 * token maker that highlights CSS.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class CssNestingTest {


	private static void assertNestedRule(boolean expected, String line, boolean pseudoClass) {
		// Other text in the array shouldn't matter
		char[] text = ("{;" + line + "{;").toCharArray();
		Assertions.assertEquals(expected,
			new CssNesting().isNestedRule(text, 2, 2 + line.length(), pseudoClass), line);
	}


	/**
	 * Returns the visible tokens of the last of some lines.
	 */
	private static List<String> getLastLineTokens(TokenMaker tm, String... lines) {
		int state = tm.getLastTokenTypeOnLine(segment("<style>"), TokenTypes.NULL);
		if (tm instanceof CSSTokenMaker || tm instanceof LessTokenMaker) {
			state = TokenTypes.NULL;
		}
		for (int i = 0; i < lines.length - 1; i++) {
			state = tm.getLastTokenTypeOnLine(segment(lines[i]), state);
		}
		List<String> tokens = new ArrayList<>();
		for (Token t = tm.getTokenList(segment(lines[lines.length - 1]), state, 0);
				t != null && t.isPaintable(); t = t.getNextToken()) {
			if (!t.isWhitespace()) {
				tokens.add(t.getType() + ":" + t.getLexeme());
			}
		}
		return tokens;
	}


	private static Segment segment(String text) {
		return new Segment(text.toCharArray(), 0, text.length());
	}


	private static String token(int type, String lexeme) {
		return type + ":" + lexeme;
	}


	static Stream<Arguments> tokenMakers() {
		return Stream.<Supplier<TokenMaker>>of(CSSTokenMaker::new, LessTokenMaker::new, HTMLTokenMaker::new,
				JSPTokenMaker::new, PHPTokenMaker::new, HandlebarsTokenMaker::new)
			.map(Supplier::get)
			.map(tm -> Arguments.of(tm.getClass().getSimpleName(), tm));
	}


	@ParameterizedTest
	@ValueSource(strings = {
		"a:hover {", "a:unknown {", "a, b {", "a[href=\";\"] {", "a[href='}\\'}'] {", ".b {", "#id {", "> .b {",
		"&:hover {", "::before {", ":hover {", "* {", "50% {", "@media (width > 5px) {", "a /* ; } */ b {",
		"a:not(b;c) {", "@{name} {", ".x-@{name} {", "a{{x}} {", "a{{{x}}} {", "a<?= $x; ?> {", "a<%= x; %> {",
		"a < b / c {"
	})
	void testIsNestedRule_blockOnSameLine(String line) {
		assertNestedRule(true, line, false);
	}


	@ParameterizedTest
	@ValueSource(strings = {
		"color:red;", "color: red; a {", "color: red }", "--x: {", ": {", "background: url(a;b); {", "}", ";"
	})
	void testIsNestedRule_notARule(String line) {
		assertNestedRule(false, line, false);
		assertNestedRule(false, line, true);
	}


	@ParameterizedTest
	@ValueSource(strings = {
		".b", "#id", "&", "> a", "+ a", "~ a", "[x]", "::before", "*", "* a", "* > a", "a > b", "a, ", "a.b", "a[x",
		"a,</style>", "ul li,", "ul li:hover , ", "@media", "@media print", "@", "50%", "a:hover, b, \"unclosed"
	})
	void testIsNestedRule_endOfLine_rule(String line) {
		assertNestedRule(!line.contains("unclosed"), line, false);
		assertNestedRule(true, line, true);
	}


	@ParameterizedTest
	@ValueSource(strings = {
		"color", "color ", "color:", "color:red", "color: a,", "color : a,", "*zoom", "*zoom: 1", "margin 5px",
		"foo bar", "--x", ":", ": red", "@name: 5px", "!", "color: red /* unclosed", "color</style>", "</style>"
	})
	void testIsNestedRule_endOfLine_notARule(String line) {
		assertNestedRule(false, line, false);
	}


	@Test
	void testIsNestedRule_examinesEachStatementOnce() {
		CssNesting nesting = new CssNesting();
		char[] text = "a b; c {".toCharArray();
		Assertions.assertFalse(nesting.isNestedRule(text, 0, text.length, false));
		Assertions.assertFalse(nesting.isNestedRule(text, 2, text.length, true));
		Assertions.assertFalse(nesting.isNestedRule(text, 3, text.length, false));
		Assertions.assertTrue(nesting.isNestedRule(text, 5, text.length, false));

		nesting.startLine(0);
		text = "a {".toCharArray();
		Assertions.assertTrue(nesting.isNestedRule(text, 0, text.length, false));
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testTokens_attributeSelector(String name, TokenMaker tm) {
		Assertions.assertEquals(List.of(
			token(TokenTypes.DATA_TYPE, "a"),
			token(TokenTypes.SEPARATOR, "["),
			token(TokenTypes.DATA_TYPE, "foo"),
			token(TokenTypes.OPERATOR, "="),
			token(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, "\"b;}\""),
			token(TokenTypes.SEPARATOR, "]"),
			token(TokenTypes.SEPARATOR, "{"),
			token(TokenTypes.RESERVED_WORD, "color"),
			token(TokenTypes.OPERATOR, ":"),
			token(TokenTypes.IDENTIFIER, "red"),
			token(TokenTypes.OPERATOR, ";"),
			token(TokenTypes.SEPARATOR, "}")
		), getLastLineTokens(tm, "@media x {", "a[foo=\"b;}\"] { color: red; }"));
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testTokens_nestingSelector(String name, TokenMaker tm) {
		Assertions.assertEquals(List.of(
			token(TokenTypes.DATA_TYPE, "&"),
			token(TokenTypes.RESERVED_WORD, ":hover"),
			token(TokenTypes.OPERATOR, ">"),
			token(TokenTypes.DATA_TYPE, ".b"),
			token(TokenTypes.SEPARATOR, "{")
		), getLastLineTokens(tm, ".a {", "&:hover > .b {"));
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testTokens_nestedAtRule(String name, TokenMaker tm) {
		Assertions.assertEquals(List.of(
			token(TokenTypes.REGEX, "@media"),
			token(TokenTypes.SEPARATOR, "("),
			token(TokenTypes.DATA_TYPE, "width"),
			token(TokenTypes.OPERATOR, ">"),
			token(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "10px"),
			token(TokenTypes.SEPARATOR, ")"),
			token(TokenTypes.SEPARATOR, "{")
		), getLastLineTokens(tm, ".a {", "@media (width > 10px) {"));
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testTokens_keyframePercentage(String name, TokenMaker tm) {
		Assertions.assertEquals(List.of(
			token(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "50%"),
			token(TokenTypes.SEPARATOR, "{"),
			token(TokenTypes.RESERVED_WORD, "color")
		), getLastLineTokens(tm, "@keyframes x {", "50% { color"));
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testTokens_selectorOverSeveralLines(String name, TokenMaker tm) {
		Assertions.assertEquals(List.of(
			token(TokenTypes.DATA_TYPE, "b"),
			token(TokenTypes.RESERVED_WORD, ":hover"),
			token(TokenTypes.SEPARATOR, "{"),
			token(TokenTypes.RESERVED_WORD, "color")
		), getLastLineTokens(tm, "@media x {", "a:hover,", "b:hover { color"));
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testTokens_propertyWithoutSpaceBeforeValue(String name, TokenMaker tm) {
		Assertions.assertEquals(List.of(
			token(TokenTypes.RESERVED_WORD, "foo"),
			token(TokenTypes.OPERATOR, ":"),
			token(TokenTypes.IDENTIFIER, "hover"),
			token(TokenTypes.OPERATOR, ";"),
			token(TokenTypes.DATA_TYPE, "a"),
			token(TokenTypes.RESERVED_WORD, ":hover"),
			token(TokenTypes.SEPARATOR, "{")
		), getLastLineTokens(tm, ".a {", "foo:hover; a:hover {"));
	}


	@ParameterizedTest
	@ValueSource(ints = { 0, -1, -17, -(1 << 11), -(3 << 11) - 2, -(7 << 11) - 5 - (2 << 16) })
	void testDepth_keptBetweenLines(int tokenType) {

		CssNesting nesting = new CssNesting();
		nesting.startNested();
		nesting.startNested();
		int endType = nesting.getEndTokenType(tokenType);
		Assertions.assertNotEquals(tokenType, endType);

		nesting = new CssNesting();
		Assertions.assertEquals(tokenType, nesting.startLine(endType));
		Assertions.assertTrue(nesting.endNested());
		Assertions.assertTrue(nesting.endNested());
		Assertions.assertFalse(nesting.endNested());
		Assertions.assertEquals(tokenType, nesting.getEndTokenType(tokenType));
	}


	@Test
	void testDepth_maximum() {
		CssNesting nesting = new CssNesting();
		for (int i = 0; i < 1000; i++) {
			nesting.startNested();
		}
		int endType = nesting.getEndTokenType(-1);
		Assertions.assertTrue(endType < 0);
		Assertions.assertEquals(-1, nesting.startLine(endType));
		Assertions.assertEquals(endType, nesting.getEndTokenType(-1));
	}


	@Test
	void testDepth_reset() {
		CssNesting nesting = new CssNesting();
		nesting.startNested();
		nesting.stop();
		Assertions.assertFalse(nesting.endNested());

		nesting.startNested();
		Assertions.assertEquals(TokenTypes.MARKUP_COMMENT, nesting.startLine(TokenTypes.MARKUP_COMMENT));
		Assertions.assertFalse(nesting.endNested());
	}


	/**
	 * Verifies that a line's <code>x</code> is highlighted as a property, or if
	 * not, as a selector.
	 */
	private static void assertX(TokenMaker tm, boolean property, String... lines) {
		String expected = token(property ? TokenTypes.RESERVED_WORD : TokenTypes.DATA_TYPE, "x");
		List<String> tokens = getLastLineTokens(tm, lines);
		Assertions.assertTrue(tokens.contains(expected), "Expected " + expected + " in: " + tokens);
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testDepth_afterNestedBlock(String name, TokenMaker tm) {
		assertX(tm, true, ".a {", "&:hover { color: red; }", "x: y;");
		assertX(tm, true, ".a {", "&:hover {", "color: red", "}", "", "x: y;");
		assertX(tm, true, ".a { &:hover { color: red } x: y; }");
		assertX(tm, true, ".a { b { c { d: e } f: g } x: y }");
		assertX(tm, true, ".a {", "b {", "c {", "d: e", "}", "}", "x: y");
		assertX(tm, false, ".a { b { c { d: e } } } x { y: z }");
		assertX(tm, false, ".a {", "b {", "c {", "d: e", "}", "}", "}", "x { y: z }");
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testDepth_stringsAndComments(String name, TokenMaker tm) {
		assertX(tm, true, ".a {", "b { /* } }", "} */ }", "x: y");
		assertX(tm, true, ".a {", "b { c: \"}\\", "}\" }", "x: y");
		assertX(tm, true, ".a {", "b { c: '}\\", "}' }", "x: y");
		assertX(tm, true, ".a {", "b[c='}\\", "}'] { }", "x: y");
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testDepth_selectorWithoutBlock(String name, TokenMaker tm) {
		assertX(tm, true, ".a {", "@import", "'b';", "x: y");
		assertX(tm, false, ".a {", "> b", "}", "x { y: z }");
		assertX(tm, true, ".a {", "b {", "> c", "}", "x: y");
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testDepth_blockAsValue(String name, TokenMaker tm) {
		assertX(tm, true, ".a {", "--b: { x: y }");
		assertX(tm, true, ".a {", "--b: { c: d }", "x: y");
		assertX(tm, false, ".a {", "--b: { c: d }", "}", "x { y: z }");
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testDepth_templateExpressions(String name, TokenMaker tm) {
		assertX(tm, true, ".a {", "b: {{c}}; {{{d}}}", "x: y");
		assertX(tm, true, ".a { b: {{c}}; x: y }");
		assertX(tm, false, ".a{b:{{c}}}", "x { y: z }");
		assertX(tm, false, ".{{b}} { c: d }", "x { y: z }");
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testDepth_unmatchedCurly(String name, TokenMaker tm) {
		assertX(tm, false, ".a { b: c } }", "}", "x { y: z }");
	}


	@Test
	void testDepth_phpInNestedBlock() {
		TokenMaker tm = new PHPTokenMaker();
		assertX(tm, true, ".a {", "b { c: <?php /* }", "} */ echo '}'; ?>; }", "x: y");
	}


	@ParameterizedTest(name = "{0}")
	@MethodSource("tokenMakers")
	void testDepth_endsWithStyleTag(String name, TokenMaker tm) {
		if (!(tm instanceof CSSTokenMaker || tm instanceof LessTokenMaker)) {
			assertX(tm, false, ".a { b { c {", "</style>", "<style>", ".a { b: c }", "x { y: z }");
			Assertions.assertEquals(TokenTypes.NULL, tm.getLastTokenTypeOnLine(
				segment("<style> .a { b { c { </style>"), TokenTypes.NULL));
		}
	}


	/**
	 * Pressing Enter in a comment or string looks up the type of the line's last
	 * token to see how to continue it.
	 */
	@Test
	void testGetClosestStandardTokenTypeForInternalType_nested() {
		for (TokenMaker tm : new TokenMaker[] { new CSSTokenMaker(), new LessTokenMaker() }) {
			for (String line : new String[] { "/*", ".a { /*", ".a { b { c: /*" }) {
				int type = tm.getLastTokenTypeOnLine(segment(line), TokenTypes.NULL);
				Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE,
					tm.getClosestStandardTokenTypeForInternalType(type));
			}
			int type = tm.getLastTokenTypeOnLine(segment(".a { b { c: 'x\\"), TokenTypes.NULL);
			Assertions.assertEquals(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
				tm.getClosestStandardTokenTypeForInternalType(type));
		}
	}
}
