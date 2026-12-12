/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.util;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link SwingUtils} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class SwingUtilsTest {

	private static final String[] SAMPLES = {
		"",
		"a",
		" ",
		"\t",
		"public static void main(String[] args) {",
		"    int x = foo.bar(1, 2.5f) >= 10 ? 'c' : \"str\"; // comment",
		"WWWWiiiillll....MMMM____",
		"café naïve Ångström ß ÿ Œuvre Łódź",
		"Āſƀɏɐʯʰ˿", // Up to the last non-complex char
		"中文字体 mixed with ASCII", // CJK
		"é ä combining marks",
		"العربية Arabic", // Complex text
		"हिन्दी Devanagari", // Complex text
		"emoji 😀 surrogate pair",
		"ASCII then ̀ a combining char at a run boundary",
	};


	/**
	 * Verifies that {@code SwingUtils}' optimized text measuring matches the
	 * JDK's own, {@code Font.getStringBounds()}, exactly, for every sub-run
	 * of {@code text}.
	 *
	 * @param fm The font metrics to measure with.
	 * @param text The text to measure.
	 */
	private static void assertMatchesGetStringBounds(FontMetrics fm, String text) {
		char[] chars = text.toCharArray();
		// Every sub-run, since callers measure runs within a token's array
		for (int begin = 0; begin <= chars.length; begin++) {
			for (int end = begin; end <= chars.length; end++) {
				float expected = (float)fm.getFont().getStringBounds(chars, begin, end,
					fm.getFontRenderContext()).getWidth();
				float actual = SwingUtils.charsWidth(fm, chars, begin, end - begin);
				Assertions.assertEquals(Float.floatToIntBits(expected), Float.floatToIntBits(actual),
					() -> "Width differs for " + fm.getFont() + ", text: \"" + text + "\"");
			}
		}
	}


	private static List<FontMetrics> createFontMetrics() {

		List<Font> fonts = new ArrayList<>();
		for (String family : new String[] { Font.MONOSPACED, Font.SANS_SERIF, Font.SERIF, Font.DIALOG }) {
			fonts.add(new Font(family, Font.PLAIN, 12));
			fonts.add(new Font(family, Font.BOLD | Font.ITALIC, 15));
		}
		fonts.add(new Font(Font.MONOSPACED, Font.PLAIN, 13).deriveFont(13.7f));

		List<FontMetrics> metrics = new ArrayList<>();
		for (Font font : fonts) {
			metrics.add(createFontMetrics(font, false, 1));
			metrics.add(createFontMetrics(font, true, 1));
			metrics.add(createFontMetrics(font, true, 1.25)); // Fractional display scaling
			metrics.add(createFontMetrics(font, false, 1.5));
		}
		return metrics;
	}


	private static FontMetrics createFontMetrics(Font font, boolean fractionalMetrics, double scale) {
		BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		try {
			g.scale(scale, scale);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
				RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, fractionalMetrics ?
				RenderingHints.VALUE_FRACTIONALMETRICS_ON : RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
			return g.getFontMetrics(font);
		} finally {
			g.dispose();
		}
	}


	@Test
	void testCharsWidth_matchesGetStringBounds() {
		for (FontMetrics fm : createFontMetrics()) {
			for (String sample : SAMPLES) {
				assertMatchesGetStringBounds(fm, sample);
			}
		}
	}


	@Test
	void testCharsWidth_matchesGetStringBounds_everyCharBelowComplexRange() {
		StringBuilder sb = new StringBuilder();
		for (char ch = 0; ch < 0x0300; ch++) {
			sb.append(ch);
		}
		char[] chars = sb.toString().toCharArray();
		for (FontMetrics fm : createFontMetrics()) {
			for (int i = 0; i < chars.length; i++) {
				float expected = (float)fm.getFont().getStringBounds(chars, i, i + 1,
					fm.getFontRenderContext()).getWidth();
				Assertions.assertEquals(expected, SwingUtils.charsWidth(fm, chars, i, 1));
				Assertions.assertEquals(expected, SwingUtils.charWidth(fm, chars[i]));
			}
			Assertions.assertEquals((float)fm.getFont().getStringBounds(chars, 0, chars.length,
				fm.getFontRenderContext()).getWidth(), SwingUtils.charsWidth(fm, chars, 0, chars.length));
		}
	}


	@Test
	void testCharsWidth_matchesGetStringBounds_randomText() {
		Random random = new Random(42);
		String alphabet = "abcXYZ019 \t.,;:(){}[]<>=+-*/\"'_éüßœ中́ا";
		for (FontMetrics fm : createFontMetrics()) {
			for (int i = 0; i < 20; i++) {
				char[] chars = new char[1 + random.nextInt(200)];
				for (int j = 0; j < chars.length; j++) {
					chars[j] = alphabet.charAt(random.nextInt(alphabet.length()));
				}
				int begin = random.nextInt(chars.length);
				int end = begin + random.nextInt(chars.length - begin + 1);
				float expected = (float)fm.getFont().getStringBounds(chars, begin, end,
					fm.getFontRenderContext()).getWidth();
				Assertions.assertEquals(expected, SwingUtils.charsWidth(fm, chars, begin, end - begin));
			}
		}
	}


	@Test
	void testCharsWidth_fontWithKerningAndLigatures() {

		Map<TextAttribute, Object> attrs = new HashMap<>();
		attrs.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
		attrs.put(TextAttribute.LIGATURES, TextAttribute.LIGATURES_ON);

		for (String family : new String[] { Font.MONOSPACED, Font.SANS_SERIF, Font.SERIF }) {
			Font font = new Font(family, Font.PLAIN, 14).deriveFont(attrs);
			FontMetrics fm = createFontMetrics(font, true, 1);
			for (String sample : new String[] { "AVAWAToYo Ta. office affluent fi fl ffl", "->= != === <=>" }) {
				assertMatchesGetStringBounds(fm, sample);
			}
		}
	}


	@Test
	void testCharsWidth_fontWithTracking() {
		Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 14).deriveFont(
			Map.of(TextAttribute.TRACKING, 0.2f));
		assertMatchesGetStringBounds(createFontMetrics(font, true, 1), "tracking adds space");
	}


	@Test
	void testCharsWidth_manyFontMetrics() {
		// More metrics than are cached at once, measured in turn, twice
		List<FontMetrics> metrics = new ArrayList<>();
		for (int size = 8; size < 108; size++) {
			metrics.add(createFontMetrics(new Font(Font.SANS_SERIF, Font.PLAIN, size), true, 1));
		}
		char[] chars = "Measured with many fonts".toCharArray();
		for (int i = 0; i < 2; i++) {
			for (FontMetrics fm : metrics) {
				float expected = (float)fm.getFont().getStringBounds(chars, 0, chars.length,
					fm.getFontRenderContext()).getWidth();
				Assertions.assertEquals(expected, SwingUtils.charsWidth(fm, chars, 0, chars.length));
			}
		}
	}


	@Test
	void testCharsWidth_invalidRange() {
		FontMetrics fm = createFontMetrics(new Font(Font.MONOSPACED, Font.PLAIN, 12), false, 1);
		char[] chars = "abc".toCharArray();
		Assertions.assertThrows(IndexOutOfBoundsException.class, () -> SwingUtils.charsWidth(fm, chars, -1, 2));
		Assertions.assertThrows(IndexOutOfBoundsException.class, () -> SwingUtils.charsWidth(fm, chars, 2, 2));
		Assertions.assertThrows(IndexOutOfBoundsException.class, () -> SwingUtils.charsWidth(fm, chars, 1, -1));
	}
}
