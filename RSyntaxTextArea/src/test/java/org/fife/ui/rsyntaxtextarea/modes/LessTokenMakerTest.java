/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenImpl;
import org.fife.ui.rsyntaxtextarea.TokenMaker;
import org.fife.ui.rsyntaxtextarea.TokenTypes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;


/**
 * Unit tests for the {@link LessTokenMaker} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class LessTokenMakerTest extends AbstractCDerivedTokenMakerTest {

	/**
	 * The last token type on the previous line for this token maker to
	 * start parsing a new line as CSS.  This constant is only here so we can
	 * copy and paste tests from this class into others, such as HTML, PHP, and
	 * JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_PREV_TOKEN_TYPE = TokenTypes.NULL;


	@Override
	protected TokenMaker createTokenMaker() {
		return new LessTokenMaker();
	}


	@Override
	protected Set<Integer> getStatesNotCarriedPastNextLine() {
		// A string ending in a backslash continues onto one more line
		return Set.of(LessTokenMaker.INTERNAL_CSS_STRING);
	}


	@Test
	@Override
	public void testCommon_GetLineCommentStartAndEnd() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(0);
		Assertions.assertEquals("//", startAndEnd[0]);
		Assertions.assertNull(startAndEnd[1]);
	}


	@Test
	@Override
	public void testCommon_getMarkOccurrencesOfTokenType() {
		TokenMaker tm = createTokenMaker();
		for (int i = 0; i < TokenTypes.DEFAULT_NUM_TOKEN_TYPES; i++) {
			boolean expected = i  == TokenTypes.RESERVED_WORD || i == TokenTypes.VARIABLE;
			Assertions.assertEquals(expected, tm.getMarkOccurrencesOfTokenType(i));
		}
	}


	@Test
	void testCss_comment() {

		String[] commentLiterals = {
			"/* Hello world */",
		};

		for (String code : commentLiterals) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, CSS_PREV_TOKEN_TYPE, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());
		}

	}


	@Test
	void testCss_comment_URL() {

		String code = "/* Hello world https://www.google.com */";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, CSS_PREV_TOKEN_TYPE, 0);

		Assertions.assertFalse(token.isHyperlink());
		Assertions.assertTrue(token.is(TokenTypes.COMMENT_MULTILINE, "/* Hello world "));
		token = token.getNextToken();
		Assertions.assertTrue(token.isHyperlink());
		Assertions.assertTrue(token.is(TokenTypes.COMMENT_MULTILINE, "https://www.google.com"));
		token = token.getNextToken();
		Assertions.assertFalse(token.isHyperlink());
		Assertions.assertTrue(token.is(TokenTypes.COMMENT_MULTILINE, " */"));

	}


	@Test
	void testCss_happyPath_simpleSelector() {

		String code = "body { padding: 0; }";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, CSS_PREV_TOKEN_TYPE, 0);

		Assertions.assertTrue(token.is(TokenTypes.DATA_TYPE, "body"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.SEPARATOR, "{"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.RESERVED_WORD, "padding"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, ":"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "0"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, ";"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.SEPARATOR, "}"));

	}


	@Test
	void testCss_id() {

		String code = "#mainContent";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, CSS_PREV_TOKEN_TYPE, 0);

		Assertions.assertTrue(token.is(TokenTypes.ANNOTATION, "#mainContent"));

	}


	@Test
	void testCss_isIdentifierChar() {
		TokenMaker tm = createTokenMaker();
		for (int ch = 'A'; ch <= 'Z'; ch++) {
			Assertions.assertTrue(tm.isIdentifierChar(0, (char)ch));
			Assertions.assertTrue(tm.isIdentifierChar(0, (char)(ch+('a'-'A'))));
		}
		Assertions.assertTrue(tm.isIdentifierChar(0, '-'));
		Assertions.assertTrue(tm.isIdentifierChar(0, '_'));
		Assertions.assertTrue(tm.isIdentifierChar(0, '.'));

		Assertions.assertFalse(tm.isIdentifierChar(0, '!'));
	}


	@Test
	void testCss_propertyValue_function() {

		String code = "background-image: url(\"test.png\");";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, LessTokenMaker.INTERNAL_CSS_PROPERTY, 0);

		Assertions.assertTrue(token.is(TokenTypes.RESERVED_WORD, "background-image"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, ":"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.FUNCTION, "url"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.SEPARATOR, "("));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, "\"test.png\""));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.SEPARATOR, ")"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, ";"));

		code = "background-image: url('test.png');";
		segment = createSegment(code);
		tm = createTokenMaker();
		token = tm.getTokenList(segment, LessTokenMaker.INTERNAL_CSS_PROPERTY, 0);

		Assertions.assertTrue(token.is(TokenTypes.RESERVED_WORD, "background-image"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, ":"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.FUNCTION, "url"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.SEPARATOR, "("));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.LITERAL_CHAR, "'test.png'"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.SEPARATOR, ")"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, ";"));

	}


	@Test
	void testLess_EolComments() {

		String[] eolCommentLiterals = {
			"// Hello world",
		};

		for (String code : eolCommentLiterals) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());
		}

	}


	@Test
	void testLess_EolComments_URL() {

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
	void testLess_getLineCommentStartAndEnd() {
		TokenMaker tm = createTokenMaker();
		String[] startAndEnd = tm.getLineCommentStartAndEnd(0);
		Assertions.assertEquals("//", startAndEnd[0]);
		Assertions.assertNull(startAndEnd[1]);
	}


	@Test
	void testLess_getMarkOccurrencesOfTokenType() {
		TokenMaker tm = createTokenMaker();
		Assertions.assertTrue(tm.getMarkOccurrencesOfTokenType(TokenTypes.RESERVED_WORD));
		Assertions.assertTrue(tm.getMarkOccurrencesOfTokenType(TokenTypes.VARIABLE));
		Assertions.assertFalse(tm.getMarkOccurrencesOfTokenType(TokenTypes.COMMENT_EOL));
	}


	@Test
	void testLess_lineComment() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL,
			CSS_PREV_TOKEN_TYPE,
			"//",
			"// This is a comment"
		);
	}


	@Test
	void testLess_lineComment_url() {

		String[] eolCommentLiterals = {
			"// Hello world file://test.txt",
			"// Hello world ftp://ftp.google.com",
			"// Hello world https://www.google.com",
			"// Hello world https://www.google.com",
			"// Hello world www.google.com"
		};

		for (String code : eolCommentLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

				Token token = tm.getTokenList(segment, CSS_PREV_TOKEN_TYPE, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

		}
	}


	@Test
	void testLess_variable() {
		assertAllTokensOfType(TokenTypes.VARIABLE,
			CSS_PREV_TOKEN_TYPE,
			"@something",
			"@something-else"
		);
	}


	@Test
	void testLess_property_lineComment() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL,
			LessTokenMaker.INTERNAL_CSS_PROPERTY,
			"// Hello world"
		);
	}


	@Test
	void testLess_property_lineComment_url() {

		String[] eolCommentLiterals = {
			"// Hello world file://test.txt",
			"// Hello world ftp://ftp.google.com",
			"// Hello world https://www.google.com",
			"// Hello world https://www.google.com",
			"// Hello world www.google.com"
		};

		for (String code : eolCommentLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, LessTokenMaker.INTERNAL_CSS_PROPERTY, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

		}
	}


	@Test
	void testLess_value_lineComment() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL,
			LessTokenMaker.INTERNAL_CSS_VALUE,
			"// Hello world"
		);
	}


	@Test
	void testLess_value_lineComment_url() {

		String[] eolCommentLiterals = {
			"// Hello world file://test.txt",
			"// Hello world ftp://ftp.google.com",
			"// Hello world https://www.google.com",
			"// Hello world https://www.google.com",
			"// Hello world www.google.com"
		};

		for (String code : eolCommentLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, LessTokenMaker.INTERNAL_CSS_VALUE, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

		}
	}


	@Test
	void testLess_value_variable() {
		assertAllTokensOfType(TokenTypes.VARIABLE,
			LessTokenMaker.INTERNAL_CSS_VALUE,
			"@foo",
			"@foo-bar"
		);
	}


	@Test
	void testLess_property_interpolation() {
		assertAllTokensOfType(TokenTypes.VARIABLE, LessTokenMaker.INTERNAL_CSS_PROPERTY, "@{name}");
		assertAllTokensOfType(TokenTypes.VARIABLE, LessTokenMaker.INTERNAL_CSS_VALUE, "@{name}");
		assertAllTokensOfType(TokenTypes.VARIABLE, CSS_PREV_TOKEN_TYPE, "@{name}");
	}


	@Test
	void testLess_property_mixinCall() {
		Token t = createTokenMaker().getTokenList(createSegment(".mixin();"), LessTokenMaker.INTERNAL_CSS_PROPERTY, 0);
		Assertions.assertTrue(t.is(TokenTypes.RESERVED_WORD, ".mixin"), "Unexpected token: " + t);
		assertNextLineType(LessTokenMaker.INTERNAL_CSS_PROPERTY, ".mixin();", LessTokenMaker.INTERNAL_CSS_PROPERTY);
	}


	/**
	 * A line comment after a block has closed doesn't put the next line back
	 * in that block.
	 */
	@Test
	void testLess_lineComment_afterBlockWithComment() {
		assertNextLineType(CSS_PREV_TOKEN_TYPE, "a { /* one */ } // two", CSS_PREV_TOKEN_TYPE);
	}


	@Test
	void testLess_getShouldIndentNextLineAfter() {

		TokenMaker tm = createTokenMaker();

		Assertions.assertFalse(tm.getShouldIndentNextLineAfter(null));
		Assertions.assertFalse(tm.getShouldIndentNextLineAfter(new TokenImpl()));
		for (String text : new String[] { "{", "(", "x" }) {
			Token t = new TokenImpl(text.toCharArray(), 0, 0, 0, TokenTypes.SEPARATOR, 0);
			Assertions.assertEquals(!"x".equals(text), tm.getShouldIndentNextLineAfter(t));
		}
	}


	@Test
	void testLess_strings() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, "\"Hello \\\"world\\\"\"");
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR, "'Hello world'");
	}


	@Test
	void testLess_statesContinueToNextLine() {
		assertNextLineType(LessTokenMaker.INTERNAL_CSS_PROPERTY, "\"", LessTokenMaker.INTERNAL_CSS_PROPERTY);
		assertAllLinesEndInState(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, CSS_PREV_TOKEN_TYPE, LessTokenMaker.INTERNAL_CSS_STRING,
			"\"continued \\");
		assertAllLinesEndInState(TokenTypes.LITERAL_CHAR, CSS_PREV_TOKEN_TYPE, LessTokenMaker.INTERNAL_CSS_CHAR,
			"'continued \\");
		assertAllLinesEndInState(TokenTypes.LITERAL_CHAR, LessTokenMaker.INTERNAL_CSS_CHAR, CSS_PREV_TOKEN_TYPE,
			"to here'");
		assertAllLinesEndInState(TokenTypes.COMMENT_MULTILINE, CSS_PREV_TOKEN_TYPE, LessTokenMaker.INTERNAL_CSS_MLC,
			"/* continued");
		assertAllLinesEndInState(TokenTypes.COMMENT_MULTILINE, LessTokenMaker.INTERNAL_CSS_MLC, CSS_PREV_TOKEN_TYPE,
			"to here */");
	}


	@Test
	void testLess_getClosestStandardTokenTypeForInternalType() {
		TokenMaker tm = createTokenMaker();
		Assertions.assertEquals(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			tm.getClosestStandardTokenTypeForInternalType(LessTokenMaker.INTERNAL_CSS_STRING));
		Assertions.assertEquals(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			tm.getClosestStandardTokenTypeForInternalType(LessTokenMaker.INTERNAL_CSS_CHAR));
		Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE,
			tm.getClosestStandardTokenTypeForInternalType(LessTokenMaker.INTERNAL_CSS_MLC));
		Assertions.assertEquals(TokenTypes.IDENTIFIER,
			tm.getClosestStandardTokenTypeForInternalType(TokenTypes.IDENTIFIER));
	}


	/**
	 * Verifies how text that could be either a color or an ID is highlighted.
	 *
	 * @param code The line of code.
	 * @param expectedTypes The expected type of each token starting with '#'.
	 */
	private void assertHexTokenTypes(String code, int... expectedTypes) {
		List<Integer> actual = new ArrayList<>();
		Token t = createTokenMaker().getTokenList(createSegment(code), TokenTypes.NULL, 0);
		while (t != null && t.isPaintable()) {
			if (t.charAt(0) == '#') {
				actual.add(t.getType());
			}
			t = t.getNextToken();
		}
		List<Integer> expected = Arrays.stream(expectedTypes).boxed().collect(Collectors.toList());
		Assertions.assertEquals(expected, actual, code);
	}


	@ParameterizedTest
	@ValueSource(strings = {
		"#add { color: red; }",
		"#add",
		"#add,",
		"ul > #add:hover {",
		".a { #add { color: red; } }",
		"@media (min-width: 5px) { #add {",
		"@{name}:hover #add {",
		"@rules: { #add { } }",
		"/* ( */ #add {",
		"'(' #add {",
		// Functions that take selectors
		"a:not(#add) {",
		"a:not(:is(#add)) {",
		"a:not(.b) #add {",
		"&:extend(#add all);",
		"a:unknown(#add) {",
		// Mixin calls
		"#add();",
		"#add > .mixin();",
		"#add.mixin();"
	})
	void testLess_hexLikeId(String code) {
		assertHexTokenTypes(code, TokenTypes.ANNOTATION);
	}


	@ParameterizedTest
	@ValueSource(strings = {
		"@color: #add;",
		"@color:#add",
		"@color : darken(#add, 10%);",
		".mixin(#add);",
		".mixin(@color: #add) {",
		".mixin(@color) when (@color = #add) {",
		// IDs can't start with digits
		"#000",
		"#0af {",
		// Values that started on a previous line
		"  #add;",
		"  10%, #add);"
	})
	void testLess_hexColor_outsideOfBlock(String code) {
		assertHexTokenTypes(code, TokenTypes.LITERAL_NUMBER_DECIMAL_INT);
	}


	@Test
	void testLess_hexColorsAndIds_sameLine() {
		int color = TokenTypes.LITERAL_NUMBER_DECIMAL_INT;
		int id = TokenTypes.ANNOTATION;
		assertHexTokenTypes("#add, #face, #header {", id, id, id);
		assertHexTokenTypes("@colors: #add, #def; #add { }", color, color, id);
		assertHexTokenTypes(".mixin(#add); #add { color: #add; } #add {", color, id, color, id);
		assertHexTokenTypes("  #add, #def;", color, color);
	}
}
