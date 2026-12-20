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
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.font.FontRenderContext;
import java.awt.font.TextHitInfo;
import java.awt.font.TextLayout;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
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

	private static final int MAX_CACHED_RUNS = 128;
	private static final int MAX_CACHED_CHARS = 64 * 1024;

	private final Map<RunKey, float[]> markerCache =
		new LinkedHashMap<>(16, 0.75f, true);
	private int cachedChars;


	@Override
	protected float paintImpl(Token token, Graphics2D g, float x, float y,
			RSyntaxTextArea host, TabExpander e, float clipStart,
			boolean selected, boolean useSTC) {

		int origX = (int)x;
		int textOffs = token.getTextOffset();
		char[] text = token.getTextArray();
		int end = textOffs + token.length();
		int runStart = textOffs;
		int spaces = 0;
		Rectangle clip = g.getClipBounds();
		Color fg = useSTC ? host.getSelectedTextColor() :
			host.getForegroundForToken(token);
		Color bg = selected ? null : host.getBackgroundForToken(token);
		g.setFont(host.getFontForToken(token));
		FontMetrics fm = host.getFontMetricsForToken(token);

		int ascent = fm.getAscent();
		int height = fm.getHeight();

		for (int i=textOffs; i<end; i++) {
			if (text[i]==' ') {
				spaces++;
			}
			else if (text[i]=='\t') {
				float tabX = x + fm.charsWidth(text, runStart, i - runStart);
				float nextTabStop = e.nextTabStop(tabX, 0);
				if (bg!=null) {
					paintBackground(x, y, nextTabStop - x, height, g, ascent, host, bg);
				}
				g.setColor(fg);
				paintRun(g, text, runStart, i, spaces, x, tabX, y, ascent, height, clip);
				paintTabText(g, tabX, y, nextTabStop, ascent, height);
				x = nextTabStop;
				runStart = i + 1;
				spaces = 0;
			}
		}

		float nextX = x + fm.charsWidth(text, runStart, end - runStart);
		if (runStart<end && nextX>=clipStart) {
			if (bg!=null) {
				paintBackground(x, y, nextX - x, height, g, ascent, host, bg);
			}
			g.setColor(fg);
			paintRun(g, text, runStart, end, spaces, x, nextX, y, ascent, height, clip);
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
			int spaces, float x, float endX, float y, int ascent, int height,
			Rectangle clip) {
		if (start<end) {
			g.drawChars(text, start, end - start, (int)x, (int)y);
		}
		if (spaces==0 || (clip!=null &&
				(endX<clip.getMinX() || (int)x>=clip.getMaxX()))) {
			return;
		}

		RunKey key = new RunKey(new String(text, start, end - start),
			g.getFont(), g.getFontRenderContext());
		float[] markers = markerCache.get(key);
		if (markers==null) {
			markers = getSpaceMarkers(key, spaces);
			int length = key.text.length();
			if (length<=MAX_CACHED_CHARS) {
				Iterator<RunKey> keys = markerCache.keySet().iterator();
				while (markerCache.size()>=MAX_CACHED_RUNS ||
						cachedChars + length>MAX_CACHED_CHARS) {
					cachedChars -= keys.next().text.length();
					keys.remove();
				}
				markerCache.put(key, markers);
				cachedChars += length;
			}
		}

		for (int i=0; i<markers.length; i+=2) {
			float edge = (int)x + markers[i];
			int width = (int)markers[i + 1];
			int dot = (int)(edge - width/2f);
			if (clip==null || (dot>=clip.getMinX() && dot<clip.getMaxX())) {
				paintSpaceText(g, edge, y, ascent, width, height);
			}
		}
	}


	private static float[] getSpaceMarkers(RunKey key, int spaces) {
		TextLayout layout = new TextLayout(key.text, key.font, key.context);
		float[] markers = new float[2 * spaces];
		int marker = 0;
		for (int i=0; i<key.text.length(); i++) {
			if (key.text.charAt(i)==' ') {
				float leading = layout.getCaretInfo(TextHitInfo.leading(i))[0];
				float trailing = layout.getCaretInfo(TextHitInfo.trailing(i))[0];
				markers[marker++] = Math.max(leading, trailing);
				markers[marker++] = Math.round(Math.abs(trailing - leading));
			}
		}
		return markers;
	}


	private static final class RunKey {

		private final String text;
		private final Font font;
		private final FontRenderContext context;

		private RunKey(String text, Font font, FontRenderContext context) {
			this.text = text;
			this.font = font;
			this.context = context;
		}

		@Override
		public boolean equals(Object o) {
			if (!(o instanceof RunKey)) {
				return false;
			}
			RunKey other = (RunKey)o;
			return text.equals(other.text) && font.equals(other.font) &&
				context.equals(other.context);
		}

		@Override
		public int hashCode() {
			return Objects.hash(text, font, context);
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
