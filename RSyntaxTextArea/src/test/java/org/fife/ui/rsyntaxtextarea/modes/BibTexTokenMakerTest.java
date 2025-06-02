/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.util.ArrayList;
import java.util.List;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenMaker;
import org.fife.ui.rsyntaxtextarea.TokenTypes;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link BibTexTokenMaker} class.
 *
 * @author Mattia Marelli
 * @version 1.0
 */
class BibTexTokenMakerTest extends AbstractJFlexTokenMakerTest {

	private static final int ENTRY = TokenTypes.VARIABLE;
	private static final int KEY = TokenTypes.DATA_TYPE;
	private static final int TAG = TokenTypes.REGEX;
	private static final int TEX_COMMAND = TokenTypes.FUNCTION;
	private static final int STRING = TokenTypes.LITERAL_STRING_DOUBLE_QUOTE;


	@Override
	protected TokenMaker createTokenMaker() {
		return new BibTexTokenMaker();
	}


	private List<String> tokens(String line) {
		return tokens(TokenTypes.NULL, line);
	}


	/**
	 * Returns a line's paintable tokens, except whitespace, as "type:lexeme"
	 * strings.
	 */
	private List<String> tokens(int initialTokenType, String line) {
		List<String> result = new ArrayList<>();
		Token t = createTokenMaker().getTokenList(createSegment(line), initialTokenType, 0);
		for (; t != null && t.isPaintable(); t = t.getNextToken()) {
			if (!t.isWhitespace()) {
				result.add(tok(t.getType(), t.getLexeme()));
			}
		}
		return result;
	}


	private static String tok(int type, String lexeme) {
		return type + ":" + lexeme;
	}


	/**
	 * Returns the token type the line after <code>lines</code> starts in,
	 * tokenizing them one after the other as <code>RSyntaxDocument</code> does.
	 */
	private int stateAfter(String... lines) {
		int state = TokenTypes.NULL;
		for (String line : lines) {
			state = createTokenMaker().getLastTokenTypeOnLine(createSegment(line), state);
		}
		return state;
	}


	@Test
	void testBracedValue_multiLine() {
		int inFields = stateAfter("@article{key,");
		int inValue = stateAfter("@article{key,", "  title = {Zur {Elektro");
		Assertions.assertNotEquals(inFields, inValue);
		Assertions.assertEquals(List.of(
				tok(STRING, "dynamik"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(STRING, " bewegter"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(inValue, "dynamik} bewegter},"));
		Assertions.assertEquals(inFields,
			stateAfter("@article{key,", "  title = {Zur {Elektro", "dynamik} bewegter},"));
	}


	@Test
	void testBracedValue_deeplyNested() {
		Assertions.assertEquals(List.of(
				tok(TAG, "title"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TEX_COMMAND, "\\textit"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(stateAfter("@book{bookId,"), "title = {{\\textit{}}}}"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@book{bookId,", "title = {{\\textit{}}}}"));
	}


	@Test
	void testBracedValue_nestedBracesAndCommands() {
		Assertions.assertEquals(List.of(
				tok(TAG, "title"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(STRING, "The "),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TEX_COMMAND, "\\TeX"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(STRING, "book"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(stateAfter("@book{knuth,"), "title = {The {\\TeX}book},"));
	}


	@Test
	void testCommentEntry() {
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@comment"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.COMMENT_MULTILINE, " a "),
				tok(TokenTypes.COMMENT_MULTILINE, "{"),
				tok(TokenTypes.COMMENT_MULTILINE, "b"),
				tok(TokenTypes.COMMENT_MULTILINE, "}"),
				tok(TokenTypes.COMMENT_MULTILINE, " "),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("@comment{ a {b} }"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@comment{ a {b} }"));
		Assertions.assertNotEquals(TokenTypes.NULL, stateAfter("@Comment{ a {b"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@Comment{ a {b", "} c }"));
	}


	@Test
	void testCommentEntry_parenthesisInsideBraces() {
		// A ")" doesn't close an @comment opened with "{"
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@comment"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.COMMENT_MULTILINE, " a"),
				tok(TokenTypes.COMMENT_MULTILINE, ")"),
				tok(TokenTypes.COMMENT_MULTILINE, " b "),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("@comment{ a) b }"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@comment( a {b} )"));
		// ... nor does a "}" close one opened with "("
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@comment( a } b )"));
	}


	@Test
	@Override
	protected void testCommon_getCurlyBracesDenoteCodeBlocks() {
		Assertions.assertTrue(createTokenMaker().getCurlyBracesDenoteCodeBlocks(0));
	}


	@Test
	public void testCommon_GetLineCommentStartAndEnd() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(0);
		Assertions.assertEquals("%", startAndEnd[0]);
		Assertions.assertNull(startAndEnd[1]);
	}


	@Test
	void testEntry() {
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@Article"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(KEY, "einstein1905"),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens("@Article{einstein1905,"));
		Assertions.assertNotEquals(TokenTypes.NULL, stateAfter("@Article{einstein1905,"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@Article{einstein1905,", "  year = 1905", "}"));
	}


	@Test
	void testEntry_braceOnNextLine() {
		int state = stateAfter("@article");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "{"),
				tok(KEY, "key"),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(state, "{key,"));
	}


	@Test
	void testEntry_keyAtEndOfLine() {
		int state = stateAfter("@article{key");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		Assertions.assertEquals(List.of(
				tok(TokenTypes.IDENTIFIER, ","),
				tok(TAG, "year"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "1987")),
			tokens(state, ", year = 1987"));
	}


	@Test
	void testEntry_notAnEntry() {
		// "@" followed by anything but "{" or "(" isn't an entry
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@article is a word here"));
	}


	@Test
	void testEntry_noFieldsButTrailingComma() {
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@article"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(KEY, "articleId"),
				tok(TokenTypes.IDENTIFIER, ","),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("@article {articleId,}"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@article {articleId,}"));
	}


	@Test
	void testEntry_onlyKey() {
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@misc"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(KEY, "onlykey"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("@misc{onlykey}"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@misc{onlykey}"));
	}


	@Test
	void testEntry_parentheses() {
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@book"),
				tok(TokenTypes.SEPARATOR, "("),
				tok(KEY, "k"),
				tok(TokenTypes.IDENTIFIER, ","),
				tok(TAG, "title"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(STRING, "a)b"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.IDENTIFIER, ","),
				tok(TAG, "year"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "1"),
				tok(TokenTypes.SEPARATOR, ")")),
			tokens("@book(k, title = {a)b}, year = 1)"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@book(k, title = {a)b}, year = 1)"));
		// A "}" doesn't close an entry opened with "("
		Assertions.assertNotEquals(TokenTypes.NULL, stateAfter("@book(k, year = 1}"));
	}


	@Test
	void testEntry_parenthesesOnSeveralLines() {
		int state = stateAfter("@book(knuth,", "  title = {The {\\TeX}book},", "  year = 1984");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		// The state remembers the entry was opened with "("
		Assertions.assertEquals(List.of(tok(TokenTypes.IDENTIFIER, "}")), tokens(state, "}"));
		Assertions.assertEquals(List.of(tok(TokenTypes.SEPARATOR, ")")), tokens(state, ")"));
	}


	@Test
	void testEntry_unclosedRecovers() {
		int afterNext = stateAfter("@inproceedings{broken,", "  title = {Missing brace},", "@article{next,");
		Assertions.assertEquals(stateAfter("@article{next,"), afterNext);
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@article"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(KEY, "next"),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(stateAfter("@inproceedings{broken,", "  title = {Missing brace},"), "@article{next,"));
	}


	@Test
	void testFieldName_afterNonBracedValues() {
		// After a quoted, numeric or macro value, the next field name is a tag again
		int state = stateAfter("@article{key,", "  title = \"A\",", "  year = 2020,", "  month = jan,");
		Assertions.assertEquals(List.of(
				tok(TAG, "author"),
				tok(TokenTypes.OPERATOR, "="),
				tok(STRING, "\""),
				tok(STRING, "B"),
				tok(STRING, "\""),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(state, "  author = \"B\","));
	}


	@Test
	void testFieldName_withPunctuation() {
		Assertions.assertEquals(List.of(
				tok(TAG, "date-added"),
				tok(TokenTypes.OPERATOR, "=")),
			tokens(stateAfter("@article{key,"), "date-added ="));
	}


	@Test
	void testGetBracketPairs() {
		Assertions.assertEquals("{}()", createTokenMaker().getBracketPairs());
	}


	@Test
	void testGetTokenList_nonZeroSegmentOffset() {
		// RSyntaxDocument passes lines in the middle of an array
		char[] array = "xxxxx@misc{k, title = {a}}\nyyy".toCharArray();
		Segment segment = new Segment(array, 5, 21);
		Token t = createTokenMaker().getTokenList(segment, TokenTypes.NULL, 100);
		int offset = 100;
		StringBuilder text = new StringBuilder();
		for (; t != null && t.isPaintable(); t = t.getNextToken()) {
			Assertions.assertEquals(offset, t.getOffset(), "Token: " + t);
			offset += t.length();
			text.append(t.getLexeme());
		}
		Assertions.assertEquals("@misc{k, title = {a}}", text.toString());
	}


	@Test
	void testGetTokenList_unknownInitialTokenType() {
		// -16 doesn't encode any of the states a line can end in
		Assertions.assertEquals(List.of(tok(TokenTypes.COMMENT_EOL, "foo")), tokens(-16, "foo"));
		Assertions.assertEquals(TokenTypes.NULL,
			createTokenMaker().getLastTokenTypeOnLine(createSegment("foo"), -16));
	}


	@Test
	void testLineComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL,
			"% Hello world",
			"%",
			"% @article{commented,"
		);
		// Commented-out fields inside an entry
		Assertions.assertEquals(List.of(tok(TokenTypes.COMMENT_EOL, "% note = {x},")),
			tokens(stateAfter("@article{key,"), "  % note = {x},"));
	}


	@Test
	void testPreamble() {
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@preamble"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(STRING, "\""),
				tok(TEX_COMMAND, "\\noop"),
				tok(STRING, "\""),
				tok(TokenTypes.OPERATOR, "#"),
				tok(STRING, "\""),
				tok(STRING, "x"),
				tok(STRING, "\""),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("@preamble{ \"\\noop\" # \"x\" }"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@preamble{ \"\\noop\" # \"x\" }"));
	}


	@Test
	void testQuotedValue_bracesProtectQuotes() {
		int state = stateAfter("@article{key,");
		// "\"" inside braces neither is a TeX command ending the string nor ends it
		Assertions.assertEquals(List.of(
				tok(TAG, "author"),
				tok(TokenTypes.OPERATOR, "="),
				tok(STRING, "\""),
				tok(STRING, "M"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TEX_COMMAND, "\\\""),
				tok(STRING, "u"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(STRING, "ller"),
				tok(STRING, "\""),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(state, "author = \"M{\\\"u}ller\","));
		Assertions.assertEquals(state, stateAfter("@article{key,", "note = \"a {\"} b\","));
	}


	@Test
	void testQuotedValue_unbalancedClosingBrace() {
		int state = stateAfter("@article{key,");
		Assertions.assertEquals(List.of(
				tok(TAG, "note"),
				tok(TokenTypes.OPERATOR, "="),
				tok(STRING, "\""),
				tok(STRING, "a"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(STRING, "b"),
				tok(STRING, "\""),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(state, "note = \"a}b\","));
		Assertions.assertEquals(state, stateAfter("@article{key,", "note = \"a}b\","));
	}


	@Test
	void testQuotedValue_multiLine() {
		int state = stateAfter("@article{key,", "  title = \"A long");
		Assertions.assertEquals(List.of(
				tok(STRING, "title"),
				tok(STRING, "\""),
				tok(TokenTypes.IDENTIFIER, ",")),
			tokens(state, "title\","));
	}


	@Test
	void testSpecialEntries_braceOnNextLine() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TAG, "jcp"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "1"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(stateAfter("@string"), "{jcp = 1}"));
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "{"),
				tok(STRING, "\""),
				tok(STRING, "x"),
				tok(STRING, "\""),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(stateAfter("@preamble"), "{\"x\"}"));
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.COMMENT_MULTILINE, "x"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(stateAfter("@comment"), "{x}"));
	}


	@Test
	void testStringEntry() {
		Assertions.assertEquals(List.of(
				tok(ENTRY, "@string"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TAG, "jcp"),
				tok(TokenTypes.OPERATOR, "="),
				tok(STRING, "\""),
				tok(STRING, "J. Chem. Phys."),
				tok(STRING, "\""),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("@string{jcp = \"J. Chem. Phys.\"}"));
		// Entry types are case-insensitive
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("@String{jcp = \"J. Chem. Phys.\"}"));
	}


	@Test
	void testTextOutsideEntries() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL,
			"ignored",
			"text,with=punctuation"
		);
	}


	@Test
	void testValue_numbersMacrosAndConcatenation() {
		Assertions.assertEquals(List.of(
				tok(TAG, "journal"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.IDENTIFIER, "jcp"),
				tok(TokenTypes.OPERATOR, "#"),
				tok(STRING, "\""),
				tok(STRING, " (reprint)"),
				tok(STRING, "\""),
				tok(TokenTypes.IDENTIFIER, ","),
				tok(TAG, "year"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "1905")),
			tokens(stateAfter("@article{key,"), "journal = jcp # \" (reprint)\", year = 1905"));
	}
}
