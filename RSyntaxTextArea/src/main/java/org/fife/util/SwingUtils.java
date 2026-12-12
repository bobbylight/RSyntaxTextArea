/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.util;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.text.BadLocationException;
import javax.swing.text.JTextComponent;

/**
 * Utilities to handle fractional scaling on Windows by leveraging the floating point API.
 * Compare to deprecated <code>javax.swing.SwingUtilities2</code>.
 */
public final class SwingUtils {

	/**
	 * Characters below this value are never "complex" text, so
	 * {@link Font#getStringBounds(char[], int, int, FontRenderContext)}
	 * measures them by summing their advances.  This matches the JDK's
	 * {@code FontUtilities.MIN_LAYOUT_CHARCODE}.
	 */
	private static final int MIN_LAYOUT_CHAR = 0x0300;

	/**
	 * The maximum number of {@link FontMetrics} to cache character widths
	 * for.  An application normally uses only a handful.
	 */
	private static final int MAX_CACHED_METRICS = 64;

	/**
	 * Character widths for each {@code FontMetrics} we've measured text with.
	 * {@code FontMetrics} doesn't override {@code equals()}, so this is keyed
	 * on identity, which is cheap to look up.
	 */
	private static final Map<FontMetrics, CharWidths> CHAR_WIDTHS = new ConcurrentHashMap<>();

	/**
	 * The most recently used entry in {@link #CHAR_WIDTHS}.  Text is usually
	 * measured many times in a row with the same metrics.
	 */
	private static volatile CharWidths lastCharWidths;

	private SwingUtils() {
	}

	/**
	 * A floating point adaption of {@link Graphics#drawChars(char[], int, int, int, int)}.
	 *
	 * @param g the graphics to use for drawing
	 * @param x the X coordinate of the start point
	 * @param y the Y coordinate of the start point
	 * @param chars an array of characters
	 * @param beginIndex the initial offset in the array of characters
	 * @param length the number of characters to read from the array
	 */
	public static void drawChars(Graphics2D g, float x, float y, char[] chars, int beginIndex, int length) {
		String string = new String(chars, beginIndex, length);
		if (needsTextLayout(chars, beginIndex, length)) {
			TextLayout layout = new TextLayout(string, g.getFont(), g.getFontRenderContext());
			layout.draw(g, x, y);
		} else {
			g.drawString(string, x, y);
		}
	}

	/**
	 * Check the intrinsic details of <code>SwingUtilities2.drawString(...)</code>,
	 * <code>SwingUtilities2.stringWidth(...)</code>, and <code>FontUtils.isComplexText(...)</code>.
	 *
	 * @param chars the text to analyze
	 * @param beginIndex where to start
	 * @param length the number of characters to check
	 */
	private static boolean needsTextLayout(char[] chars, int beginIndex, int length) {
		// this is just a guess based on visual observations when running fractionally scaled fonts on Windows
		// it certainly breaks at 70k
		int criticalLength = 1000;
		return length > criticalLength || Font.textRequiresLayout(chars, beginIndex, beginIndex + length) ;
	}

	/**
	 * A floating point adaption of {@link Graphics#drawLine(int, int, int, int)}.
	 *
	 * @param g the graphics to use for drawing
	 * @param x1 the X coordinate of the start point
	 * @param y1 the Y coordinate of the start point
	 * @param x2 the X coordinate of the end point
	 * @param y2 the Y coordinate of the end point
	 */
	public static void drawLine(Graphics2D g, double x1, double y1, double x2, double y2) {
		g.draw(new Line2D.Double(x1, y1, x2, y2));
	}

	/**
	 * A floating point adaption of {@link FontMetrics#charWidth(char)}.
	 *
	 * @param fm font metrics to use for the calculation
	 * @param c the character to measure
	 * @return the width of the supplied character
	 * @see #charsWidth(FontMetrics, char[], int, int)
	 */
	public static float charWidth(FontMetrics fm, char c) {
		CharWidths widths = getCharWidths(fm);
		if (widths.simple && c < MIN_LAYOUT_CHAR) {
			return widths.get(c);
		}
		return charsWidthSlow(fm, new char[] {c}, 0, 1);
	}

	/**
	 * A floating point adaption of {@link FontMetrics#charsWidth(char[], int, int)}.
	 *
	 * @param fm font metrics to use for the calculation
	 * @param chars an array of characters
	 * @param beginIndex the initial offset in the array of characters
	 * @param length the number of characters to read from the array
	 * @return the total width of the supplied characters
	 */
	public static float charsWidth(FontMetrics fm, char[] chars, int beginIndex, int length) {

		// For fonts without layout attributes such as kerning and ligatures,
		// Font.getStringBounds() sums the characters' advances unless the
		// text is complex, and the JDK never treats characters below
		// MIN_LAYOUT_CHAR as complex.  For runs of only those characters, we
		// sum cached advances in the same order, so the result is identical,
		// without the per-call cost of the JDK's general complex-text check
		// and its font metrics lookup.  Any other run might be complex, so
		// it's measured by getStringBounds(), exactly as before.
		CharWidths widths = getCharWidths(fm);
		if (widths.simple && beginIndex >= 0 && length >= 0) {
			int end = beginIndex + length;
			float width = 0;
			int i = beginIndex;
			for (; i < end; i++) {
				char ch = chars[i];
				if (ch >= MIN_LAYOUT_CHAR) {
					break;
				}
				width += widths.get(ch);
			}
			if (i == end) {
				return width;
			}
		}

		return charsWidthSlow(fm, chars, beginIndex, length);
	}

	private static float charsWidthSlow(FontMetrics fm, char[] chars, int beginIndex, int length) {
		Rectangle2D bounds =
			fm.getFont().getStringBounds(chars, beginIndex, beginIndex+length, fm.getFontRenderContext());
		return (float) bounds.getWidth();
	}

	/**
	 * Returns the cached character widths for a {@code FontMetrics}.
	 *
	 * @param fm The font metrics.
	 * @return The character widths.
	 */
	private static CharWidths getCharWidths(FontMetrics fm) {
		CharWidths widths = lastCharWidths;
		if (widths == null || widths.fm != fm) {
			widths = CHAR_WIDTHS.get(fm);
			if (widths == null) {
				if (CHAR_WIDTHS.size() >= MAX_CACHED_METRICS) {
					CHAR_WIDTHS.clear();
				}
				widths = new CharWidths(fm);
				CHAR_WIDTHS.put(fm, widths);
			}
			lastCharWidths = widths;
		}
		return widths;
	}

	/**
	 * Convenience method since there is no single method to set the x coordinate.
	 *
	 * @param r the rectangle to modify
	 * @param x the x coordinate to set
	 */
	public static void setX(Rectangle2D r, double x) {
		r.setRect(x, r.getY(), r.getWidth(), r.getHeight());
	}

	/**
	 * Convenience method since there is no single method to set the y coordinate.
	 *
	 * @param r the rectangle to modify
	 * @param y the y coordinate to set
	 */
	public static void setY(Rectangle2D r, double y) {
		r.setRect(r.getX(), y, r.getWidth(), r.getHeight());
	}

	/**
	 * Convenience method since there is no single method to set the height.
	 *
	 * @param r the rectangle to modify
	 * @param height the height to set
	 */
	public static void setHeight(Rectangle2D r, double height) {
		r.setRect(r.getX(), r.getY(), r.getWidth(), height);
	}

	/**
	 * Convenience method since there is no single method to set the width.
	 *
	 * @param r the rectangle to modify
	 * @param width the width to set
	 */
	public static void setWidth(Rectangle2D r, double width) {
		r.setRect(r.getX(), r.getY(), width, r.getHeight());
	}

	/**
	 * Convenience method to convert {@link Rectangle2D} to {@link Rectangle} observing <code>null</code> returns.
	 *
	 * @param c the text component
	 * @param pos the position (0 or positive)
	 * @return Rectangle or <code>null</code>
	 * @throws BadLocationException if the given position does not represent a valid location in the associated document
	 */
	public static Rectangle getBounds(JTextComponent c, int pos) throws BadLocationException {
		Rectangle2D rectangle2D = c.modelToView2D(pos);
		return rectangle2D==null ? null : rectangle2D.getBounds();
	}


	/**
	 * The widths of characters that aren't complex text, as measured by
	 * {@link Font#getStringBounds(char[], int, int, FontRenderContext)}.
	 * Widths are measured the first time they're needed.  If two threads
	 * measure the same character at once, they compute the same value, so no
	 * synchronization is needed.
	 */
	private static final class CharWidths {

		private final FontMetrics fm;
		private final Font font;
		private final FontRenderContext frc;

		/**
		 * Whether the font can be measured by summing character advances.
		 * Fonts with layout attributes, such as kerning or ligatures, are
		 * measured with a {@code TextLayout} instead.
		 */
		private final boolean simple;

		/**
		 * The cached widths, or {@code null} if the font isn't
		 * {@link #simple}, since then they're never used.
		 */
		private final float[] widths;

		CharWidths(FontMetrics fm) {
			this.fm = fm;
			this.font = fm.getFont();
			this.frc = fm.getFontRenderContext();
			this.simple = !font.hasLayoutAttributes();
			if (simple) {
				this.widths = new float[MIN_LAYOUT_CHAR];
				Arrays.fill(widths, Float.NaN);
			} else {
				this.widths = null;
			}
		}

		float get(char ch) {
			float width = widths[ch];
			if (Float.isNaN(width)) {
				width = (float)font.getStringBounds(new char[] { ch }, 0, 1, frc).getWidth();
				widths[ch] = width;
			}
			return width;
		}
	}
}
