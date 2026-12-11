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

import org.fife.ui.rtextarea.DocumentRange;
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
	private DefaultTokenPainter foregroundPainter;
	private boolean paintBackgrounds = true;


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
		return paintImpl(token, g, x, y, host, e, clipStart, !paintBackgrounds, false);
	}


	@Override
	public float paint(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, float clipStart,
			boolean paintBG) {
		return paintImpl(token, g, x, y, host, e, clipStart, !paintBackgrounds || !paintBG, false);
	}


	DefaultTokenPainter withoutBackgrounds() {
		if (foregroundPainter == null) {
			foregroundPainter = getClass() == VisibleWhitespaceTokenPainter.class ?
				new VisibleWhitespaceTokenPainter() : new DefaultTokenPainter();
			foregroundPainter.paintBackgrounds = false;
		}
		return foregroundPainter;
	}


	/**
	 * Paints the background of a token.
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
		bgRect.setRect(x,y-fontAscent, width,height);
		g.fill(bgRect);
	}


	void paintTokenBackgrounds(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, int endOffset, DocumentRange selection) {
		int selStart = selection.getStartOffset();
		int selEnd = selection.getEndOffset();
		Rectangle clip = g.getClipBounds();
		for (; token != null && token.isPaintable() && token.getOffset() < endOffset &&
				(clip == null || x < clip.getMaxX()); token = token.getNextToken()) {
			int start = token.getOffset();
			int end = Math.min(endOffset, token.getEndOffset());
			float nextX = x + token.getWidthUpTo(end - start, host, e, x);
			Color bg = host.getBackgroundForToken(token);
			if (bg != null && (clip == null || nextX > clip.x)) {
				FontMetrics fm = host.getFontMetricsForTokenType(token.getType());
				if (selEnd <= start || selStart >= end || selStart == selEnd) {
					paintBackground(x, y, nextX - x, fm.getHeight(), g, fm.getAscent(), host, bg);
					Rectangle match = host.getMatchRectangle();
					if (end - start == 1 && match != null && match.x == x &&
							match.y <= y && y < match.y + match.height) {
						((RSyntaxTextAreaUI)host.getUI()).paintMatchedBracketImpl(g, host, match);
					}
				}
				else {
					if (selStart > start) {
						float selectedX = x + token.getWidthUpTo(selStart - start, host, e, x);
						paintBackground(x, y, selectedX - x, fm.getHeight(), g, fm.getAscent(), host, bg);
					}
					if (selEnd < end) {
						float selectedX = x + token.getWidthUpTo(selEnd - start, host, e, x);
						paintBackground(selectedX, y, nextX - selectedX, fm.getHeight(), g, fm.getAscent(), host, bg);
					}
				}
			}
			x = nextX;
		}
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
		Rectangle r = host.getMatchRectangle();

		if (flushLen>0 && nextX>=clipStart) {
			if (bg!=null) {
				paintBackground(x,y, nextX-x,fm.getHeight(),
								g, fm.getAscent(), host, bg);
				if (token.length()==1 && r!=null && r.x==x) {
					((RSyntaxTextAreaUI)host.getUI()).paintMatchedBracketImpl(
							g, host, r);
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
