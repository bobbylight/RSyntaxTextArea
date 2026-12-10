/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.FontMetrics;
import javax.swing.text.Segment;


/**
 * Computes cheap upper bounds on how wide text will be when rendered in an
 * {@link RSyntaxTextArea}, without tokenizing it or looking up any glyphs.
 * Views use this to avoid measuring lines whose exact widths can't matter,
 * since measuring text can be expensive (especially for text Java considers
 * "complex", such as supplementary characters).
 *
 * @author Robert Futrell
 * @version 1.0
 */
final class TextWidthUpperBound {

	/**
	 * Each non-ASCII character is assumed to be at most this many ems wide.
	 * We can't rely on {@code FontMetrics.getMaxAdvance()} for these, since
	 * they may be rendered with a fallback font (e.g. CJK text in a
	 * Latin-only font).
	 */
	static final float MAX_NON_ASCII_CHAR_EMS = 2;

	private final float maxAdvance;
	private final float maxNonAsciiAdvance;
	private final float maxTabAdvance;


	private TextWidthUpperBound(float maxAdvance, float maxNonAsciiAdvance,
			float maxTabAdvance) {
		this.maxAdvance = maxAdvance;
		this.maxNonAsciiAdvance = maxNonAsciiAdvance;
		this.maxTabAdvance = maxTabAdvance;
	}


	/**
	 * Returns an instance for computing bounds of text in a text area.
	 *
	 * @param textArea The text area.
	 * @param maxTabAdvance The most a single tab can advance the x-position.
	 * @return The instance, or {@code null} if bounds can't be computed
	 *         (e.g. a font's metrics aren't known yet).  Callers should then
	 *         measure all text.
	 */
	static TextWidthUpperBound create(RSyntaxTextArea textArea, float maxTabAdvance) {

		// Widest any character can be, in any font tokens may be rendered in
		SyntaxScheme scheme = textArea.getSyntaxScheme();
		float maxAdvance = 0;
		float maxFontSize = 0;
		for (int i = 0; i < scheme.getStyleCount(); i++) {
			if (scheme.getStyle(i) == null) {
				continue;
			}
			FontMetrics fm = textArea.getFontMetricsForTokenType(i);
			if (fm == null || fm.getMaxAdvance() <= 0) {
				return null; // Unknown, so text must be measured
			}
			maxAdvance = Math.max(maxAdvance, fm.getMaxAdvance());
			maxFontSize = Math.max(maxFontSize, fm.getFont().getSize2D());
		}
		if (maxAdvance == 0) {
			return null;
		}

		float maxNonAsciiAdvance = Math.max(maxAdvance,
			MAX_NON_ASCII_CHAR_EMS * maxFontSize);
		return new TextWidthUpperBound(maxAdvance, maxNonAsciiAdvance,
			maxTabAdvance);
	}


	/**
	 * Returns an upper bound on the width of text.
	 *
	 * @param text The text, which should not include a newline.
	 * @return The upper bound.  This is {@code Float.POSITIVE_INFINITY} if
	 *         the text contains a character whose width can't be bounded.
	 * @see #getUpperBound(Segment, float)
	 */
	float getUpperBound(Segment text) {
		return getUpperBound(text, Float.POSITIVE_INFINITY);
	}


	/**
	 * Returns an upper bound on the width of text, stopping early once it
	 * exceeds a limit.  This is faster than {@link #getUpperBound(Segment)}
	 * when the caller only needs to know whether text fits within a width.
	 *
	 * @param text The text, which should not include a newline.
	 * @param limit If the bound is found to exceed this value, computation
	 *        stops early and {@code Float.POSITIVE_INFINITY} is returned.
	 * @return The upper bound.  This is {@code Float.POSITIVE_INFINITY} if
	 *         it exceeds {@code limit}, or if the text contains a character
	 *         whose width can't be bounded.
	 */
	float getUpperBound(Segment text, float limit) {

		float width = 0;
		char[] array = text.array;
		int end = text.offset + text.count;

		for (int i = text.offset; i < end; i++) {
			char ch = array[i];
			if (ch < 0x80) {
				width += ch == '\t' ? maxTabAdvance : maxAdvance;
			}
			else if (Character.isHighSurrogate(ch) && i + 1 < end &&
					Character.isLowSurrogate(array[i + 1])) {
				if (!isSupplementaryCharWidthBounded(Character.toCodePoint(ch, array[++i]))) {
					return Float.POSITIVE_INFINITY;
				}
				width += maxNonAsciiAdvance;
			}
			else if (isUnusuallyWideBmpChar(ch)) {
				return Float.POSITIVE_INFINITY;
			}
			else {
				width += maxNonAsciiAdvance;
			}
			if (width > limit) {
				return Float.POSITIVE_INFINITY;
			}
		}

		return width;
	}


	/**
	 * Returns whether a BMP character may be wider than
	 * {@link #MAX_NON_ASCII_CHAR_EMS} ems.
	 *
	 * @param ch The character.
	 * @return Whether it may be unusually wide.
	 */
	private static boolean isUnusuallyWideBmpChar(char ch) {
		return (ch >= 0x2e3a && ch <= 0x2e3b) || // Two- and three-em dashes
			(ch >= 0xfb50 && ch <= 0xfdff); // Arabic Presentation Forms-A (e.g. U+FDFD)
	}


	/**
	 * Returns whether a supplementary code point is known to be at most
	 * {@link #MAX_NON_ASCII_CHAR_EMS} ems wide.  Other supplementary
	 * characters, such as cuneiform and hieroglyphs, can be much wider.
	 *
	 * @param codePoint The code point.
	 * @return Whether its width is bounded.
	 */
	private static boolean isSupplementaryCharWidthBounded(int codePoint) {
		return (codePoint >= 0x1f000 && codePoint <= 0x1faff) || // Emoji and symbols
			(codePoint >= 0x20000 && codePoint <= 0x3ffff); // CJK extensions
	}
}
