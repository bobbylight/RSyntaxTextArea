/*
 * 03/16/2013
 *
 * VisibleWhitespaceTokenPainter - Renders tokens in an instance of
 * RSyntaxTextArea, with special glyphs to denote spaces and tabs.
 *
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.font.TextHitInfo;
import java.awt.font.TextLayout;
import javax.swing.text.TabExpander;


/**
 * A token painter that visibly renders whitespace (spaces and tabs).<p>
 *
 * Text between tabs is measured and drawn as one run, just as it is when
 * whitespace markers are hidden. Space markers are drawn over that run without
 * changing its width or rounding each segment separately.
 *
 * @author Robert Futrell
 * @version 1.0
 * @see DefaultTokenPainter
 */
public class VisibleWhitespaceTokenPainter extends DefaultTokenPainter {


	@Override
	protected float paintImpl(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, float clipStart,
			boolean selected, boolean useSTC) {

		int origX = (int)x;
		int textOffs = token.getTextOffset();
		char[] text = token.getTextArray();
		int end = textOffs + token.length();
		int runStart = textOffs;
		int firstSpace = -1;
		Color fg = useSTC ? host.getSelectedTextColor() :
			host.getForegroundForToken(token);
		Color bg = selected ? null : host.getBackgroundForToken(token);
		g.setFont(host.getFontForToken(token));
		FontMetrics fm = host.getFontMetricsForToken(token);

		int ascent = fm.getAscent();
		int height = fm.getHeight();

		for (int i=textOffs; i<end; i++) {
			if (text[i]==' ') {
				if (firstSpace<0) {
					firstSpace = i;
				}
			}
			else if (text[i]=='\t') {
				float tabX = x + fm.charsWidth(text, runStart, i - runStart);
				float nextTabStop = e.nextTabStop(tabX, 0);
				if (bg!=null) {
					paintBackground(x, y, nextTabStop - x, height, g, ascent, host, bg);
				}
				g.setColor(fg);
				paintRun(g, text, runStart, i, firstSpace, x, y, ascent, height);
				paintTabText(g, tabX, y, nextTabStop, ascent, height);
				x = nextTabStop;
				runStart = i + 1;
				firstSpace = -1;
			}
		}

		float nextX = x + fm.charsWidth(text, runStart, end - runStart);
		if (runStart<end && nextX>=clipStart) {
			if (bg!=null) {
				paintBackground(x, y, nextX - x, height, g, ascent, host, bg);
			}
			g.setColor(fg);
			paintRun(g, text, runStart, end, firstSpace, x, y, ascent, height);
		}

		if (host.getUnderlineForToken(token)) {
			g.setColor(fg);
			int y2 = (int)(y+1);
			g.drawLine(origX,y2, (int)nextX,y2);
		}

		// Don't check if it's whitespace - some TokenMakers may return types
		// other than Token.WHITESPACE for spaces (such as Token.IDENTIFIER).
		// This also allows us to paint tab lines for MLC's.
		if (host.getPaintTabLines() && origX==host.getMargin().left) {// && isWhitespace()) {
			paintTabLines(token, origX, (int)y, (int)nextX, g, e, host);
		}

		return nextX;

	}


	private void paintRun(Graphics2D g, char[] text, int start, int end,
			int firstSpace, float x, float y, int ascent, int height) {
		if (start<end) {
			g.drawChars(text, start, end - start, (int)x, (int)y);
		}
		if (firstSpace>=0) {
			TextLayout layout = new TextLayout(new String(text, start, end - start),
				g.getFont(), g.getFontRenderContext());
			for (int i=firstSpace; i<end; i++) {
				if (text[i]==' ') {
					int index = i - start;
					float leading = layout.getCaretInfo(TextHitInfo.leading(index))[0];
					float trailing = layout.getCaretInfo(TextHitInfo.trailing(index))[0];
					paintSpaceText(g, (int)x + Math.max(leading, trailing), y, ascent,
						Math.round(Math.abs(trailing - leading)), height);
				}
			}
		}
	}


	/**
	 * Draws the textual indication of a space, i.e. a single dot. The
	 * background has already been filled in properly, and the foreground
	 * color properly set.
	 *
	 * @param g The graphics context.
	 * @param x The x-value at which to paint.
	 * @param y The y-value of the current line.
	 * @param ascent The ascent of the current font.
	 * @param width The width of the space character.
	 * @param height The height of the current line of text being painted.
	 */
	protected void paintSpaceText(Graphics2D g, float x, float y, int ascent,
								  int width, int height) {
		int dotX = (int)(x - width/2f);
		int dotY = (int)(y - ascent + height/2f);
		g.drawLine(dotX, dotY, dotX, dotY);
	}


	/**
	 * Draws the text representing a tab. The background has already been
	 * filled in if necessary, and the foreground color properly set.
	 *
	 * @param g The graphics context.
	 * @param x The x-value at which to paint.
	 * @param y The y-value of the current line.
	 * @param nextTabStop Where the next tab stop would start.
	 * @param ascent The ascent of the current font.
	 * @param height The height of the line of text being painted.
	 */
	protected void paintTabText(Graphics2D g, float x, float y,
						float nextTabStop, int ascent, int height) {
		int x2 = (int)nextTabStop - 3;
		if (x2 >= (int)x) {
			int halfHeight = height / 2;
			int ymid = (int) y - ascent + halfHeight;
			g.drawLine((int) x, ymid, x2, ymid);
		}
	}

}
