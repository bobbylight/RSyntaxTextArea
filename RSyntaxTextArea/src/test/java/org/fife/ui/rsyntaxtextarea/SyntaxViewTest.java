/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.util.Random;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Position;
import javax.swing.text.View;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@code SyntaxView} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class SyntaxViewTest extends AbstractRSyntaxTextAreaTest {


	@Test
	void testGetNextVisualPositionFrom_north_onFirstLine() throws BadLocationException {

		String content = "This is the text";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE, content);
		textArea.setCaretPosition(content.indexOf("is"));

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Position.Bias[] biasRet = new Position.Bias[1];

		// Pressing the up arrow on the top line moves the caret to offset 0
		int actual = view.getNextVisualPositionFrom(textArea.getCaretPosition(),
			Position.Bias.Backward, textArea.getBounds(), SwingConstants.NORTH, biasRet);
		Assertions.assertEquals(0, actual);
	}


	@Test
	void testGetNextVisualPositionFrom_south_onLastLine() throws BadLocationException {

		String content = "This is the text";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE, content);
		textArea.setCaretPosition(content.indexOf("is"));

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Position.Bias[] biasRet = new Position.Bias[1];

		// Pressing the up arrow on the top line moves the caret to offset 0
		int actual = view.getNextVisualPositionFrom(textArea.getCaretPosition(),
			Position.Bias.Forward, textArea.getBounds(), SwingConstants.SOUTH, biasRet);
		Assertions.assertEquals(content.length(), actual);
	}


	@Test
	void testGetTokenListForPhysicalLineAbove_foldingEnabled() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2");

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineAbove(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "1"));
	}


	@Test
	void testGetTokenListForPhysicalLineAbove_noFolding() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2");
		textArea.setCodeFoldingEnabled(false);

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineAbove(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "1"));
	}


	@Test
	void testGetTokenListForPhysicalLineAbove_firstLine() {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1");

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Assertions.assertNull(view.getTokenListForPhysicalLineAbove(0));
	}


	@Test
	void testGetTokenListForPhysicalLineAbove_skipsCollapsedFold() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_C,
			"{\n  a();\n}\nb();");
		textArea.getFoldManager().getFold(0).setCollapsed(true);

		// Lines 1 and 2 are hidden, so the physical line above line 3 is line 0
		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineAbove(textArea.getLineStartOffset(3));

		Assertions.assertEquals("{", token.getLexeme());
	}


	@Test
	void testGetTokenListForPhysicalLineBelow_lastLine() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1");

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Assertions.assertNull(view.getTokenListForPhysicalLineBelow(
			textArea.getLineStartOffset(1)));
	}


	@Test
	void testGetTokenListForPhysicalLineBelow_skipsCollapsedFold() {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_C,
			"{\n  a();\n}\nb();");
		textArea.getFoldManager().getFold(0).setCollapsed(true);

		// Lines 1 and 2 are hidden, so the physical line below line 0 is line 3
		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineBelow(0);

		Assertions.assertEquals("b", token.getLexeme());
	}


	@Test
	void testGetTokenListForPhysicalLineBelow_foldingEnabled() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineBelow(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "3"));
	}


	@Test
	void testGetTokenListForPhysicalLineBelow_noFolding() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineBelow(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "3"));
	}


	@Test
	void testModelToView_fiveArg_endOfText() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);

		int offs0 = textArea.getText().indexOf("line 1");
		int offs1 = textArea.getText().length() + 1;
		Rectangle r = textArea.getVisibleRect();
		Shape result = view.modelToView(offs0, Position.Bias.Forward,
			offs1, Position.Bias.Backward,
			r);

		Assertions.assertNotNull(result);
	}


	@Test
	void testNextTabStop_offset0() {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);
		textArea.setCaretPosition(0);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		Assertions.assertTrue(view.nextTabStop(0, 0) > 0);
	}


	@Test
	void testNextTabStop_tabSize0() {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);
		textArea.setCaretPosition(0);
		textArea.setTabSize(0);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		Assertions.assertEquals(0, view.nextTabStop(0, 0), 0.001);
	}


	@Test
	void testPaint_foldedFolds() {

		RSyntaxTextArea textArea = createTextArea();
		// Fold one child fold so there is a mix of expanded and collapsed folds,
		// and there is > 1 line at all
		textArea.getFoldManager().getFold(0).getChild(0).setCollapsed(true);
		textArea.setCaretPosition(1);
		textArea.moveCaretPosition(textArea.getDocument().getLength() - 1);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		view.paint(createTestGraphics(), textArea.getVisibleRect());
	}


	@Test
	void testPaint_foldedFolds_tallerLines() {

		RSyntaxTextArea textArea = createTextArea();
		textArea.setLineHeightMultiplier(2f);
		textArea.getFoldManager().getFold(0).getChild(0).setCollapsed(true);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		view.paint(createTestGraphics(80, 400), new Rectangle(0, 0, 80, 400));
	}


	@Test
	void testPaint_noSelection() {

		RSyntaxTextArea textArea = createTextArea("one two three");
		textArea.setEOLMarkersVisible(true);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		view.paint(createTestGraphics(), textArea.getVisibleRect());
	}


	@Test
	void testPaint_selection_selectionStartingInOneTokenAndEndingInAnother() {

		RSyntaxTextArea textArea = createTextArea("one two three");
		textArea.setCaretPosition(1);
		textArea.moveCaretPosition(5); // Between 't' and 'w'
		textArea.setEOLMarkersVisible(true);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		view.paint(createTestGraphics(), textArea.getVisibleRect());
	}


	/**
	 * Skipping lines that can't be the longest must never change the longest
	 * line's width.  This checks it against measuring every line.
	 */
	@Test
	void testLongestLineWidth_matchesFullMeasurement() throws BadLocationException {
		assertLongestLineWidthMatchesFullMeasurement(false);
	}


	/**
	 * Like {@link #testLongestLineWidth_matchesFullMeasurement()}, but some
	 * token types are rendered in a larger, bold font.
	 */
	@Test
	void testLongestLineWidth_matchesFullMeasurement_largerFontForSomeTokens()
			throws BadLocationException {
		assertLongestLineWidthMatchesFullMeasurement(true);
	}


	/**
	 * The line with the largest width bound is measured first.  Here that's
	 * the CJK line (non-ASCII chars get a generous bound), but the ASCII line
	 * is really longer, so it must still be measured.
	 */
	@Test
	void testLongestLineWidth_longestLineDoesNotHaveLargestBound() {

		String cjkLine = "工".repeat(20);
		String asciiLine = "x".repeat(40);

		for (String text : new String[] {
				cjkLine + "\n" + asciiLine + "\n",
				asciiLine + "\n" + cjkLine + "\n" }) {
			RSyntaxTextArea textArea = createLongestLineTextArea(
				new RSyntaxDocument(SyntaxConstants.SYNTAX_STYLE_NONE), false);
			textArea.setText(text);
			assertLongestLineWidthIsMax(textArea);
		}
	}


	@Test
	void testLongestLineWidth_skipsLinesThatCannotBeLongest() {

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 1000; i++) {
			sb.append("short line ").append(i).append('\n');
		}
		sb.append("a much, much longer line than all of the others\n");

		CountingDocument doc = new CountingDocument();
		RSyntaxTextArea textArea = createLongestLineTextArea(doc, false);
		// Lay out the view, as Swing does before text is loaded into a
		// visible text area
		textArea.getPreferredSize();
		doc.tokenListCount = 0;
		textArea.setText(sb.toString());

		Assertions.assertTrue(doc.tokenListCount < 100,
			"Too many lines measured: " + doc.tokenListCount);
		assertLongestLineWidthIsMax(textArea);
	}


	private static void assertLongestLineWidthMatchesFullMeasurement(
			boolean largerKeywordFont) throws BadLocationException {

		// The longest line is not the one with the most chars, and is in
		// the middle of the document
		String[] samples = {
			"x", "ab cd ", "public ", "\tx",
			"\u5DE5", // CJK character
			"\uD840\uDC00", // U+20000, a CJK Extension B character
			"\uD83D\uDE00 ", // An emoji
			"a\t\u5DE5\t11796 ", // Like the file in issue #736
		};
		StringBuilder sb = new StringBuilder();
		for (int count = 0; count <= 20; count++) {
			for (String sample : samples) {
				sb.append(sample.repeat(count)).append('\n');
			}
		}

		RSyntaxTextArea textArea = createLongestLineTextArea(
			new RSyntaxDocument(SyntaxConstants.SYNTAX_STYLE_JAVA), largerKeywordFont);

		// Initial text
		textArea.setText(sb.toString());
		assertLongestLineWidthIsMax(textArea);

		// Pasting many lines in the middle
		String pasted = sb.toString().replace("x", "xx");
		textArea.insert(pasted, textArea.getLineStartOffset(textArea.getLineCount() / 2));
		assertLongestLineWidthIsMax(textArea);

		// Removing the longest line forces a recalculation
		int longest = getLongestLine(textArea);
		textArea.replaceRange("", textArea.getLineStartOffset(longest),
			textArea.getLineEndOffset(longest));
		assertLongestLineWidthIsMax(textArea);
	}


	private static void assertLongestLineWidthIsMax(RSyntaxTextArea textArea) {
		// Lay out the view as Swing would.  This matters since inserting some
		// text (e.g. supplementary characters) makes Swing rebuild the views,
		// and a new view computes its longest line when it is first sized.
		textArea.getPreferredSize();
		SyntaxView view = getView(textArea);
		float max = getLineWidth(textArea, getLongestLine(textArea));
		Assertions.assertEquals(max, view.getLongLineWidth(), 0.001f);
	}


	private static RSyntaxTextArea createLongestLineTextArea(RSyntaxDocument doc,
			boolean largerKeywordFont) {

		RSyntaxTextArea textArea = new RSyntaxTextArea(doc) {
			@Override
			public Graphics getGraphics() {
				return createTestGraphics();
			}
		};

		// Font metrics are only refreshed once the text area is displayable
		textArea.addNotify();
		textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
		if (largerKeywordFont) {
			SyntaxScheme scheme = (SyntaxScheme)textArea.getSyntaxScheme().clone();
			scheme.getStyle(TokenTypes.RESERVED_WORD).font =
				new Font(Font.SERIF, Font.BOLD, 22);
			textArea.setSyntaxScheme(scheme);
		}
		return textArea;
	}


	private static int getLongestLine(RSyntaxTextArea textArea) {
		int longest = 0;
		for (int i = 1; i < textArea.getLineCount(); i++) {
			if (getLineWidth(textArea, i) > getLineWidth(textArea, longest)) {
				longest = i;
			}
		}
		return longest;
	}


	private static float getLineWidth(RSyntaxTextArea textArea, int line) {
		return RSyntaxUtilities.getTokenListWidth(textArea.getTokenListForLine(line),
			textArea, getView(textArea));
	}


	private static SyntaxView getView(RSyntaxTextArea textArea) {
		return (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
	}


	/**
	 * Counts how many lines are tokenized, which is done to measure them.
	 */
	private static class CountingDocument extends RSyntaxDocument {

		private int tokenListCount;

		CountingDocument() {
			super(SyntaxConstants.SYNTAX_STYLE_NONE);
		}

		@Override
		public Token getTokenListForLine(int line) {
			tokenListCount++;
			return super.getTokenListForLine(line);
		}
	}


	/**
	 * Asserts that a view's preferred width is that of its longest line,
	 * measuring every line from scratch.
	 */
	private static void assertPreferredWidthIsLongestLine(RSyntaxTextArea textArea, String message) {
		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		RSyntaxDocument doc = (RSyntaxDocument)textArea.getDocument();
		float longest = 0;
		for (int i = 0; i < doc.getDefaultRootElement().getElementCount(); i++) {
			Token tokens = doc.getTokenListForLine(i);
			longest = Math.max(longest, RSyntaxUtilities.getTokenListWidth(tokens, textArea, view));
		}
		float expected = longest + textArea.getRightHandSideCorrection();
		Assertions.assertEquals(expected, view.getPreferredSpan(View.X_AXIS), 0.001f, message);
	}


	private static float getPreferredWidth(RSyntaxTextArea textArea) {
		return textArea.getUI().getRootView(textArea).getView(0).getPreferredSpan(View.X_AXIS);
	}


	@Test
	void testGetPreferredSpan_x_typingOnLongestLine() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");
		float before = getPreferredWidth(textArea);

		textArea.getDocument().insertString(textArea.getLineEndOffset(1) - 1, " grows", null);

		Assertions.assertTrue(getPreferredWidth(textArea) > before);
		assertPreferredWidthIsLongestLine(textArea, "After typing on the longest line");
	}


	@Test
	void testGetPreferredSpan_x_typingOnOtherLine() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");
		float before = getPreferredWidth(textArea);

		// Still not the longest
		textArea.getDocument().insertString(textArea.getLineEndOffset(0) - 1, "er", null);
		Assertions.assertEquals(before, getPreferredWidth(textArea), 0.001f);

		// Now the longest
		textArea.getDocument().insertString(textArea.getLineEndOffset(0) - 1, " and now the longest", null);
		Assertions.assertTrue(getPreferredWidth(textArea) > before);
		assertPreferredWidthIsLongestLine(textArea, "After another line becomes the longest");
	}


	@Test
	void testGetPreferredSpan_x_deletingFromLongestLine() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");
		Document doc = textArea.getDocument();

		// Still the longest
		doc.remove(textArea.getLineStartOffset(1), 4);
		assertPreferredWidthIsLongestLine(textArea, "After deleting from the longest line");

		// Now "medium line" is the longest
		doc.remove(textArea.getLineStartOffset(1), 6);
		assertPreferredWidthIsLongestLine(textArea, "After the longest line becomes shorter than another");
	}


	@Test
	void testGetPreferredSpan_x_removingLongestLine() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");
		float before = getPreferredWidth(textArea);

		textArea.getDocument().remove(textArea.getLineStartOffset(1),
			textArea.getLineStartOffset(2) - textArea.getLineStartOffset(1));

		Assertions.assertTrue(getPreferredWidth(textArea) < before);
		assertPreferredWidthIsLongestLine(textArea, "After removing the longest line");
	}


	@Test
	void testGetPreferredSpan_x_splittingAndJoiningLongestLine() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");
		Document doc = textArea.getDocument();
		float before = getPreferredWidth(textArea);

		int split = textArea.getLineStartOffset(1) + 4;
		doc.insertString(split, "\n", null);
		Assertions.assertTrue(getPreferredWidth(textArea) < before);
		assertPreferredWidthIsLongestLine(textArea, "After splitting the longest line");

		doc.remove(split, 1);
		Assertions.assertEquals(before, getPreferredWidth(textArea), 0.001f);
	}


	@Test
	void testGetPreferredSpan_x_pastingLines() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");

		textArea.getDocument().insertString(textArea.getLineStartOffset(1),
			"one\na new line that is longer than the others\ntwo\n", null);

		assertPreferredWidthIsLongestLine(textArea, "After pasting lines");
	}


	@Test
	void testGetPreferredSpan_x_removingAllText() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");

		textArea.getDocument().remove(0, textArea.getDocument().getLength());

		Assertions.assertEquals(textArea.getRightHandSideCorrection(), getPreferredWidth(textArea), 0.001f);
	}


	@Test
	void testGetPreferredSpan_x_undoAndRedo() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");
		textArea.discardAllEdits();
		float before = getPreferredWidth(textArea);

		int start = textArea.getLineStartOffset(1);
		textArea.getDocument().remove(start, textArea.getLineStartOffset(2) - start);
		float afterRemove = getPreferredWidth(textArea);
		Assertions.assertTrue(afterRemove < before);

		textArea.undoLastAction();
		Assertions.assertEquals(before, getPreferredWidth(textArea), 0.001f);

		textArea.redoLastAction();
		Assertions.assertEquals(afterRemove, getPreferredWidth(textArea), 0.001f);
	}


	@Test
	void testGetPreferredSpan_x_fontGetsSmaller() {

		RSyntaxTextArea textArea = createTextArea("short\nthe longest line\nmedium line");
		textArea.addNotify(); // setFont() only refreshes font metrics if displayable
		Font font = textArea.getFont();
		float before = getPreferredWidth(textArea);

		textArea.setFont(font.deriveFont(font.getSize2D() / 2));

		Assertions.assertTrue(getPreferredWidth(textArea) < before);
		assertPreferredWidthIsLongestLine(textArea, "After making the font smaller");
	}


	@Test
	void testGetPreferredSpan_x_randomEdits() throws BadLocationException {

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 40; i++) {
			sb.append("int value").append(i).append(" = ").append("x".repeat(i % 7 * 5)).append(";\n");
		}
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, sb.toString());
		String[] inserts = { "a", "word ", "\n", "\t", "several words of text", "two\nlines", "x\ny\nz\n" };
		assertRandomEdits(textArea, inserts);
	}


	/**
	 * Like {@link #testGetPreferredSpan_x_randomEdits()}, but with CJK text
	 * and keywords in a larger font.  Upper bounds on these lines' widths are
	 * much looser than for ASCII text in a single font, so more lines are
	 * left unmeasured or measured late.
	 */
	@Test
	void testGetPreferredSpan_x_randomEdits_cjkAndLargerFontForSomeTokens()
			throws BadLocationException {

		String cjk = "\u5DE5"; // CJK character
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 40; i++) {
			sb.append("int value").append(i).append(" = ").append(cjk.repeat(i % 7 * 3)).append(";\n");
		}
		RSyntaxTextArea textArea = createLongestLineTextArea(
			new RSyntaxDocument(SyntaxConstants.SYNTAX_STYLE_JAVA), true);
		textArea.setText(sb.toString());
		String[] inserts = { "a", "public ", "\n", "\t", "\u5DE5\u5DE5\u5DE5", // CJK characters
			"\uD840\uDC00", // U+20000, a CJK Extension B character
			"public static final", "two\nlines", "x\ny\nz\n" };
		assertRandomEdits(textArea, inserts);
	}


	private static void assertRandomEdits(RSyntaxTextArea textArea, String[] inserts)
			throws BadLocationException {

		Document doc = textArea.getDocument();
		Random random = new Random(42);
		for (int i = 0; i < 300; i++) {
			int length = doc.getLength();
			String description;
			if (length > 0 && random.nextBoolean()) {
				int offs = random.nextInt(length);
				int count = 1 + random.nextInt(Math.min(length - offs, random.nextBoolean() ? 3 : 60));
				doc.remove(offs, count);
				description = "remove(" + offs + ", " + count + ")";
			}
			else {
				int offs = random.nextInt(length + 1);
				String text = inserts[random.nextInt(inserts.length)];
				doc.insertString(offs, text, null);
				description = "insertString(" + offs + ", \"" + text + "\")";
			}
			assertPreferredWidthIsLongestLine(textArea, "After edit " + i + ": " + description);
		}
	}


	@Test
	void testEdit_typingOnShortLineMeasuresNoLines() throws BadLocationException {

		CountingDocument doc = new CountingDocument();
		RSyntaxTextArea textArea = createLongestLineTextArea(doc, false);
		textArea.getPreferredSize(); // Lay out the view, as Swing would
		textArea.setText(getManyShortLinesAndOneLongLine());

		doc.tokenListCount = 0;
		doc.insertString(textArea.getLineStartOffset(10), "x", null);

		Assertions.assertEquals(0, doc.tokenListCount);
		assertLongestLineWidthIsMax(textArea);
	}


	@Test
	void testEdit_deletingFromLongestLineMeasuresFewLines() throws BadLocationException {

		CountingDocument doc = new CountingDocument();
		RSyntaxTextArea textArea = createLongestLineTextArea(doc, false);
		textArea.getPreferredSize(); // Lay out the view, as Swing would
		textArea.setText(getManyShortLinesAndOneLongLine());

		int longest = textArea.getLineCount() - 2; // The last line is empty
		for (int i = 0; i < 5; i++) {
			doc.tokenListCount = 0;
			doc.remove(textArea.getLineEndOffset(longest) - 2, 1);
			Assertions.assertTrue(doc.tokenListCount < 10,
				"Too many lines measured: " + doc.tokenListCount);
			assertLongestLineWidthIsMax(textArea);
		}
	}


	/**
	 * Removing the longest line may measure many lines, since none of the
	 * others were measured yet.  Those widths are then cached, so removing
	 * the next longest line doesn't measure them again.
	 */
	@Test
	void testEdit_removingLongestLinesMeasuresEachLineAtMostOnce() throws BadLocationException {

		CountingDocument doc = new CountingDocument();
		RSyntaxTextArea textArea = createLongestLineTextArea(doc, false);
		textArea.getPreferredSize(); // Lay out the view, as Swing would
		textArea.setText(getManyShortLinesAndOneLongLine());

		for (int i = 0; i < 5; i++) {
			int longest = getLongestLine(textArea);
			doc.tokenListCount = 0;
			textArea.replaceRange("", textArea.getLineStartOffset(longest),
				textArea.getLineEndOffset(longest));
			if (i > 0) {
				Assertions.assertTrue(doc.tokenListCount < 10,
					"Too many lines measured on removal " + i + ": " + doc.tokenListCount);
			}
			assertLongestLineWidthIsMax(textArea);
		}
	}


	private static String getManyShortLinesAndOneLongLine() {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 1000; i++) {
			sb.append("short line ").append(i).append('\n');
		}
		sb.append("a much, much longer line than all of the others\n");
		return sb.toString();
	}
}
