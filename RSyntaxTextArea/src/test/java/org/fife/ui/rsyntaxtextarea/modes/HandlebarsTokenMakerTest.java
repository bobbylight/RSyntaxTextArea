/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenImpl;
import org.fife.ui.rsyntaxtextarea.TokenMaker;
import org.fife.ui.rsyntaxtextarea.TokenTypes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link HandlebarsTokenMaker} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class HandlebarsTokenMakerTest extends AbstractMarkupTokenMakerTest {

	/**
	 * The last token type on the previous line for this token maker to
	 * start parsing a new line as CSS.  This constant is only here so we can
	 * copy and paste tests from this class into others, such as HTML, PHP, and
	 * JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_CSS;

	/**
	 * The last token type on the previous line for this token maker to
	 * start parsing a new line as part of a CSS multi-line comment.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_MLC_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_CSS_MLC;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a CSS property key/value block.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_PROPERTY_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_CSS_PROPERTY;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a CSS property key/value block.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_VALUE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_CSS_VALUE;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a string property value.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_STRING_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_CSS_STRING;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a char property value.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_CHAR_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_CSS_CHAR;

	private static final int HTML_ATTR_DOUBLE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_ATTR_DOUBLE;

	private static final int HTML_ATTR_SINGLE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_ATTR_SINGLE;

	private static final int HTML_ATTR_SCRIPT_DOUBLE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_ATTR_DOUBLE_QUOTE_SCRIPT;

	private static final int HTML_ATTR_SCRIPT_SINGLE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_ATTR_SINGLE_QUOTE_SCRIPT;

	private static final int HTML_ATTR_STYLE_DOUBLE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_ATTR_DOUBLE_QUOTE_STYLE;

	private static final int HTML_ATTR_STYLE_SINGLE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_ATTR_SINGLE_QUOTE_STYLE;

	private static final int HTML_INTAG_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_INTAG;

	private static final int HTML_INTAG_SCRIPT_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_INTAG_SCRIPT;

	private static final int HTML_INTAG_STYLE_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_INTAG_STYLE;

	/**
	 * The last token type on the previous line for this token maker to
	 * start parsing a new line as JS.  This constant is only here so we can
	 * copy and paste tests from the JavaScriptTokenMakerTest class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as
	 * possible.
	 */
	private static final int JS_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS;

	private static final int JS_DOC_COMMENT_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_COMMENT_DOCUMENTATION;

	private static final int JS_MLC_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_MLC;

	private static final int JS_INVALID_STRING_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_STRING_INVALID;

	private static final int JS_VALID_STRING_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_STRING_VALID;

	private static final int JS_INVALID_CHAR_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_CHAR_INVALID;

	private static final int JS_VALID_CHAR_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_CHAR_VALID;

	private static final int JS_INVALID_TEMPLATE_LITERAL_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_TEMPLATE_LITERAL_INVALID;

	private static final int JS_VALID_TEMPLATE_LITERAL_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_JS_TEMPLATE_LITERAL_VALID;

	private static final int HB_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_HB;

	private static final int HB_MLC_1_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_HB_MLC_1;

	private static final int HB_MLC_2_PREV_TOKEN_TYPE = HandlebarsTokenMaker.INTERNAL_IN_HB_MLC_2;

	/**
	 * Returns a new instance of the <code>TokenMaker</code> to test.
	 *
	 * @return The <code>TokenMaker</code> to test.
	 */
	@Override
	protected TokenMaker createTokenMaker() {
		return new HandlebarsTokenMaker();
	}


	@Override
	protected int getCssPrevTokenType() {
		return CSS_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getCssPropertyPrevTokenType() {
		return CSS_PROPERTY_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getCssValuePrevTokenType() {
		return CSS_VALUE_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getHtmlInTagPrevTokenType() {
		return HTML_INTAG_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsPrevTokenType() {
		return JS_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsDocCommentPrevTokenType() {
		return JS_DOC_COMMENT_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsMlcPrevTokenType() {
		return JS_MLC_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getCssCharPrevTokenType() {
		return CSS_CHAR_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getCssMlcPrevTokenType() {
		return CSS_MLC_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getCssStringPrevTokenType() {
		return CSS_STRING_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsInvalidCharPrevTokenType() {
		return JS_INVALID_CHAR_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsInvalidStringPrevTokenType() {
		return JS_INVALID_STRING_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsInvalidTemplateLiteralPrevTokenType() {
		return JS_INVALID_TEMPLATE_LITERAL_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsValidCharPrevTokenType() {
		return JS_VALID_CHAR_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsValidStringPrevTokenType() {
		return JS_VALID_STRING_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getJsValidTemplateLiteralPrevTokenType() {
		return JS_VALID_TEMPLATE_LITERAL_PREV_TOKEN_TYPE;
	}


	@Override
	protected int getCssLexicalState() {
		return HandlebarsTokenMaker.CSS;
	}


	@Override
	protected int getCssLanguageIndex() {
		return HandlebarsTokenMaker.LANG_INDEX_CSS;
	}


	@Test
	@Override
	protected void testCommon_getCurlyBracesDenoteCodeBlocks() {
		TokenMaker tm = createTokenMaker();
		Assertions.assertFalse(tm.getCurlyBracesDenoteCodeBlocks(
			HandlebarsTokenMaker.LANG_INDEX_DEFAULT));
		Assertions.assertTrue(tm.getCurlyBracesDenoteCodeBlocks(
			HandlebarsTokenMaker.LANG_INDEX_CSS));
		Assertions.assertTrue(tm.getCurlyBracesDenoteCodeBlocks(
			HandlebarsTokenMaker.LANG_INDEX_JS));
		Assertions.assertFalse(tm.getCurlyBracesDenoteCodeBlocks(
			HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS));
	}


	@Test
	@Override
	public void testCommon_GetLineCommentStartAndEnd() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			HandlebarsTokenMaker.LANG_INDEX_DEFAULT);
		Assertions.assertEquals("<!--", startAndEnd[0]);
		Assertions.assertEquals("-->", startAndEnd[1]);
	}


	@Test
	void testCommon_getLineCommentStartAndEnd_css() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			HandlebarsTokenMaker.LANG_INDEX_CSS);
		Assertions.assertEquals("/*", startAndEnd[0]);
		Assertions.assertEquals("*/", startAndEnd[1]);
	}


	@Test
	void testCommon_getLineCommentStartAndEnd_js() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			HandlebarsTokenMaker.LANG_INDEX_JS);
		Assertions.assertEquals("//", startAndEnd[0]);
		Assertions.assertNull(startAndEnd[1]);
	}


	@Test
	void testCommon_getLineCommentStartAndEnd_handlebars() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS);
		Assertions.assertEquals("{{!--", startAndEnd[0]);
		Assertions.assertEquals("--}}", startAndEnd[1]);
	}


	@Test
	void testCommon_getSetCloseCompleteTags() {
		HandlebarsTokenMaker tm = (HandlebarsTokenMaker)createTokenMaker();
		Assertions.assertFalse(tm.getCompleteCloseTags());
		try {
			HandlebarsTokenMaker.setCompleteCloseTags(true);
			Assertions.assertTrue(tm.getCompleteCloseTags());
		} finally {
			HandlebarsTokenMaker.setCompleteCloseTags(false);
		}
	}


	@Test
	@Override
	public void testCommon_getMarkOccurrencesOfTokenType() {

		TokenMaker tm = createTokenMaker();

		for (int i = 0; i < TokenTypes.DEFAULT_NUM_TOKEN_TYPES; i++) {
			boolean expected = i == TokenTypes.MARKUP_TAG_NAME;
			Assertions.assertEquals(expected, tm.getMarkOccurrencesOfTokenType(i));
		}
	}


	@Test
	@Override
	protected void testCommon_getShouldIndentNextLineAfter() {
		testCommonHelper_getShouldIndentNextLineAfterCurliesAndParensForLanguageIndex(
			HandlebarsTokenMaker.LANG_INDEX_CSS);
		testCommonHelper_getShouldIndentNextLineAfterCurliesAndParensForLanguageIndex(
			HandlebarsTokenMaker.LANG_INDEX_JS);
	}


	@Test
	void testCommon_isIdentifierChar_css() {
		TokenMaker tm = createTokenMaker();

		// letters
		for (int ch = 'A'; ch <= 'Z'; ch++) {
			Assertions.assertTrue(tm.isIdentifierChar(
				HandlebarsTokenMaker.LANG_INDEX_CSS, (char)ch));
			Assertions.assertTrue(tm.isIdentifierChar(
				HandlebarsTokenMaker.LANG_INDEX_CSS, (char)(ch+('a'-'A'))));
		}

		// some other chars
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_CSS, '-'));
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_CSS, '_'));
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_CSS, '.'));

		// Other stuff isn't identifier chars
		Assertions.assertFalse(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_CSS, '%'));
	}


	@Test
	void testCommon_isIdentifierChar_default() {
		TokenMaker tm = createTokenMaker();

		// letters
		for (int ch = 'A'; ch <= 'Z'; ch++) {
			Assertions.assertTrue(tm.isIdentifierChar(
				HandlebarsTokenMaker.LANG_INDEX_DEFAULT, (char)ch));
			Assertions.assertTrue(tm.isIdentifierChar(
				HandlebarsTokenMaker.LANG_INDEX_DEFAULT, (char)(ch+('a'-'A'))));
		}

		// some other chars
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_DEFAULT, '-'));
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_DEFAULT, '_'));
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_DEFAULT, '.'));

		// Other stuff isn't identifier chars
		Assertions.assertFalse(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_DEFAULT, '%'));
	}


	@Test
	void testCommon_isIdentifierChar_handlebars() {
		TokenMaker tm = createTokenMaker();

		// letters
		for (int ch = 'A'; ch <= 'Z'; ch++) {
			Assertions.assertTrue(tm.isIdentifierChar(
				HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS, (char)ch));
			Assertions.assertTrue(tm.isIdentifierChar(
				HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS, (char)(ch+('a'-'A'))));
		}

		// some other chars
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS, '-'));
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS, '_'));
		Assertions.assertTrue(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS, '.'));

		// Other stuff isn't identifier chars
		Assertions.assertFalse(tm.isIdentifierChar(
			HandlebarsTokenMaker.LANG_INDEX_HANDLEBARS, '%'));
	}


	@Test
	void testCommon_isIdentifierChar_js() {
		TokenMaker tm = createTokenMaker();

		// letters
		for (int ch = 'A'; ch <= 'Z'; ch++) {
			Assertions.assertTrue(tm.isIdentifierChar(HandlebarsTokenMaker.LANG_INDEX_JS, (char)ch));
			Assertions.assertTrue(tm.isIdentifierChar(HandlebarsTokenMaker.LANG_INDEX_JS, (char)(ch+('a'-'A'))));
		}

		// some other chars
		Assertions.assertTrue(tm.isIdentifierChar(HandlebarsTokenMaker.LANG_INDEX_JS, '_'));

		// Other stuff isn't identifier chars
		Assertions.assertFalse(tm.isIdentifierChar(HandlebarsTokenMaker.LANG_INDEX_JS, '%'));
	}


	@Test
	void testCommon_isIdentifierChar_invalidLanguageIndex() {
		TokenMaker tm = createTokenMaker();

		// letters
		for (int ch = 'A'; ch <= 'Z'; ch++) {
			Assertions.assertTrue(tm.isIdentifierChar(99, (char)ch));
			Assertions.assertTrue(tm.isIdentifierChar(99, (char)(ch+('a'-'A'))));
		}

		// some other chars
		Assertions.assertTrue(tm.isIdentifierChar(99, '_'));

		// Other stuff isn't identifier chars
		Assertions.assertFalse(tm.isIdentifierChar(99, '%'));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_false_singleCharThatIsNotParenOrCurly() {
		TokenMaker tm = createTokenMaker();
		Segment code = createSegment("<");
		TokenImpl t = new TokenImpl(code, 0, 0, 0, TokenTypes.OPERATOR,
			HandlebarsTokenMaker.LANG_INDEX_CSS);
		Assertions.assertFalse(tm.getShouldIndentNextLineAfter(t));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_false_tokenMoreThanLength1() {
		TokenMaker tm = createTokenMaker();
		Segment code = createSegment("!=");
		TokenImpl t = new TokenImpl(code, 0, 1, 0, TokenTypes.OPERATOR,
			HandlebarsTokenMaker.LANG_INDEX_CSS);
		Assertions.assertFalse(tm.getShouldIndentNextLineAfter(t));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_null() {
		TokenMaker tm = createTokenMaker();
		Assertions.assertFalse(tm.getShouldIndentNextLineAfter(null));
	}


	@Test
	void testHandlebars_blockEnd_twoCurliesBlock() {

		// Because of the internal state tracking the number of curlies, we need
		// separate setup for each scenario

		TokenMaker tm = createTokenMaker();

		Token t = tm.getTokenList(createSegment("{{}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "}}"));

		t = tm.getTokenList(createSegment("{{}}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "}}"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.IDENTIFIER, "}"));

		t = tm.getTokenList(createSegment("{{}}}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "}}"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.IDENTIFIER, "}}"));
	}


	@Test
	void testHandlebars_blockEnd_threeCurliesBlock() {

		// Because of the internal state tracking the number of curlies, we need
		// separate setup for each scenario

		TokenMaker tm = createTokenMaker();

		Token t = tm.getTokenList(createSegment("{{{}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.IDENTIFIER, "}}"));

		t = tm.getTokenList(createSegment("{{{}}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "}}}"));

		t = tm.getTokenList(createSegment("{{{}}}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "}}}"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.IDENTIFIER, "}"));
	}


	@Test
	void testHandlebars_blockEnd_fourCurliesBlock() {

		// Because of the internal state tracking the number of curlies, we need
		// separate setup for each scenario

		TokenMaker tm = createTokenMaker();

		Token t = tm.getTokenList(createSegment("{{{{}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.IDENTIFIER, "}}"));

		t = tm.getTokenList(createSegment("{{{{}}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.IDENTIFIER, "}}}"));

		t = tm.getTokenList(createSegment("{{{{}}}}"), 0, 0);
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "{{{{"));
		t = t.getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, "}}}}"));
	}


	@Test
	void testHandlebars_blockStart() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			"{{",
			"{{{",
			"{{{{"
		);
	}


	@Test
	void testHandlebars_booleanLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_BOOLEAN,
			HB_PREV_TOKEN_TYPE,
			"true",
			"false"
		);
	}


	@Test
	void testHandlebars_comments_type1() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			"{{! This is a comment }}",
			"{{! This is an unterminated comment",
			"{{!"
		);
	}


	@Test
	void testHandlebars_comments_type1_fromPreviousLine() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			HB_MLC_1_PREV_TOKEN_TYPE,
			"continued from a previous line and unterminated",
			"continued from a previous line}}"
		);
	}


	@Test
	void testHandlebars_comments_type2() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			"{{!-- This is a comment --}}",
			"{{!-- This is a comment with }} embedded curlies --}}",
			"{{!-- This is an unterminated comment",
			"{{!--"
		);
	}


	@Test
	void testHandlebars_comments_type2_fromPreviousLine() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			HB_MLC_2_PREV_TOKEN_TYPE,
			"continued from a previous line and unterminated",
			"continued from a previous line and unterminated with }} embedded curlies",
			"continued from a previous line--}}"
		);
	}


	@Test
	void testHandlebars_functions() {
		assertAllTokensOfType(TokenTypes.FUNCTION,
			HB_PREV_TOKEN_TYPE,
			"#if",
			"#unless",
			"#each",
			"#with",
			"/if",
			"/unless",
			"/each",
			"/with",
			"lookup",
			"log"
		);
	}


	@Test
	void testHandlebars_identifiers() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			HB_PREV_TOKEN_TYPE,
			"foo",
			"snake_case"
		);
	}


	@Test
	void testHandlebars_keywords() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			HB_PREV_TOKEN_TYPE,
			"else",
			"null",
			"undefined"
		);
	}

	@Test
	void testHandlebars_numericLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_FLOAT,
			HB_PREV_TOKEN_TYPE,
			"0",
			"42",
			"3.987",
			"-42",
			"-3.987"
		);
	}


	@Test
	void testHandlebars_operators() {
		assertAllTokensOfType(TokenTypes.OPERATOR,
			HB_PREV_TOKEN_TYPE,
			"!",
			"%",
			"&",
			"*",
			"+",
			",",
			".",
			"/",
			";",
			"<",
			"=",
			">",
			"@",
			"`",
			"|",
			"^",
			"~"
		);
	}


	@Test
	void testHandlebars_separators() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			HB_PREV_TOKEN_TYPE,
			"{",
			"}",
			"[",
			"]",
			"(",
			")"
		);
	}


	@Test
	void testHandlebars_strings_doubleQuotes() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			HB_PREV_TOKEN_TYPE,
			"\"This is a string\"",
			"\"This is a \\\"string\\\" with escapes\""
		);
	}


	@Test
	void testHandlebars_strings_doubleQuotes_invalid() {
		assertAllTokensOfType(TokenTypes.ERROR_STRING_DOUBLE,
			HB_PREV_TOKEN_TYPE,
			"\"Terminated with \\iinvalid escape\"",
			"\"Unterminated string",
			"\"Unterminated with \\iinvalid escape"
		);
	}


	@Test
	void testHandlebars_strings_singleQuotes() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			HB_PREV_TOKEN_TYPE,
			"'This is a string'",
			"'This is a \\'string\\' with escapes'"
		);
	}


	@Test
	void testHandlebars_strings_singleQuotes_invalid() {
		assertAllTokensOfType(TokenTypes.ERROR_CHAR,
			HB_PREV_TOKEN_TYPE,
			"'Terminated with \\iinvalid escape'",
			"'Unterminated string",
			"'Unterminated with \\iinvalid escape"
		);
	}


	@Test
	void testHtml_attribute_doubleQuote() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_INTAG_PREV_TOKEN_TYPE,
			"\"attribute value\"",
			"\"unclosed attribute value"
		);
	}


	@Test
	void testHtml_attribute_doubleQuote_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_ATTR_DOUBLE_PREV_TOKEN_TYPE,
			"continued from prior line\"",
			"continued and still unterminated"
		);
	}


	@Test
	void testHtml_attribute_singleQuote() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HandlebarsTokenMaker.INTERNAL_INTAG,
			"'attribute value'",
			"'unclosed attribute value"
		);
	}


	@Test
	void testHtml_attribute_singleQuote_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_ATTR_SINGLE_PREV_TOKEN_TYPE,
			"continued from prior line'",
			"continued and still unterminated"
		);
	}


	@Test
	void testHtml_attributeScriptTag_doubleQuote() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_INTAG_SCRIPT_PREV_TOKEN_TYPE,
			"\"attribute value\"",
			"\"unclosed attribute value"
		);
	}


	@Test
	void testHtml_attributeScriptTag_doubleQuote_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_ATTR_SCRIPT_DOUBLE_PREV_TOKEN_TYPE,
			"continued from prior line\"",
			"continued and still unterminated"
		);
	}


	@Test
	void testHtml_attributeScriptTag_singleQuote() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HandlebarsTokenMaker.INTERNAL_INTAG_SCRIPT,
			"'attribute value'",
			"'unclosed attribute value"
		);
	}


	@Test
	void testHtml_attributeScriptTag_singleQuote_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_ATTR_SCRIPT_SINGLE_PREV_TOKEN_TYPE,
			"continued from prior line'",
			"continued and still unterminated"
		);
	}


	@Test
	void testHtml_attributeStyleTag_doubleQuote() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_INTAG_STYLE_PREV_TOKEN_TYPE,
			"\"attribute value\"",
			"\"unclosed attribute value"
		);
	}


	@Test
	void testHtml_attributeStyleTag_doubleQuote_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_ATTR_STYLE_DOUBLE_PREV_TOKEN_TYPE,
			"continued from prior line\"",
			"continued and still unterminated"
		);
	}


	@Test
	void testHtml_attributeStyleTag_singleQuote() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_INTAG_STYLE_PREV_TOKEN_TYPE,
			"'attribute value'",
			"'unclosed attribute value"
		);
	}


	@Test
	void testHtml_attributeStyleTag_singleQuote_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE,
			HTML_ATTR_STYLE_SINGLE_PREV_TOKEN_TYPE,
			"continued from prior line'",
			"continued and still unterminated"
		);
	}


	@Test
	void testHtml_comment() {
		assertAllTokensOfType(TokenTypes.MARKUP_COMMENT,
			TokenTypes.NULL,
			"<!-- Hello world -->",
			"<!-- unterminated"
		);
	}


	@Test
	void testHtml_comment_continuedFromPreviousLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_COMMENT,
			TokenTypes.MARKUP_COMMENT,
			"continued but unterminated",
			"continued -->"
		);
	}


	@Test
	void testHtml_comment_URL() {

		String[] urls = {
			"file://test.txt",
			"ftp://ftp.google.com",
			"https://www.google.com",
			"https://www.google.com",
			"www.google.com"
		};

		for (String literal : urls) {

			Segment segment = createSegment(literal);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, TokenTypes.MARKUP_COMMENT, 0);
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.MARKUP_COMMENT, token.getType());
			Assertions.assertEquals(literal, token.getLexeme());
		}
	}


	@Test
	void testHtml_doctype() {

		String[] doctypes = {
			"<!doctype html>",
			"<!DOCTYPE HTML PUBLIC \"-//W3C//DTD HTML 4.01 Transitional//EN\" \"http://www.w3.org/TR/html4/loose.dtd\">",
			"<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">",
			"<!doctype unclosed",
		};

		TokenMaker tm = createTokenMaker();
		for (String code : doctypes) {
			Segment segment = createSegment(code);
			Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
			Assertions.assertEquals(TokenTypes.MARKUP_DTD, token.getType());
		}

	}


	@Test
	void testHtml_entityReferences() {

		String[] entityReferences = {
			"&nbsp;", "&lt;", "&gt;", "&#4012",
		};

		for (String code : entityReferences) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
			Assertions.assertEquals(TokenTypes.MARKUP_ENTITY_REFERENCE, token.getType());
		}

	}


	@Test
	void testHtml_happyPath_tagWithAttributes() {

		String code = "<body onload=\"doSomething()\" data-extra='true'>";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		Assertions.assertTrue(token.isSingleChar(TokenTypes.MARKUP_TAG_DELIMITER, '<'));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "body"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "onload"));
		token = token.getNextToken();
		Assertions.assertTrue(token.isSingleChar(TokenTypes.OPERATOR, '='));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "\"doSomething()\""), "Unexpected token: " + token);
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "data-extra"));
		token = token.getNextToken();
		Assertions.assertTrue(token.isSingleChar(TokenTypes.OPERATOR, '='));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "'true'"));
		token = token.getNextToken();
		Assertions.assertTrue(token.isSingleChar(TokenTypes.MARKUP_TAG_DELIMITER, '>'));

	}


	@Test
	void testHtml_happyPath_closedTag() {

		String code = "<img src='foo.png'/>";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		Assertions.assertTrue(token.isSingleChar(TokenTypes.MARKUP_TAG_DELIMITER, '<'));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "img"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "src"));
		token = token.getNextToken();
		Assertions.assertTrue(token.isSingleChar(TokenTypes.OPERATOR, '='));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "'foo.png'"), "Unexpected token: " + token);
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "/>"));

	}


	@Test
	void testHtml_happyPath_closingTag() {

		String code = "</body>";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);

		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "</"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "body"));
		token = token.getNextToken();
		Assertions.assertTrue(token.isSingleChar(TokenTypes.MARKUP_TAG_DELIMITER, '>'));

	}


	@Test
	void testHtml_inTag_scriptTag_empty_startsJS() {
		Segment segment = createSegment("<script>for");
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "<"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "script"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, ">"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.RESERVED_WORD, "for"));
	}


	@Test
	void testHtml_inTag_scriptTag_withAttrs_startsJS() {
		Segment segment = createSegment("<script type=\"text/javascript\">for");
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "<"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "script"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "type"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.OPERATOR, "="));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "\"text/javascript\""));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, ">"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.RESERVED_WORD, "for"));
	}


	@Test
	void testHtml_inTag_tagName_validHtml5() {
		Segment segment = createSegment("<html");
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "<"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "html"));
	}


	@Test
	void testHtml_inTag_tagName_unknownTagName() {
		Segment segment = createSegment("<unknown");
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "<"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "unknown"));
	}


	@Test
	void testHtml_inTag_unterminatedOnThisLine() {
		assertAllLinesEndInState(TokenTypes.NULL, HandlebarsTokenMaker.INTERNAL_INTAG, HandlebarsTokenMaker.INTERNAL_INTAG, "");
	}


	@Test
	void testHtml_inTagScript_unterminatedOnThisLine() {
		assertAllLinesEndInState(TokenTypes.NULL, HandlebarsTokenMaker.INTERNAL_INTAG_SCRIPT, HandlebarsTokenMaker.INTERNAL_INTAG_SCRIPT, "");
	}


	@Test
	void testHtml_inTagStyle_unterminatedOnThisLine() {
		assertAllLinesEndInState(TokenTypes.NULL, HandlebarsTokenMaker.INTERNAL_INTAG_STYLE, HandlebarsTokenMaker.INTERNAL_INTAG_STYLE, "");
	}


	@Test
	void testHtml_processingInstructions() {

		String[] doctypes = {
			"<?xml version=\"1.0\" encoding=\"UTF-8\" ?>",
			"<?xml version='1.0' encoding='UTF-8' ?>",
			"<?xml-stylesheet type=\"text/css\" href=\"style.css\"?>",
			"<?xml unterminated",
		};

		for (String code : doctypes) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
			Assertions.assertEquals(TokenTypes.MARKUP_PROCESSING_INSTRUCTION, token.getType());
		}

	}


	@Test
	void testHtml_validHtml5TagNames() {

		String[] tagNames = {
			"a", "abbr", "acronym", "address", "applet", "area", "article",
			"aside", "audio", "b", "base", "basefont", "bdo", "bgsound", "big",
			"blink", "blockquote", "body", "br", "button", "canvas", "caption",
			"center", "cite", "code", "col", "colgroup", "command", "comment",
			"dd", "datagrid", "datalist", "datatemplate", "del", "details",
			"dfn", "dialog", "dir", "div", "dl", "dt", "em", "embed",
			"eventsource", "fieldset", "figure", "font", "footer", "form",
			"frame", "frameset", "h1", "h2", "h3", "h4", "h5", "h6",
			"head", "header", "hr", "html", "i", "iframe", "ilayer", "img",
			"input", "ins", "isindex", "kbd", "keygen", "label", "layer",
			"legend", "li", "link", "map", "mark", "marquee", "menu", "meta",
			"meter", "multicol", "nav", "nest", "nobr", "noembed", "noframes",
			"nolayer", "noscript", "object", "ol", "optgroup", "option",
			"output", "p", "param", "plaintext", "pre", "progress", "q", "rule",
			"s", "samp", "script", "section", "select", "server", "small",
			"source", "spacer", "span", "strike", "strong", "style",
			"sub", "sup", "table", "tbody", "td", "textarea", "tfoot", "th",
			"thead", "time", "title", "tr", "tt", "u", "ul", "var", "video"
		};

		TokenMaker tm = createTokenMaker();
		for (String tagName : tagNames) {

			for (int i = 0; i < tagName.length(); i++) {

				if (i > 0) {
					tagName = tagName.substring(0, i).toUpperCase() +
							tagName.substring(i);
				}

				String code = "<" + tagName;
				Segment segment = createSegment(code);
				Token token = tm.getTokenList(segment, TokenTypes.NULL, 0);
				Assertions.assertTrue(token.isSingleChar(TokenTypes.MARKUP_TAG_DELIMITER, '<'));
				token = token.getNextToken();
				Assertions.assertEquals(TokenTypes.MARKUP_TAG_NAME, token.getType());

			}

		}

	}


	@Test
	void testHtml_loneIdentifier() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			"foo",
			"123"
		);
	}


	@Test
	void testGetBracketPairs() {
		Assertions.assertEquals("{}()[]", createTokenMaker().getBracketPairs());
	}


	@Test
	void testHandlebars_inTag() {

		String x = " " + TokenTypes.SEPARATOR + ":{{ " + TokenTypes.IDENTIFIER + ":x " +
			TokenTypes.SEPARATOR + ":}} ";
		String attr = TokenTypes.MARKUP_TAG_ATTRIBUTE + ":";
		String close = TokenTypes.MARKUP_TAG_DELIMITER + ":>";

		for (String tag : new String[] { "p", "script", "style" }) {

			String open = TokenTypes.MARKUP_TAG_DELIMITER + ":< " + TokenTypes.MARKUP_TAG_NAME + ":" + tag;

			// As an attribute
			Assertions.assertEquals(open + x + close,
				describe(TokenTypes.NULL, "<" + tag + " {{x}}>"));
			// As an unquoted value, and as part of one
			Assertions.assertEquals(open + " " + attr + "a " + TokenTypes.OPERATOR + ":=" + x + close,
				describe(TokenTypes.NULL, "<" + tag + " a={{x}}>"));
			Assertions.assertEquals(open + " " + attr + "a" + x + attr + "b " + close,
				describe(TokenTypes.NULL, "<" + tag + " a{{x}}b>"));

			// In quoted values
			for (char quote : new char[] { '"', '\'' }) {
				String value = TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE + ":" + quote;
				Assertions.assertEquals(
					open + " " + attr + "a " + TokenTypes.OPERATOR + ":= " + value + x.stripTrailing() + " " +
						value + " " + close,
					describe(TokenTypes.NULL, "<" + tag + " a=" + quote + "{{x}}" + quote + ">"));
			}
		}
	}


	@Test
	void testHandlebars_inTag_singleCurlyIsNotAnExpression() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_ATTRIBUTE, HTML_INTAG_PREV_TOKEN_TYPE,
			"{", "{foo", "foo{bar}", "foo}");
	}


	@Test
	void testHandlebars_inTag_comment() {
		String[] comments = { "{{! don't }}", "{{!-- don't --}}" };
		for (String comment : comments) {
			Assertions.assertEquals(
				TokenTypes.MARKUP_TAG_DELIMITER + ":< " + TokenTypes.MARKUP_TAG_NAME + ":p " +
					TokenTypes.COMMENT_MULTILINE + ":" + comment + " " +
					TokenTypes.MARKUP_TAG_ATTRIBUTE + ":a " + TokenTypes.MARKUP_TAG_DELIMITER + ":>",
				describe(TokenTypes.NULL, "<p " + comment + " a>"));
		}
	}


	@Test
	void testHandlebars_inTag_continuedOnNextLine() {
		String expected = TokenTypes.MARKUP_TAG_ATTRIBUTE + ":a " + TokenTypes.MARKUP_TAG_DELIMITER + ":>";
		for (String tag : new String[] { "p", "script", "style" }) {
			int state = createTokenMaker().getLastTokenTypeOnLine(createSegment("<" + tag + " {{x"), TokenTypes.NULL);
			Assertions.assertEquals(TokenTypes.IDENTIFIER + ":y " + TokenTypes.SEPARATOR + ":}} " + expected,
				describe(state, "y}} a>"));
			state = createTokenMaker().getLastTokenTypeOnLine(createSegment("<" + tag + " {{! x"), TokenTypes.NULL);
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE + ":y}} " + expected, describe(state, "y}} a>"));
		}
	}


	/**
	 * How many curlies opened an expression isn't affected by whatever else
	 * the token maker highlights before the line that ends it.
	 */
	@Test
	void testHandlebars_curlyCountContinuedOnNextLine() {

		String[] curlies = { "{{", "{{{", "{{{{" };

		for (String open : curlies) {
			String close = open.replace('{', '}');
			for (String other : curlies) {

				TokenMaker tm = createTokenMaker();
				int state = tm.getLastTokenTypeOnLine(createSegment(open + "x"), TokenTypes.NULL);
				tm.getTokenList(createSegment(other + "z" + other.replace('{', '}')), TokenTypes.NULL, 0);

				Token t = tm.getTokenList(createSegment("y" + close + "<p>"), state, 0);
				Assertions.assertTrue(t.is(TokenTypes.IDENTIFIER, "y"), "Unexpected token: " + t);
				t = t.getNextToken();
				Assertions.assertTrue(t.is(TokenTypes.SEPARATOR, close), "Unexpected token: " + t);
				t = t.getNextToken();
				Assertions.assertTrue(t.is(TokenTypes.MARKUP_TAG_DELIMITER, "<"), "Unexpected token: " + t);
			}
		}
	}


	/**
	 * The state an unfinished comment or expression saves for the next line
	 * doesn't depend on expressions highlighted earlier.  Otherwise, an edit
	 * could cause more lines to be re-highlighted than necessary.
	 */
	@Test
	void testHandlebars_endOfLineStateDoesNotDependOnEarlierExpressions() {
		for (String line : new String[] { "{{! x", "{{!-- x", "{{x", "<p {{! x", "<p {{!-- x", "<p {{x" }) {
			int expected = createTokenMaker().getLastTokenTypeOnLine(createSegment(line), TokenTypes.NULL);
			for (String earlier : new String[] { "{{x}}", "{{{x}}}", "{{{{x}}}}" }) {
				TokenMaker tm = createTokenMaker();
				tm.getTokenList(createSegment(earlier), TokenTypes.NULL, 0);
				Assertions.assertEquals(expected,
					tm.getLastTokenTypeOnLine(createSegment(line), TokenTypes.NULL),
					"Line: " + line + ", highlighted after: " + earlier);
			}
		}
	}


	/**
	 * Returns the types and lexemes of a line's paintable tokens, ignoring
	 * whitespace.
	 */
	private String describe(int initialTokenType, String code) {
		StringBuilder sb = new StringBuilder();
		Token t = createTokenMaker().getTokenList(createSegment(code), initialTokenType, 0);
		for (; t != null && t.isPaintable(); t = t.getNextToken()) {
			if (!t.isWhitespace()) {
				sb.append(t.getType()).append(':').append(t.getLexeme()).append(' ');
			}
		}
		return sb.toString().trim();
	}
}
