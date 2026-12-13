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
 * Unit tests for the {@link LatexTokenMaker} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class LatexTokenMakerTest extends AbstractJFlexTokenMakerTest {


	@Override
	protected TokenMaker createTokenMaker() {
		return new LatexTokenMaker();
	}


	private List<String> tokens(String line) {
		return tokens(TokenTypes.NULL, line);
	}


	/**
	 * Returns a line's paintable tokens as "type:lexeme" strings.
	 */
	private List<String> tokens(int initialTokenType, String line) {
		List<String> result = new ArrayList<>();
		Token t = createTokenMaker().getTokenList(createSegment(line), initialTokenType, 0);
		for (; t != null && t.isPaintable(); t = t.getNextToken()) {
			result.add(tok(t.getType(), t.getLexeme()));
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
	void testArguments_citeWithOptionalArgument() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.FUNCTION, "\\cite"),
				tok(TokenTypes.SEPARATOR, "["),
				tok(TokenTypes.PREPROCESSOR, "p.~3"),
				tok(TokenTypes.SEPARATOR, "]"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "knuth"),
				tok(TokenTypes.OPERATOR, ","),
				tok(TokenTypes.REGEX, "lamport"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("\\cite[p.~3]{knuth,lamport}"));
	}


	@Test
	void testArguments_continueOnNextLine() {
		int state = stateAfter("\\usepackage{amsmath,% math");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		Assertions.assertEquals(List.of(
				tok(TokenTypes.WHITESPACE, "  "),
				tok(TokenTypes.REGEX, "amssymb"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(state, "  amssymb}"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\usepackage{amsmath,% math", "  amssymb}"));
	}


	@Test
	void testArguments_continueOnNextLine_commandOrOptions() {
		// "\label" ends the line: its argument is on the next one
		int state = stateAfter("see \\label");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "sec:a"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(state, "{sec:a}"));

		// The line ends inside the argument
		Assertions.assertEquals(List.of(
				tok(TokenTypes.REGEX, "intro"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(stateAfter("\\label{sec:"), "intro}"));

		// The line ends inside the options
		Assertions.assertEquals(List.of(
				tok(TokenTypes.PREPROCESSOR, "b"),
				tok(TokenTypes.SEPARATOR, "]"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "c"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens(stateAfter("\\usepackage[a,"), "b]{c}"));
	}


	@Test
	void testArguments_label() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.RESERVED_WORD, "\\label"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "sec:intro"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("\\label{sec:intro}"));
	}


	@Test
	void testArguments_nestedBraces() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.RESERVED_WORD, "\\label"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "a"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "b"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.REGEX, "c"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.IDENTIFIER, "d")),
			tokens("\\label{a{b}c} d"));
	}


	@Test
	void testArguments_noArgument() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.FUNCTION, "\\ref"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.IDENTIFIER, "text")),
			tokens("\\ref text"));
	}


	@Test
	void testArguments_optionsWithDimensions() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.FUNCTION, "\\includegraphics"),
				tok(TokenTypes.SEPARATOR, "["),
				tok(TokenTypes.PREPROCESSOR, "width"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.LITERAL_NUMBER_FLOAT, "0.5"),
				tok(TokenTypes.FUNCTION, "\\textwidth"),
				tok(TokenTypes.OPERATOR, ","),
				tok(TokenTypes.PREPROCESSOR, "angle"),
				tok(TokenTypes.OPERATOR, "="),
				tok(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "90"),
				tok(TokenTypes.SEPARATOR, "]"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "fig/plot.pdf"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("\\includegraphics[width=0.5\\textwidth,angle=90]{fig/plot.pdf}"));
	}


	@Test
	void testArguments_usepackage() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.RESERVED_WORD, "\\usepackage"),
				tok(TokenTypes.SEPARATOR, "["),
				tok(TokenTypes.PREPROCESSOR, "utf8"),
				tok(TokenTypes.SEPARATOR, "]"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "inputenc"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("\\usepackage[utf8]{inputenc}"));
	}


	@Test
	void testArguments_urlIsHyperlink() {
		Token t = createTokenMaker().getTokenList(
			createSegment("\\url{https://example.com/a%20b}"), TokenTypes.NULL, 0);
		t = t.getNextToken().getNextToken();
		Assertions.assertTrue(t.isHyperlink());
		Assertions.assertEquals("https://example.com/a%20b", t.getLexeme());
		Assertions.assertTrue(t.getNextToken().isSingleChar(TokenTypes.SEPARATOR, '}'));
	}


	@Test
	public void testCommon_GetLineCommentStartAndEnd() {
		String[] startAndEnd = createTokenMaker().getLineCommentStartAndEnd(0);
		Assertions.assertEquals("%", startAndEnd[0]);
		Assertions.assertNull(startAndEnd[1]);
	}


	@Test
	void testCommands() {
		assertAllTokensOfType(TokenTypes.FUNCTION,
			"\\alpha",
			"\\textbf",
			"\\@ifnextchar",
			"\\,",
			"\\ "
		);
	}


	@Test
	void testCommands_namesAreLettersOnly() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "$"),
				tok(TokenTypes.FUNCTION, "\\alpha"),
				tok(TokenTypes.OPERATOR, "_"),
				tok(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "1"),
				tok(TokenTypes.SEPARATOR, "$")),
			tokens("$\\alpha_1$"));
	}


	@Test
	void testCommands_sectioning() {
		assertAllTokensOfType(TokenTypes.VARIABLE,
			"\\section",
			"\\section*",
			"\\subsubsection",
			"\\appendix"
		);
	}


	@Test
	void testCommands_special() {
		assertAllTokensOfType(TokenTypes.RESERVED_WORD,
			"\\newcommand",
			"\\renewcommand*",
			"\\def",
			"\\begin",
			"\\end"
		);
	}


	@Test
	void testCommentEnvironment() {
		int state = stateAfter("\\begin{comment}");
		Assertions.assertEquals(List.of(tok(TokenTypes.COMMENT_MULTILINE, "hidden $ text")),
			tokens(state, "hidden $ text"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\begin{comment}", "hidden", "\\end{comment}"));
	}


	@Test
	void testEnvironments_tokensForFoldParser() {
		// LatexFoldParser expects "\begin", "{" and the name, all but "{" reserved words
		Assertions.assertEquals(List.of(
				tok(TokenTypes.RESERVED_WORD, "\\begin"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.RESERVED_WORD, "itemize"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("\\begin{itemize}"));
		Assertions.assertEquals(List.of(
				tok(TokenTypes.RESERVED_WORD, "\\end"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.RESERVED_WORD, "itemize"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("\\end {itemize}"));
	}


	@Test
	void testEolComments() {
		assertAllTokensOfType(TokenTypes.COMMENT_EOL,
			"% Hello world",
			"%",
			"%% $x$ \\begin{equation}"
		);
	}


	@Test
	void testEolComments_keepState() {
		// A comment doesn't end the math, argument... the line ends in
		Assertions.assertEquals(stateAfter("\\begin{equation}"),
			stateAfter("\\begin{equation} % comment"));
		Assertions.assertEquals(stateAfter("\\usepackage[a,"),
			stateAfter("\\usepackage[a,% comment"));
		Assertions.assertEquals(stateAfter("\\label"),
			stateAfter("\\label % comment"));
	}


	@Test
	void testEolComments_url() {
		Token t = createTokenMaker().getTokenList(
			createSegment("% see https://www.latex-project.org/"), TokenTypes.NULL, 0);
		Assertions.assertEquals(TokenTypes.COMMENT_EOL, t.getType());
		Assertions.assertEquals("% see ", t.getLexeme());
		t = t.getNextToken();
		Assertions.assertEquals(TokenTypes.COMMENT_EOL, t.getType());
		Assertions.assertTrue(t.isHyperlink());
		Assertions.assertEquals("https://www.latex-project.org/", t.getLexeme());
	}


	@Test
	void testEscapedCharacters() {
		assertAllTokensOfType(TokenTypes.FUNCTION,
			"\\%",
			"\\$",
			"\\&",
			"\\#",
			"\\_",
			"\\{",
			"\\}"
		);
	}


	@Test
	void testEscapedCharacters_percentNotAComment() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.FUNCTION, "\\%"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.IDENTIFIER, "not-comment")),
			tokens("\\% not-comment"));
	}


	@Test
	void testEscapedCharacters_dollarNotMath() {
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("costs 5\\$"));
	}


	@Test
	void testGetBracketPairs() {
		Assertions.assertEquals("{}[]", createTokenMaker().getBracketPairs());
	}


	@Test
	void testGetTokenList_nonZeroSegmentOffset() {
		// RSyntaxDocument passes lines in the middle of an array
		char[] array = "xxxxx\\label{a} $b$ % c\nyyy".toCharArray();
		Segment segment = new Segment(array, 5, 17);
		Token t = createTokenMaker().getTokenList(segment, TokenTypes.NULL, 100);
		int offset = 100;
		StringBuilder text = new StringBuilder();
		for (; t != null && t.isPaintable(); t = t.getNextToken()) {
			Assertions.assertEquals(offset, t.getOffset(), "Token: " + t);
			offset += t.length();
			text.append(t.getLexeme());
		}
		Assertions.assertEquals("\\label{a} $b$ % c", text.toString());
	}


	@Test
	void testGetTokenList_unknownInitialTokenType() {
		for (int type : List.of(-123456, -5, -48)) {
			Assertions.assertEquals(List.of(tok(TokenTypes.IDENTIFIER, "foo")), tokens(type, "foo"));
			Assertions.assertEquals(TokenTypes.NULL,
				createTokenMaker().getLastTokenTypeOnLine(createSegment("foo"), type));
		}
	}


	@Test
	void testLineBreak() {
		assertAllTokensOfType(TokenTypes.OPERATOR,
			"\\\\",
			"\\\\*"
		);
	}


	@Test
	void testLineBreak_withSpacingIsNotMath() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.OPERATOR, "\\\\"),
				tok(TokenTypes.SEPARATOR, "["),
				tok(TokenTypes.IDENTIFIER, "2pt"),
				tok(TokenTypes.SEPARATOR, "]")),
			tokens("\\\\[2pt]"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\\\[2pt]"));
	}


	@Test
	void testMath_delimitersMustMatch() {
		// A "$" doesn't close "\[", and "\)" doesn't close "$"
		Assertions.assertEquals(stateAfter("\\[ a"), stateAfter("\\[ a $ b"));
		Assertions.assertEquals(stateAfter("$a"), stateAfter("$a \\) b"));
		Assertions.assertEquals(stateAfter("$a"), stateAfter("$a \\] b"));
		Assertions.assertEquals(stateAfter("\\[ a"), stateAfter("\\[ a $$ b"));
		Assertions.assertEquals(stateAfter("$a"), stateAfter("$a \\( \\[ b"));
		Assertions.assertEquals(stateAfter("$a"), stateAfter("$a \\end{equation} b"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\[ a $ b \\]"));
	}


	private void assertDisplayMathSpansLines(String open, String close) {
		int state = stateAfter(open + " a");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		Assertions.assertEquals(state, stateAfter(open + " a", "+ b"));
		assertEndOfLine(state, "b " + close, TokenTypes.SEPARATOR, close, TokenTypes.NULL);
	}


	@Test
	void testMath_closingDelimiterInText() {
		// Unbalanced: highlighted as a delimiter, but doesn't start math
		Assertions.assertEquals(List.of(
				tok(TokenTypes.IDENTIFIER, "a"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.SEPARATOR, "\\]"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.IDENTIFIER, "b")),
			tokens("a \\] b"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("a \\] b \\)"));
	}


	@Test
	void testMath_display() {
		assertDisplayMathSpansLines("$$", "$$");
		assertDisplayMathSpansLines("\\[", "\\]");
	}


	@Test
	void testMath_environment() {
		int state = stateAfter("\\begin{equation}");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		Assertions.assertEquals(state, stateAfter("\\begin{align*}"));

		Token t = createTokenMaker().getTokenList(createSegment("x = 1"), state, 0);
		Assertions.assertEquals(TokenTypes.IDENTIFIER, t.getType());
		Assertions.assertEquals(1, t.getLanguageIndex());

		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\begin{equation}", "x = 1", "\\end{equation}"));
	}


	@Test
	void testMath_environment_innerEnvironmentsAndLabelsDontEndIt() {
		int state = stateAfter("\\begin{equation}");
		Assertions.assertEquals(state, stateAfter("\\begin{equation}", "\\begin{cases} 1 & x>0 \\end{cases}"));
		Assertions.assertEquals(state, stateAfter("\\begin{equation}", "x \\label{eq:1}"));
	}


	@Test
	void testMath_inline() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "$"),
				tok(TokenTypes.IDENTIFIER, "x"),
				tok(TokenTypes.OPERATOR, "^"),
				tok(TokenTypes.LITERAL_NUMBER_DECIMAL_INT, "2"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.OPERATOR, "+"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.LITERAL_NUMBER_FLOAT, "0.5"),
				tok(TokenTypes.SEPARATOR, "$"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.IDENTIFIER, "and")),
			tokens("$x^2 + 0.5$ and"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("$x$ and \\(y\\)"));
	}


	@Test
	void testMath_inline_twoFormulasInARow() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.SEPARATOR, "$"),
				tok(TokenTypes.IDENTIFIER, "a"),
				tok(TokenTypes.SEPARATOR, "$"),
				tok(TokenTypes.SEPARATOR, "$"),
				tok(TokenTypes.IDENTIFIER, "b"),
				tok(TokenTypes.SEPARATOR, "$")),
			tokens("$a$$b$"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("$a$$b$"));
	}


	@Test
	void testMath_languageIndex() {
		Token t = createTokenMaker().getTokenList(createSegment("a $b$ c"), TokenTypes.NULL, 0);
		int[] expected = { 0, 0, 1, 1, 1, 0, 0 }; // a, " ", $, b, $, " ", c
		for (int index : expected) {
			Assertions.assertEquals(index, t.getLanguageIndex(), "Token: " + t);
			t = t.getNextToken();
		}
	}


	@Test
	void testMath_multiLineInline() {
		int state = stateAfter("text $a +");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		assertEndOfLine(state, "b$ more", TokenTypes.IDENTIFIER, "more", TokenTypes.NULL);
	}


	@Test
	void testText() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.IDENTIFIER, "Hello,"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.IDENTIFIER, "world"),
				tok(TokenTypes.OPERATOR, "~"),
				tok(TokenTypes.IDENTIFIER, "again"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.OPERATOR, "&"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.VARIABLE, "#1")),
			tokens("Hello, world~again & #1"));
	}


	@Test
	void testVerb() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.FUNCTION, "\\verb"),
				tok(TokenTypes.LITERAL_BACKQUOTE, "|%$x|"),
				tok(TokenTypes.WHITESPACE, " "),
				tok(TokenTypes.IDENTIFIER, "after")),
			tokens("\\verb|%$x| after"));
		Assertions.assertEquals(List.of(
				tok(TokenTypes.FUNCTION, "\\lstinline"),
				tok(TokenTypes.LITERAL_BACKQUOTE, "{a = $b$}")),
			tokens("\\lstinline{a = $b$}"));
		Assertions.assertEquals(List.of(
				tok(TokenTypes.FUNCTION, "\\lstinline"),
				tok(TokenTypes.LITERAL_BACKQUOTE, "|a}b|")),
			tokens("\\lstinline|a}b|"));
	}


	@Test
	void testVerb_unterminated() {
		assertEndOfLine(TokenTypes.NULL, "\\verb|abc $", TokenTypes.LITERAL_BACKQUOTE, "|abc $", TokenTypes.NULL);
	}


	@Test
	void testVerbatimEnvironment() {
		int state = stateAfter("\\begin{verbatim}");
		Assertions.assertNotEquals(TokenTypes.NULL, state);
		Assertions.assertEquals(List.of(tok(TokenTypes.LITERAL_BACKQUOTE, "$x$ % not a comment")),
			tokens(state, "$x$ % not a comment"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\begin{verbatim}", "x", "\\end{verbatim}"));
		// Text after \begin{verbatim} on the same line is verbatim too
		Assertions.assertEquals(List.of(
				tok(TokenTypes.RESERVED_WORD, "\\begin"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.RESERVED_WORD, "verbatim"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.LITERAL_BACKQUOTE, "$x$")),
			tokens("\\begin{verbatim}$x$"));
	}


	@Test
	void testVerbatimEnvironment_minted() {
		Assertions.assertEquals(List.of(
				tok(TokenTypes.RESERVED_WORD, "\\begin"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.RESERVED_WORD, "minted"),
				tok(TokenTypes.SEPARATOR, "}"),
				tok(TokenTypes.SEPARATOR, "{"),
				tok(TokenTypes.REGEX, "python"),
				tok(TokenTypes.SEPARATOR, "}")),
			tokens("\\begin{minted}{python}"));
		Assertions.assertEquals(List.of(tok(TokenTypes.LITERAL_BACKQUOTE, "x = 1 % not a comment")),
			tokens(stateAfter("\\begin{minted}{python}"), "x = 1 % not a comment"));
	}


	@Test
	void testVerbatimEnvironment_onlyItsOwnEndEndsIt() {
		int state = stateAfter("\\begin{lstlisting}");
		Assertions.assertEquals(state, stateAfter("\\begin{lstlisting}", "\\end{verbatim}"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\begin{lstlisting}", "\\end{lstlisting}"));
		// Names differing only in case are different environments
		Assertions.assertEquals(stateAfter("\\begin{Verbatim}"), stateAfter("\\begin{Verbatim}", "\\end{verbatim}"));
		Assertions.assertEquals(TokenTypes.NULL, stateAfter("\\begin{Verbatim}", "\\end{Verbatim}"));
	}


	@Test
	void testVerbatimEnvironment_options() {
		assertEndOfLine(TokenTypes.NULL, "\\begin{lstlisting}[language=Java]",
			TokenTypes.SEPARATOR, "]", stateAfter("\\begin{lstlisting}"));
		Assertions.assertEquals(List.of(tok(TokenTypes.LITERAL_BACKQUOTE, "int x;")),
			tokens(stateAfter("\\begin{lstlisting}[language=Java]"), "int x;"));
	}
}
