/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.time.Duration;
import javax.swing.text.TabExpander;

import org.fife.util.SwingUtils;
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



	@Test
	void testGetListOffset_xBeforeStart() {
		RSyntaxTextArea textArea = createListOffsetTextArea("foo bar", Font.MONOSPACED);
		Token token = getTokenListForLine(textArea, 0);
		Assertions.assertEquals(0, token.getListOffset(textArea, createTabExpander(textArea), 10, 5));
		Assertions.assertEquals(0, token.getListOffset(textArea, createTabExpander(textArea), 10, 10));
	}


	@Test
	void testGetListOffset_xPastEnd() {
		RSyntaxTextArea textArea = createListOffsetTextArea("foo\tbar", Font.MONOSPACED);
		Token token = getTokenListForLine(textArea, 0);
		Assertions.assertEquals(7, token.getListOffset(textArea, createTabExpander(textArea), 0, 10_000));
	}


	@Test
	void testGetListOffset_roundsToNearestCharBoundary() {
		RSyntaxTextArea textArea = createListOffsetTextArea("abc", Font.MONOSPACED);
		Token token = getTokenListForLine(textArea, 0);
		TabExpander e = createTabExpander(textArea);
		float charWidth = SwingUtils.charWidth(textArea.getFontMetricsForToken(token), 'a');

		Assertions.assertEquals(1, token.getListOffset(textArea, e, 0, charWidth * 1.4f));
		Assertions.assertEquals(2, token.getListOffset(textArea, e, 0, charWidth * 1.6f));
	}


	@Test
	void testGetListOffset_matchesCharByCharMeasurement() {

		String text = "\tpublic static void main(String[] args) {\n" +
			"\t\tint x = 5;\t// comment\twith\t\ttabs\n" +
			"\t\tlog(\"héllo wörld 日本語 \" + x);\n" +
			"}";

		for (String fontName : new String[] { Font.MONOSPACED, Font.SANS_SERIF, Font.SERIF }) {
			RSyntaxTextArea textArea = createListOffsetTextArea(text, fontName);
			TabExpander e = createTabExpander(textArea);
			for (int line = 0; line < textArea.getLineCount(); line++) {
				Token token = getTokenListForLine(textArea, line);
				for (float x = 0; x < 800; x += 0.5f) {
					Assertions.assertEquals(getListOffsetCharByChar(token, textArea, e, 0, x),
						token.getListOffset(textArea, e, 0, x),
						"Font " + fontName + ", line " + line + ", x " + x);
				}
			}
		}
	}


	@Test
	void testGetListOffset_nonZeroStartX() {

		RSyntaxTextArea textArea = createListOffsetTextArea("int x = 5;\t// comment", Font.SANS_SERIF);
		TabExpander e = createTabExpander(textArea);
		Token token = getTokenListForLine(textArea, 0);

		for (float x = 0; x < 400; x += 0.5f) {
			Assertions.assertEquals(getListOffsetCharByChar(token, textArea, e, 17, x),
				token.getListOffset(textArea, e, 17, x), "x " + x);
		}
	}


	@Test
	void testGetListOffset_prefixGetsNarrower_returnsFirstCharSpanningX() {

		// Widths of a 6-char word's prefixes, where adding the 3rd char makes
		// the prefix narrower, as contextual shaping can.  The text must be
		// complex (Arabic here): SwingUtils sums cached char widths for chars
		// below U+0300 instead of calling getStringBounds() for a whole run
		String text = "بتثجحخ";
		float[] prefixWidths = { 0, 10, 20, 15, 30, 40, 50 };
		Font font = new Font(Font.MONOSPACED, Font.PLAIN, 12) {
			@Override
			public Rectangle2D getStringBounds(char[] chars, int beginIndex, int limit,
					FontRenderContext frc) {
				return new Rectangle2D.Float(0, 0, prefixWidths[limit - beginIndex], 10);
			}
		};
		FontMetrics fm = new FontMetrics(font) {
		};
		RSyntaxTextArea textArea = new RSyntaxTextArea() {
			@Override
			public FontMetrics getFontMetricsForToken(Token token) {
				return fm;
			}
		};
		TabExpander e = createTabExpander(textArea);
		TokenImpl token = new TokenImpl(text.toCharArray(), 0, 5, 0, TokenTypes.IDENTIFIER, 0);

		// x = 17 is in both the 2nd char (10-20) and the 4th (15-30).  A
		// binary search alone lands on the 4th
		Assertions.assertEquals(2, token.getListOffset(textArea, e, 0, 17));

		for (float x = 0; x < 60; x += 0.5f) {
			Assertions.assertEquals(getListOffsetCharByChar(token, textArea, e, 0, x),
				token.getListOffset(textArea, e, 0, x), "x " + x);
		}
	}


	@Test
	void testGetListOffset_longTokenIsFast() {

		// A single 300,000-char token took minutes to search char by char (#523)
		int length = 300_000;
		StringBuilder sb = new StringBuilder(length + 2).append('\'');
		while (sb.length() <= length) {
			sb.append("114.1016958 38.1374169, ");
		}
		sb.setLength(length);
		sb.append('\'');
		RSyntaxTextArea textArea = createListOffsetTextArea(sb.toString(), Font.MONOSPACED);
		textArea.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_SQL);
		Token token = getTokenListForLine(textArea, 0);
		Assertions.assertEquals(length + 1, token.length());

		FontMetrics fm = textArea.getFontMetricsForToken(token);
		float x = SwingUtils.charsWidth(fm, token.getTextArray(), token.getTextOffset(), length - 10) + 1;
		int offset = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(10),
			() -> token.getListOffset(textArea, createTabExpander(textArea), 0, x));
		Assertions.assertEquals(length - 10, offset);
	}


	private static RSyntaxTextArea createListOffsetTextArea(String text, String fontName) {
		RSyntaxTextArea textArea = new RSyntaxTextArea(text);
		textArea.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_JAVA);
		textArea.setFont(new Font(fontName, Font.PLAIN, 13));
		return textArea;
	}


	private static TabExpander createTabExpander(RSyntaxTextArea textArea) {
		float tabWidth = 4 * SwingUtils.charWidth(textArea.getFontMetrics(textArea.getFont()), ' ');
		return (x, tabOffset) -> (float)(Math.floor(x / tabWidth) + 1) * tabWidth;
	}


	private static Token getTokenListForLine(RSyntaxTextArea textArea, int line) {
		return ((RSyntaxDocument)textArea.getDocument()).getTokenListForLine(line);
	}


	/**
	 * The char-by-char implementation of {@code getListOffset()} used before
	 * #523, for comparison.
	 */
	private static int getListOffsetCharByChar(Token tokenList, RSyntaxTextArea textArea,
			TabExpander e, float x0, float x) {

		if (x0 >= x) {
			return tokenList.getOffset();
		}

		float currX;
		float nextX = x0;
		float stableX = x0;
		int last = tokenList.getOffset();

		for (Token token = tokenList; token != null && token.isPaintable(); token = token.getNextToken()) {
			FontMetrics fm = textArea.getFontMetricsForToken(token);
			char[] text = token.getTextArray();
			int start = token.getTextOffset();
			int end = start + token.length();
			for (int i = start; i < end; i++) {
				currX = nextX;
				if (text[i] == '\t') {
					nextX = e.nextTabStop(nextX, 0);
					stableX = nextX;
					start = i + 1;
				}
				else {
					nextX = stableX + SwingUtils.charsWidth(fm, text, start, i - start + 1);
				}
				if (x >= currX && x < nextX) {
					return last + i - token.getTextOffset() + ((x - currX) < (nextX - x) ? 0 : 1);
				}
			}
			stableX = nextX;
			last += token.length();
		}

		return last;
	}
}
