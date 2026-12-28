/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.text.*;

import org.fife.ui.SwingRunnerExtension;
import org.fife.ui.rsyntaxtextarea.folding.Fold;
import org.fife.ui.rsyntaxtextarea.folding.FoldManager;
import org.fife.ui.rtextarea.RTextAreaUI;
import org.fife.util.SwingUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;


/**
 * Unit test for the {@link WrappedSyntaxView} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class WrappedSyntaxViewTest extends AbstractRSyntaxTextAreaTest {

	private static final String LONG_CODE = "{\n" +
		"  for if while if for if while if for if while do if while for very long line for if {\n" +
		"    if (willBeCollapsed) {\n" +
		"       willBeCollapsedAndHidden();\n" +
		"    }\n" +
		"    while (nestedConditional) {\n" +
		"\n" + // Purposely empty line
		"      doSomething();\n" +
		"    }\n" +
		"  }\n" +
		"}";


	private static RSyntaxTextArea createWrappingTextArea() {
		return createWrappingTextArea(true);
	}


	private static RSyntaxTextArea createWrappingTextArea(boolean wrapStyleWord) {

		RSyntaxTextArea textArea = createTextArea(LONG_CODE);

		// Collapse the "if (willBeCollapsed)" conditional block
		textArea.getFoldManager().getFold(0).getChild(0).getChild(0).
			setCollapsed(true);

		textArea.setBounds(0, 0, 80, 800); // Make taller
		textArea.setLineWrap(true);
		textArea.setWrapStyleWord(wrapStyleWord);
		textArea.addNotify();
		return textArea;
	}


	private static void testDocumentEvent_happyPath(DocumentEvent.EventType eventType) {

		RSyntaxTextArea textArea = createWrappingTextArea();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		DocumentEvent e = new DocumentEvent() {
			@Override
			public int getOffset() {
				return 0;
			}

			@Override
			public int getLength() {
				return 1;
			}

			@Override
			public Document getDocument() {
				return textArea.getDocument();
			}

			@Override
			public EventType getType() {
				return eventType;
			}

			@Override
			public ElementChange getChange(Element elem) {
				return null;
			}
		};

		Rectangle r = new Rectangle();
		if (eventType == DocumentEvent.EventType.INSERT) {
			view.insertUpdate(e, r, null);
		}
		else if (eventType == DocumentEvent.EventType.REMOVE) {
			view.removeUpdate(e, r, null);
		}
		else {
			view.changedUpdate(e, r, null);
		}
	}


	@Test
	void testWrappedCoordinatesWithTopBorder() throws BadLocationException {
		RSyntaxTextArea textArea = createTextArea("one two three four five six seven eight nine ten");
		textArea.setLineWrap(true);
		textArea.setBorder(BorderFactory.createEmptyBorder(16, 5, 0, 0));

		Rectangle firstRow = textArea.modelToView2D(0).getBounds();
		Assertions.assertEquals(16, firstRow.y);

		// A click on a continuation row should map back into that row.
		int lineHeight = textArea.getLineHeight();
		int offset = textArea.viewToModel2D(new Point(firstRow.x, 16 + lineHeight + lineHeight / 2));
		Assertions.assertTrue(offset > 0);
		Assertions.assertEquals(16 + lineHeight, textArea.modelToView2D(offset).getBounds().y);
	}


	@Test
	void testWrapLongComment() throws BadLocationException {
		assertFirstWrap("// alpha beta gamma delta", "// alpha be", "// alpha ");
		assertFirstWrap("// alpha beta gamma delta", "// alpha", "// alpha ");
		assertFirstWrap("//alphabetagammadelta", "//alphabet", "//alphabet");
	}


	/**
	 * Returns the width {@code BasicTextUI} reserves at the right edge of the
	 * text area for the caret, computed the same way it does.
	 */
	private static int getCaretMargin(RSyntaxTextArea textArea) {
		Object width = textArea.getClientProperty("caretWidth");
		if (!(width instanceof Number)) {
			width = UIManager.get("Caret.width");
		}
		int margin = width instanceof Number ? ((Number)width).intValue() : -1;
		return margin >= 0 ? margin : 1;
	}


	private static void assertFirstWrap(String comment, String fittingText, String firstRow)
		throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, comment);
		textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
		textArea.setBorder(null);
		Token token = textArea.getTokenListForLine(0);
		int width = textArea.getFontMetricsForToken(token).stringWidth(fittingText);
		textArea.setSize(width + getCaretMargin(textArea), 120);
		textArea.setLineWrap(true);

		double firstRowY = textArea.modelToView2D(0).getY();
		Assertions.assertEquals(firstRowY, textArea.modelToView2D(firstRow.length() - 1).getY());
		Assertions.assertEquals(firstRowY + textArea.getLineHeight(),
			textArea.modelToView2D(firstRow.length()).getY());
	}


	@Test
	void testInitialCurrentLineHighlightWithTopBorder() {
		RSyntaxTextArea textArea = createTextArea("first line\nsecond line");
		textArea.setCurrentLineHighlightColor(Color.MAGENTA);
		textArea.setCaretPosition(0);
		textArea.setBorder(BorderFactory.createEmptyBorder(16, 5, 0, 0));

		BufferedImage image = new BufferedImage(textArea.getWidth(), textArea.getHeight(),
			BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		try {
			textArea.paint(g);
		} finally {
			g.dispose();
		}

		int firstRowMiddle = 16 + textArea.getLineHeight() / 2;
		Assertions.assertEquals(Color.MAGENTA.getRGB(), image.getRGB(0, firstRowMiddle));
		Assertions.assertNotEquals(Color.MAGENTA.getRGB(), image.getRGB(0, 15));
	}


	@Test
	void testGetChildAllocation_notAllocatedYet() {

		RSyntaxTextArea textArea = createWrappingTextArea();

		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Rectangle r = new Rectangle();
		Shape childAllocation = view.getChildAllocation(0, r);
		Assertions.assertNull(childAllocation);
	}


	@Test
	void testGetMaximumSpan_happyPath() {

		RSyntaxTextArea textArea = createWrappingTextArea();

		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Assertions.assertTrue(view.getMaximumSpan(View.X_AXIS) > 0);
	}


	@Test
	void testGetMinimumSpan_happyPath() {

		RSyntaxTextArea textArea = createWrappingTextArea();

		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Assertions.assertTrue(view.getMinimumSpan(View.X_AXIS) > 0);
	}


	@Test
	void testGetPreferredSpan_xAxis_happyPath() {

		RSyntaxTextArea textArea = createWrappingTextArea();

		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Assertions.assertTrue(view.getPreferredSpan(View.X_AXIS) > 0);
	}


	@Test
	void testGetPreferredSpan_yAxis_happyPath() {

		RSyntaxTextArea textArea = createWrappingTextArea();

		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Assertions.assertTrue(view.getPreferredSpan(View.Y_AXIS) > 0);
	}


	/**
	 * Layout ({@code getPreferredSize()}) and painting/model-to-view
	 * ({@code getVisibleEditorRect()}) must give the root view the same
	 * width. If they differ (even by the 1px caret margin), the view's width
	 * ping-pongs on every layout/paint cycle and every line is re-wrapped.
	 */
	@Test
	void testWidthStableBetweenLayoutAndModelToView() throws BadLocationException {

		RSyntaxTextArea textArea = createWrappingTextArea();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		textArea.getPreferredSize(); // Sizes the root view, as layout would
		int widthAfterLayout = view.getWidth();

		textArea.modelToView2D(0); // Sizes the root view via getVisibleEditorRect()
		Assertions.assertEquals(widthAfterLayout, view.getWidth());
	}


	@Test
	void testModelToView_3Arg_happyPath() throws BadLocationException {

		RSyntaxTextArea textArea = createWrappingTextArea();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Shape s = view.modelToView(8, textArea.getBounds(), Position.Bias.Forward);
		Assertions.assertNotNull(s);
	}


	@Test
	void testModelToView_3Arg_error_invalidPosition() {

		RSyntaxTextArea textArea = createWrappingTextArea();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		int offs = Integer.MAX_VALUE;
		Assertions.assertThrows(BadLocationException.class, () ->
			view.modelToView(offs, textArea.getBounds(), Position.Bias.Backward));
	}


	@Test
	void testModelToView_5Arg_happyPath() throws BadLocationException {

		RSyntaxTextArea textArea = createWrappingTextArea();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Shape s = view.modelToView(8, Position.Bias.Forward,
			12, Position.Bias.Forward, textArea.getBounds());
		Assertions.assertNotNull(s);
	}


	@Test
	void testNextTabStop_zero() {

		RSyntaxTextArea textArea = createWrappingTextArea();

		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);
		Assertions.assertEquals(0d, view.nextTabStop(0, 0), 0.001);
	}


	@Test
	void testPaint_tallerLines() {
		RSyntaxTextArea textArea = createWrappingTextArea();
		textArea.setLineHeightMultiplier(2f);
		textArea.paint(createTestGraphics(1000, 1000));
	}


	@Test
	void testPaint_noSelection() {
		RSyntaxTextArea textArea = createWrappingTextArea();
		textArea.setEOLMarkersVisible(true);
		textArea.paint(createTestGraphics(1000, 1000));
	}


	@Test
	void testPaint_noSelection_wrapStyleWordFalse() {
		RSyntaxTextArea textArea = createWrappingTextArea(false);
		textArea.paint(createTestGraphics(1000, 1000));
	}


	@Test
	void testPaint_selection_exactlyOneToken() {

		RSyntaxTextArea textArea = createWrappingTextArea();

		// Create a multi-line selection that includes empty lines
		// and starts in the middle of a token
		int selStart = LONG_CODE.indexOf("nestedConditional");
		int selEnd = selStart + "nestedConditional".length();
		textArea.setCaretPosition(selStart);
		textArea.moveCaretPosition(selEnd);

		textArea.paint(createTestGraphics(1000, 1000));
	}


	@Test
	void testPaint_selection_startsInMiddleOfTokenAndSpansMultipleLines() {

		RSyntaxTextArea textArea = createWrappingTextArea();
		textArea.setEOLMarkersVisible(true);

		// Create a multi-line selection that includes empty lines
		// and starts in the middle of a token
		int selStart = LONG_CODE.indexOf("nestedConditional") + 2;
		int selEnd = LONG_CODE.indexOf("}", selStart);
		textArea.setCaretPosition(selStart);
		textArea.moveCaretPosition(selEnd);

		textArea.paint(createTestGraphics(1000, 1000));
	}


	@Test
	void testPaint_selection_wrapStyleWordFalse_startsInMiddleOfTokenAndSpansMultipleLines() {

		RSyntaxTextArea textArea = createWrappingTextArea(false);

		// Create a multi-line selection that includes empty lines
		// and starts in the middle of a token
		int selStart = LONG_CODE.indexOf("nestedConditional") + 2;
		int selEnd = LONG_CODE.indexOf("}", selStart);
		textArea.setCaretPosition(selStart);
		textArea.moveCaretPosition(selEnd);

		textArea.paint(createTestGraphics(1000, 1000));
	}


	/**
	 * Asserts that painting a long wrapped line with a clip that covers only
	 * some of its rows paints those rows exactly as painting the whole text
	 * area does.
	 */
	private static void assertClippedPaintMatchesFullPaint(boolean wrapStyleWord,
			int selStart, int selEnd) {

		// Rows break inside a token only if it's wider than a row, so include
		// long string literals, with and without spaces
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 40; i++) {
			sb.append("int foo").append(i).append(" = bar(1, \"str\");\t/* x */ ");
			if (i % 3 == 0) {
				sb.append("s = \"").append("abcdefghij".repeat(6)).append("\"; ");
			}
			else if (i % 3 == 1) {
				sb.append("s = \"").append("abcde fghij ".repeat(6)).append("\"; ");
			}
		}
		String text = sb.toString() + "\nshort line";
		RSyntaxTextArea textArea = createTextArea(text);
		textArea.setBounds(0, 0, 200, 2000);
		textArea.setLineWrap(true);
		textArea.setWrapStyleWord(wrapStyleWord);
		textArea.setEOLMarkersVisible(true);
		textArea.addNotify();
		textArea.setCaretPosition(selStart);
		textArea.moveCaretPosition(selEnd);

		BufferedImage full = paintToImage(textArea, null);
		int lineHeight = textArea.getLineHeight();
		Rectangle clip = new Rectangle(0, 10 * lineHeight + lineHeight / 3, 200, 3 * lineHeight);
		BufferedImage clipped = paintToImage(textArea, clip);

		for (int y = clip.y; y < clip.y + clip.height; y++) {
			for (int x = clip.x; x < clip.x + clip.width; x++) {
				Assertions.assertEquals(full.getRGB(x, y), clipped.getRGB(x, y),
					"Pixel differs at (" + x + ", " + y + ")");
			}
		}
	}


	private static BufferedImage paintToImage(RSyntaxTextArea textArea, Rectangle clip) {
		BufferedImage image = new BufferedImage(textArea.getWidth(), textArea.getHeight(),
			BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		try {
			if (clip != null) {
				g.setClip(clip);
			}
			textArea.paint(g);
		} finally {
			g.dispose();
		}
		return image;
	}


	@Test
	void testPaint_clipCoversSomeRows_noSelection() {
		assertClippedPaintMatchesFullPaint(true, 0, 0);
	}


	@Test
	void testPaint_clipCoversSomeRows_noSelection_wrapStyleWordFalse() {
		assertClippedPaintMatchesFullPaint(false, 0, 0);
	}


	@Test
	void testPaint_clipCoversSomeRows_selectionStartsAboveClip() {
		assertClippedPaintMatchesFullPaint(true, 3, 700);
	}


	@Test
	void testPaint_clipCoversSomeRows_selectionStartsAboveClip_wrapStyleWordFalse() {
		assertClippedPaintMatchesFullPaint(false, 3, 700);
	}


	@Test
	void testPaint_clipCoversSomeRows_selectionEndsAboveClip() {
		assertClippedPaintMatchesFullPaint(true, 3, 40);
	}


	@Test
	void testGetPreferredSpan_yAxis_excludesLinesHiddenByCollapsedFolds() {

		RSyntaxTextArea textArea = createTextArea(LONG_CODE);
		textArea.setBounds(0, 0, 1000, 800); // Wide enough that no line wraps
		textArea.setLineWrap(true);
		textArea.addNotify();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);
		view.setSize(1000, 800); // Lay out each line's rows
		float expanded = view.getPreferredSpan(View.Y_AXIS);

		// Collapse the "if (willBeCollapsed)" conditional block, hiding its
		// 2 lines
		textArea.getFoldManager().getFold(0).getChild(0).getChild(0).
			setCollapsed(true);
		Assertions.assertEquals(2, textArea.getFoldManager().getHiddenLineCount());
		Assertions.assertEquals(expanded - 2 * textArea.getLineHeight(),
			view.getPreferredSpan(View.Y_AXIS), 0.001);
	}


	/**
	 * Font metrics may change after lines are laid out, e.g. when the text
	 * area is first painted with its real graphics context.  If lines' row
	 * counts aren't recomputed, rows painted past them disappear (#388).
	 */
	@Test
	void testGetPreferredSpan_yAxis_recomputedWhenFontMetricsChange() {

		RSyntaxTextArea textArea = createTextArea(LONG_CODE);
		textArea.setBounds(0, 0, 1000, 800); // Wide enough that no line wraps
		textArea.setLineWrap(true);
		textArea.addNotify();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);
		view.setSize(1000, 800); // Lay out each line's rows
		float before = view.getPreferredSpan(View.Y_AXIS);

		// Make text much wider without changing the line height, then
		// refresh the font metrics
		SyntaxScheme scheme = textArea.getSyntaxScheme();
		for (int i = 0; i < scheme.getStyleCount(); i++) {
			Style style = scheme.getStyle(i);
			if (style != null) {
				Font font = style.font != null ? style.font : textArea.getFont();
				style.font = font.deriveFont(font.getSize2D() * 4);
			}
		}
		textArea.onGraphicsChange();

		view.setSize(1000, 800);
		Assertions.assertTrue(view.getPreferredSpan(View.Y_AXIS) > before);
	}


	@Test
	void testGetPreferredSpan_yAxis_codeFoldingEnabled_nothingCollapsed() {

		RSyntaxTextArea textArea = createTextArea(LONG_CODE);
		textArea.setBounds(0, 0, 1000, 800); // Wide enough that no line wraps
		textArea.setLineWrap(true);
		textArea.addNotify();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);
		view.setSize(1000, 800); // Lay out each line's rows
		float withFolding = view.getPreferredSpan(View.Y_AXIS);

		textArea.setCodeFoldingEnabled(false);
		Assertions.assertEquals(view.getPreferredSpan(View.Y_AXIS), withFolding, 0.001);
	}


	/**
	 * Returns a narrow text area with word wrap on, so long lines wrap.
	 */
	private static RSyntaxTextArea createNarrowWrappingTextArea(String code) {
		RSyntaxTextArea textArea = createTextArea(code);
		textArea.setBounds(0, 0, 150, 800);
		textArea.setLineWrap(true);
		textArea.addNotify();
		return textArea;
	}


	/**
	 * Checks line positions, hit testing and the view's height against a walk
	 * over every line, skipping hidden ones, as {@code getChildAllocation()},
	 * {@code getViewAtPoint()} and {@code getPreferredSpan()} used to do.
	 */
	private static void assertLinePositionsMatchLineByLineWalk(RSyntaxTextArea textArea, String desc) {

		FoldManager fm = textArea.getFoldManager();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);
		view.setSize(textArea.getWidth(), textArea.getHeight());
		Rectangle bounds = new Rectangle(0, 0, textArea.getWidth(), textArea.getHeight());

		int y = 0;
		int lineCount = view.getViewCount();
		for (int line = 0; line < lineCount; line++) {
			if (fm.isLineHidden(line)) {
				continue;
			}
			int span = Math.round(view.getView(line).getPreferredSpan(View.Y_AXIS));
			Rectangle alloc = view.getChildAllocation(line, bounds).getBounds();
			Assertions.assertEquals(y, alloc.y, desc + ", line " + line);
			for (int testY : new int[] { y, y + span / 2, y + span - 1 }) {
				Rectangle r = new Rectangle(bounds);
				Assertions.assertSame(view.getView(line), view.getViewAtPoint(0, testY, r),
					desc + ", line " + line + ", y " + testY);
				Assertions.assertEquals(y, r.y, desc + ", line " + line + ", y " + testY);
			}
			y += span;
		}

		// Below all text: the last line
		Rectangle r = new Rectangle(bounds);
		Assertions.assertSame(view.getView(lineCount - 1), view.getViewAtPoint(0, y + 1000, r), desc);

		Assertions.assertEquals(y, view.getPreferredSpan(View.Y_AXIS), 0.001, desc + ": preferred height");
	}


	@Test
	void testGetChildAllocationAndGetViewAtPoint_matchLineByLineWalk_randomCollapsedFolds() {

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 20; i++) {
			sb.append(LONG_CODE).append('\n');
		}
		String code = sb.toString();

		Random random = new Random(7);
		for (int round = 0; round < 15; round++) {

			RSyntaxTextArea textArea = createNarrowWrappingTextArea(code);
			FoldManager fm = textArea.getFoldManager();
			List<Fold> all = new ArrayList<>();
			for (int i = 0; i < fm.getFoldCount(); i++) {
				addFoldAndDescendants(fm.getFold(i), all);
			}
			for (Fold fold : all) {
				if (random.nextInt(4) == 0) {
					fold.setCollapsed(true);
				}
			}

			assertLinePositionsMatchLineByLineWalk(textArea, "Round " + round);
		}
	}


	/**
	 * Returns a narrow wrapping text area whose code has folds with no end:
	 * the outer fold (lines 0-8) and its second child (5-8), for "{"s that are
	 * never closed.  Its first child (1-3) is closed.
	 */
	private static RSyntaxTextArea createTextAreaWithUnclosedFolds() {

		String code =
			"void f() {\n" +
			"  if (a) {\n" +
			"    x(); a very long line that wraps a few times when the text area is narrow;\n" +
			"  }\n" +
			"  y();\n" +
			"  while (b) {\n" +
			"    z(); another long line that wraps a few times in a narrow text area;\n" +
			"    w();\n" +
			"    v();";
		RSyntaxTextArea textArea = createNarrowWrappingTextArea(code);

		Fold outer = textArea.getFoldManager().getFold(0);
		Assertions.assertEquals(Integer.MAX_VALUE, outer.getEndOffset());
		Assertions.assertEquals(8, outer.getEndLine());
		Assertions.assertEquals(2, outer.getChildCount());
		Assertions.assertEquals(3, outer.getChild(0).getEndLine());
		Assertions.assertEquals(Integer.MAX_VALUE, outer.getChild(1).getEndOffset());
		Assertions.assertEquals(8, outer.getChild(1).getEndLine());
		return textArea;
	}


	@Test
	void testGetChildAllocationAndGetViewAtPoint_unclosedFolds_nothingCollapsed() {
		RSyntaxTextArea textArea = createTextAreaWithUnclosedFolds();
		assertLinePositionsMatchLineByLineWalk(textArea, "Nothing collapsed");
	}


	@Test
	void testGetChildAllocationAndGetViewAtPoint_unclosedFolds_outerFoldCollapsed() {
		RSyntaxTextArea textArea = createTextAreaWithUnclosedFolds();
		textArea.getFoldManager().getFold(0).setCollapsed(true);
		Assertions.assertEquals(8, textArea.getFoldManager().getHiddenLineCount());
		assertLinePositionsMatchLineByLineWalk(textArea, "Outer fold collapsed");
	}


	@Test
	void testGetChildAllocationAndGetViewAtPoint_unclosedFolds_unclosedChildCollapsed() {
		RSyntaxTextArea textArea = createTextAreaWithUnclosedFolds();
		textArea.getFoldManager().getFold(0).getChild(1).setCollapsed(true);
		Assertions.assertEquals(3, textArea.getFoldManager().getHiddenLineCount());
		assertLinePositionsMatchLineByLineWalk(textArea, "Unclosed child collapsed");
	}


	@Test
	void testGetChildAllocationAndGetViewAtPoint_unclosedFolds_bothChildrenCollapsed() {
		RSyntaxTextArea textArea = createTextAreaWithUnclosedFolds();
		textArea.getFoldManager().getFold(0).getChild(0).setCollapsed(true);
		textArea.getFoldManager().getFold(0).getChild(1).setCollapsed(true);
		Assertions.assertEquals(5, textArea.getFoldManager().getHiddenLineCount());
		assertLinePositionsMatchLineByLineWalk(textArea, "Both children collapsed");
	}


	private static void addFoldAndDescendants(Fold fold, List<Fold> all) {
		all.add(fold);
		for (int i = 0; i < fold.getChildCount(); i++) {
			addFoldAndDescendants(fold.getChild(i), all);
		}
	}


	/**
	 * Breaks a row as {@code calculateBreakPosition()} did before it measured
	 * long tokens in prefixes, for comparison.
	 */
	private static int calculateBreakPositionMeasuringWholeTokens(WrappedSyntaxView view,
			RSyntaxTextArea textArea, int p0, Token tokenList, float x0) {
		int p = p0;
		float currentWidth = view.getWrapWidth();
		for (Token t = tokenList; t != null && t.isPaintable(); t = t.getNextToken()) {
			float tokenWidth = t.getWidth(textArea, view, x0);
			if (tokenWidth > currentWidth) {
				if (p == p0) {
					// Same as calculateBreakPosition() from here on
					return view.calculateBreakPosition(p0, t, x0);
				}
				return t.isWhitespace() ? p + t.length() : p;
			}
			currentWidth -= tokenWidth;
			x0 += tokenWidth;
			p += t.length();
		}
		return p + 1;
	}


	@Test
	void testCalculateBreakPosition_longTokens_sameAsMeasuringWholeTokens() {

		// Tokens around the prefix length, and much longer, with rows both
		// narrower and wider than the prefix
		for (int tokenLength : new int[] { 255, 256, 257, 600, 5000 }) {
			for (int width : new int[] { 150, 3000 }) {

				StringBuilder sb = new StringBuilder("int x = \"");
				for (int i = 0; i < tokenLength; i++) {
					sb.append((char)('a' + i % 26));
				}
				sb.append("\"; y = z;");
				RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, sb.toString());
				textArea.setBounds(0, 0, width, 800);
				textArea.setLineWrap(true);
				textArea.addNotify();
				WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
					getRootView(textArea).getView(0);
				view.setSize(width, 800);

				// Break every row as painting does: each starting at the left edge
				Token tokenList = textArea.getTokenListForLine(0);
				int p0 = 0;
				int end = textArea.getDocument().getLength();
				int rows = 0;
				while (p0 < end) {
					tokenList = TokenUtils.getSubTokenList(tokenList, p0, new TokenImpl());
					int expected = calculateBreakPositionMeasuringWholeTokens(view, textArea, p0, tokenList, 0);
					int actual = view.calculateBreakPosition(p0, tokenList, 0);
					Assertions.assertEquals(expected, actual,
						"Token length " + tokenLength + ", width " + width + ", row starting at " + p0);
					p0 = actual > p0 ? actual : p0 + 1;
					rows++;
				}
				Assertions.assertTrue(width > 1000 || rows > 1, "Expected the line to wrap");
			}
		}
	}


	/**
	 * Every row of a wrapped line starts at the left edge, so tabs in later
	 * rows must be measured from there everywhere: when painting, counting
	 * rows, and mapping between offsets and points.
	 */
	@Test
	void testModelToViewAndViewToModel_tabsInWrappedRows_agree() throws BadLocationException {

		StringBuilder sb = new StringBuilder();
		while (sb.length() < 600) {
			sb.append("word\tanother word\t\tx ");
		}
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE, sb.toString());
		textArea.setBounds(0, 0, 300, 800);
		textArea.setLineWrap(true);
		textArea.addNotify();
		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);
		view.setSize(300, 800);

		int length = textArea.getDocument().getLength();
		Rectangle last = null;
		for (int offs = 0; offs <= length; offs++) {
			Rectangle r = textArea.modelToView2D(offs).getBounds();
			int back = textArea.viewToModel2D(new Point(r.x, r.y + r.height / 2));
			Assertions.assertEquals(offs, back, "Offset " + offs + " at " + r);
			last = r;
		}
		Assertions.assertTrue(last.y > 0, "Expected the line to wrap");

		// The line's height has as many rows as modelToView() uses
		Assertions.assertEquals(last.y + textArea.getLineHeight(),
			view.getPreferredSpan(View.Y_AXIS), 0.001);
	}


	@Test
	void testRemoveUpdate_happyPath() {
		testDocumentEvent_happyPath(DocumentEvent.EventType.REMOVE);
	}


	@Test
	void testYForLine_happyPath() throws BadLocationException {

		RSyntaxTextArea textArea = createWrappingTextArea();

		WrappedSyntaxView view = (WrappedSyntaxView)textArea.getUI().
			getRootView(textArea).getView(0);

		Rectangle r = new Rectangle(0, 0, 100, 100);
		view.yForLine(r, 0);
	}


	@Test
	void testFitsOnOneRow_shortAsciiLine() {
		RSyntaxTextArea textArea = createRowCountTextArea("abc", false, false);
		Assertions.assertTrue(getView(textArea).fitsOnOneRow(0, 3));
	}


	@Test
	void testFitsOnOneRow_lineTooLong() {
		String text = repeat("x", 500);
		RSyntaxTextArea textArea = createRowCountTextArea(text, false, false);
		Assertions.assertFalse(getView(textArea).fitsOnOneRow(0, text.length()));
	}


	@Test
	void testFitsOnOneRow_unusuallyWideChars() {
		// U+FDFD is one of the widest glyphs in Unicode; U+12000 is cuneiform
		for (String text : new String[] { "a﷽", "a𒀀" }) {
			RSyntaxTextArea textArea = createRowCountTextArea(text, false, false);
			Assertions.assertFalse(getView(textArea).fitsOnOneRow(0, text.length()), text);
		}
	}


	@Test
	void testFitsOnOneRow_calculateBreakPositionOverridden() {
		RSyntaxTextArea textArea = createRowCountTextArea("abc", false, true);
		Assertions.assertFalse(getView(textArea).fitsOnOneRow(0, 3));
	}


	/**
	 * The {@code fitsOnOneRow()} shortcut must never change the number of rows
	 * a line wraps to.  This compares the row count of each line against a
	 * view that always tokenizes and measures each line.
	 */
	@Test
	void testRowCountsMatchFullMeasurement() {
		assertRowCountsMatchFullMeasurement(false);
	}


	/**
	 * Like {@link #testRowCountsMatchFullMeasurement()}, but some token types
	 * are rendered in a larger, bold font.
	 */
	@Test
	void testRowCountsMatchFullMeasurement_largerFontForSomeTokens() {
		assertRowCountsMatchFullMeasurement(true);
	}


	private static void assertRowCountsMatchFullMeasurement(boolean largerKeywordFont) {

		String[] samples = {
			"x", "ab cd ", "public ", "\tx", "\t\tab ", "工", "工中 ",
			"𠀀", // U+20000, a CJK Extension B character
			"😀 ", // An emoji
			"a\t工\t11796 ", // Like the file in issue #736
		};
		StringBuilder sb = new StringBuilder();
		for (String sample : samples) {
			for (int count = 0; count <= 40; count++) {
				sb.append(repeat(sample, count)).append('\n');
			}
		}
		String text = sb.toString();

		RSyntaxTextArea textArea = createRowCountTextArea(text, largerKeywordFont, false);
		RSyntaxTextArea reference = createRowCountTextArea(text, largerKeywordFont, true);
		WrappedSyntaxView view = getView(textArea);
		WrappedSyntaxView referenceView = getView(reference);

		int shortcutCount = 0;
		int multiRowCount = 0;
		for (int i = 0; i < view.getViewCount(); i++) {
			int rows = getRowCount(textArea, view, i);
			Element line = textArea.getDocument().getDefaultRootElement().getElement(i);
			int lineIndex = i;
			Assertions.assertEquals(getRowCount(reference, referenceView, i), rows,
				() -> "Row count differs for line " + lineIndex + ": '" +
					text.substring(line.getStartOffset(), line.getEndOffset() - 1) + "'");
			if (view.fitsOnOneRow(line.getStartOffset(), line.getEndOffset() - 1)) {
				shortcutCount++;
			}
			if (rows > 1) {
				multiRowCount++;
			}
		}

		// Sanity checks that both code paths were exercised
		Assertions.assertTrue(shortcutCount > 0, "Shortcut never used");
		Assertions.assertTrue(multiRowCount > 0, "No lines wrapped");
	}


	/**
	 * Creates a wrapping text area for row count tests.
	 *
	 * @param text The text.
	 * @param largerKeywordFont Whether to render keywords in a larger, bold
	 *        font.
	 * @param alwaysMeasure If {@code true}, the view will override
	 *        {@code calculateBreakPosition()}, which turns off the
	 *        {@code fitsOnOneRow()} shortcut.
	 * @return The text area.
	 */
	private static RSyntaxTextArea createRowCountTextArea(String text,
			boolean largerKeywordFont, boolean alwaysMeasure) {

		RSyntaxTextArea textArea = new RSyntaxTextArea() {
			@Override
			public Graphics getGraphics() {
				return createTestGraphics();
			}

			@Override
			protected RTextAreaUI createRTextAreaUI() {
				return new RSyntaxTextAreaUI(this) {
					@Override
					public View create(Element elem) {
						if (!alwaysMeasure || !getRTextArea().getLineWrap()) {
							return super.create(elem);
						}
						return new WrappedSyntaxView(elem) {
							@Override
							protected int calculateBreakPosition(int p0, Token tokenList, float x0) {
								return super.calculateBreakPosition(p0, tokenList, x0);
							}
						};
					}
				};
			}
		};

		textArea.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_JAVA);
		textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
		if (largerKeywordFont) {
			SyntaxScheme scheme = (SyntaxScheme)textArea.getSyntaxScheme().clone();
			scheme.getStyle(TokenTypes.RESERVED_WORD).font =
				new Font(Font.SERIF, Font.BOLD, 22);
			textArea.setSyntaxScheme(scheme);
		}
		textArea.setBorder(null);
		textArea.setBounds(0, 0, 300, 800);
		textArea.setLineWrap(true);
		textArea.addNotify();
		textArea.setText(text);

		// Size the view as layout would, so row counts are computed
		textArea.getPreferredSize();
		return textArea;
	}


	private static int getRowCount(RSyntaxTextArea textArea, WrappedSyntaxView view, int line) {
		return Math.round(view.getView(line).getPreferredSpan(View.Y_AXIS) /
			textArea.getLineHeight());
	}


	private static WrappedSyntaxView getView(RSyntaxTextArea textArea) {
		return (WrappedSyntaxView)textArea.getUI().getRootView(textArea).getView(0);
	}


	private static String repeat(String s, int count) {
		return s.repeat(count);
	}


	private static final String UP_DOWN_TEXT = "short\n" +
		"\n" +
		"public class Foo { int x = 1; String s = \"a long string literal\"; } // comment\n" +
		"\tTabbed\tline\twith\ttabs and words that will wrap around more than once\n" +
		"aVeryLongIdentifierWithNoSpacesThatMustBeBrokenInsideTheToken0123456789\n" +
		"trailing spaces then wrap                                                  \n" +
		"x\n" +
		"last line has no newline and is long enough to wrap a couple of times";


	private static RSyntaxTextArea createUpDownTextArea(String syntaxStyle,
			Font font, int width, boolean wrapStyleWord, boolean fractionalMetrics) {
		RSyntaxTextArea textArea = createTextArea(syntaxStyle, UP_DOWN_TEXT);
		if (font != null) {
			textArea.setFont(font);
		}
		textArea.setFractionalFontMetricsEnabled(fractionalMetrics);
		textArea.setLineWrap(true);
		textArea.setWrapStyleWord(wrapStyleWord);
		textArea.setBounds(0, 0, width, 2000);
		textArea.addNotify();
		paintOnce(textArea);
		return textArea;
	}


	/**
	 * Paints a text area once.  {@code BasicTextUI.getNextVisualPositionFrom()}
	 * returns {@code -1} until the component has been painted.
	 */
	private static void paintOnce(RSyntaxTextArea textArea) {
		BufferedImage image = new BufferedImage(textArea.getWidth(), 100, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		try {
			textArea.paint(g);
		} finally {
			g.dispose();
		}
	}


	/**
	 * Returns where Swing's default implementation moves the caret.
	 * {@code View.getNextVisualPositionFrom()} computes it this way, and
	 * the root view keeps the caret where it is when that returns
	 * {@code -1} (moving up from the first row).
	 */
	@SuppressWarnings("deprecation")
	private static int getSwingPositionAboveOrBelow(RSyntaxTextArea textArea, int pos,
			boolean north) throws BadLocationException {
		Point magic = textArea.getCaret().getMagicCaretPosition();
		int x = magic != null ? magic.x : textArea.modelToView(pos).x;
		int next = north ? Utilities.getPositionAbove(textArea, pos, x) :
			Utilities.getPositionBelow(textArea, pos, x);
		return next == -1 ? pos : next;
	}


	private static void assertUpDownMatchesSwing(RSyntaxTextArea textArea, boolean everyX)
			throws BadLocationException {

		int[] magicXs = { Integer.MIN_VALUE, -5, 0, 3, 17, 40, 41, 77, 150, 299, 5000 };
		Position.Bias[] bias = new Position.Bias[1];
		int length = textArea.getDocument().getLength();

		for (int magicX : magicXs) {
			textArea.getCaret().setMagicCaretPosition(
				magicX == Integer.MIN_VALUE ? null : new Point(magicX, 0));
			for (int pos = 0; pos <= length; pos++) {
				for (int direction : new int[] { SwingConstants.NORTH, SwingConstants.SOUTH }) {
					boolean north = direction == SwingConstants.NORTH;
					int expected = getSwingPositionAboveOrBelow(textArea, pos, north);
					int actual = textArea.getUI().getNextVisualPositionFrom(textArea, pos,
						Position.Bias.Forward, direction, bias);
					int finalPos = pos;
					Assertions.assertEquals(expected, actual, () -> (north ? "Up" : "Down") +
						" from " + finalPos + ", magic x " + magicX + ", font " + textArea.getFont() +
						", width " + textArea.getWidth());
				}
			}
		}

		if (!everyX) {
			return;
		}

		// The result depends only on the row and x, so try every x from the
		// first offset of each row
		int lastY = Integer.MIN_VALUE;
		for (int pos = 0; pos <= length; pos++) {
			int y = SwingUtils.getBounds(textArea, pos).y;
			if (y == lastY) {
				continue;
			}
			lastY = y;
			for (int x = -2; x <= textArea.getWidth() + 2; x++) {
				textArea.getCaret().setMagicCaretPosition(new Point(x, 0));
				for (int direction : new int[] { SwingConstants.NORTH, SwingConstants.SOUTH }) {
					boolean north = direction == SwingConstants.NORTH;
					int expected = getSwingPositionAboveOrBelow(textArea, pos, north);
					int actual = textArea.getUI().getNextVisualPositionFrom(textArea, pos,
						Position.Bias.Forward, direction, bias);
					int finalPos = pos;
					int finalX = x;
					Assertions.assertEquals(expected, actual, () -> (north ? "Up" : "Down") +
						" from " + finalPos + ", magic x " + finalX + ", font " + textArea.getFont() +
						", width " + textArea.getWidth());
				}
			}
		}
	}


	@Test
	void testGetNextVisualPositionFrom_upDown_matchesSwing() throws BadLocationException {
		Font[] fonts = { null, new Font(Font.SANS_SERIF, Font.PLAIN, 13), new Font(Font.SERIF, Font.BOLD, 15) };
		for (String style : new String[] { SyntaxConstants.SYNTAX_STYLE_NONE, SyntaxConstants.SYNTAX_STYLE_JAVA }) {
			for (Font font : fonts) {
				for (int width : new int[] { 90, 300 }) {
					for (boolean wrapStyleWord : new boolean[] { true, false }) {
						// Fractional metrics give fractional x-coordinates
						for (boolean fractionalMetrics : new boolean[] { false, true }) {
							RSyntaxTextArea textArea = createUpDownTextArea(style, font, width,
								wrapStyleWord, fractionalMetrics);
							Assertions.assertInstanceOf(WrappedSyntaxView.class,
								textArea.getUI().getRootView(textArea).getView(0));
							assertUpDownMatchesSwing(textArea, true);
						}
					}
				}
			}
		}
	}


	private static final String FOLDED_CODE = "int top_level_variable = 42;\n" +
		"class A {\n    int a;\n    void foo() {\n        bar(1, 2, 3);\n    }\n}\n" +
		"class B extends A {\n\tvoid someMethod() {\n\t\tif (true) {\n\t\t\tfoo();\n\t\t}\n\t}\n\tint b;\n}\n" +
		"\n" +
		"class C {\n    int c;\n}";


	/**
	 * Creates a word-wrapped text area with some folds collapsed.
	 *
	 * @param collapsed For each top-level fold, whether to collapse it
	 *        ({@code 'x'}), its first child ({@code 'c'}), or neither.
	 */
	private static RSyntaxTextArea createFoldedTextArea(int width, String collapsed) {
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, FOLDED_CODE);
		textArea.setCodeFoldingEnabled(true);
		textArea.getFoldManager().reparse();
		Assertions.assertEquals(collapsed.length(), textArea.getFoldManager().getFoldCount());
		for (int i = 0; i < collapsed.length(); i++) {
			Fold fold = textArea.getFoldManager().getFold(i);
			if (collapsed.charAt(i) == 'x') {
				fold.setCollapsed(true);
			}
			else if (collapsed.charAt(i) == 'c') {
				fold.getChild(0).setCollapsed(true);
			}
		}
		textArea.setLineWrap(true);
		textArea.setBounds(0, 0, width, 2000);
		textArea.addNotify();
		paintOnce(textArea);
		return textArea;
	}


	/**
	 * Up and down should act as if hidden lines weren't in the document, so
	 * this compares them to a text area without those lines.
	 */
	@ParameterizedTest
	@CsvSource({
		"1000,x--", "1000,-x-", "1000,--x", "1000,xxx", "1000,-c-", "1000,cc-", "1000,xcx",
		"90,x--", "90,-x-", "90,--x", "90,xxx", "90,-c-", "90,cc-", "90,xcx"
	})
	void testGetNextVisualPositionFrom_upDown_skipsHiddenLines(int width, String collapsed)
			throws BadLocationException {

		RSyntaxTextArea textArea = createFoldedTextArea(width, collapsed);
		FoldManager fm = textArea.getFoldManager();
		Assertions.assertTrue(fm.getHiddenLineCount() > 0);

		// The offsets in textArea of each char in visible lines
		List<Integer> visibleOffsets = new ArrayList<>();
		StringBuilder visibleText = new StringBuilder();
		for (int line = 0; line < textArea.getLineCount(); line++) {
			if (!fm.isLineHidden(line)) {
				int end = textArea.getLineEndOffset(line);
				for (int offs = textArea.getLineStartOffset(line); offs < end; offs++) {
					visibleOffsets.add(offs);
					visibleText.append(textArea.getText(offs, 1));
				}
			}
		}
		if (fm.isLineHidden(textArea.getLineCount() - 1)) {
			// The newline of the last visible line is now the end of the document
			visibleText.setLength(visibleText.length() - 1);
		}
		else {
			visibleOffsets.add(textArea.getDocument().getLength());
		}

		RSyntaxTextArea visible = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, visibleText.toString());
		visible.setLineWrap(true);
		visible.setBounds(0, 0, width, 2000);
		visible.addNotify();
		paintOnce(visible);

		Position.Bias[] bias = new Position.Bias[1];
		for (int x = -2; x <= width + 2; x += 5) {
			for (int i = 0; i < visibleOffsets.size(); i++) {
				int offs = visibleOffsets.get(i);
				for (int direction : new int[] { SwingConstants.NORTH, SwingConstants.SOUTH }) {
					textArea.getCaret().setMagicCaretPosition(new Point(x, 0));
					visible.getCaret().setMagicCaretPosition(new Point(x, 0));
					int expected = visibleOffsets.get(getSwingPositionAboveOrBelow(visible, i,
						direction == SwingConstants.NORTH));
					int actual = textArea.getUI().getNextVisualPositionFrom(textArea, offs,
						Position.Bias.Forward, direction, bias);
					int finalX = x;
					Assertions.assertEquals(expected, actual, () ->
						(direction == SwingConstants.NORTH ? "Up" : "Down") + " from " + offs +
						", magic x " + finalX);
				}
			}
		}
	}


	@Test
	void testGetNextVisualPositionFrom_upDown_fromHiddenLine() throws BadLocationException {
		RSyntaxTextArea textArea = createFoldedTextArea(1000, "x--");
		textArea.getCaret().setMagicCaretPosition(new Point(0, 0));
		int hidden = FOLDED_CODE.indexOf("bar");
		Position.Bias[] bias = new Position.Bias[1];
		Assertions.assertEquals(FOLDED_CODE.indexOf("class A"), textArea.getUI().getNextVisualPositionFrom(
			textArea, hidden, Position.Bias.Forward, SwingConstants.NORTH, bias));
		Assertions.assertEquals(FOLDED_CODE.indexOf("class B"), textArea.getUI().getNextVisualPositionFrom(
			textArea, hidden, Position.Bias.Forward, SwingConstants.SOUTH, bias));
	}


	/**
	 * Tests the actions the arrow keys run.  The caret's navigation filter
	 * moves it out of hidden lines, but not to the right line or column, and
	 * not when selecting.
	 */
	@ParameterizedTest
	@CsvSource({
		DefaultEditorKit.upAction + ",-1", DefaultEditorKit.selectionUpAction + ",-1",
		DefaultEditorKit.downAction + ",1", DefaultEditorKit.selectionDownAction + ",1"
	})
	void testUpDownActions_collapsedFolds_moveToNextVisibleLine(String action, int delta)
			throws BadLocationException {

		RSyntaxTextArea textArea = createFoldedTextArea(1000, "xxx");
		FoldManager fm = textArea.getFoldManager();
		List<Integer> visibleLines = new ArrayList<>();
		for (int line = 0; line < textArea.getLineCount(); line++) {
			if (!fm.isLineHidden(line)) {
				visibleLines.add(line);
			}
		}
		Assertions.assertEquals(5, visibleLines.size());

		for (int i = 0; i < visibleLines.size(); i++) {
			if (i + delta < 0 || i + delta >= visibleLines.size()) {
				continue;
			}
			int start = textArea.getLineStartOffset(visibleLines.get(i));
			int length = textArea.getLineEndOffset(visibleLines.get(i)) - 1 - start;
			int targetStart = textArea.getLineStartOffset(visibleLines.get(i + delta));
			int targetLength = textArea.getLineEndOffset(visibleLines.get(i + delta)) - 1 - targetStart;

			// The font is monospaced, so the caret should stay in the same column
			for (int col = 0; col <= length; col++) {
				textArea.setCaretPosition(start + col);
				textArea.getCaret().setMagicCaretPosition(null);
				textArea.getActionMap().get(action).actionPerformed(
					new ActionEvent(textArea, ActionEvent.ACTION_PERFORMED, null));
				Assertions.assertEquals(targetStart + Math.min(col, targetLength),
					textArea.getCaretPosition(), action + " from " + (start + col));
			}
		}
	}


	@Test
	void testGetNextVisualPositionFrom_upDown_pastLargeCollapsedFoldIsFast() throws BadLocationException {

		// Each up/down used to call modelToView() once per hidden char
		String code = "class A {\n" + "    int value = compute(1, 2);\n".repeat(5_000) + "}\nclass B {\n}\n";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, code);
		textArea.setCodeFoldingEnabled(true);
		textArea.getFoldManager().reparse();
		textArea.getFoldManager().getFold(0).setCollapsed(true);
		textArea.setLineWrap(true);
		textArea.setBounds(0, 0, 800, 1000);
		textArea.addNotify();
		paintOnce(textArea);

		int classB = code.indexOf("class B");
		int pos = classB;
		long start = System.nanoTime();
		for (int i = 0; i < 20; i++) {
			pos = textArea.getUI().getNextVisualPositionFrom(textArea, pos,
				Position.Bias.Forward, i % 2 == 0 ? SwingConstants.NORTH : SwingConstants.SOUTH,
				new Position.Bias[1]);
			Assertions.assertEquals(i % 2 == 0 ? 0 : classB, pos);
		}
		long millis = (System.nanoTime() - start) / 1_000_000;
		Assertions.assertTrue(millis < 500, "20 ups/downs took " + millis + " ms");
	}


	@Test
	void testGetNextVisualPositionFrom_upDown_kerningAndLigatures_matchesSwing()
			throws BadLocationException {
		// Prefixes are measured with a TextLayout, which is slow, so this
		// skips trying every x
		Map<TextAttribute, Object> attrs = new HashMap<>();
		attrs.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
		attrs.put(TextAttribute.LIGATURES, TextAttribute.LIGATURES_ON);
		Font font = new Font(Font.SERIF, Font.PLAIN, 14).deriveFont(attrs);
		RSyntaxTextArea textArea = createUpDownTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			font, 160, true, true);
		assertUpDownMatchesSwing(textArea, false);
	}


	@Test
	void testGetNextVisualPositionFrom_upDown_longLineIsFast() throws BadLocationException {

		// Each up/down used to call modelToView() once per char in two rows,
		// each measuring the line from its start
		StringBuilder sb = new StringBuilder();
		while (sb.length() < 100_000) {
			sb.append("the quick brown fox jumps over the lazy dog ");
		}
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE, sb.toString());
		textArea.setLineWrap(true);
		textArea.setBounds(0, 0, 800, 100_000);
		textArea.addNotify();
		paintOnce(textArea);

		int pos = sb.length() / 2;
		long start = System.nanoTime();
		for (int i = 0; i < 20; i++) {
			pos = textArea.getUI().getNextVisualPositionFrom(textArea, pos,
				Position.Bias.Forward, i % 2 == 0 ? SwingConstants.SOUTH : SwingConstants.NORTH,
				new Position.Bias[1]);
		}
		long millis = (System.nanoTime() - start) / 1_000_000;
		Assertions.assertTrue(millis < 500, "20 ups/downs took " + millis + " ms");
	}

}
