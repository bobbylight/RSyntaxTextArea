/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.util.ArrayList;
import java.util.List;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenMaker;
import org.fife.ui.rsyntaxtextarea.TokenTypes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Tests shared by the {@code TokenMaker}s for HTML and the languages that
 * embed it (PHP, JSP and Handlebars).  Each of their {@code .flex} specs has
 * its own copy of the rules for HTML, and for the JavaScript and CSS embedded
 * in it, so these tests run against all of them.
 *
 * @author Robert Futrell
 * @version 1.0
 */
abstract class AbstractMarkupTokenMakerTest extends AbstractJFlexTokenMakerTest {


	/**
	 * Returns the token type a line starts in when it's in a
	 * {@code <style>} block, outside of any rule.
	 *
	 * @return The token type.
	 */
	protected abstract int getCssPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in a CSS rule's
	 * block, outside of a property's value.
	 *
	 * @return The token type.
	 */
	protected abstract int getCssPropertyPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in a CSS property's
	 * value.
	 *
	 * @return The token type.
	 */
	protected abstract int getCssValuePrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in an HTML tag.
	 *
	 * @return The token type.
	 */
	protected abstract int getHtmlInTagPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in a
	 * {@code <script>} block.
	 *
	 * @return The token type.
	 */
	protected abstract int getJsPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in a JavaScript
	 * multi-line comment.
	 *
	 * @return The token type.
	 */
	protected abstract int getJsMlcPrevTokenType();


	/**
	 * Verifies a line's visible tokens (paintable, non-empty and not
	 * whitespace), and the token type the next line starts in.
	 *
	 * @param initialTokenType The token type the line starts in.
	 * @param line The line of code.
	 * @param expectedNextLineType The token type the next line should start in.
	 * @param typesAndLexemes The expected tokens, as alternating token types
	 *        and lexemes.
	 */
	private void assertTokens(int initialTokenType, String line, int expectedNextLineType,
							  Object... typesAndLexemes) {

		List<String> expected = new ArrayList<>();
		for (int i = 0; i < typesAndLexemes.length; i += 2) {
			expected.add(typesAndLexemes[i] + ":" + typesAndLexemes[i + 1]);
		}

		TokenMaker tm = createTokenMaker();
		List<String> actual = new ArrayList<>();
		for (Token t = tm.getTokenList(createSegment(line), initialTokenType, 0);
				t != null && t.isPaintable(); t = t.getNextToken()) {
			if (!t.isWhitespace() && t.length() > 0) {
				actual.add(t.getType() + ":" + t.getLexeme());
			}
		}
		Assertions.assertEquals(expected, actual, "Unexpected tokens for: " + line);

		int nextLineType = createTokenMaker().getLastTokenTypeOnLine(createSegment(line), initialTokenType);
		Assertions.assertEquals(expectedNextLineType, nextLineType, "Unexpected next-line token type for: " + line);
	}


	@Test
	void testMarkup_css_lineEndsInMainState() {
		assertEndOfLine(getCssPrevTokenType(), "a",
			TokenTypes.DATA_TYPE, "a", getCssPrevTokenType());
	}


	@Test
	void testMarkup_css_lineEndsInPropertyState() {
		assertEndOfLine(getCssPropertyPrevTokenType(), "color",
			TokenTypes.RESERVED_WORD, "color", getCssPropertyPrevTokenType());
	}


	@Test
	void testMarkup_css_lineEndsInValueState() {
		assertEndOfLine(getCssValuePrevTokenType(), "red",
			TokenTypes.IDENTIFIER, "red", getCssValuePrevTokenType());
	}


	@Test
	void testMarkup_css_unrecognizedCharsInPropertyAndValue() {
		assertAllLinesEndInState(TokenTypes.IDENTIFIER, getCssPropertyPrevTokenType(), getCssPropertyPrevTokenType(),
			"^"
		);
		assertAllLinesEndInState(TokenTypes.IDENTIFIER, getCssValuePrevTokenType(), getCssValuePrevTokenType(),
			"^"
		);
	}


	@Test
	void testMarkup_html_commentWithUrl() {
		assertTokens(TokenTypes.NULL, "<!-- see http://example.com -->", TokenTypes.NULL,
			TokenTypes.MARKUP_COMMENT, "<!-- see ",
			TokenTypes.MARKUP_COMMENT, "http://example.com",
			TokenTypes.MARKUP_COMMENT, " -->");
	}


	@Test
	void testMarkup_html_commentUnterminated() {
		assertEndOfLine(TokenTypes.NULL, "<!-- unterminated",
			TokenTypes.MARKUP_COMMENT, "<!-- unterminated", TokenTypes.MARKUP_COMMENT);
	}


	@Test
	void testMarkup_html_lessThanWithoutTagName() {
		assertTokens(TokenTypes.NULL, "a < b", getHtmlInTagPrevTokenType(),
			TokenTypes.IDENTIFIER, "a",
			TokenTypes.MARKUP_TAG_DELIMITER, "<",
			TokenTypes.MARKUP_TAG_ATTRIBUTE, "b");
		assertTokens(TokenTypes.NULL, "a </ b", getHtmlInTagPrevTokenType(),
			TokenTypes.IDENTIFIER, "a",
			TokenTypes.MARKUP_TAG_DELIMITER, "</",
			TokenTypes.MARKUP_TAG_ATTRIBUTE, "b");
	}


	@Test
	void testMarkup_html_slashInTag() {
		assertTokens(TokenTypes.NULL, "<a / href=\"x\">", TokenTypes.NULL,
			TokenTypes.MARKUP_TAG_DELIMITER, "<",
			TokenTypes.MARKUP_TAG_NAME, "a",
			TokenTypes.MARKUP_TAG_DELIMITER, "/",
			TokenTypes.MARKUP_TAG_ATTRIBUTE, "href",
			TokenTypes.OPERATOR, "=",
			TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "\"x\"",
			TokenTypes.MARKUP_TAG_DELIMITER, ">");
	}


	@Test
	void testMarkup_html_selfClosingStyleAndScriptTags() {
		// These don't start a block of CSS or JavaScript
		for (String tagName : new String[] { "style", "script" }) {
			assertTokens(TokenTypes.NULL, "<" + tagName + "/>", TokenTypes.NULL,
				TokenTypes.MARKUP_TAG_DELIMITER, "<",
				TokenTypes.MARKUP_TAG_NAME, tagName,
				TokenTypes.MARKUP_TAG_DELIMITER, "/>");
		}
	}


	@Test
	void testMarkup_html_styleTagWithAttributes() {
		assertTokens(TokenTypes.NULL, "<style type=\"text/css\">", getCssPrevTokenType(),
			TokenTypes.MARKUP_TAG_DELIMITER, "<",
			TokenTypes.MARKUP_TAG_NAME, "style",
			TokenTypes.MARKUP_TAG_ATTRIBUTE, "type",
			TokenTypes.OPERATOR, "=",
			TokenTypes.MARKUP_TAG_ATTRIBUTE_VALUE, "\"text/css\"",
			TokenTypes.MARKUP_TAG_DELIMITER, ">");
	}


	@Test
	void testMarkup_js_endScriptTag() {
		assertTokens(getJsPrevTokenType(), "foo()</script>", TokenTypes.NULL,
			TokenTypes.IDENTIFIER, "foo",
			TokenTypes.SEPARATOR, "(",
			TokenTypes.SEPARATOR, ")",
			TokenTypes.MARKUP_TAG_DELIMITER, "</",
			TokenTypes.MARKUP_TAG_NAME, "script",
			TokenTypes.MARKUP_TAG_DELIMITER, ">");
	}


	@Test
	void testMarkup_js_endScriptTagInEolComment() {
		assertTokens(getJsPrevTokenType(), "// comment</script>", TokenTypes.NULL,
			TokenTypes.COMMENT_EOL, "// comment",
			TokenTypes.MARKUP_TAG_DELIMITER, "</",
			TokenTypes.MARKUP_TAG_NAME, "script",
			TokenTypes.MARKUP_TAG_DELIMITER, ">");
	}


	@Test
	void testMarkup_js_endScriptTagInMultiLineComment() {
		assertTokens(getJsMlcPrevTokenType(), "comment</script>", TokenTypes.NULL,
			TokenTypes.COMMENT_MULTILINE, "comment",
			TokenTypes.MARKUP_TAG_DELIMITER, "</",
			TokenTypes.MARKUP_TAG_NAME, "script",
			TokenTypes.MARKUP_TAG_DELIMITER, ">");
	}


	@Test
	void testMarkup_js_eachKeyword() {
		String origVersion = JavaScriptTokenMaker.getJavaScriptVersion();
		try {
			// "for each" was added in JavaScript 1.6
			JavaScriptTokenMaker.setJavaScriptVersion("1.6");
			assertAllTokensOfType(TokenTypes.RESERVED_WORD, getJsPrevTokenType(), "each");
			JavaScriptTokenMaker.setJavaScriptVersion("1.5");
			assertAllTokensOfType(TokenTypes.IDENTIFIER, getJsPrevTokenType(), "each");
		} finally {
			JavaScriptTokenMaker.setJavaScriptVersion(origVersion);
		}
	}


	@Test
	void testMarkup_js_templateLiteralWithMultipleExpressions() {
		assertTokens(getJsPrevTokenType(), "`${a}${b}`", getJsPrevTokenType(),
			TokenTypes.LITERAL_BACKQUOTE, "`",
			TokenTypes.VARIABLE, "${a}",
			TokenTypes.VARIABLE, "${b}",
			TokenTypes.LITERAL_BACKQUOTE, "`");
	}


	@Test
	void testMarkup_js_templateLiteralExpressionContinuesAcrossLines() {
		assertTemplateLiteralExpressionsContinueAcrossLines(getJsPrevTokenType());
	}
}
