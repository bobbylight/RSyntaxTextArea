/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;


import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import javax.swing.text.TabExpander;
import java.awt.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for the {@link VisibleWhitespaceTokenPainter} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class VisibleWhitespaceTokenPainterTest extends AbstractRSyntaxTextAreaTest {


	@Test
	void testPaintImpl_notSelected_noSTC() {
		testPaintImplImpl(false, false);
	}


	@Test
	void testPaintImpl_notSelected_sTC() {
		testPaintImplImpl(false, true);
	}


	@Test
	void testPaintImpl_selected_noSTC() {
		testPaintImplImpl(true, false);
	}


	@Test
	void testPaintImpl_selected_sTC() {
		testPaintImplImpl(true, true);
	}


	@Test
	void testWhitespaceMarkersKeepTokenAndTabPositions() {
		RSyntaxTextArea textArea = new RSyntaxTextArea() {
			@Override
			public FontMetrics getFontMetricsForToken(Token token) {
				return new FontMetrics(getFont()) {
					@Override
					public int charsWidth(char[] chars, int offset, int length) {
						return Math.round(length * 7.3f);
					}
					@Override
					public int charWidth(char c) {
						return 7;
					}
				};
			}
		};
		Graphics2D g = createTestGraphics();
		try {
			char[] chars = "a a a a\tb b b b".toCharArray();
			Token token = new TokenImpl(chars, 0, chars.length - 1, 0,
				TokenTypes.IDENTIFIER, 0);
			float start = 3;
			TabExpander tabs = (x, offset) -> x + 40;
			float plainEnd = new DefaultTokenPainter().paintImpl(token, g, start, 20,
				textArea, tabs, 0, false, false);
			float visibleEnd = new VisibleWhitespaceTokenPainter().paintImpl(token, g, start, 20,
				textArea, tabs, 0, false, false);
			assertEquals(plainEnd, visibleEnd);
		}
		finally {
			g.dispose();
		}
	}


	private static void testPaintImplImpl(boolean selected, boolean useSTC) {

		RSyntaxTextArea textArea = createTextArea();
		textArea.addNotify();
		textArea.setAntiAliasingEnabled(false); // Needed to create font metrics cache
		Graphics2D g2d  = createTestGraphics();
		TabExpander e = (x, tabOffset) -> x + 5;

		// For running through long code path
		Style style = textArea.getSyntaxScheme().getStyle(TokenTypes.COMMENT_DOCUMENTATION);
		style.background = Color.PINK;
		style.underline = true;

		char[] chars = "\t\tThis is an   unrealistic\ftoken\t\tbut whatever".toCharArray();
		Token t = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.COMMENT_DOCUMENTATION, 0);
		new VisibleWhitespaceTokenPainter().paintImpl(t, g2d, 0, 0, textArea, e, 0,
			selected, useSTC);
	}
}
