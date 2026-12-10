/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link TokenImpl} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class TokenImplTest {


	@Test
	void testEndsWith_charAt_happyPath() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertNotEquals('a', token.charAt(0));
		Assertions.assertEquals('f', token.charAt(0));
		Assertions.assertEquals('o', token.charAt(1));
		Assertions.assertEquals('r', token.charAt(2));
	}


	@Test
	void testEndsWith_char_happyPath() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.endsWith('a'));
		Assertions.assertTrue(token.endsWith('r'));
	}


	@Test
	void testEndsWith_char_nullToken() {
		Assertions.assertFalse(new TokenImpl().endsWith('a'));
	}


	@Test
	void testEndsWith_charArray_happyPath() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.endsWith("xxx".toCharArray()));
		Assertions.assertFalse(token.endsWith("afor".toCharArray()));

		Assertions.assertTrue(token.endsWith("r".toCharArray()));
		Assertions.assertTrue(token.endsWith("or".toCharArray()));
		Assertions.assertTrue(token.endsWith("for".toCharArray()));
	}


	@Test
	void testEndsWith_charArray_null() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.endsWith(null));
	}


	@Test
	void testEndsWith_charArray_emptyArray() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertTrue(token.endsWith("".toCharArray()));
	}


	/**
	 * Creates a linked list of tokens of the specified types.
	 *
	 * @param types The token types.
	 * @return The first token in the list.
	 */
	private static TokenImpl createTokenList(int... types) {
		char[] ch = "abcdefghij".toCharArray();
		TokenImpl first = null;
		TokenImpl prev = null;
		for (int i = 0; i < types.length; i++) {
			TokenImpl t = new TokenImpl(ch, i, i, i, types[i], 0);
			if (prev == null) {
				first = t;
			}
			else {
				prev.setNextToken(t);
			}
			prev = t;
		}
		return first;
	}


	@Test
	void testGetLastPaintableToken_singleToken() {
		TokenImpl token = createTokenList(TokenTypes.IDENTIFIER);
		Assertions.assertSame(token, token.getLastPaintableToken());
	}


	@Test
	void testGetLastPaintableToken_allPaintable() {
		TokenImpl token = createTokenList(TokenTypes.RESERVED_WORD,
			TokenTypes.WHITESPACE, TokenTypes.IDENTIFIER);
		Token expected = token.getNextToken().getNextToken();
		Assertions.assertSame(expected, token.getLastPaintableToken());
	}


	@Test
	void testGetLastPaintableToken_endsWithNullToken() {
		TokenImpl token = createTokenList(TokenTypes.RESERVED_WORD,
			TokenTypes.IDENTIFIER, TokenTypes.NULL);
		Token expected = token.getNextToken();
		Assertions.assertSame(expected, token.getLastPaintableToken());
	}


	@Test
	void testGetLastPaintableToken_firstTokenNotPaintable() {
		TokenImpl token = createTokenList(TokenTypes.NULL);
		Assertions.assertNull(token.getLastPaintableToken());
	}


	@Test
	void testGetHTMLRepresentation_fallsBackToTextAreaFont() {

		RSyntaxTextArea textArea = new RSyntaxTextArea();
		textArea.setForeground(new Color(0xfcfcfc));

		// Ensure identifier tokens have no theme FG so the fallback is used
		Style style = textArea.getSyntaxScheme().getStyle(
			TokenTypes.IDENTIFIER);
		style.foreground = null;

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		// Don't bother checking font and other styles since it may be host-specific
		String actual = token.getHTMLRepresentation(textArea);
		Assertions.assertTrue(actual.contains("color=\"#fcfcfc\""));

	}


	@Test
	void testGetHTMLRepresentation_happyPath() {

		RSyntaxTextArea textArea = new RSyntaxTextArea();

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		// Don't bother checking font and other styles since it may be host-specific
		String actual = token.getHTMLRepresentation(textArea);
		Assertions.assertTrue(actual.startsWith("<font"));
		Assertions.assertTrue(actual.endsWith(">for</font>"));

	}


	@Test
	void testGetHTMLRepresentation_problemChars() {

		RSyntaxTextArea textArea = new RSyntaxTextArea();

		char[] ch = " &\t<>'\"/".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, ch.length - 1, 0, TokenTypes.IDENTIFIER, 0);

		// Don't bother checking font and other styles since it may be host-specific
		String actual = token.getHTMLRepresentation(textArea);
		Assertions.assertTrue(actual.startsWith("<font"));
		Assertions.assertTrue(actual.endsWith("> &amp;&#09;&lt;&gt;&#39;&#34;&#47;</font>"));

	}


	@Test
	void testIs_1arg_charArray_differentLengths() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is("while".toCharArray()));
	}


	@Test
	void testIs_1arg_charArray_sameLengthsButDifferent() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is("foo".toCharArray()));
	}


	@Test
	void testIs_1arg_charArray_same() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertTrue(token.is("for".toCharArray()));
	}


	@Test
	void testIs_2arg_charArray_differentLengths() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is(TokenTypes.IDENTIFIER, "while".toCharArray()));
	}


	@Test
	void testIs_2arg_charArray_sameLengthsButDifferent() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is(TokenTypes.IDENTIFIER, "foo".toCharArray()));
	}


	@Test
	void testIs_2arg_charArray_sameLexemeButDifferentType() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is(TokenTypes.RESERVED_WORD, "for".toCharArray()));
	}


	@Test
	void testIs_2arg_charArray_same() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertTrue(token.is(token.getType(), "for".toCharArray()));
	}


	@Test
	void testIs_2arg_string_differentLengths() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is(TokenTypes.IDENTIFIER, "while"));
	}


	@Test
	void testIs_2arg_string_sameLengthsButDifferent() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is(TokenTypes.IDENTIFIER, "foo"));
	}


	@Test
	void testIs_2arg_string_sameLexemeButDifferentType() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertFalse(token.is(TokenTypes.RESERVED_WORD, "for"));
	}


	@Test
	void testIs_2arg_string_same() {

		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.IDENTIFIER, 0);

		Assertions.assertTrue(token.is(token.getType(), "for"));
	}


	@Test
	void testIsComment_true() {

		char[] ch = "for".toCharArray();

		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.COMMENT_EOL, 0);
		Assertions.assertTrue(token.isComment());

		token = new TokenImpl(ch, 0, 2, 0, TokenTypes.COMMENT_MULTILINE, 0);
		Assertions.assertTrue(token.isComment());

		token = new TokenImpl(ch, 0, 2, 0, TokenTypes.COMMENT_DOCUMENTATION, 0);
		Assertions.assertTrue(token.isComment());

		token = new TokenImpl(ch, 0, 2, 0, TokenTypes.COMMENT_KEYWORD, 0);
		Assertions.assertTrue(token.isComment());

		token = new TokenImpl(ch, 0, 2, 0, TokenTypes.COMMENT_MARKUP, 0);
		Assertions.assertTrue(token.isComment());

		token = new TokenImpl(ch, 0, 2, 0, TokenTypes.MARKUP_COMMENT, 0);
		Assertions.assertTrue(token.isComment());
	}


	@Test
	void testIsComment_false() {
		char[] ch = "for".toCharArray();
		TokenImpl token = new TokenImpl(ch, 0, 2, 0, TokenTypes.RESERVED_WORD, 0);
		Assertions.assertFalse(token.isComment());
	}

	@Test
	void testMakeStartAt_nonZeroArrayAndDocumentOffsets() {
		TokenImpl token = new TokenImpl("xyyieldz".toCharArray(), 2, 6,
			100, TokenTypes.IDENTIFIER, 0);
		Assertions.assertThrows(IllegalArgumentException.class, () -> token.makeStartAt(99));
		Assertions.assertThrows(IllegalArgumentException.class, () -> token.makeStartAt(105));
		token.makeStartAt(102);
		Assertions.assertEquals("eld", token.getLexeme());
		Assertions.assertEquals(102, token.getOffset());
		Assertions.assertEquals(105, token.getEndOffset());
		Assertions.assertEquals(4, token.documentToToken(102));
		Assertions.assertEquals(102, token.tokenToDocument(4));
	}


	@Test
	void testMoveOffset_boundaries() {
		TokenImpl token = new TokenImpl("yield".toCharArray(), 0, 4,
			100, TokenTypes.IDENTIFIER, 0);
		Assertions.assertThrows(IllegalArgumentException.class, () -> token.moveOffset(-1));
		Assertions.assertThrows(IllegalArgumentException.class, () -> token.moveOffset(6));
		token.moveOffset(0);
		Assertions.assertEquals("yield", token.getLexeme());
		token.moveOffset(2);
		Assertions.assertEquals("eld", token.getLexeme());
		token.moveOffset(3);
		Assertions.assertEquals(0, token.length());
		Assertions.assertEquals(105, token.getOffset());
	}


	@Test
	void testEqualsAndHashCode_tokenMetadata() {
		TokenImpl token = new TokenImpl("yield".toCharArray(), 0, 4,
			100, TokenTypes.IDENTIFIER, 0);
		TokenImpl copy = new TokenImpl(token);
		Assertions.assertEquals(token, token);
		Assertions.assertNotEquals(token, "yield");
		Assertions.assertEquals(token, copy);
		Assertions.assertEquals(token.hashCode(), copy.hashCode());
		copy.setHyperlink(true);
		Assertions.assertNotEquals(token, copy);
		copy.setHyperlink(false);
		copy.setLanguageIndex(1);
		Assertions.assertNotEquals(token, copy);
		copy.setLanguageIndex(0);
		copy.setType(TokenTypes.RESERVED_WORD);
		Assertions.assertNotEquals(token, copy);
		copy.setType(TokenTypes.IDENTIFIER);
		copy.setOffset(101);
		Assertions.assertNotEquals(token, copy);
		Assertions.assertEquals(new TokenImpl(), new TokenImpl());
		Assertions.assertEquals(new TokenImpl().hashCode(), new TokenImpl().hashCode());
	}


	@Test
	void testGetLastNonCommentNonWhitespaceToken() {
		TokenImpl first = createTokenList(TokenTypes.IDENTIFIER, TokenTypes.RESERVED_WORD,
			TokenTypes.WHITESPACE, TokenTypes.COMMENT_DOCUMENTATION, TokenTypes.COMMENT_EOL,
			TokenTypes.COMMENT_MULTILINE, TokenTypes.COMMENT_KEYWORD, TokenTypes.COMMENT_MARKUP,
			TokenTypes.NULL);
		Assertions.assertSame(first.getNextToken(), first.getLastNonCommentNonWhitespaceToken());
		Assertions.assertNull(first.getNextToken().getNextToken().getLastNonCommentNonWhitespaceToken());
		Assertions.assertNull(new TokenImpl().getLastNonCommentNonWhitespaceToken());
	}


	@Test
	void testStartsWith_nonZeroArrayOffset() {
		TokenImpl token = new TokenImpl("xyyieldz".toCharArray(), 2, 6,
			100, TokenTypes.IDENTIFIER, 0);
		Assertions.assertTrue(token.startsWith("yi".toCharArray()));
		Assertions.assertTrue(token.startsWith("yield".toCharArray()));
		Assertions.assertFalse(token.startsWith("ya".toCharArray()));
		Assertions.assertFalse(token.startsWith("yields".toCharArray()));
		Assertions.assertTrue(token.startsWith(new char[0]));
	}
}
