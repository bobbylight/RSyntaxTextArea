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
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;


/**
 * Unit tests for the {@link JSPTokenMaker} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class JSPTokenMakerTest extends AbstractMarkupTokenMakerTest {

	/**
	 * The last token type on the previous line for this token maker to
	 * start parsing a new line as CSS.  This constant is only here so we can
	 * copy and paste tests from this class into others, such as HTML, PHP, and
	 * JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_CSS;

	/**
	 * The last token type on the previous line for this token maker to
	 * start parsing a new line as part of a CSS multi-line comment.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as JSP, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_MLC_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_CSS_MLC;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a CSS property key/value block.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_PROPERTY_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_CSS_PROPERTY;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a CSS property key/value block.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_VALUE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_CSS_VALUE;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a string property value.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_STRING_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_CSS_STRING;

	/**
	 * The last token type on the previous line for this token maker to start
	 * parsing a new line as part of a char property value.  This constant
	 * is only here so we can copy and paste tests from this class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as possible.
	 */
	private static final int CSS_CHAR_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_CSS_CHAR;

	private static final int HTML_ATTR_DOUBLE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_ATTR_DOUBLE;

	private static final int HTML_ATTR_SINGLE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_ATTR_SINGLE;

	private static final int HTML_ATTR_SCRIPT_DOUBLE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_ATTR_DOUBLE_QUOTE_SCRIPT;

	private static final int HTML_ATTR_SCRIPT_SINGLE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_ATTR_SINGLE_QUOTE_SCRIPT;

	private static final int HTML_ATTR_STYLE_DOUBLE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_ATTR_DOUBLE_QUOTE_STYLE;

	private static final int HTML_ATTR_STYLE_SINGLE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_ATTR_SINGLE_QUOTE_STYLE;

	private static final int HTML_INTAG_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_INTAG;

	private static final int HTML_INTAG_SCRIPT_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_INTAG_SCRIPT;

	private static final int HTML_INTAG_STYLE_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_INTAG_STYLE;

	/**
	 * The last token type on the previous line for this token maker to
	 * start parsing a new line as JS.  This constant is only here so we can
	 * copy and paste tests from the JavaScriptTokenMakerTest class into others,
	 * such as HTML, PHP, and JSP token maker tests, with as little change as
	 * possible.
	 */
	private static final int JS_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS;

	private static final int JS_DOC_COMMENT_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_COMMENT_DOCUMENTATION;

	private static final int JS_MLC_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_MLC;

	private static final int JS_INVALID_STRING_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_STRING_INVALID;

	private static final int JS_VALID_STRING_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_STRING_VALID;

	private static final int JS_INVALID_CHAR_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_CHAR_INVALID;

	private static final int JS_VALID_CHAR_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_CHAR_VALID;

	private static final int JS_INVALID_TEMPLATE_LITERAL_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_TEMPLATE_LITERAL_INVALID;

	private static final int JS_VALID_TEMPLATE_LITERAL_PREV_TOKEN_TYPE = JSPTokenMaker.INTERNAL_IN_JS_TEMPLATE_LITERAL_VALID;


	@Override
	protected TokenMaker createTokenMaker() {
		return new JSPTokenMaker();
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
		return JSPTokenMaker.CSS;
	}


	@Override
	protected int getCssLanguageIndex() {
		return JSPTokenMaker.LANG_INDEX_CSS;
	}


	@Test
	@Override
	protected void testCommon_getCurlyBracesDenoteCodeBlocks() {
		TokenMaker tm = createTokenMaker();
		Assertions.assertFalse(tm.getCurlyBracesDenoteCodeBlocks(
			JSPTokenMaker.LANG_INDEX_DEFAULT));
		Assertions.assertTrue(tm.getCurlyBracesDenoteCodeBlocks(
			JSPTokenMaker.LANG_INDEX_CSS));
		Assertions.assertTrue(tm.getCurlyBracesDenoteCodeBlocks(
			JSPTokenMaker.LANG_INDEX_JS));
		Assertions.assertTrue(tm.getCurlyBracesDenoteCodeBlocks(
			JSPTokenMaker.LANG_INDEX_JAVA));
	}


	@Test
	@Override
	public void testCommon_GetLineCommentStartAndEnd() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			JSPTokenMaker.LANG_INDEX_DEFAULT);
		Assertions.assertEquals("<!--", startAndEnd[0]);
		Assertions.assertEquals("-->", startAndEnd[1]);
	}


	@Test
	void testCommon_getLineCommentStartAndEnd_css() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			JSPTokenMaker.LANG_INDEX_CSS);
		Assertions.assertEquals("/*", startAndEnd[0]);
		Assertions.assertEquals("*/", startAndEnd[1]);
	}


	@Test
	void testCommon_getLineCommentStartAndEnd_java() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			JSPTokenMaker.LANG_INDEX_JAVA);
		Assertions.assertEquals("//", startAndEnd[0]);
		Assertions.assertNull(startAndEnd[1]);
	}


	@Test
	void testCommon_getLineCommentStartAndEnd_js() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			JSPTokenMaker.LANG_INDEX_JS);
		Assertions.assertEquals("//", startAndEnd[0]);
		Assertions.assertNull(startAndEnd[1]);
	}


	@Test
	@Override
	public void testCommon_getMarkOccurrencesOfTokenType() {
		TokenMaker tm = createTokenMaker();
		for (int i = 0; i < TokenTypes.DEFAULT_NUM_TOKEN_TYPES; i++) {
			boolean expected = i  == TokenTypes.FUNCTION || i == TokenTypes.VARIABLE ||
				i == TokenTypes.MARKUP_TAG_NAME;
			Assertions.assertEquals(expected, tm.getMarkOccurrencesOfTokenType(i));
		}
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_null() {
		Assertions.assertFalse(createTokenMaker().getShouldIndentNextLineAfter(null));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_nullToken() {
		Assertions.assertFalse(createTokenMaker().getShouldIndentNextLineAfter(new TokenImpl()));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_css_afterCurly() {
		Segment seg = createSegment("{");
		Token token = new TokenImpl(
			seg, 0, 0, 0, TokenTypes.SEPARATOR, JSPTokenMaker.LANG_INDEX_CSS);
		Assertions.assertTrue(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_css_afterParen() {
		Segment seg = createSegment("(");
		Token token = new TokenImpl(
			seg, 0, 0, 0, TokenTypes.SEPARATOR, JSPTokenMaker.LANG_INDEX_CSS);
		Assertions.assertTrue(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_css_afterRandomSingleCharToken() {
		Segment seg = createSegment("x");
		Token token = new TokenImpl(
			seg, 0, 0, 0, TokenTypes.IDENTIFIER, JSPTokenMaker.LANG_INDEX_CSS);
		Assertions.assertFalse(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_css_afterRandomMultiCharToken() {
		Segment seg = createSegment("xx");
		Token token = new TokenImpl(
			seg, 0, 1, 0, TokenTypes.IDENTIFIER, JSPTokenMaker.LANG_INDEX_CSS);
		Assertions.assertFalse(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_js_afterCurly() {
		Segment seg = createSegment("{");
		Token token = new TokenImpl(
			seg, 0, 0, 0, TokenTypes.SEPARATOR, JSPTokenMaker.LANG_INDEX_JS);
		Assertions.assertTrue(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_js_afterParen() {
		Segment seg = createSegment("(");
		Token token = new TokenImpl(
			seg, 0, 0, 0, TokenTypes.SEPARATOR, JSPTokenMaker.LANG_INDEX_JS);
		Assertions.assertTrue(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_js_afterRandomSingleCharToken() {
		Segment seg = createSegment("x");
		Token token = new TokenImpl(
			seg, 0, 0, 0, TokenTypes.IDENTIFIER, JSPTokenMaker.LANG_INDEX_JS);
		Assertions.assertFalse(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getShouldIndentNextLineAfter_js_afterRandomMultiCharToken() {
		Segment seg = createSegment("xx");
		Token token = new TokenImpl(
			seg, 0, 1, 0, TokenTypes.IDENTIFIER, JSPTokenMaker.LANG_INDEX_JS);
		Assertions.assertFalse(createTokenMaker().getShouldIndentNextLineAfter(token));
	}


	@Test
	void testCommon_getSetCompleteCloseTags() {
		JSPTokenMaker tm = new JSPTokenMaker();
		boolean orig = tm.getCompleteCloseTags();
		try {
			Assertions.assertFalse(orig);
			JSPTokenMaker.setCompleteCloseTags(true);
			Assertions.assertTrue(tm.getCompleteCloseTags());
		} finally {
			JSPTokenMaker.setCompleteCloseTags(orig);
		}
	}


	@Test
	void testCommon_isIdentifierChar_htmlAndCss() {
		TokenMaker tm = createTokenMaker();

		for (int i : new int[] { JSPTokenMaker.LANG_INDEX_DEFAULT, JSPTokenMaker.LANG_INDEX_CSS }) {

			// letters
			for (int ch = 'A'; ch <= 'Z'; ch++) {
				Assertions.assertTrue(tm.isIdentifierChar(i, (char)ch));
				Assertions.assertTrue(tm.isIdentifierChar(i, (char)(ch+('a'-'A'))));
			}

			// some other chars
			Assertions.assertTrue(tm.isIdentifierChar(i, '-'));
			Assertions.assertTrue(tm.isIdentifierChar(i, '_'));
			Assertions.assertTrue(tm.isIdentifierChar(i, '.'));

			// Other stuff isn't identifier chars
			Assertions.assertFalse(tm.isIdentifierChar(i, '%'));
		}
	}


	@Test
	void testCommon_isIdentifierChar_jsAndJava() {
		TokenMaker tm = createTokenMaker();

		for (int i : new int[] { JSPTokenMaker.LANG_INDEX_JS, JSPTokenMaker.LANG_INDEX_JAVA }) {

			// letters
			for (int ch = 'A'; ch <= 'Z'; ch++) {
				Assertions.assertTrue(tm.isIdentifierChar(i, (char)ch));
				Assertions.assertTrue(tm.isIdentifierChar(i, (char)(ch+('a'-'A'))));
			}

			// some other chars
			Assertions.assertTrue(tm.isIdentifierChar(i, '$'));
			Assertions.assertTrue(tm.isIdentifierChar(i, '_'));

			// Other stuff isn't identifier chars
			Assertions.assertFalse(tm.isIdentifierChar(i, '-'));
			Assertions.assertFalse(tm.isIdentifierChar(i, '.'));
			Assertions.assertFalse(tm.isIdentifierChar(i, '%'));
		}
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
			HTMLTokenMaker.INTERNAL_INTAG,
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
			HTMLTokenMaker.INTERNAL_INTAG_SCRIPT,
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
			Assertions.assertTrue(token.isHyperlink(), "not a hyperlink: " + token);
			Assertions.assertEquals(TokenTypes.MARKUP_COMMENT, token.getType());
			Assertions.assertEquals(literal, token.getLexeme());
		}
	}


	@Test
	void testHtml_doctype() {
		assertAllTokensOfType(TokenTypes.MARKUP_DTD,
			"<!doctype html>",
			"<!DOCTYPE HTML PUBLIC \"-//W3C//DTD HTML 4.01 Transitional//EN\" \"http://www.w3.org/TR/html4/loose.dtd\">",
			"<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">",
			"<!doctype unclosed"
		);
	}


	@Test
	void testHtml_doctype_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_DTD,
			TokenTypes.VARIABLE,
			"continued from prior line>",
			"continued and still unterminated"
		);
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
	void testHtml_inTag_unterminatedOnThisLine() {
		assertAllLinesEndInState(TokenTypes.NULL, HTML_INTAG_PREV_TOKEN_TYPE, HTMLTokenMaker.INTERNAL_INTAG, "");
	}


	@Test
	void testHtml_inTagScript_unterminatedOnThisLine() {
		assertAllLinesEndInState(TokenTypes.NULL, HTML_INTAG_SCRIPT_PREV_TOKEN_TYPE, HTMLTokenMaker.INTERNAL_INTAG_SCRIPT, "");
	}


	@Test
	void testHtml_inTagStyle_unterminatedOnThisLine() {
		assertAllLinesEndInState(TokenTypes.NULL, HTML_INTAG_STYLE_PREV_TOKEN_TYPE, HTMLTokenMaker.INTERNAL_INTAG_STYLE, "");
	}


	@Test
	void testHtml_processingInstructions() {
		assertAllTokensOfType(TokenTypes.MARKUP_PROCESSING_INSTRUCTION,
			"<?xml version=\"1.0\" encoding=\"UTF-8\" ?>",
			"<?xml version='1.0' encoding='UTF-8' ?>",
			"<?xml-stylesheet type=\"text/css\" href=\"style.css\"?>",
			"<?xml unterminated"
		);
	}


	@Test
	void testHtml_processingInstructions_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_PROCESSING_INSTRUCTION,
			TokenTypes.PREPROCESSOR,
			"continued from prior line ?>",
			"continued and still unterminated"
		);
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
	void testJava_Annotations() {

		String code = "@Test @Foo @Foo_Bar_Bas @Number7";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);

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

	}


	@Test
	void testJava_BinaryLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_DECIMAL_INT,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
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
	void testJava_BooleanLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_BOOLEAN,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"true",
			"false"
		);
	}


	@Test
	void testJava_CharLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"'a'",
			"'\\b'",
			//"'\\s'",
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
	void testJava_CharLiterals_error() {
		assertAllTokensOfType(TokenTypes.ERROR_CHAR,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"'\\x'",
			"'unterminated" // unterminated
		);
	}


	@Test
	void testJava_ClassNames_java_lang() {

		String[] classNames = { "Appendable",
			"AutoCloseable",
			"CharSequence",
			"Cloneable",
			"Comparable",
			"Iterable",
			"Readable",
			"Runnable",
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
			"Float",
			"InheritableThreadLocal",
			"Integer",
			"Long",
			"Math",
			"Number",
			"Object",
			"Package",
			"Process",
			"ProcessBuilder",
			"ProcessBuilder.Redirect",
			"Runtime",
			"RuntimePermission",
			"SecurityManager",
			"Short",
			"StackTraceElement",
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
		};

		for (String code : classNames) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);
			Assertions.assertEquals(TokenTypes.FUNCTION, token.getType());
		}

	}


	@Test
	void testJava_ClassNames_java_io() {

		assertAllTokensOfType(TokenTypes.FUNCTION,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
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
			"ObjectInputFilter.Config",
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
	void testJava_ClassNames_java_util() {

		assertAllTokensOfType(TokenTypes.FUNCTION,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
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
	void testJava_DataTypes() {
		assertAllTokensOfType(TokenTypes.DATA_TYPE,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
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
	void testJava_DocComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_DOCUMENTATION,
			JSPTokenMaker.INTERNAL_IN_JAVA_DOCCOMMENT,
			"/** Hello world */",
			"/** Hello unterminated"
		);
	}


	@Test
	void testJava_DocComments_continuedFromPreviousLine() {
		assertAllTokensOfType(TokenTypes.COMMENT_DOCUMENTATION,
			JSPTokenMaker.INTERNAL_IN_JAVA_DOCCOMMENT,
			"continued from a previous line */",
			"continued from a previous line unterminated"
		);
	}


	@Test
	void testJava_DocComments_keywords() {
		assertAllTokensOfType(TokenTypes.COMMENT_KEYWORD,
			JSPTokenMaker.INTERNAL_IN_JAVA_DOCCOMMENT,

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
	void testJava_DocComments_markup() {
		assertAllTokensOfType(TokenTypes.COMMENT_DOCUMENTATION,
			JSPTokenMaker.INTERNAL_IN_JAVA_DOCCOMMENT,
			false,
			"<code>",
			"</code>");
	}


	@Test
	void testJava_DocComments_URL() {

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

			Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_DOCCOMMENT, 0);
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());
			Assertions.assertEquals(literal, token.getLexeme());
		}

	}


	@Test
	void testJava_DocComments_URL_onlyUrlRegionIsHyperlinked() {

		String text = "The URL https://www.google.com is the place";
		Segment segment = createSegment(text);
		TokenMaker tm = createTokenMaker();

		Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_DOCCOMMENT, 0);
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
	void testJava_EolComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"// Hello world");
	}


	@Test
	@Disabled("URLs are not rendered in Java comments yet")
	void testJava_EolComments_URL() {

		String[] eolCommentLiterals = {
			"// Hello world https://www.google.com",
		};

		for (String code : eolCommentLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());
			Assertions.assertEquals("https://www.google.com", token.getLexeme());

		}

	}


	@Test
	void testJava_FloatingPointLiterals() {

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
		Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);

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

	}


	@Test
	void testJava_HexLiterals() {

		String code = "0x1 0xfe 0x333333333333 0X1 0Xfe 0X33333333333 0xFE 0XFE " +
				"0x1l 0xfel 0x333333333333l 0X1l 0Xfel 0X33333333333l 0xFEl 0XFEl " +
				"0x1L 0xfeL 0x333333333333L 0X1L 0XfeL 0X33333333333L 0xFEL 0XFEL " +
				"0x1_1 0xf_e 0x33_3333_333333 0X1_1 0Xf_e 0X333_333_33333 0xF_E 0XF_E " +
				"0x1_1l 0xf_el 0x333_33333_3333l 0X1_1l 0Xf_el 0X333_3333_3333l 0xF_El 0XF_El " +
				"0x1_1L 0xf_eL 0x333_33333_3333L 0X1_1L 0Xf_eL 0X333_3333_3333L 0xF_EL 0XF_EL";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);

		String[] keywords = code.split(" +");
		for (int i = 0; i < keywords.length; i++) {
			Assertions.assertEquals(keywords[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_HEXADECIMAL, token.getType(), "Not a hex literal: " + token);
			if (i < keywords.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
			}
			token = token.getNextToken();
		}

	}


	@Test
	void testJava_Identifiers() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			"foo",
			// Cyrillic chars - most Unicode chars are valid identifier chars
			"\u0438\u0439" // ий
		);
	}


	@Test
	void testJava_Identifiers_error() {
		assertAllTokensOfType(TokenTypes.ERROR_IDENTIFIER,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"foo\\bar"
		);
	}


	@Test
	void testJava_IntegerLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_DECIMAL_INT,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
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
	void testJava_IntegerLiterals_error() {
		assertAllTokensOfType(TokenTypes.ERROR_NUMBER_FORMAT,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"42rst"
		);
	}


	@Test
	void testJava_Keywords() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			//"_",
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
			//"exports",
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
			//"module",
			"native",
			"new",
			//"non-sealed",
			"null",
			//"open",
			//"opens",
			"package",
			//"permits",
			"private",
			"protected",
			//"provides",
			"public",
			//"record",
			//"requires",
			//"sealed",
			"static",
			"strictfp",
			"super",
			"switch",
			"synchronized",
			"this",
			"throw",
			"throws",
			//"to",
			"transient",
			//"transitive",
			"try",
			//"uses",
			"void",
			"volatile",
			//"with"
			"while"
		);
	}


	@Test
	void testJava_Keywords_exitingMethod() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD_2,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			//"yield"
			"return"
		);
	}


	@Test
	void testJava_MultiLineComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"/* Hello world unterminated",
			"/* Hello world */",
			"/**/"
		);
	}


	@Test
	void testJava_MultiLineComments_fromPreviousLine() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			JSPTokenMaker.INTERNAL_IN_JAVA_MLC,
			"continued from a previous ine and unterminated",
			"continued from a previous line */"
		);
	}


	@Test
	void testJava_MultiLineComments_URL() {

		String[] mlcLiterals = {
			"/* Hello world https://www.google.com */",
		};

		for (String code : mlcLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());
			Assertions.assertEquals("https://www.google.com", token.getLexeme());

			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());
			Assertions.assertEquals(" */", token.getLexeme());

		}

	}


	@Test
	void testJava_OctalLiterals() {

		// Note that octal tokens use the token type for hex literals.

		String code = "01 073 0333333333333 01 073 033333333333 073 073 " +
				"01l 073l 0333333333333l 01l 073l 033333333333l 073l 073l " +
				"01L 073L 0333333333333L 01L 073L 033333333333L 073L 073L " +
				"01_1 07_3 033_3333_333333 01_1 07_3 0333_333_33333 07_3 07_3 " +
				"01_1l 07_3l 0333_33333_3333l 01_1l 07_3l 0333_3333_3333l 07_3l 07_3l " +
				"01_1L 07_3L 0333_33333_3333L 01_1L 07_3L 0333_3333_3333L 07_3L 07_3L";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);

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

	}


	@Test
	void testJava_Operators() {

		String assignmentOperators = "+ - <= ^ ++ < * >= % -- > / != ? >> ! & == : >> ~ | && >>>";
		String nonAssignmentOperators = "= -= *= /= |= &= ^= += %= <<= >>= >>>=";
		String code = assignmentOperators + " " + nonAssignmentOperators;

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION, 0);

		String[] keywords = code.split(" +");
		for (int i = 0; i < keywords.length; i++) {
			Assertions.assertEquals(keywords[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.OPERATOR, token.getType(), "Not an operator: " + token);
			if (i < keywords.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "), "Not a single space: " + token);
			}
			token = token.getNextToken();
		}

	}


	@Test
	void testJava_Separators() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"(",
			")",
			"[",
			"]",
			"{",
			"}"
		);
	}


	@Test
	void testJava_StringLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"\"\"",
			"\"hi\"",
			"\"\\u00fe\"",
			"\"\\\"\""
		);
	}


	@Test
	void testJava_StringLiterals_validEscapeSequences() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"\"\\b\\t\\n\\f\\r\\n\\\"\\'\\\\\""
		);
	}


	@Test
	void testJava_StringLiteral_error() {
		assertAllTokensOfType(TokenTypes.ERROR_STRING_DOUBLE,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			"\"unterminated string",
			"\"string with an invalid \\x escape in it\""
		);
	}


	@Test
	void testJava_WhiteSpace() {
		assertAllTokensOfType(TokenTypes.WHITESPACE,
			JSPTokenMaker.INTERNAL_IN_JAVA_EXPRESSION,
			" ",
			"   ",
			"\t",
			"\t\t",
			"\t  \n",
			"\f"
		);
	}


	@Test
	void testJSP_hiddenComment() {
		assertAllTokensOfType(TokenTypes.MARKUP_COMMENT,
			"<%-- comment 1 --%>",
			"<%-- comment 2 % with % percents --%>",
			"<%-- unterminated comment"
		);
	}


	@Test
	void testJSP_jspDirective_inside_charLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			// Lexer doesn't support char escapes yet!
			//"'string with \\'escaped\\' quotes'",
			"'simple string'"
		);
	}


	@Test
	void testJSP_jspDirective_inside_charLiterals_unclosed() {
		assertAllTokensOfType(TokenTypes.ERROR_CHAR,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			"'unclosed string"
		);
	}


	@Test
	void testJSP_hiddenComment_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.MARKUP_COMMENT,
			JSPTokenMaker.INTERNAL_IN_HIDDEN_COMMENT,
			"continued from prior line --%>",
			"continued and still unterminated"
		);
	}


	@Test
	void testJSP_jspDirective_inside_closingTag() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_DELIMITER,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			"%>"
		);
	}


	@Test
	void testJSP_jspDirective_inside_identifiers() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			"foo",
			"%",
			">"
		);
	}


	@Test
	void testJSP_jspDirective_inside_operators() {
		assertAllTokensOfType(TokenTypes.OPERATOR,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			"="
		);
	}


	@Test
	void testJSP_jspDirective_inside_reservedWords() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			"include",
			"page",
			"taglib"
		);
	}


	@Test
	void testJSP_jspDirective_inside_strings() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			// Lexer doesn't support string escapes yet!
			//"\"string with \\\"escaped\\\" quotes\"",
			"\"simple string\""
		);
	}


	@Test
	void testJSP_jspDirective_inside_strings_unclosed() {
		assertAllTokensOfType(TokenTypes.ERROR_STRING_DOUBLE,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			"\"unclosed string"
		);
	}


	@Test
	void testJSP_jspDirective_inside_whitespace() {
		assertAllTokensOfType(TokenTypes.WHITESPACE,
			JSPTokenMaker.INTERNAL_IN_JSP_DIRECTIVE,
			" ",
			"   ",
			"\t",
			"  \t  "
		);
	}


	@Test
	void testJSP_jspDirective_start() {
		assertAllTokensOfType(TokenTypes.MARKUP_TAG_DELIMITER,
			"<%@"
		);
	}


	@Test
	void testExtra_ScriptTagTerminatesJsEolComment() {

		String code = "// Hello world </script>";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, JS_PREV_TOKEN_TYPE, 0);

		Assertions.assertTrue(token.is(TokenTypes.COMMENT_EOL, "// Hello world "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "</"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "script"));
		token = token.getNextToken();
		Assertions.assertTrue(token.isSingleChar(TokenTypes.MARKUP_TAG_DELIMITER, '>'));
	}


	@Test
	void testExtra_ScriptTagTerminatesJsMLC() {

		String code = "/* Hello world </script>";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, JS_PREV_TOKEN_TYPE, 0);

		Assertions.assertTrue(token.is(TokenTypes.COMMENT_MULTILINE, "/* Hello world "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "</"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_NAME, "script"));
		token = token.getNextToken();
		Assertions.assertTrue(token.isSingleChar(TokenTypes.MARKUP_TAG_DELIMITER, '>'));
	}


	@Test
	void testGetBracketPairs() {
		Assertions.assertEquals("{}()[]", createTokenMaker().getBracketPairs());
	}


	/**
	 * A scriptlet's end tag also ends a line comment before it.
	 */
	@Test
	void testJava_lineCommentEndsAtScriptletEnd() {

		Assertions.assertEquals("0:<% 3:// note  0:%> 0:< 0:b 0:>",
			describeLanguageIndexes(TokenTypes.NULL, "<% // note %><b>"));
		Assertions.assertEquals("1:<% 3:// note  1:%> 1:y",
			describeLanguageIndexes(JS_PREV_TOKEN_TYPE, "<% // note %>y"));
		// Only the "%" next to the ">" is part of the end tag
		Assertions.assertEquals("0:<% 3://% 0:%> 0:y",
			describeLanguageIndexes(TokenTypes.NULL, "<% //%%>y"));

		Token t = createTokenMaker().getTokenList(createSegment("<% // note %>"), TokenTypes.NULL, 0);
		t = t.getNextToken().getNextToken();
		Assertions.assertTrue(t.is(TokenTypes.COMMENT_EOL, "// note "), "Unexpected token: " + t);

		// The next line isn't Java
		Assertions.assertEquals(TokenTypes.NULL, createTokenMaker().getLastTokenTypeOnLine(
			createSegment("<% // note %>"), TokenTypes.NULL));
		Assertions.assertEquals(JS_PREV_TOKEN_TYPE, createTokenMaker().getLastTokenTypeOnLine(
			createSegment("<% // note %>"), JS_PREV_TOKEN_TYPE));
	}


	@Test
	void testJava_lineCommentWithoutScriptletEnd() {
		Assertions.assertEquals("0:<% 3:// 100% of a > b %",
			describeLanguageIndexes(TokenTypes.NULL, "<% // 100% of a > b %"));
	}


	/**
	 * Java has its own language index.  Its delimiters, and whatever follows
	 * it, have that of the surrounding language.
	 */
	@Test
	void testJava_languageIndex() {
		Assertions.assertEquals("0:< 0:p 0:> 0:<% 3:x 0:%> 0:y",
			describeLanguageIndexes(TokenTypes.NULL, "<p><% x %>y"));
		Assertions.assertEquals("0:< 0:p 0:a 0:= 0:\" 0:<%= 3:x 0:%> 0:\" 0:>",
			describeLanguageIndexes(TokenTypes.NULL, "<p a=\"<%= x %>\">"));
		Assertions.assertEquals("1:<%= 3:x 1:%> 1:y",
			describeLanguageIndexes(JS_PREV_TOKEN_TYPE, "<%= x %>y"));
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testJSP_hiddenComment_inTag(String tag) {
		for (String comment : new String[] { "<%-- don't > \" --%>", "<%--x--%>" }) {
			for (String space : new String[] { " ", "" }) { // Also right after the tag's name
				Token token = createTokenMaker().getTokenList(
					createSegment("<" + tag + space + comment + " a>"), TokenTypes.NULL, 0);
				token = token.getNextToken().getNextToken();
				if (!space.isEmpty()) {
					token = token.getNextToken();
				}
				Assertions.assertTrue(token.is(TokenTypes.MARKUP_COMMENT, comment), token.toString());
				token = token.getNextToken().getNextToken();
				Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "a"), token.toString());
				token = token.getNextToken();
				Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, ">"), token.toString());
			}
		}
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testJSP_hiddenComment_inTag_continuedOnNextLine(String tag) {
		int state = createTokenMaker().getLastTokenTypeOnLine(
			createSegment("<" + tag + " <%-- x"), TokenTypes.NULL);
		state = createTokenMaker().getLastTokenTypeOnLine(createSegment("foo"), state);
		Token token = createTokenMaker().getTokenList(createSegment("y --%>a"), state, 0);
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_COMMENT, "y --%>"), token.toString());
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "a"), token.toString());
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testJSP_hiddenComment_inTagAttribute(String tag) {
		for (String quote : new String[] { "\"", "'" }) {

			String line = "<" + tag + " a=" + quote + "1 <%-- it's \" --%> 2" + quote + ">";
			Token token = createTokenMaker().getTokenList(createSegment(line), TokenTypes.NULL, 0);
			for (int i = 0; i < 5; i++) { // Skip to the attribute's value
				token = token.getNextToken();
			}

			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, quote + "1 "), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_COMMENT, "<%-- it's \" --%>"), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, " 2" + quote), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, ">"), token.toString());

			int state = createTokenMaker().getLastTokenTypeOnLine(
				createSegment("<" + tag + " a=" + quote + "<%-- x"), TokenTypes.NULL);
			token = createTokenMaker().getTokenList(createSegment("--%><%--x--%>y" + quote), state, 0);
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_COMMENT, "--%>"), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_COMMENT, "<%--x--%>"), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "y" + quote), token.toString());
		}
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testJSP_expression_inTag(String tag) {
		Assertions.assertEquals("0:< 0:" + tag + " 0:<%= 3:x 0:%> 0:a 0:>",
			describeLanguageIndexes(TokenTypes.NULL, "<" + tag + " <%= x %> a>"));
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testJSP_scriptlet_inTag_noSpaceAfterStart(String tag) {
		Assertions.assertEquals("0:< 0:" + tag + " 0:<% 3:x 0:%> 0:a 0:>",
			describeLanguageIndexes(TokenTypes.NULL, "<" + tag + " <%x %> a>"));
		Assertions.assertEquals("0:< 0:" + tag + " 0:<%! 3:x 0:%> 0:a 0:>",
			describeLanguageIndexes(TokenTypes.NULL, "<" + tag + " <%!x%> a>"));
	}


	@Test
	void testJSP_scriptlet_inTag_aroundAttribute() {
		Assertions.assertEquals(
			"0:< 0:option 0:<% 3:if 3:( 3:x 3:) 3:{ 0:%> 0:selected 0:<% 3:} 0:%> 0:> 0:y",
			describeLanguageIndexes(TokenTypes.NULL, "<option <%if (x) {%>selected<%}%>>y"));
	}


	@Test
	void testJSP_scriptlet_inTag_rightAfterTagName() {
		for (String tag : new String[] { "option", "my-tag" }) {
			Assertions.assertEquals("0:< 0:" + tag + " 0:<% 3:x 0:%> 0:>",
				describeLanguageIndexes(TokenTypes.NULL, "<" + tag + "<%x%>>"));
		}
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testHtml_inTag_lessThanWithoutJava(String tag) {

		Assertions.assertEquals("0:< 0:" + tag + " 0:a<b 0:c 0:< 0:= 0:< 0:< 0:<% 3:x 0:%> 0:>",
			describeLanguageIndexes(TokenTypes.NULL, "<" + tag + " a<b c< = <<<%x%>>"));

		Token token = createTokenMaker().getTokenList(createSegment("<" + tag + " <"), TokenTypes.NULL, 0);
		token = token.getNextToken().getNextToken().getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE, "<"), token.toString());
	}


	@Test
	void testJSP_jspDirective_lessThan() {
		Token token = createTokenMaker().getTokenList(createSegment("<%@ < %>"), TokenTypes.NULL, 0);
		token = token.getNextToken().getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "<"), token.toString());
		token = token.getNextToken().getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "%>"), token.toString());
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testJSP_expression_inTagAttribute(String tag) {
		for (String quote : new String[] { "\"", "'" }) {

			String line = "<" + tag + " a=" + quote + "1 < <%= x %> 2" + quote + ">";
			Token token = createTokenMaker().getTokenList(createSegment(line), TokenTypes.NULL, 0);
			for (int i = 0; i < 5; i++) { // Skip to the attribute's value
				token = token.getNextToken();
			}

			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, quote + "1 < "), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "<%="), token.toString());
			token = token.getNextToken().getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "x"), token.toString());
			Assertions.assertEquals(JSPTokenMaker.LANG_INDEX_JAVA, token.getLanguageIndex());
			token = token.getNextToken().getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "%>"), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, " 2" + quote), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, ">"), token.toString());
		}
	}


	@ParameterizedTest
	@ValueSource(strings = { "p", "script", "style" })
	void testJSP_expression_inTagAttribute_continuedOnNextLine(String tag) {
		for (String quote : new String[] { "\"", "'" }) {
			int state = createTokenMaker().getLastTokenTypeOnLine(
				createSegment("<" + tag + " a=" + quote + "<%= x"), TokenTypes.NULL);
			Token token = createTokenMaker().getTokenList(createSegment("%>y" + quote), state, 0);
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_DELIMITER, "%>"), token.toString());
			token = token.getNextToken();
			Assertions.assertTrue(token.is(TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "y" + quote), token.toString());
		}
	}


	@Test
	void testJava_languageIndex_continuedOnNextLine() {

		String[] openers = { "<% x", "<% /* x", "<% /** x", "<% // x" };
		String[] closers = { "x %>y", "x */ %>y", "x */ %>y", "x %>y" };

		for (int i = 0; i < openers.length; i++) {
			for (int initial : new int[] { TokenTypes.NULL, JS_PREV_TOKEN_TYPE }) {

				int outer = initial == TokenTypes.NULL ? 0 : JSPTokenMaker.LANG_INDEX_JS;
				int state = createTokenMaker().getLastTokenTypeOnLine(createSegment(openers[i]), initial);
				// An intermediate line doesn't lose the outer language
				state = createTokenMaker().getLastTokenTypeOnLine(createSegment("foo"), state);

				String actual = describeLanguageIndexes(state, closers[i]);
				Assertions.assertTrue(actual.startsWith("3:x"), actual);
				Assertions.assertTrue(actual.endsWith(" " + outer + ":%> " + outer + ":y"), actual);
			}
		}
	}


	/**
	 * Returns the language indexes and lexemes of a line's paintable tokens, ignoring
	 * whitespace.
	 */
	private String describeLanguageIndexes(int initialTokenType, String code) {
		StringBuilder sb = new StringBuilder();
		Token t = createTokenMaker().getTokenList(createSegment(code), initialTokenType, 0);
		for (; t != null && t.isPaintable(); t = t.getNextToken()) {
			if (!t.isWhitespace()) {
				sb.append(t.getLanguageIndex()).append(':').append(t.getLexeme()).append(' ');
			}
		}
		return sb.toString().trim();
	}
}
