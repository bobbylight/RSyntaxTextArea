/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.swing.text.Segment;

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
	 * documentation comment.
	 *
	 * @return The token type.
	 */
	protected abstract int getJsDocCommentPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in a JavaScript
	 * multi-line comment.
	 *
	 * @return The token type.
	 */
	protected abstract int getJsMlcPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "CSS char".
	 *
	 * @return The token type.
	 */
	protected abstract int getCssCharPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "CSS multi-line comment".
	 *
	 * @return The token type.
	 */
	protected abstract int getCssMlcPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "CSS string".
	 *
	 * @return The token type.
	 */
	protected abstract int getCssStringPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "JavaScript invalid char".
	 *
	 * @return The token type.
	 */
	protected abstract int getJsInvalidCharPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "JavaScript invalid string".
	 *
	 * @return The token type.
	 */
	protected abstract int getJsInvalidStringPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "JavaScript invalid template literal".
	 *
	 * @return The token type.
	 */
	protected abstract int getJsInvalidTemplateLiteralPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "JavaScript valid char".
	 *
	 * @return The token type.
	 */
	protected abstract int getJsValidCharPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "JavaScript valid string".
	 *
	 * @return The token type.
	 */
	protected abstract int getJsValidStringPrevTokenType();


	/**
	 * Returns the token type a line starts in when it's in the state these
	 * tests call "JavaScript valid template literal".
	 *
	 * @return The token type.
	 */
	protected abstract int getJsValidTemplateLiteralPrevTokenType();


	/**
	 * Returns the lexical state for the top level of a {@code <style>} block.
	 *
	 * @return The lexical state.
	 */
	protected abstract int getCssLexicalState();


	/**
	 * Returns the language index of the CSS in a {@code <style>} block.
	 *
	 * @return The language index.
	 */
	protected abstract int getCssLanguageIndex();


	@Override
	protected Set<Integer> getStatesNotCarriedPastNextLine() {
		// An unclosed "<![CDATA[", "<!DOCTYPE" or "<?...?>" is the line's last
		// token, but the next line doesn't start inside it (multi-line DTDs
		// aren't supported)
		return Set.of(TokenTypes.MARKUP_DTD, TokenTypes.MARKUP_PROCESSING_INSTRUCTION);
	}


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
	void testCss_atRule() {
		assertAllTokensOfType(TokenTypes.REGEX,
			getCssPrevTokenType(),
			"@charset",
			"@import",
			"@namespace",
			"@media",
			"@document",
			"@page",
			"@font-face",
			"@keyframes",
			"@viewport"
		);
	}


	@Test
	void testCss_char_continuedFromPreviousLine() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			getCssCharPrevTokenType(),
			"world'",
			"and \\'he\\' said so'"
		);
	}


	@Test
	void testCss_char_continuedFromPreviousLine_unterminatedOrContinued() {
		assertAllLinesEndInState(TokenTypes.ERROR_CHAR, getCssCharPrevTokenType(), getCssPrevTokenType(),
			"continuation from a prior line"
		);
		assertAllLinesEndInState(TokenTypes.LITERAL_CHAR, getCssCharPrevTokenType(), getCssCharPrevTokenType(),
			"still continued \\"
		);
	}


	@Test
	void testCss_chars() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			getCssPrevTokenType(),
			"'Hello world'",
			"'Hello \\'world\\''"
		);
	}


	@Test
	void testCss_chars_continuedOnNextLine() {
		// A line ending in '\\' continues the string on the next line
		assertAllLinesEndInState(TokenTypes.LITERAL_CHAR, getCssPrevTokenType(), getCssCharPrevTokenType() - getCssLexicalState(),
			"'continued on the next line \\"
		);
	}


	@Test
	void testCss_chars_unterminated() {
		// An unescaped line end ends a CSS string, making it invalid
		assertAllLinesEndInState(TokenTypes.ERROR_CHAR, getCssPrevTokenType(), getCssPrevTokenType(),
			"'Unterminated string"
		);
	}


	@Test
	void testCss_getLineCommentStartAndEnd() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(
			getCssLanguageIndex());
		Assertions.assertEquals("/*", startAndEnd[0]);
		Assertions.assertEquals("*/", startAndEnd[1]);
	}


	@Test
	void testCss_happyPath_simpleSelector() {

		String code = "body { padding: 0; }";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, getCssPrevTokenType(), 0);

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
	void testCss_happyPath_stateContinuesToNextLine_mainState() {
		assertAllLinesEndInState(TokenTypes.NULL, getCssPrevTokenType(), getCssPrevTokenType(), "");
	}


	@Test
	void testCss_happyPath_stateContinuesToNextLine_valueState() {
		assertAllLinesEndInState(TokenTypes.NULL, getCssValuePrevTokenType(), getCssValuePrevTokenType(), "");
	}


	@Test
	void testCss_happyPath_styleEndTagSwitchesState() {
		Segment segment = createSegment("</style>");
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, getCssPrevTokenType(), 0);

		Assertions.assertEquals(TokenTypes.MARKUP_TAG_DELIMITER, token.getType());
		token = token.getNextToken();
		Assertions.assertEquals(TokenTypes.MARKUP_TAG_NAME, token.getType());
		token = token.getNextToken();
		Assertions.assertEquals(TokenTypes.MARKUP_TAG_DELIMITER, token.getType());
	}


	@Test
	void testCss_id() {

		String code = "#mainContent";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, getCssPrevTokenType(), 0);

		Assertions.assertTrue(token.is(TokenTypes.VARIABLE, "#mainContent"));
	}


	@Test
	void testCss_isIdentifierChar() {

		TokenMaker tm = createTokenMaker();
		int langIndex = getCssLanguageIndex();

		for (int ch = 'A'; ch <= 'Z'; ch++) {
			Assertions.assertTrue(tm.isIdentifierChar(langIndex, (char)ch));
			Assertions.assertTrue(tm.isIdentifierChar(langIndex, (char)(ch+('a'-'A'))));
		}
		Assertions.assertTrue(tm.isIdentifierChar(langIndex, '-'));
		Assertions.assertTrue(tm.isIdentifierChar(langIndex, '_'));
		Assertions.assertTrue(tm.isIdentifierChar(langIndex, '.'));

		Assertions.assertFalse(tm.isIdentifierChar(0, '!'));
	}


	@Test
	void testCss_lessLineComment_noLess() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			getCssPrevTokenType(),
			false,
			"//"
		);
	}


	@Test
	void testCss_lessVar_noLess() {
		assertAllTokensOfType(TokenTypes.REGEX,
			getCssPrevTokenType(),
			"@something",
			"@something-else"
		);
	}


	@Test
	void testCss_multiLineComment() {

		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE, getCssPrevTokenType(),
			"/* Hello world */",
			"/* unterminated",
			"/**/"
		);
	}


	@Test
	void testCss_multiLineComment_URL() {

		String[] comments = {
			"/* Hello world file://test.txt */",
			"/* Hello world ftp://ftp.google.com */",
			"/* Hello world https://www.google.com */",
			"/* Hello world https://www.google.com */",
			"/* Hello world www.google.com */"
		};

		for (String comment : comments) {

			Segment segment = createSegment(comment);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getCssPrevTokenType(), 0);

			Assertions.assertFalse(token.isHyperlink());
			Assertions.assertTrue(token.is(TokenTypes.COMMENT_MULTILINE, "/* Hello world "));

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());

			token = token.getNextToken();
			Assertions.assertFalse(token.isHyperlink());
			Assertions.assertTrue(token.is(TokenTypes.COMMENT_MULTILINE, " */"));
		}
	}


	@Test
	void testCss_multiLineComment_continuedFromPreviousLine() {

		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE, getCssMlcPrevTokenType(),
			" world */",
			"still unterminated"
		);
	}


	@Test
	void testCss_operators() {
		assertAllTokensOfType(TokenTypes.OPERATOR,
			getCssPrevTokenType(),
			"+",
			">",
			"~",
			"^",
			"$",
			"|",
			"="
		);
	}


	@Test
	void testCss_propertyBlock_property_multiLineComment() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			getCssPropertyPrevTokenType(),
			"/* Hello world */",
			"/* unterminated",
			"/**/"
		);
	}


	@Test
	void testCss_propertyBlock_property_operators() {
		assertAllTokensOfType(TokenTypes.OPERATOR,
			getCssPropertyPrevTokenType(),
			":"
		);
	}


	@Test
	void testCss_propertyBlock_property_properties() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			getCssPropertyPrevTokenType(),
			"*foo",
			"foo",
			"_",
			"*_",
			"foo9"
		);
	}


	@Test
	void testCss_propertyBlock_property_separators() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			getCssPropertyPrevTokenType(),
			"{",
			"}"
		);
	}


	@Test
	void testCss_propertyBlock_value_charLiteral() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			getCssValuePrevTokenType(),
			"'foobar'"
		);
	}


	@Test
	void testCss_propertyBlock_value_function() {
		assertAllTokensOfType(TokenTypes.FUNCTION,
			getCssValuePrevTokenType(),
			false,
			"func("
		);
	}


	@Test
	void testCss_propertyBlock_value_identifier() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			getCssValuePrevTokenType(),
			"foobar",
			",",
			"."
		);
	}


	@Test
	void testCss_propertyBlock_value_important() {
		assertAllTokensOfType(TokenTypes.PREPROCESSOR,
			getCssValuePrevTokenType(),
			"!important"
		);
	}


	@Test
	void testCss_propertyBlock_value_multiLineComment() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			getCssValuePrevTokenType(),
			"/* Hello world */",
			"/* unterminated",
			"/**/"
		);
	}


	@Test
	void testCss_propertyBlock_value_number() {
		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_DECIMAL_INT,
			getCssValuePrevTokenType(),
			"42",
			"42.",
			"42.3",
			"-42",
			"-42.",
			"-42.3",
			"4pt",
			"4pc",
			"4in",
			"4mm",
			"4cm",
			"4em",
			"4ex",
			"4px",
			"4ms",
			"4s",
			"4%",
			"#0",
			"#0A",
			"#0a",
			"#ff00ff"
		);
	}


	@Test
	void testCss_propertyBlock_value_operators() {
		assertAllTokensOfType(TokenTypes.OPERATOR,
			getCssValuePrevTokenType(),
			";"
		);
	}


	@Test
	void testCss_propertyBlock_value_separators() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			getCssValuePrevTokenType(),
			")",
			"}"
		);
	}


	@Test
	void testCss_propertyBlock_value_string() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			getCssValuePrevTokenType(),
			"\"foobar\""
		);
	}


	@Test
	void testCss_propertyBlock_value_unterminatedStrings() {
		// The rest of the line after an unterminated string is still part of the property value
		assertAllLinesEndInState(TokenTypes.ERROR_STRING_DOUBLE, getCssValuePrevTokenType(), getCssValuePrevTokenType(),
			"\"unterminated"
		);
		assertAllLinesEndInState(TokenTypes.ERROR_CHAR, getCssValuePrevTokenType(), getCssValuePrevTokenType(),
			"'unterminated"
		);
	}


	@Test
	void testCss_propertyValue_function() {

		String code = "background-image: url(\"test.png\");";
		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, getCssPropertyPrevTokenType(), 0);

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
		token = tm.getTokenList(segment, getCssPropertyPrevTokenType(), 0);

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
	void testCss_pseudoClass() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			getCssPrevTokenType(),
			":root",
			":nth-child",
			":nth-last-child",
			":nth-of-type",
			":nth-last-of-type",
			":first-child",
			":last-child",
			":first-of-type",
			":last-of-type",
			":only-child",
			":only-of-type",
			":empty",
			":link",
			":visited",
			":active",
			":hover",
			":focus",
			":target",
			":lang",
			":enabled",
			":disabled",
			":checked",
			"::first-line",
			"::first-letter",
			"::before",
			"::after",
			":not"
		);
	}


	@Test
	void testCss_pseudoClass_unknown() {
		assertAllTokensOfType(TokenTypes.DATA_TYPE,
			getCssPrevTokenType(),
			":"
		);
	}


	@Test
	void testCss_selectors() {
		assertAllTokensOfType(TokenTypes.DATA_TYPE,
			getCssPrevTokenType(),
			"*",
			".",
			".foo",
			".foo-bar",
			"foo",
			"-foo-bar",
			"foo-bar");
	}


	@Test
	void testCss_separators() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			getCssPrevTokenType(),
			";",
			"(",
			")",
			"[",
			"]"
		);
	}


	@Test
	void testCss_string_continuedFromPreviousLine() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			getCssStringPrevTokenType(),
			"world\"",
			"and \\\"he\\\" said so\""
		);
	}


	@Test
	void testCss_string_continuedFromPreviousLine_unterminatedOrContinued() {
		assertAllLinesEndInState(TokenTypes.ERROR_STRING_DOUBLE, getCssStringPrevTokenType(), getCssPrevTokenType(),
			"continuation from a prior line"
		);
		assertAllLinesEndInState(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, getCssStringPrevTokenType(), getCssStringPrevTokenType(),
			"still continued \\"
		);
	}


	@Test
	void testCss_strings() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			getCssPrevTokenType(),
			"\"Hello world\"",
			"\"Hello \\\"world\\\"\""
		);
	}


	@Test
	void testCss_strings_continuedOnNextLine() {
		// A line ending in '\\' continues the string on the next line
		assertAllLinesEndInState(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, getCssPrevTokenType(), getCssStringPrevTokenType() - getCssLexicalState(),
			"\"continued on the next line \\"
		);
	}


	@Test
	void testCss_strings_unterminated() {
		// An unescaped line end ends a CSS string, making it invalid
		assertAllLinesEndInState(TokenTypes.ERROR_STRING_DOUBLE, getCssPrevTokenType(), getCssPrevTokenType(),
			"\"Unterminated string",
			"\"Hello \\\"world\\\""
		);
	}


	@Test
	void testJS_BooleanLiterals() {
		assertAllTokensOfType(TokenTypes.LITERAL_BOOLEAN,
			getJsPrevTokenType(),
			"true",
			"false"
		);
	}


	@Test
	void testJS_CharLiterals_fromPriorLine_invalid() {
		assertAllTokensOfType(TokenTypes.ERROR_CHAR,
			getJsInvalidCharPrevTokenType(),
			"still an invalid char literal",
			"still an invalid char literal even though terminated'"
		);
	}


	@Test
	void testJS_CharLiterals_fromPriorLine_valid() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			getJsValidCharPrevTokenType(),
			"still a valid char literal'"
		);
	}


	@Test
	void testJS_CharLiterals_invalid() {
		assertAllTokensOfType(TokenTypes.ERROR_CHAR,
			getJsPrevTokenType(),
			"'\\xG7'", // Invalid hex/octal escape
			"'foo\\ubar'", "'\\u00fg'", // Invalid Unicode escape
			"'My name is \\ubar and I \\", // Continued onto another line
			"'This is unterminated and " // Unterminated string
		);
	}


	@Test
	void testJS_CharLiterals_valid() {
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR,
			getJsPrevTokenType(),			"'a'", "'\\b'", "'\\t'", "'\\r'", "'\\f'", "'\\n'", "'\\u00fe'",
			"'\\u00FE'", "'\\111'", "'\\222'", "'\\333'",
			"'\\x77'",
			"'\\11'", "'\\22'", "'\\33'",
			"'\\1'",
			"'My name is Robert and I \\" // Continued onto another line
		);
	}


	@Test
	void testJS_DataTypes() {
		assertAllTokensOfType(TokenTypes.DATA_TYPE,
			getJsPrevTokenType(),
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
	void testJS_DocComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_DOCUMENTATION,
			getJsPrevTokenType(),
			"/** Hello world */"
		);
	}


	@Test
	void testJS_DocComments_BlockTags() {

		String[] blockTags = {
			"abstract", "access", "alias", "augments", "author", "borrows",
			"callback", "classdesc", "constant", "constructor", "constructs",
			"copyright", "default", "deprecated", "desc", "enum", "event",
			"example", "exports", "external", "file", "fires", "global",
			"ignore", "inner", "instance", "kind", "lends", "license",
			"link", "member", "memberof", "method", "mixes", "mixin", "module",
			"name", "namespace", "param", "private", "property", "protected",
			"public", "readonly", "requires", "return", "returns", "see", "since",
			"static", "summary", "this", "throws", "todo",
			"type", "typedef", "variation", "version"
		};

		for (String blockTag : blockTags) {
			blockTag = "@" + blockTag;
			Segment segment = createSegment(blockTag);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsDocCommentPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.COMMENT_KEYWORD, token.getType(), "Invalid block tag: " + blockTag);
		}
	}


	@Test
	void testJS_DocComments_InlineTags() {
		assertAllTokensOfType(TokenTypes.COMMENT_KEYWORD,
			getJsDocCommentPrevTokenType(),
			"{@link Foo}",
			"{@linkplain Foo}",
			"{@linkcode Foo}",
			"{@tutorial Foo}"
		);
	}


	@Test
	void testJS_DocComments_Markup() {
		String text = "<code>";
		Segment segment = createSegment(text);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, getJsDocCommentPrevTokenType(), 0);
		// Can sometimes produce empty tokens, if e.g. @foo is first token
		// on a line. We could technically make that better, but it is not
		// the common case
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.COMMENT_MARKUP, "<code>"));
	}


	@Test
	void testJS_DocComments_URL() {
		String[] docCommentLiterals = {
			"/** Hello world https://www.sas.com */",
			"/** Hello world www.sas.com */",
			"/** Hello world ftp://sas.com */",
			"/** Hello world file://test.txt */",
		};

		for (String code : docCommentLiterals) {

			String url = code.substring("/** Hello world ".length()).split(" ")[0];
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());
			Assertions.assertEquals(url, token.getLexeme());

			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.COMMENT_DOCUMENTATION, token.getType());
			Assertions.assertEquals(" */", token.getLexeme());

		}
	}


	@Test
	void testJS_DocComments_codeAfterCommentOnSameLine() {
		assertTokens(getJsPrevTokenType(), "/** foo */ var", getJsPrevTokenType(),
			TokenTypes.COMMENT_DOCUMENTATION, "/** foo */",
			TokenTypes.RESERVED_WORD, "var");
	}


	@Test
	void testJS_DocComments_continuedOnNextLine() {
		assertAllLinesEndInState(TokenTypes.COMMENT_DOCUMENTATION,
			getJsPrevTokenType(), getJsDocCommentPrevTokenType(), "/** foo", "/**");
		assertAllLinesEndInState(TokenTypes.COMMENT_DOCUMENTATION,
			getJsDocCommentPrevTokenType(), getJsDocCommentPrevTokenType(), " * foo", "foo < bar");
		assertAllLinesEndInState(TokenTypes.COMMENT_DOCUMENTATION,
			getJsDocCommentPrevTokenType(), getJsPrevTokenType(), " */", "foo */");
	}


	@Test
	void testJS_DocComments_emptyCommentIsNotDocComment() {
		assertAllLinesEndInState(TokenTypes.COMMENT_MULTILINE,
			getJsPrevTokenType(), getJsPrevTokenType(), "/**/");
	}


	@Test
	void testJS_EolComments() {

		String[] eolCommentLiterals = {
			"// Hello world",
		};

		for (String code : eolCommentLiterals) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());
		}
	}


	@Test
	void testJS_EolComments_URL() {
		String[] eolCommentLiterals = {
			"// Hello world https://www.google.com",
			"// Hello world https://www.google.com extra",
			"// Hello world http://www.google.com",
			"// Hello world www.google.com",
			"// Hello world ftp://google.com",
			"// Hello world file://test.txt",
			"// Hello world https://www.sas.com",
			"// Hello world https://www.sas.com extra",
			"// Hello world www.sas.com",
			"// Hello world ftp://sas.com",
		};

		for (String code : eolCommentLiterals) {

			String url = code.substring("// Hello world ".length()).split(" ")[0];
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_EOL, token.getType());
			Assertions.assertEquals(url, token.getLexeme());

			token = token.getNextToken();
			// Note: The 0-length token at the end of the first example is a
			// minor bug/performance thing
			if (token != null && token.isPaintable() && token.length() > 0) {
				Assertions.assertFalse(token.isHyperlink());
				Assertions.assertTrue(token.is(TokenTypes.COMMENT_EOL, " extra"));
			}

		}
	}


	@Test
	void testJS_FloatingPointLiterals() {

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
		Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);

		String[] numbers = code.split(" +");
		for (int i = 0; i < numbers.length; i++) {
			Assertions.assertEquals(numbers[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_FLOAT, token.getType());
			if (i < numbers.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
			}
			token = token.getNextToken();
		}

		assertNextLineType(getJsPrevTokenType(), code, getJsPrevTokenType());
	}


	@Test
	void testJS_Functions() {
		assertAllTokensOfType(TokenTypes.FUNCTION,
			getJsPrevTokenType(),
			"eval",
			"parseInt",
			"parseFloat",
			"escape",
			"unescape",
			"isNaN",
			"isFinite"
		);
	}


	@Test
	void testJS_HexLiterals() {

		String code = "0x1 0xfe 0x333333333333 0X1 0Xfe 0X33333333333 0xFE 0XFE " +
			"0x1l 0xfel 0x333333333333l 0X1l 0Xfel 0X33333333333l 0xFEl 0XFEl " +
			"0x1L 0xfeL 0x333333333333L 0X1L 0XfeL 0X33333333333L 0xFEL 0XFEL ";

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);

		String[] literals = code.split(" +");
		for (int i = 0; i < literals.length; i++) {
			Assertions.assertEquals(literals[i], token.getLexeme());
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_HEXADECIMAL, token.getType(), "Not a hex number: " + token);
			if (i < literals.length - 1) {
				token = token.getNextToken();
				Assertions.assertTrue(token.isWhitespace(), "Not a whitespace token: " + token);
				Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
			}
			token = token.getNextToken();
		}
	}


	@Test
	void testJS_Identifiers() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			getJsPrevTokenType(),
			"foo",
			"$bar",
			"var1"
		);
	}


	@Test
	void testJS_Identifiers_errors() {
		assertAllTokensOfType(TokenTypes.ERROR_IDENTIFIER,
			getJsPrevTokenType(),
			"\\"
		);
	}


	@Test
	void testJS_Keywords() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			getJsPrevTokenType(),
			"async", "await",
			"break", "case", "catch", "class", "const", "continue",
			"debugger", "default", "delete", "do", "else", "export", "extends", "finally", "for", "function", "if",
			"import", "in", "instanceof", "let", "new", "of", "super", "switch",
			"this", "throw", "try", "typeof", "void", "while", "with", "yield",
			"NaN", "Infinity",
			"let" // As of 1.7, which is our default version
		);

		assertAllTokensOfType(TokenTypes.RESERVED_WORD_2,
			getJsPrevTokenType(),
			"return"
		);
	}


	@Test
	void testJS_MultiLineComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			getJsPrevTokenType(),
			"/* Hello world */",
			"/* Hello world unterminated",
			"/**/"
		);
	}


	@Test
	void testJS_MultiLineComments_URL() {
		String[] mlcLiterals = {
			"/* Hello world file://test.txt */",
			"/* Hello world ftp://ftp.google.com */",
			"/* Hello world https://www.google.com */",
			"/* Hello world https://www.google.com */",
			"/* Hello world www.google.com */"
		};

		for (String code : mlcLiterals) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();

			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());

			token = token.getNextToken();
			Assertions.assertTrue(token.isHyperlink());
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());

			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.COMMENT_MULTILINE, token.getType());
			Assertions.assertEquals(" */", token.getLexeme());

		}
	}


	@Test
	void testJS_MultiLineComments_fromPreviousLine() {
		assertAllTokensOfType(TokenTypes.COMMENT_MULTILINE,
			getJsMlcPrevTokenType(),
			" this is continued from a prior line */",
			" this is also continued, but not terminated"
		);
	}


	@Test
	void testJS_Numbers() {

		String[] ints = {
			"0", "42", /*"-7",*/
			"0l", "42l",
			"0L", "42L",
		};

		for (String code : ints) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, token.getType());
		}

		String[] floats = {
			"1e17", "3.14159", "5.7e-8", "2f", "2d",
		};

		for (String code : floats) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_FLOAT, token.getType());
		}

		String[] hex = {
			"0x1f", "0X1f", "0x1F", "0X1F",
		};

		for (String code : hex) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.LITERAL_NUMBER_HEXADECIMAL, token.getType());
		}

		String[] errors = {
			"42foo", "1e17foo", "0x1ffoo",
		};

		for (String code : errors) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.ERROR_NUMBER_FORMAT, token.getType());
		}
	}


	@Test
	void testJS_Identifiers_private() {
		assertJavaScriptPrivateIdentifiers(getJsPrevTokenType());
	}


	@Test
	void testJS_regex_flags() {
		assertJavaScriptRegexFlags(getJsPrevTokenType());
	}


	@Test
	void testJS_Numbers_modernFormats() {
		assertModernJavaScriptNumbers(getJsPrevTokenType());
	}


	@Test
	void testJS_Operators() {

		String assignmentOperators = "+ - <= ^ ++ < * >= % -- > / != ? >> << ! & | == : >> ~ && || >>>";
		String nonAssignmentOperators = "= -= *= /= |= &= ^= += %= <<= >>= >>>=";
		String code = assignmentOperators + " " + nonAssignmentOperators;

		Segment segment = createSegment(code);
		TokenMaker tm = createTokenMaker();
		Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);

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

		assertNextLineType(getJsPrevTokenType(), code, getJsPrevTokenType());
	}


	@Test
	void testJS_Separators() {
		assertAllTokensOfType(TokenTypes.SEPARATOR,
			getJsPrevTokenType(),
			"(",
			")",
			"[",
			"]",
			"{",
			"}"
		);
	}


	@Test
	void testJS_Separators_renderedAsIdentifiers() {
		assertAllTokensOfType(TokenTypes.IDENTIFIER,
			getJsPrevTokenType(),
			";",
			",",
			"."
		);
	}


	@Test
	void testJS_StringLiteralsFromPreviousLine_invalid() {
		assertAllTokensOfType(TokenTypes.ERROR_STRING_DOUBLE,
			getJsInvalidStringPrevTokenType(),
			"this is the rest of the string\"",
			"the rest of the string but still unterminated"
		);
	}


	@Test
	void testJS_StringLiteralsFromPreviousLine_valid() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE,
			getJsValidStringPrevTokenType(),
			"this is the rest of the string\""
		);
	}


	@Test
	void testJS_StringLiterals_invalid() {

		String[] stringLiterals = {
			"\"\\xG7\"", // Invalid hex/octal escape
			"\"foo\\ubar\"", "\"\\u00fg\"", // Invalid Unicode escape
			"\"My name is \\ubar and I \\", // Continued onto another line
			"\"This is unterminated and ", // Unterminated string
		};

		for (String code : stringLiterals) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.ERROR_STRING_DOUBLE, token.getType(), "Not an ERROR_STRING_DOUBLE: " + token);
		}
	}


	@Test
	void testJS_StringLiterals_valid() {

		String[] stringLiterals = {
			"\"\"", "\"hi\"", "\"\\x77\"", "\"\\u00fe\"", "\"\\\"\"",
			"\"My name is Robert and I \\", // String continued on another line
		};

		for (String code : stringLiterals) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, token.getType());
		}
	}


	@Test
	void testJS_TemplateLiterals_invalid() {
		assertAllTokensOfType(TokenTypes.ERROR_STRING_DOUBLE,
			getJsPrevTokenType(),
			"`\\xG7`", // Invalid hex/octal escape
			"`foo\\ubar`", "`\\u00fg`", // Invalid Unicode escape
			"`My name is \\ubar and I ", // Continued onto another line
			"`My name is \\ubar and I \\" // Continued onto another line, with superfluous '\'
		);
	}


	@Test
	void testJS_TemplateLiterals_invalid_continuedFromPriorLine() {
		assertAllTokensOfType(TokenTypes.ERROR_STRING_DOUBLE,
			getJsInvalidTemplateLiteralPrevTokenType(),
			"this is still an invalid template literal`");
	}


	@Test
	void testJS_TemplateLiterals_unclosedExpression() {

		String code = "`Hello ${unclosedName";
		Segment seg = createSegment(code);
		TokenMaker tm = createTokenMaker();

		Token token = tm.getTokenList(seg, getJsPrevTokenType(), 0);
		Assertions.assertTrue(token.is(TokenTypes.LITERAL_BACKQUOTE, "`Hello "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.VARIABLE, "${unclosedName"));
	}


	@Test
	void testJS_TemplateLiterals_valid_continuedFromPriorLine() {

		String[] templateLiterals = {
			"and my name is ${name}`"
		};

		for (String code : templateLiterals) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsValidTemplateLiteralPrevTokenType(),
				0);
			Assertions.assertEquals(TokenTypes.LITERAL_BACKQUOTE, token.getType());
			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.VARIABLE, token.getType());
			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.LITERAL_BACKQUOTE, token.getType());
		}
	}


	@Test
	void testJS_TemplateLiterals_valid_noInterpolatedExpression() {
		assertAllTokensOfType(TokenTypes.LITERAL_BACKQUOTE,
			getJsPrevTokenType(),
			"``", "`hi`", "`\\x77`", "`\\u00fe`", "`\\\"`",
			"`My name is Robert and I", // String continued on another line
			"`My name is Robert and I \\" // String continued on another line
		);
	}


	@Test
	void testJS_TemplateLiterals_valid_withInterpolatedExpression() {

		// Strings with tokens:  template, interpolated expression, template
		String[] templateLiterals = {
			"`My name is ${name}`",
			"`My name is ${'\"' + name + '\"'}`",
			"`Embedded example: ${2 + ${!!func()}}, wow",
		};

		for (String code : templateLiterals) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.LITERAL_BACKQUOTE, token.getType());
			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.VARIABLE, token.getType());
			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.LITERAL_BACKQUOTE, token.getType());
		}
	}


	@Test
	void testJS_Whitespace() {

		String[] whitespace = {
			" ", "\t", "\f", "   \t   ",
		};

		for (String code : whitespace) {
			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, getJsPrevTokenType(), 0);
			Assertions.assertEquals(TokenTypes.WHITESPACE, token.getType());
		}
	}


	@Test
	void testJS_regex() {
		assertAllTokensOfType(TokenTypes.REGEX,
			getJsPrevTokenType(),
			"/foobar/",
			"/foobar/gim",
			"/foo\\/bar\\/bas/g"
		);
	}


	@Test
	void testJS_regex_followingCertainOperators() {
		assertAllSecondTokensAreRegexes(
			getJsPrevTokenType(),
			"=/foo/",
			"(/foo/",
			",/foo/",
			"?/foo/",
			":/foo/",
			"[/foo/",
			"!/foo/",
			"&/foo/",
			"=/foo/",
			"==/foo/",
			"!=/foo/",
			"<<=/foo/",
			">>=/foo/"
		);
	}


	@Test
	void testJS_regex_notWhenFollowingCertainTokens() {
		assertAllSecondTokensAreNotRegexes(
			getJsPrevTokenType(),
			"^/foo/",
			">>/foo/",
			"<</foo/",
			"--/foo/",
			"4/foo/"
		);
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
	void testMarkup_js_endScriptTagInDocComment() {
		// A tag that isn't closed doesn't hide the end tag
		for (String comment : new String[] { "/** foo ", "/** @param ", "/** <b " }) {
			assertEndOfLine(getJsPrevTokenType(), comment + "</script>",
				TokenTypes.MARKUP_TAG_DELIMITER, ">", TokenTypes.NULL);
		}
	}


	/**
	 * The end tag after a comment is HTML, and the comment before it is JavaScript.
	 */
	@Test
	void testMarkup_js_endScriptTagInComment_languageIndexes() {
		for (String comment : new String[] { "/* foo ", "/** foo " }) {
			Token t = createTokenMaker().getTokenList(
				createSegment(comment + "</script><b>"), getJsPrevTokenType(), 0);
			Assertions.assertEquals(comment, t.getLexeme());
			Assertions.assertEquals(1, t.getLanguageIndex(), "Not JavaScript: " + t);
			for (t = t.getNextToken(); t != null && t.isPaintable(); t = t.getNextToken()) {
				Assertions.assertEquals(0, t.getLanguageIndex(), "Not HTML: " + t);
			}
		}
	}


	/**
	 * Browsers end a script at the first end tag, even if it's in a string.
	 */
	@Test
	void testMarkup_js_endScriptTagInString() {
		Object[][] strings = {
			{ "\"foo ", TokenTypes.ERROR_STRING_DOUBLE },
			{ "\"foo \\", TokenTypes.ERROR_STRING_DOUBLE }, // The '\' doesn't escape the tag
			{ "\"foo \\\\", TokenTypes.ERROR_STRING_DOUBLE },
			{ "'foo ", TokenTypes.ERROR_CHAR },
			{ "'foo \\", TokenTypes.ERROR_CHAR },
			{ "`foo ", TokenTypes.ERROR_STRING_DOUBLE },
			{ "`foo \\", TokenTypes.ERROR_STRING_DOUBLE },
		};
		for (Object[] string : strings) {
			for (String name : new String[] { "script", "SCRIPT" }) {
				assertTokens(getJsPrevTokenType(), string[0] + "</" + name + ">\";", TokenTypes.NULL,
					string[1], string[0],
					TokenTypes.MARKUP_TAG_DELIMITER, "</",
					TokenTypes.MARKUP_TAG_NAME, name,
					TokenTypes.MARKUP_TAG_DELIMITER, ">",
					TokenTypes.IDENTIFIER, "\";");
			}
		}
	}


	@Test
	void testMarkup_js_endScriptTagInTemplateLiteralExpression() {
		assertTokens(getJsPrevTokenType(), "`foo ${a < b</script>", TokenTypes.NULL,
			TokenTypes.LITERAL_BACKQUOTE, "`foo ",
			TokenTypes.VARIABLE, "${a < b",
			TokenTypes.MARKUP_TAG_DELIMITER, "</",
			TokenTypes.MARKUP_TAG_NAME, "script",
			TokenTypes.MARKUP_TAG_DELIMITER, ">");
		assertTokens(getJsPrevTokenType(), "`${a}</script>", TokenTypes.NULL,
			TokenTypes.LITERAL_BACKQUOTE, "`",
			TokenTypes.VARIABLE, "${a}",
			TokenTypes.MARKUP_TAG_DELIMITER, "</",
			TokenTypes.MARKUP_TAG_NAME, "script",
			TokenTypes.MARKUP_TAG_DELIMITER, ">");
	}


	@Test
	void testMarkup_js_endScriptTagEscapedInString() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, getJsPrevTokenType(),
			"\"<\\/script>\"", "\"</b> </scripts>\"");
		assertAllTokensOfType(TokenTypes.LITERAL_CHAR, getJsPrevTokenType(), "'<\\/script>'");
		assertAllTokensOfType(TokenTypes.LITERAL_BACKQUOTE, getJsPrevTokenType(), "`<\\/script> </b>`");
	}


	/**
	 * There isn't an empty token before the end tag.
	 */
	@Test
	void testMarkup_js_endScriptTagStartsLine() {
		int[] prevTokenTypes = {
			getJsMlcPrevTokenType(), getJsDocCommentPrevTokenType(),
			getJsValidStringPrevTokenType(), getJsInvalidStringPrevTokenType(),
			getJsValidCharPrevTokenType(), getJsInvalidCharPrevTokenType(),
			getJsValidTemplateLiteralPrevTokenType(), getJsInvalidTemplateLiteralPrevTokenType(),
			createTokenMaker().getLastTokenTypeOnLine(createSegment("`${a"), getJsPrevTokenType()),
		};
		for (int prevTokenType : prevTokenTypes) {
			assertTokens(prevTokenType, "</script>", TokenTypes.NULL,
				TokenTypes.MARKUP_TAG_DELIMITER, "</",
				TokenTypes.MARKUP_TAG_NAME, "script",
				TokenTypes.MARKUP_TAG_DELIMITER, ">");
			Token first = createTokenMaker().getTokenList(createSegment("</script>"), prevTokenType, 0);
			Assertions.assertEquals("</", first.getLexeme());
		}
	}


	/**
	 * Browsers end CSS at the first end tag, even if it's in a string or comment.
	 */
	@Test
	void testCss_endStyleTagInStringOrComment() {
		Object[][] openers = {
			{ "\"foo ", TokenTypes.ERROR_STRING_DOUBLE },
			{ "\"foo \\", TokenTypes.ERROR_STRING_DOUBLE }, // The '\' doesn't escape the tag
			{ "'foo ", TokenTypes.ERROR_CHAR },
			{ "'foo \\", TokenTypes.ERROR_CHAR },
			{ "/* foo ", TokenTypes.COMMENT_MULTILINE },
		};
		for (Object[] opener : openers) {
			for (int prevTokenType : new int[] { getCssPrevTokenType(), getCssValuePrevTokenType() }) {
				assertTokens(prevTokenType, opener[0] + "</style>\";", TokenTypes.NULL,
					opener[1], opener[0],
					TokenTypes.MARKUP_TAG_DELIMITER, "</",
					TokenTypes.MARKUP_TAG_NAME, "style",
					TokenTypes.MARKUP_TAG_DELIMITER, ">",
					TokenTypes.IDENTIFIER, "\";");
			}
		}
	}


	@Test
	void testCss_endStyleTagStartsLine() {
		for (String opener : new String[] { "\"foo \\", "'foo \\", "/* foo" }) {
			int prevTokenType = createTokenMaker().getLastTokenTypeOnLine(
				createSegment(opener), getCssValuePrevTokenType());
			assertTokens(prevTokenType, "</style>", TokenTypes.NULL,
				TokenTypes.MARKUP_TAG_DELIMITER, "</",
				TokenTypes.MARKUP_TAG_NAME, "style",
				TokenTypes.MARKUP_TAG_DELIMITER, ">");
			Token first = createTokenMaker().getTokenList(createSegment("</style>"), prevTokenType, 0);
			Assertions.assertEquals("</", first.getLexeme());
		}
	}


	@Test
	void testCss_endStyleTagEscapedInString() {
		assertAllTokensOfType(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE, getCssValuePrevTokenType(),
			"\"<\\/style>\"", "\"</b> </styles>\"");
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
