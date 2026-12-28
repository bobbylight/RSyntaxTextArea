/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.text.TabExpander;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;


/**
 * Unit tests for the {@link DefaultTokenPainter} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class DefaultTokenPainterTest extends AbstractRSyntaxTextAreaTest {

	private RSyntaxTextArea textArea;
	private Graphics2D g2d;
	private TabExpander e;


	@BeforeEach
	void setUp() {
		textArea = createTextArea();
		textArea.addNotify();
		textArea.setAntiAliasingEnabled(false); // Needed to create font metrics cache
		g2d  = createTestGraphics();
		e = (x, tabOffset) -> x + 50;
	}


	@Test
	void testNextX_noTabs() {
		char[] chars = "// this is a comment".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.COMMENT_DOCUMENTATION, 0);
		DefaultTokenPainter dtp = new DefaultTokenPainter();
		float paintX = dtp.paintImpl(t, g2d, 0, 0, textArea, e, 0, false, false);
		float nextXX = dtp.nextX(t, t.length(), 0, textArea, e);

		Assertions.assertEquals(paintX, nextXX, 0.0001);
	}


	@Test
	void testNextX_withTabs_startingAtZeroXOffs() {
		char[] chars = "\t".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.WHITESPACE, 0);
		DefaultTokenPainter dtp = new DefaultTokenPainter();
		float paintX = dtp.paintImpl(t, g2d, 0, 0, textArea, e, 0, false, false);
		float nextXX = dtp.nextX(t, t.length(), 0, textArea, e);

		Assertions.assertEquals(paintX, nextXX, 0.0001);
	}


	@Test
	void testNextX_withTabs_startingAtNonZeroXOffs() {
		char[] chars = "\t".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.WHITESPACE, 0);
		DefaultTokenPainter dtp = new DefaultTokenPainter();

		for (int xOffs = 0; xOffs < 20; xOffs++) {
			float paintX = dtp.paintImpl(t, g2d, xOffs, 0, textArea, e, 0, false, false);
			float nextXX = dtp.nextX(t, t.length(), xOffs, textArea, e);

			Assertions.assertEquals(paintX, nextXX, 0.0001,
				"unexpected value from nextX for xOffs: " + xOffs);
		}
	}


	@Test
	void testPaintBackground_defaultLineHeight_coversFontHeight() {
		Graphics2D g = Mockito.mock(Graphics2D.class);

		new DefaultTokenPainter().paintBackground(5, 50, 10, 17, g, 13, textArea, Color.PINK);

		Mockito.verify(g).fill(new Rectangle2D.Float(5, 37, 10, 17));
	}


	@Test
	void testPaintBackground_tallerLines_coversWholeLine() {
		textArea.setLineHeightMultiplier(2f);
		int extraHeight = textArea.getLineHeight() - textArea.getActualLineHeight();
		Graphics2D g = Mockito.mock(Graphics2D.class);

		new DefaultTokenPainter().paintBackground(5, 50, 10, 17, g, 13, textArea, Color.PINK);

		// Offset by whole pixels, as the text is when centered in the line
		Mockito.verify(g).fill(new Rectangle2D.Float(5, 37 - extraHeight / 2, 10, 17 + extraHeight));
	}


	@Test
	void testPaint_6args_matches_7args_with_0_clipStart() {
		char[] chars = "\t".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.WHITESPACE, 0);
		DefaultTokenPainter dtp = new DefaultTokenPainter();

		float result6Arg = dtp.paint(t, g2d, 0, 0, textArea, e);
		float result7Arg = dtp.paint(t, g2d, 0, 0, textArea, e, 0);
		Assertions.assertEquals(result6Arg, result7Arg);
	}


	@Test
	void testPaint_7args_matches_8args_with_0_clipStart() {
		char[] chars = "\t".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.WHITESPACE, 0);
		DefaultTokenPainter dtp = new DefaultTokenPainter();

		float result6Arg = dtp.paint(t, g2d, 0, 0, textArea, e, 0);
		float result7ArgNoBG = dtp.paint(t, g2d, 0, 0, textArea, e, 0, false);
		Assertions.assertEquals(result6Arg, result7ArgNoBG);

		float result7ArgWithBG = dtp.paint(t, g2d, 0, 0, textArea, e, 0, true);
		Assertions.assertEquals(result6Arg, result7ArgWithBG);
	}


	@Test
	void testPaintImpl_notSelected_noSTC() {
		testPaintImplImpl(textArea, g2d, e, false, false);
	}


	@Test
	void testPaintImpl_notSelected_sTC() {
		testPaintImplImpl(textArea, g2d, e, false, true);
	}


	@Test
	void testPaintImpl_selected_noSTC() {
		testPaintImplImpl(textArea, g2d, e, true, false);
	}


	@Test
	void testPaintImpl_selected_sTC() {
		testPaintImplImpl(textArea, g2d, e, true, true);
	}


	private static void testPaintImplImpl(RSyntaxTextArea textArea, Graphics2D g2d,
										  TabExpander e, boolean selected, boolean useSTC) {
		// For running through long code path
		Style style = textArea.getSyntaxScheme().getStyle(TokenTypes.COMMENT_DOCUMENTATION);
		style.background = Color.PINK;
		style.underline = true;

		char[] chars = "\t\tThis is an   unrealistic\ftoken\t\tbut whatever".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.COMMENT_DOCUMENTATION, 0);
		new DefaultTokenPainter().paintImpl(t, g2d, 0, 0, textArea, e, 0,
			selected, useSTC);
	}


	@Test
	void testPaintSelected_noClipStart() {
		char[] chars = "foobar".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.IDENTIFIER, 0);
		new DefaultTokenPainter().paintSelected(t, g2d, 0, 0, textArea, e, false);
	}


	@Test
	void testPaintSelected_withClipStart() {
		char[] chars = "foobar".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.IDENTIFIER, 0);
		new DefaultTokenPainter().paintSelected(t, g2d, 0, 0, textArea, e, 0, false);
	}


	@Test
	void testPaint_matchedBracketOverTokenBackground_bracketInSameColumnOfNextLine() {
		// The ")" on each line is in the same column
		RSyntaxTextArea textArea = createTextAreaWithMatchedBracket("(a)\n b)", 0);
		BufferedImage image = paint(textArea);
		assertHighlightedBracket(image, textArea.getMatchRectangle());
	}


	@Test
	void testPaint_matchedBracketOverTokenBackground_fractionalFontMetrics() {
		String text = "if (a) x";
		RSyntaxTextArea textArea = createTextAreaWithMatchedBracket(text, text.indexOf('('));
		textArea.setFractionalFontMetricsEnabled(true);
		// Not all offsets are at whole pixels
		textArea.setFont(textArea.getFont().deriveFont(13.3f));
		BufferedImage image = paint(textArea);
		assertHighlightedBracket(image, textArea.getMatchRectangle());
	}


	@Test
	void testPaint_matchedBracketOverTokenBackground_bothBrackets() {
		RSyntaxTextArea textArea = createTextAreaWithMatchedBracket("(aaa)", 0);
		textArea.setCaretPosition(2); // Not next to a bracket
		textArea.setPaintMatchedBracketPair(true);
		textArea.setCaretPosition(1);
		BufferedImage image = paint(textArea);
		assertHighlightedBracket(image, textArea.getMatchRectangle());
		assertHighlightedBracket(image, textArea.getDotRectangle());
	}


	private static RSyntaxTextArea createTextAreaWithMatchedBracket(String text, int bracketOffs) {
		RSyntaxTextArea textArea = createTextArea(text);
		textArea.setBounds(0, 0, 200, 80);
		textArea.addNotify();
		textArea.setAntiAliasingEnabled(false);
		textArea.setHighlightCurrentLine(false);
		textArea.setAnimateBracketMatching(false);
		textArea.setMatchedBracketBGColor(Color.YELLOW);
		textArea.setMatchedBracketBorderColor(Color.RED);
		Style style = textArea.getSyntaxScheme().getStyle(TokenTypes.SEPARATOR);
		style.background = Color.PINK;
		style.foreground = Color.BLUE;
		textArea.setCaretPosition(bracketOffs + 1);
		return textArea;
	}


	/**
	 * Asserts that a bracket is painted on top of its highlight.
	 */
	private static void assertHighlightedBracket(BufferedImage image, Rectangle r) {
		int highlight = 0;
		int text = 0;
		for (int y = r.y + 1; y < r.y + r.height - 1; y++) {
			for (int x = r.x + 1; x < r.x + r.width - 1; x++) {
				int rgb = image.getRGB(x, y);
				if (rgb == Color.YELLOW.getRGB()) {
					highlight++;
				}
				else if (rgb == Color.BLUE.getRGB()) {
					text++;
				}
			}
		}
		Assertions.assertTrue(highlight > 0, "The highlight isn't visible");
		Assertions.assertTrue(text > 0, "The bracket isn't visible");
	}


	private static BufferedImage paint(RSyntaxTextArea textArea) {
		BufferedImage image = new BufferedImage(textArea.getWidth(), textArea.getHeight(),
			BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		textArea.paint(g);
		g.dispose();
		return image;
	}
}
