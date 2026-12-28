/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import javax.swing.text.TabExpander;

import org.fife.util.SwingUtils;

/**
 * Standard implementation of a token painter.
 *
 * @author Robert Futrell
 * @version 1.0
 * @see VisibleWhitespaceTokenPainter
 */
public class DefaultTokenPainter implements TokenPainter {

	/**
	 * Rectangle used for filling token backgrounds.
	 */
	private final Rectangle2D.Float bgRect;

	/**
	 * Reusable line shape for painting tab guide dots, avoiding per-dot allocation.
	 */
	private final Line2D.Double tabLine;

	/**
	 * Micro-optimization; buffer used to compute tab width.  If the width is
	 * correct it's not re-allocated, to prevent lots of very small garbage.
	 * Only used when painting tab lines.
	 */
	private char[] tabBuf;


	DefaultTokenPainter() {
		bgRect = new Rectangle2D.Float();
		tabLine = new Line2D.Double();
	}


	@Override
	public float nextX(Token token, int charCount, float x,
							RSyntaxTextArea host, TabExpander e) {

		int textOffs = token.getTextOffset();
		char[] text = token.getTextArray();
		int end = textOffs + charCount;
		int flushLen = 0;
		int flushIndex = textOffs;
		FontMetrics fm = host.getFontMetricsForTokenType(token.getType());

		for (int i=textOffs; i<end; i++) {
            if (text[i] == '\t') {
                x = e.nextTabStop(
                        x + fm.charsWidth(text, flushIndex, flushLen), 0);
                flushLen = 0;
                flushIndex = i + 1;
            }
            else {
                flushLen++;
            }
		}

		return x + fm.charsWidth(text, flushIndex, flushLen);

	}


	@Override
	public final float paint(Token token, Graphics2D g, float x, float y,
						RSyntaxTextArea host, TabExpander e) {
		return paint(token, g, x,y, host, e, 0);
	}


	@Override
	public float paint(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, float clipStart) {
		return paintImpl(token, g, x, y, host, e, clipStart, false, false);
	}


	@Override
	public float paint(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, float clipStart,
			boolean paintBG) {
		return paintImpl(token, g, x, y, host, e, clipStart, !paintBG, false);
	}


	/**
	 * Paints the background of a token.  If the text area's lines are taller
	 * than its font, the background also covers the extra space above and
	 * below the text, so it fills the line as a selection does.
	 *
	 * @param x The x-coordinate of the token.
	 * @param y The y-coordinate of the token.
	 * @param width The width of the token (actually, the width of the part of
	 *        the token to paint).
	 * @param height The height of the token.
	 * @param g The graphics context with which to paint.
	 * @param fontAscent The ascent of the token's font.
	 * @param host The text area.
	 * @param color The color with which to paint.
	 */
	protected void paintBackground(float x, float y, float width, float height,
							Graphics2D g, int fontAscent, RSyntaxTextArea host,
							Color color) {
		g.setColor(color);
		float top = y - fontAscent;
		float bgHeight = height;
		int extraHeight = host.getLineHeight() - host.getActualLineHeight();
		if (extraHeight > 0) {
			top -= extraHeight / 2;
			bgHeight += extraHeight;
		}
		bgRect.setRect(x,top, width,bgHeight);
		g.fill(bgRect);
	}


	/**
	 * Does the dirty-work of actually painting the token.
	 */
	protected float paintImpl(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, float clipStart,
			boolean selected, boolean useSTC) {

		float origX = x;
		int textOffs = token.getTextOffset();
		char[] text = token.getTextArray();
		int end = textOffs + token.length();
		float nextX = x;
		int flushLen = 0;
		int flushIndex = textOffs;
		Color fg = useSTC ? host.getSelectedTextColor() :
			host.getForegroundForToken(token);
		Color bg = selected ? null : host.getBackgroundForToken(token);
		Style style = host.getSyntaxScheme().getStyle(token.getType());
		Font font = style.font != null ? style.font : host.getFont();
		FontMetrics fm = style.fontMetrics != null ? style.fontMetrics :
				host.getFontMetricsForTokenType(token.getType());
		g.setFont(font);

		for (int i=textOffs; i<end; i++) {
			switch (text[i]) {
				case '\t':
					nextX = e.nextTabStop(
						x + SwingUtils.charsWidth(fm, text, flushIndex, flushLen), 0);
					if (bg!=null) {
						paintBackground(x,y, nextX-x,fm.getHeight(),
									g, fm.getAscent(), host, bg);
					}
					if (flushLen > 0) {
						g.setColor(fg);
						SwingUtils.drawChars(g, x, y, text, flushIndex, flushLen);
						flushLen = 0;
					}
					flushIndex = i + 1;
					x = nextX;
					break;
				default:
					flushLen += 1;
					break;
			}
		}

		nextX = x + SwingUtils.charsWidth(fm, text, flushIndex, flushLen);

		if (flushLen>0 && nextX>=clipStart) {
			if (bg!=null) {
				paintBackground(x,y, nextX-x,fm.getHeight(),
								g, fm.getAscent(), host, bg);
				if (token.length()==1) {
					float top = y - fm.getAscent();
					repaintBracketHighlight(host.getMatchRectangle(), g, host,
							x, top, nextX-x, fm.getHeight());
					repaintBracketHighlight(host.getDotRectangle(), g, host,
							x, top, nextX-x, fm.getHeight());
				}
			}
			g.setColor(fg);
			SwingUtils.drawChars(g, x, y, text, flushIndex, flushLen);
		}

		if (host.getUnderlineForToken(token)) {
			g.setColor(fg);
			float y2 = y+1;
			SwingUtils.drawLine(g, origX,y2, nextX,y2);
		}

		// Don't check if it's whitespace - some TokenMakers may return types
		// other than TokenTypes.WHITESPACE for spaces (such as TokenTypes.IDENTIFIER).
		// This also allows us to paint tab lines for MLC's.
		if (host.getPaintTabLines() && origX==host.getMargin().left) {// && isWhitespace()) {
			paintTabLines(token, origX, y, nextX, g, e, host);
		}

		return nextX;

	}


	/**
	 * Paints a matched bracket's highlight again if it belongs to the token
	 * whose background was just painted over it.
	 *
	 * @param highlight The bounds of the highlight, or <code>null</code> if
	 *        there isn't one.
	 * @param g The graphics context.
	 * @param host The text area.
	 * @param x The x-coordinate of the token.
	 * @param y The y-coordinate of the top of the token.
	 * @param width The width of the token.
	 * @param height The height of the token.
	 */
	private static void repaintBracketHighlight(Rectangle highlight, Graphics2D g,
			RSyntaxTextArea host, float x, float y, float width, float height) {
		// Compare centers, since the highlight's bounds are rounded to
		// integers, and grow and shrink while bracket matching is animated.
		if (highlight!=null && new Rectangle2D.Float(x, y, width, height).contains(
				highlight.getCenterX(), highlight.getCenterY())) {
			((RSyntaxTextAreaUI)host.getUI()).paintMatchedBracketImpl(
					g, host, highlight);
		}
	}


	@Override
	public float paintSelected(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, boolean useSTC) {
		return paintSelected(token, g, x, y, host, e, 0, useSTC);
	}


	@Override
	public float paintSelected(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, float clipStart,
			boolean useSTC) {
		return paintImpl(token, g, x, y, host, e, clipStart, true, useSTC);
	}


	/**
	 * Paints dotted "tab" lines; that is, lines that show where your caret
	 * would go to on the line if you hit "tab".  This visual effect is usually
	 * done in the leading whitespace token(s) of lines.
	 *
	 * @param token The token to render.
	 * @param x The starting x-offset of this token.  It is assumed that this
	 *        is the left margin of the text area (might be non-zero due to
	 *        insets), since tab lines are only painted for leading whitespace.
	 * @param y The baseline where this token was painted.
	 * @param endX The ending x-offset of this token.
	 * @param g The graphics context.
	 * @param e Used to expand tabs.
	 * @param host The text area.
	 */
	protected void paintTabLines(Token token, float x, float y, float endX,
				Graphics2D g, TabExpander e, RSyntaxTextArea host) {

		// We allow tab lines to be painted in more than just TokenTypes.WHITESPACE,
		// i.e. for MLC's and TokenTypes.IDENTIFIERs (for TokenMakers that return
		// whitespace as identifiers for performance).  But we only paint tab
		// lines for the leading whitespace in the token.  So, if this isn't a
		// WHITESPACE token, figure out the leading whitespace's length.
		if (token.getType()!=TokenTypes.WHITESPACE) {
			int offs = 0;
			for (; offs<token.length(); offs++) {
				if (!RSyntaxUtilities.isWhitespace(token.charAt(offs))) {
					break; // MLC text, etc.
				}
			}
			if (offs<2) { // Must be at least two spaces to see tab line
				return;
			}
			//endX = x + (int)getWidthUpTo(offs, host, e, x);
			endX = token.getWidthUpTo(offs, host, e, 0);
		}

		// Get the length of a tab.
		FontMetrics fm = host.getFontMetricsForToken(token);
		int tabSize = host.getTabSize();
		if (tabBuf==null || tabBuf.length<tabSize) {
			tabBuf = new char[tabSize];
			for (int i=0; i<tabSize; i++) {
				tabBuf[i] = ' ';
			}
		}
		// Note different token types (MLC's, whitespace) could possibly be
		// using different fonts, which means we can't cache the actual width
		// of a tab as it may be different per-token-type.  We could keep a
		// per-token-type cache, but we'd have to clear it whenever they
		// modified token styles.
		float tabW = SwingUtils.charsWidth(fm, tabBuf, 0, tabSize);
		float tabOffset = tabW / tabSize / 3; // ensure each tab is contained by following token in fractional scaling

		// Draw any tab lines.  Here we're assuming that "x" is the left
		// margin of the editor.
		g.setColor(host.getTabLineColor());
		float x0 = x + tabW + tabOffset;
		int y0 = (int) (y - fm.getAscent());
		if ((y0&1)>0) {
			// Only paint on even y-pixels to prevent doubling up between lines
			y0++;
		}

		// TODO: Go to endX (inclusive) if this token is last token in the line
		Token next = token.getNextToken();
		if (next==null || !next.isPaintable()) {
			endX++;
		}
		while (x0<endX) {
			float y1 = y0;
			float y2 = y0 + host.getLineHeight();
			while (y1<y2) {
				tabLine.setLine(x0, y1, x0, y1);
				g.draw(tabLine);
				y1 += 2;
			}
			x0 += tabW;
		}

	}


}
