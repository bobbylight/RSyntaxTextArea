/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.geom.Rectangle2D;
import javax.swing.text.Segment;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@link TextWidthUpperBound} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class TextWidthUpperBoundTest extends AbstractRSyntaxTextAreaTest {

	private static final float FONT_SIZE = 14;
	private static final float TAB_ADVANCE = 37;

	private static final String CJK = "工"; // CJK character
	private static final String CJK_EXT_B = "𠀀"; // U+20000, a CJK Extension B character
	private static final String EMOJI = "😀"; // An emoji
	private static final String CUNEIFORM = "𒀀"; // U+12000, a cuneiform sign
	private static final String WIDE_LIGATURE = "﷽"; // Arabic ligature, one of the widest glyphs
	private static final String THREE_EM_DASH = "⸻"; // Three-em dash
	private static final String LONE_HIGH_SURROGATE = "\uD840"; // High surrogate without its low half


	@Test
	void testCreate_fontMetricsNotKnown() {
		RSyntaxTextArea textArea = new RSyntaxTextArea() {
			@Override
			public FontMetrics getFontMetricsForTokenType(int type) {
				return null;
			}
		};
		Assertions.assertNull(TextWidthUpperBound.create(textArea, TAB_ADVANCE));
	}


	@Test
	void testCreate_maxAdvanceNotKnown() {
		RSyntaxTextArea textArea = new RSyntaxTextArea() {
			@Override
			public FontMetrics getFontMetricsForTokenType(int type) {
				return new FontMetrics(getFont()) {
					@Override
					public int getMaxAdvance() {
						return -1; // Allowed by FontMetrics' contract
					}
				};
			}
		};
		Assertions.assertNull(TextWidthUpperBound.create(textArea, TAB_ADVANCE));
	}


	@Test
	void testCreate_happyPath() {
		Assertions.assertNotNull(TextWidthUpperBound.create(createTextArea(false), TAB_ADVANCE));
	}


	@Test
	void testGetUpperBound_emptyText() {
		Assertions.assertEquals(0, getUpperBound(createBound(false), ""));
	}


	@Test
	void testGetUpperBound_asciiIsMaxAdvanceOfWidestFont() {
		RSyntaxTextArea textArea = createTextArea(false);
		TextWidthUpperBound bound = TextWidthUpperBound.create(textArea, TAB_ADVANCE);
		Assertions.assertEquals(getMaxAdvance(textArea), getUpperBound(bound, "x"));
	}


	@Test
	void testGetUpperBound_isSumOfCharBounds() {
		TextWidthUpperBound bound = createBound(false);
		float ascii = getUpperBound(bound, "x");
		float nonAscii = getUpperBound(bound, CJK);
		String text = "ab\tc" + CJK + "d" + CJK;
		Assertions.assertEquals(4 * ascii + TAB_ADVANCE + 2 * nonAscii,
			getUpperBound(bound, text), 0.001f);
	}


	@Test
	void testGetUpperBound_tabUsesGivenAdvance() {
		TextWidthUpperBound bound = createBound(false);
		Assertions.assertEquals(TAB_ADVANCE, getUpperBound(bound, "\t"));
		Assertions.assertEquals(3 * TAB_ADVANCE, getUpperBound(bound, "\t\t\t"));
	}


	@Test
	void testGetUpperBound_nonAsciiAllowsForFallbackFonts() {
		RSyntaxTextArea textArea = createTextArea(false);
		TextWidthUpperBound bound = TextWidthUpperBound.create(textArea, TAB_ADVANCE);
		float expected = Math.max(getMaxAdvance(textArea),
			TextWidthUpperBound.MAX_NON_ASCII_CHAR_EMS * FONT_SIZE);
		Assertions.assertEquals(expected, getUpperBound(bound, CJK));
		Assertions.assertEquals(expected, getUpperBound(bound, "é")); // e with acute accent
	}


	@Test
	void testGetUpperBound_supplementaryCharCountedOnce() {
		TextWidthUpperBound bound = createBound(false);
		float nonAscii = getUpperBound(bound, CJK);
		Assertions.assertEquals(nonAscii, getUpperBound(bound, CJK_EXT_B));
		Assertions.assertEquals(nonAscii, getUpperBound(bound, EMOJI));
	}


	@Test
	void testGetUpperBound_loneSurrogateIsBounded() {
		TextWidthUpperBound bound = createBound(false);
		Assertions.assertEquals(getUpperBound(bound, CJK),
			getUpperBound(bound, LONE_HIGH_SURROGATE));
		Assertions.assertEquals(getUpperBound(bound, CJK) + getUpperBound(bound, "x"),
			getUpperBound(bound, LONE_HIGH_SURROGATE + "x"));
	}


	@Test
	void testGetUpperBound_unboundedChars() {
		TextWidthUpperBound bound = createBound(false);
		for (String ch : new String[] { WIDE_LIGATURE, THREE_EM_DASH, CUNEIFORM }) {
			Assertions.assertEquals(Float.POSITIVE_INFINITY, getUpperBound(bound, ch));
			Assertions.assertEquals(Float.POSITIVE_INFINITY,
				getUpperBound(bound, "abc" + ch + "def"));
		}
	}


	@Test
	void testGetUpperBound_limit() {
		TextWidthUpperBound bound = createBound(false);
		String text = "abcde";
		float width = getUpperBound(bound, text);

		Assertions.assertEquals(width, bound.getUpperBound(new Segment(text.toCharArray(),
			0, text.length()), width)); // Bound equal to limit is fine
		Assertions.assertEquals(Float.POSITIVE_INFINITY, bound.getUpperBound(
			new Segment(text.toCharArray(), 0, text.length()), width - 1));
	}


	@Test
	void testGetUpperBound_segmentWithOffset() {
		TextWidthUpperBound bound = createBound(false);
		char[] array = ("\t\t" + "xyz" + CJK + "\t\t").toCharArray();
		Segment segment = new Segment(array, 2, 4); // Just "xyz" + CJK
		Assertions.assertEquals(getUpperBound(bound, "xyz" + CJK),
			bound.getUpperBound(segment));
	}


	@Test
	void testGetUpperBound_largerFontForSomeTokensRaisesBound() {
		TextWidthUpperBound defaultBound = createBound(false);
		TextWidthUpperBound largerBound = createBound(true);
		Assertions.assertTrue(getUpperBound(largerBound, "x") > getUpperBound(defaultBound, "x"));
		Assertions.assertTrue(getUpperBound(largerBound, CJK) > getUpperBound(defaultBound, CJK));
	}


	@Test
	void testGetUpperBound_atLeastActualWidth() {

		for (boolean largerFont : new boolean[] { false, true }) {

			RSyntaxTextArea textArea = createTextArea(largerFont);
			TextWidthUpperBound bound = TextWidthUpperBound.create(textArea, TAB_ADVANCE);

			for (String text : new String[] { "x", "W", "mmmmmmmmmm", "Hello, world!",
					CJK + CJK + CJK, CJK_EXT_B + CJK_EXT_B, EMOJI + " " + EMOJI,
					"a" + CJK + "b" + CJK_EXT_B }) {
				for (int i = 0; i < textArea.getSyntaxScheme().getStyleCount(); i++) {
					if (textArea.getSyntaxScheme().getStyle(i) == null) {
						continue;
					}
					FontMetrics fm = textArea.getFontMetricsForTokenType(i);
					Rectangle2D actual = fm.getFont().getStringBounds(text,
						fm.getFontRenderContext());
					Assertions.assertTrue(getUpperBound(bound, text) >= actual.getWidth(),
						"Bound too small for '" + text + "' in " + fm.getFont());
				}
			}
		}
	}


	private static TextWidthUpperBound createBound(boolean largerKeywordFont) {
		return TextWidthUpperBound.create(createTextArea(largerKeywordFont), TAB_ADVANCE);
	}


	private static RSyntaxTextArea createTextArea(boolean largerKeywordFont) {

		RSyntaxTextArea textArea = new RSyntaxTextArea() {
			@Override
			public Graphics getGraphics() {
				return createTestGraphics();
			}
		};

		// Font metrics are only refreshed once the text area is displayable
		textArea.addNotify();
		textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, (int)FONT_SIZE));
		if (largerKeywordFont) {
			SyntaxScheme scheme = (SyntaxScheme)textArea.getSyntaxScheme().clone();
			scheme.getStyle(TokenTypes.RESERVED_WORD).font =
				new Font(Font.SERIF, Font.BOLD, 22);
			textArea.setSyntaxScheme(scheme);
		}
		return textArea;
	}


	/**
	 * Returns the largest {@code getMaxAdvance()} of the fonts used by a
	 * text area's syntax scheme.
	 */
	private static float getMaxAdvance(RSyntaxTextArea textArea) {
		float max = 0;
		SyntaxScheme scheme = textArea.getSyntaxScheme();
		for (int i = 0; i < scheme.getStyleCount(); i++) {
			if (scheme.getStyle(i) != null) {
				max = Math.max(max, textArea.getFontMetricsForTokenType(i).getMaxAdvance());
			}
		}
		return max;
	}


	private static float getUpperBound(TextWidthUpperBound bound, String text) {
		return bound.getUpperBound(new Segment(text.toCharArray(), 0, text.length()));
	}
}
