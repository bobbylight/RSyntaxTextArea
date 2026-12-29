/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Utility methods for unit tests for <code>TokenMaker</code> implementations.
 *
 * @author Robert Futrell
 * @version 1.0
 */
abstract class AbstractTokenMakerTest {


	/**
	 * Verifies that the second token in an array of token lists is always a regex.
	 *
	 * @param codes The array of token lists.
	 */
	protected void assertAllSecondTokensAreRegexes(String... codes) {
		assertAllSecondTokensAreRegexes(TokenTypes.NULL, codes);
	}


	/**
	 * Verifies that the second token in an array of token lists is always a regex.
	 *
	 * @param initialTokenType The initial token tpe of the line.
	 * @param codes The array of token lists.
	 */
	protected void assertAllSecondTokensAreRegexes(int initialTokenType, String... codes) {
		for (String code : codes) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, initialTokenType, 0);

			// Skip the first token
			token = token.getNextToken();
			Assertions.assertEquals(TokenTypes.REGEX, token.getType(), "not a regex: " +
				token + " (code snippet: \"" + code + "\"");
		}
	}


	/**
	 * Verifies that the second token in an array of token lists is always NOT a regex.
	 *
	 * @param codes The array of token lists.
	 */
	protected void assertAllSecondTokensAreNotRegexes(String... codes) {
		assertAllSecondTokensAreNotRegexes(TokenTypes.NULL, codes);
	}


	/**
	 * Verifies that the second token in an array of token lists is always NOT a regex.
	 *
	 * @param initialTokenType The initial token tpe of the line.
	 * @param codes The array of token lists.
	 */
	protected void assertAllSecondTokensAreNotRegexes(int initialTokenType, String... codes) {
		for (String code : codes) {

			Segment segment = createSegment(code);
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(segment, initialTokenType, 0);

			// Skip the first token
			token = token.getNextToken();
			Assertions.assertNotEquals(TokenTypes.REGEX, token.getType(), "is a regex: " +
				token + " (code snippet: \"" + code + "\"");
		}
	}


	/**
	 * Verifies that all tokens in an array have a specific token type.
	 *
	 * @param expectedType The expected token type.
	 * @param tokens The tokens.
	 */
	protected void assertAllTokensOfType(int expectedType, String... tokens) {
		assertAllTokensOfType(expectedType, TokenTypes.NULL, tokens);
	}


	/**
	 * Verifies that all tokens in an array have a specific token type.
	 *
	 * @param expectedType The expected token type.
	 * @param initialTokenType The initial token type.
	 * @param tokens The tokens.
	 */
	protected void assertAllTokensOfType(int expectedType, int initialTokenType,
										 String... tokens) {
		assertAllTokensOfType(expectedType, initialTokenType, true, tokens);
	}


	/**
	 * Verifies that all tokens in an array have a specific token type.
	 *
	 * @param expectedType The expected token type.
	 * @param initialTokenType The initial token type.
	 * @param verifyNoMoreImportantTokens If {@code true}, each value in {@code tokens}
	 *        must be a single token, with the next token in the list somehow
	 *        denoting the end of the line.  If this is {@code false}, we verify the
	 *        type of the first token returned from each value in {@code tokens}
	 *        but ignore the rest.  This is useful e.g. when a token's type depends
	 *        on context provided by subsequent functions, such as "func" in
	 *        "{@code func(}" being identified as a function.
	 * @param tokens The tokens.
	 */
	protected void assertAllTokensOfType(int expectedType, int initialTokenType,
										 boolean verifyNoMoreImportantTokens,
										 String... tokens) {

		for (String token : tokens) {

			Segment segment = createSegment(token);
			TokenMaker tm = createTokenMaker();
			Token t = tm.getTokenList(segment, initialTokenType, 0);

			Assertions.assertEquals(expectedType, t.getType(),
				"Token has unexpected type: orig=" + token + ", actual=" + t);
			// The assertion below doesn't work as some tests have trailing '\n' chars
			//Assertions.assertEquals(token, t.getLexeme(),
			//	"Token has unexpected lexeme: expected='" + token + "', actual=" + t);

			// The token array passed to this method is supposed to be single tokens.
			// The next token should denote it's the end of a line, and what the next
			// line's "start" token type should be.  There are 3 ways this information
			// can be encoded, unfortunately:
			if (verifyNoMoreImportantTokens) {
				// 1. No next token at all (e.g. last type is string literal, to continue to next line)
				Assertions.assertTrue(t.getNextToken() == null ||
						// 2. The next token is some special "end-of-line" internal/non-paintable token type
						!t.getNextToken().isPaintable() ||
						// 3. The next token is a token type to continue, e.g. string or MLC
						t.getNextToken().length() == 0,
					"Next token does not denote end-of-line! lexeme: " + t.getLexeme() + ", next: " + t.getNextToken());
			}
		}

	}


	/**
	 * Verifies that each line is a single token of a specific type, and that
	 * the line ends in a specific state.  This is like
	 * {@link #assertAllTokensOfType(int, int, String...)}, but also verifies
	 * the token type the next line will start in, so it catches a construct
	 * that should continue onto the next line (or should not) but doesn't.
	 *
	 * @param expectedType The expected type of each line's only paintable
	 *        token, or {@link TokenTypes#NULL} if the line should have no
	 *        paintable tokens (e.g. an empty line that only carries the
	 *        previous line's state forward).
	 * @param initialTokenType The token type each line starts in, i.e. the
	 *        last token type of the previous line.
	 * @param expectedNextLineType The expected value of
	 *        {@link TokenMaker#getLastTokenTypeOnLine(Segment, int)}, i.e.
	 *        the token type the next line will start in.
	 * @param lines The lines of code, with no trailing newlines (as
	 *        {@code RSyntaxDocument} passes lines to token makers).
	 * @see #assertEndOfLine(int, String, int, String, int)
	 */
	protected void assertAllLinesEndInState(int expectedType, int initialTokenType,
											int expectedNextLineType, String... lines) {

		for (String line : lines) {

			Token t = createTokenMaker().getTokenList(createSegment(line), initialTokenType, 0);

			if (expectedType == TokenTypes.NULL) {
				Assertions.assertFalse(t.isPaintable(),
					"Expected no paintable tokens for: " + line + ", found: " + t);
			}
			else {
				Assertions.assertEquals(expectedType, t.getType(),
					"Unexpected token type for: " + line + ", token: " + t);
				Assertions.assertSame(t, t.getLastPaintableToken(),
					"Expected a single paintable token for: " + line);
			}

			assertNextLineType(initialTokenType, line, expectedNextLineType);
		}
	}


	/**
	 * Verifies how a line ending in the middle of a construct (an unterminated
	 * string, comment, etc.) is tokenized.  Unlike
	 * {@link #assertAllLinesEndInState(int, int, int, String...)}, the line
	 * may contain multiple tokens, and the last one's lexeme is verified.
	 *
	 * @param initialTokenType The token type the line starts in, i.e. the
	 *        last token type of the previous line.
	 * @param code The line of code, with no trailing newline (as
	 *        {@code RSyntaxDocument} passes lines to token makers).
	 * @param expectedLastType The expected type of the last paintable token.
	 * @param expectedLastLexeme The expected lexeme of the last paintable token.
	 * @param expectedNextLineType The expected value of
	 *        {@link TokenMaker#getLastTokenTypeOnLine(Segment, int)}, i.e.
	 *        the token type the next line will start in.
	 */
	protected void assertEndOfLine(int initialTokenType, String code,
								   int expectedLastType, String expectedLastLexeme,
								   int expectedNextLineType) {

		TokenMaker tm = createTokenMaker();
		Token t = tm.getTokenList(createSegment(code), initialTokenType, 0);
		Token last = t.getLastPaintableToken();
		Assertions.assertNotNull(last, "No paintable tokens for: " + code);
		Assertions.assertEquals(expectedLastType, last.getType(),
			"Unexpected last token type for: " + code + ", last token: " + last);
		Assertions.assertEquals(expectedLastLexeme, last.getLexeme(),
			"Unexpected last token lexeme for: " + code);

		assertNextLineType(initialTokenType, code, expectedNextLineType);
	}


	/**
	 * Verifies the token type the line after a line of code starts in, i.e.
	 * the value of {@link TokenMaker#getLastTokenTypeOnLine(Segment, int)}
	 * that {@code RSyntaxDocument} stores for the line.
	 *
	 * @param initialTokenType The token type the line starts in.
	 * @param code The line of code, with no trailing newline.
	 * @param expectedNextLineType The token type the next line should start in.
	 */
	protected void assertNextLineType(int initialTokenType, String code, int expectedNextLineType) {
		int nextLineType = createTokenMaker().getLastTokenTypeOnLine(
			createSegment(code), initialTokenType);
		Assertions.assertEquals(expectedNextLineType, nextLineType,
			"Unexpected next-line token type for: " + code);
	}


	/**
	 * Creates a <code>Segment</code> from a <code>String</code>.
	 *
	 * @param code The string representing some code.
	 * @return The code, as a <code>Segment</code>.
	 */
	protected Segment createSegment(String code) {
		return new Segment(code.toCharArray(), 0, code.length());
	}


	/**
	 * Returns a new instance of the <code>TokenMaker</code> to test.
	 *
	 * @return The <code>TokenMaker</code> to test.
	 */
	protected abstract TokenMaker createTokenMaker();


	/**
	 * Verifies whether curly braces denote code blocks for the default language of
	 * this token maker. The default implementation checks for {@code false};
	 * subclasses should override appropriately.
	 */
	@Test
	protected void testCommon_getCurlyBracesDenoteCodeBlocks() {
		TokenMaker tm = createTokenMaker();
		Assertions.assertFalse(tm.getCurlyBracesDenoteCodeBlocks(0));
	}


	/**
	 * Verifies whether the line comment delimiters returned by this token maker are
	 * correct for the primary language.
	 */
	public abstract void testCommon_GetLineCommentStartAndEnd();


	/**
	 * Verifies whether the {@code getMarkOccurrencesOfTokenType()} method
	 * functions properly.
	 */
	@Test
	public void testCommon_getMarkOccurrencesOfTokenType() {
		TokenMaker tm = createTokenMaker();
		for (int i = 0; i < TokenTypes.DEFAULT_NUM_TOKEN_TYPES; i++) {
			boolean expected = i == TokenTypes.IDENTIFIER;
			Assertions.assertEquals(expected, tm.getMarkOccurrencesOfTokenType(i));
		}
	}


	/**
	 * Verifies whether the line comment delimiters returned by this token maker are
	 * correct for the primary language.
	 */
	@Test
	void testCommon_GetOccurrenceMarker() {
		TokenMaker tm = createTokenMaker();
		Assertions.assertNotNull(tm.getOccurrenceMarker());
	}


	/**
	 * Verifies the {@code getShouldIndentNextLineAfter()} method.
	 */
	@Test
	protected void testCommon_getShouldIndentNextLineAfter() {

		// NOTE: This is a pretty sorry test, but it's hard to test "no token implies indent the next
		// line," which is the default behavior.
		TokenMaker tm = createTokenMaker();
		for (int tokenType = 0; tokenType < TokenTypes.DEFAULT_NUM_TOKEN_TYPES; tokenType++) {
			Token token = new TokenImpl("{".toCharArray(), 0, 0, 0, tokenType, 0);
			Assertions.assertFalse(tm.getShouldIndentNextLineAfter(token));
		}
	}


	/**
	 * Helper method for {@link #testCommon_getShouldIndentNextLineAfter()} to verify that indentation of
	 * the next line is done after curly braces and open parens for a specific language index.
	 *
	 * @param languageIndex The language index to check.
	 */
	protected void testCommonHelper_getShouldIndentNextLineAfterCurliesAndParensForLanguageIndex(int languageIndex) {
		TokenMaker tm = createTokenMaker();
		Token[] indentAfter = {
			new TokenImpl("{".toCharArray(), 0, 0, 0, TokenTypes.SEPARATOR, languageIndex),
			new TokenImpl("(".toCharArray(), 0, 0, 0, TokenTypes.SEPARATOR, languageIndex),
		};
		for (Token token : indentAfter) {
			Assertions.assertTrue(tm.getShouldIndentNextLineAfter(token));
		}
	}


	/**
	 * Verifies that {@code getTokenList()} ignores trailing newlines and
	 * carriage returns, i.e. a line gets the same tokens with or without them.
	 */
	@Test
	void testCommon_getTokenList_trailingNewlinesIgnored() {
		String[] lines = { "", "foo", "foo bar", "\"foo", "/* foo", "<foo" };
		for (String line : lines) {
			String expected = describeTokens(line);
			for (String end : new String[] { "\n", "\n\n", "\r", "\r\n" }) {
				Assertions.assertEquals(expected, describeTokens(line + end), "Line: " + line);
			}
		}
	}


	/**
	 * Verifies that the characters Unicode treats as line terminators, other
	 * than a newline, are tokenized like any others.  Swing documents only
	 * split lines on newlines, so these can be anywhere in a line (see #842).
	 */
	@Test
	void testCommon_getTokenList_lineTerminatorsInsideLine() {

		// Carriage return, vertical tab, form feed, next line, line separator, paragraph separator
		char[] terminators = { 0x0d, 0x0b, 0x0c, 0x85, 0x2028, 0x2029 };
		String[] starts = {
			"", " ", "foo", "1", "\"", "'", "`", "\\", "// ", "# ", "/* ", "/** ", "{", "$",
			"<", "<a ", "<a href=\"", "<a href='", "<!-- ", "<![CDATA[", "<script>", "<script> \"", "<script> `${",
			"<style>", "<style> a {", "<style> a { color:", "<?php ", "<?php \"", "<% ", "<% /* ", "{{",
		};

		for (String start : starts) {
			int nextLineState = createTokenMaker().getLastTokenTypeOnLine(createSegment(start), TokenTypes.NULL);
			for (char terminator : terminators) {
				String end = "" + terminator + terminator + "bar " + terminator + " bar";
				// After the start of a construct, and on the line after it
				assertTokensCoverLine(start + end, TokenTypes.NULL);
				assertTokensCoverLine(end, nextLineState);
			}
		}
	}


	/**
	 * Verifies that a line is tokenized without errors, and that its tokens
	 * contain all of its text.
	 */
	private void assertTokensCoverLine(String line, int initialTokenType) {
		String context = "Initial token type: " + initialTokenType + ", line: " +
			line.chars().mapToObj(ch -> ch >= ' ' && ch < 0x7f ? String.valueOf((char)ch) :
				String.format("<%04x>", ch)).collect(Collectors.joining());
		StringBuilder text = new StringBuilder();
		Assertions.assertDoesNotThrow(() -> {
			Token t = createTokenMaker().getTokenList(createSegment(line), initialTokenType, 0);
			for (; t != null && t.isPaintable(); t = t.getNextToken()) {
				text.append(t.getLexeme());
			}
		}, context);
		Assertions.assertEquals(line, text.toString(), context);
	}


	/**
	 * Verifies that no token splits a character outside the Basic
	 * Multilingual Plane, such as an emoji, which Java stores as a pair of
	 * {@code char}s.  Each half on its own isn't a valid character, so a
	 * split pair would render as two replacement glyphs.
	 */
	@Test
	void testCommon_getTokenList_supplementaryCharactersNotSplit() {

		String emoji = "😀"; // U+1F600, "grinning face"
		String[] lines = {
			emoji, "x " + emoji + " y", emoji + emoji, "a" + emoji + "b",
			"\"" + emoji + "\"", "'" + emoji + "'",
			"// " + emoji, "# " + emoji, "/* " + emoji + " */",
			"<" + emoji + ">", "<!-- " + emoji + " -->",
		};

		for (String line : lines) {
			TokenMaker tm = createTokenMaker();
			Token token = tm.getTokenList(createSegment(line), TokenTypes.NULL, 0);
			StringBuilder text = new StringBuilder();
			for (; token != null && token.isPaintable(); token = token.getNextToken()) {
				String lexeme = token.getLexeme();
				if (!lexeme.isEmpty()) {
					Assertions.assertFalse(Character.isLowSurrogate(lexeme.charAt(0)),
						"Token starts with the second half of a pair: " + token + ", line: " + line);
					Assertions.assertFalse(Character.isHighSurrogate(lexeme.charAt(lexeme.length() - 1)),
						"Token ends with the first half of a pair: " + token + ", line: " + line);
				}
				text.append(lexeme);
			}
			Assertions.assertEquals(line, text.toString());
		}
	}


	/**
	 * Returns the states a line can end in that don't carry past the next
	 * line.  Either the next line continues them but they end with it, such as
	 * a string ending in a backslash, or the next line doesn't start in them
	 * at all.  The default implementation returns an empty set.
	 *
	 * @return The states.
	 * @see #testCommon_getTokenList_continuesEveryEndState()
	 */
	protected Set<Integer> getStatesNotCarriedPastNextLine() {
		return Collections.emptySet();
	}


	/**
	 * Verifies that each state a line can end in, such as inside a multi-line
	 * comment or string, carries over to the next line.  This finds the states
	 * by tokenizing lines that open the multi-line constructs of many
	 * languages, then checks that a line starting in each one:
	 * <ul>
	 *   <li>is tokenized without errors, and its tokens cover the whole line;</li>
	 *   <li>stays in that state, if the line is plain words that can't end it.
	 *       This is skipped for the states
	 *       {@link #getStatesNotCarriedPastNextLine()} returns.</li>
	 * </ul>
	 */
	@Test
	void testCommon_getTokenList_continuesEveryEndState() {

		String[] openers = {
			"/*", "/**", "\"", "'", "`", "\"\"\"", "'''", "\"\"\"x", "s = '''", "x = \"", "x = '",
			"x = \"abc\\", "x = `a ${", "@\"", "$\"", "f\"", "r\"", "r#\"", "q{", "%{", "[[", "--[[", "#|", "{-", "(*", "(* x", "{",
			"// comment \\", "#define X \\", "key=value\\", "=begin", "<<EOF", "<<-EOF",
			"<a", "<a href=\"", "<a href='", "<!--", "<![CDATA[", "<!DOCTYPE x", "<?xml ",
			"<script>", "<style>", "<style> a {", "<style> a { color:", "<?php /*", "<?php \"", "<% /*", "<%--",
		};

		// Each state a line can end in, and a line that ends in it
		Map<Integer, String> endStates = new TreeMap<>();
		for (String opener : openers) {
			int state = createTokenMaker().getLastTokenTypeOnLine(createSegment(opener), TokenTypes.NULL);
			if (state != TokenTypes.NULL) {
				endStates.putIfAbsent(state, opener);
			}
		}

		Set<Integer> notCarried = getStatesNotCarriedPastNextLine();
		List<String> notStaying = new ArrayList<>();
		for (Map.Entry<Integer, String> entry : endStates.entrySet()) {
			int state = entry.getKey();
			String context = "State " + state + ", after the line: " + entry.getValue();

			for (String line : new String[] { "foo bar", "foo */ \" ' ` ]] |# -} *) } --> ?> %> bar" }) {
				TokenMaker tm = createTokenMaker();
				StringBuilder text = new StringBuilder();
				for (Token t = tm.getTokenList(createSegment(line), state, 0); t != null && t.isPaintable();
						t = t.getNextToken()) {
					text.append(t.getLexeme());
				}
				Assertions.assertEquals(line, text.toString(), context);
			}

			int stateAfter = createTokenMaker().getLastTokenTypeOnLine(createSegment("foo bar"), state);
			if (stateAfter != state && !notCarried.contains(state)) {
				notStaying.add(context + " (\"foo bar\" ends in state " + stateAfter + ")");
			}
		}
		Assertions.assertTrue(notStaying.isEmpty(),
			"A line of plain words doesn't stay in these states: " + notStaying);
	}


	/**
	 * Verifies that the tokens returned for a line don't depend on lines
	 * tokenized earlier by the same instance (see #770).
	 */
	@Test
	void testCommon_getTokenList_noStateLeftOverFromEarlierLines() {
		String expected = describeAllTokens(createTokenMaker(), "");
		TokenMaker tm = createTokenMaker();
		tm.getTokenList(createSegment("publicStaticVoid http://example.com \"foo\" 'c' 42"), TokenTypes.NULL, 0);
		Assertions.assertEquals(expected, describeAllTokens(tm, ""));
	}


	/**
	 * Returns a description of every token in a line, including the
	 * non-paintable ones that end it.
	 */
	private String describeAllTokens(TokenMaker tm, String line) {
		StringBuilder sb = new StringBuilder();
		for (Token t = tm.getTokenList(createSegment(line), TokenTypes.NULL, 0); t != null; t = t.getNextToken()) {
			sb.append(t.getType()).append(':').append(t.getOffset()).append(':').append(t.length())
				.append(':').append(t.isHyperlink()).append(' ');
		}
		return sb.toString();
	}


	/**
	 * Verifies that the names of private class members in JavaScript are
	 * highlighted as identifiers (see #874).  For token makers that highlight
	 * JavaScript.
	 *
	 * @param jsTokenType The token type a line starts in when in JavaScript
	 *        code.
	 */
	protected void assertJavaScriptPrivateIdentifiers(int jsTokenType) {

		assertAllTokensOfType(TokenTypes.IDENTIFIER, jsTokenType,
			"#count", "#_count", "#$count", "#c1",
			// Not a keyword when private
			"#class");

		assertAllTokensOfType(TokenTypes.ERROR_IDENTIFIER, jsTokenType,
			"#", "#1", "##count", "#count#");

		assertEndOfLine(jsTokenType, "this.#count", TokenTypes.IDENTIFIER, "#count", jsTokenType);
	}


	/**
	 * Verifies that each of JavaScript's regular expression flags is highlighted
	 * as part of the regular expression (see #874).  For token makers that
	 * highlight JavaScript.
	 *
	 * @param jsTokenType The token type a line starts in when in JavaScript
	 *        code.
	 */
	protected void assertJavaScriptRegexFlags(int jsTokenType) {
		assertAllTokensOfType(TokenTypes.REGEX, jsTokenType,
			"/foo/d", "/foo/g", "/foo/i", "/foo/m", "/foo/s", "/foo/u", "/foo/v", "/foo/y",
			"/foo/dgimsuy");
		assertEndOfLine(jsTokenType, "/foo/x", TokenTypes.IDENTIFIER, "x", jsTokenType);
	}


	/**
	 * Verifies that JavaScript's modern number formats are highlighted as
	 * numbers, and invalid ones as errors (see #868).  For token makers that
	 * highlight JavaScript.
	 *
	 * @param jsTokenType The token type a line starts in when in JavaScript
	 *        code.
	 */
	protected void assertModernJavaScriptNumbers(int jsTokenType) {

		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, jsTokenType,
			"0b101", "0B101", "0b1010_0001", "0b101n",
			"0n", "10n", "1_000n",
			"1_000", "1_000_000", "1_2_3");

		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_HEXADECIMAL, jsTokenType,
			"0o17", "0O17", "0o1_7", "0o17n", "017",
			"0xFFn", "0xFF_FF", "0xFF_FFn");

		assertAllTokensOfType(TokenTypes.LITERAL_NUMBER_FLOAT, jsTokenType,
			"1_000.5", "1_000.", "1.000_5", ".000_5", "1.5e1_0", "1_0e-1_0", "1_000.000_5e+1_0");

		assertAllTokensOfType(TokenTypes.ERROR_NUMBER_FORMAT, jsTokenType,
			// Invalid digits, or none
			"0b102", "0b", "0o18", "0o", "0x",
			// Underscores can only be between digits
			"1__0", "1_", "0b1__0", "0b_1", "0b1_", "0o1__7", "0x_F", "0xF_", "0xF__F",
			"1._5", "1.5_", "1.5__5", "1e1__0",
			// They aren't allowed after a leading 0
			"0_1", "01_7",
			// Only integers can be BigInts, and not legacy octal ones
			"1.5n", "1e3n", "017n", "10nn");
	}


	/**
	 * Verifies that a JavaScript template literal's <code>${...}</code>
	 * expression continues onto the following lines, including nested
	 * expressions and expressions in invalid template literals (see #763).
	 * For token makers that highlight JavaScript.
	 *
	 * @param jsTokenType The token type a line starts in when in JavaScript
	 *        code.
	 */
	protected void assertTemplateLiteralExpressionsContinueAcrossLines(int jsTokenType) {

		Assertions.assertEquals(String.join(" ", TokenTypes.VARIABLE + ": b}", TokenTypes.LITERAL_BACKQUOTE + ": done`"),
			describeLastLine(jsTokenType, "`Hello ${a +", " b} done`"));

		// The nesting depth carries over, so the first '}' doesn't end the expression
		Assertions.assertEquals(String.join(" ", TokenTypes.VARIABLE + ":y}` }", TokenTypes.LITERAL_BACKQUOTE + ": end`"),
			describeLastLine(jsTokenType, "`${ `${x +", "y}` } end`"));

		// A template literal that was invalid before the expression stays invalid
		Assertions.assertEquals(String.join(" ", TokenTypes.VARIABLE + ": b}", TokenTypes.ERROR_STRING_DOUBLE + ": rest`"),
			describeLastLine(jsTokenType, "`\\x ${a +", " b} rest`"));

		// An expression spanning more than two lines
		Assertions.assertEquals(TokenTypes.VARIABLE + ":b +", describeLastLine(jsTokenType, "`${a +", "b +"));
		Assertions.assertEquals(String.join(" ", TokenTypes.VARIABLE + ":c}", TokenTypes.LITERAL_BACKQUOTE + ":`"),
			describeLastLine(jsTokenType, "`${a +", "b +", "c}`"));
		Assertions.assertEquals(lastTokenType(jsTokenType, "`${a +"), lastTokenType(jsTokenType, "`${a +", "b +"));

		// After the template literal ends, the next line is plain JavaScript again
		Assertions.assertEquals(jsTokenType, lastTokenType(jsTokenType, "`Hello ${a +", " b} done`"));
	}


	/**
	 * Tokenizes consecutive lines, each starting in the token type the
	 * previous one ends in (as {@code RSyntaxDocument} does), and returns
	 * the last line's visible tokens.
	 */
	private String describeLastLine(int initialTokenType, String... lines) {
		int state = lastTokenType(initialTokenType, java.util.Arrays.copyOf(lines, lines.length - 1));
		StringBuilder sb = new StringBuilder();
		for (Token t = createTokenMaker().getTokenList(createSegment(lines[lines.length - 1]), state, 0);
				t != null && t.isPaintable(); t = t.getNextToken()) {
			if (!t.isWhitespace() && t.length() > 0) {
				sb.append(sb.length() > 0 ? " " : "").append(t.getType()).append(':').append(t.getLexeme());
			}
		}
		return sb.toString();
	}


	/**
	 * Returns the token type the line after the given consecutive lines
	 * starts in.
	 */
	private int lastTokenType(int initialTokenType, String... lines) {
		int state = initialTokenType;
		for (String line : lines) {
			state = createTokenMaker().getLastTokenTypeOnLine(createSegment(line), state);
		}
		return state;
	}


	/**
	 * Returns a description of the paintable tokens in a line, and the token
	 * type the next line starts in.
	 */
	private String describeTokens(String line) {
		TokenMaker tm = createTokenMaker();
		StringBuilder sb = new StringBuilder();
		for (Token t = tm.getTokenList(createSegment(line), TokenTypes.NULL, 0);
				t != null && t.isPaintable(); t = t.getNextToken()) {
			sb.append(t.getType()).append(':').append(t.getLexeme()).append(' ');
		}
		int nextLineType = createTokenMaker().getLastTokenTypeOnLine(createSegment(line), TokenTypes.NULL);
		return sb.append("| next line: ").append(nextLineType).toString();
	}
}
