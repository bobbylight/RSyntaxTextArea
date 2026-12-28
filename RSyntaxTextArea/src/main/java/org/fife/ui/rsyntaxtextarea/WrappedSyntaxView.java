/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.event.DocumentEvent;
import javax.swing.text.BadLocationException;
import javax.swing.text.BoxView;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.PlainDocument;
import javax.swing.text.Position;
import javax.swing.text.Position.Bias;
import javax.swing.text.Segment;
import javax.swing.text.TabExpander;
import javax.swing.text.View;
import javax.swing.text.ViewFactory;

import org.fife.ui.rsyntaxtextarea.folding.Fold;
import org.fife.ui.rsyntaxtextarea.folding.FoldManager;
import org.fife.ui.rtextarea.Gutter;
import org.fife.util.SwingUtils;


/**
 * The view used by {@link RSyntaxTextArea} when word wrap is enabled.
 *
 * @author Robert Futrell
 * @version 0.2
 */
public class WrappedSyntaxView extends BoxView implements TabExpander,
												RSTAView {

    private int tabBase;

	/**
	 * Tokens longer than this are measured in prefixes when breaking rows.
	 *
	 * @see #getWidthOrMoreThan(Token, RSyntaxTextArea, float, float)
	 */
	private static final int LONG_TOKEN_PREFIX_LENGTH = 256;
    private float tabSize;

	/**
	 * Returned by {@link #getNextNorthSouthPosition(int, Shape, boolean)}
	 * when it can't compute a position, so the default implementation
	 * should be used.
	 */
	private static final int NO_FAST_POSITION = Integer.MIN_VALUE;


	/**
	 * This is reused to keep from allocating/deallocating.
	 */
	private Segment s;

	/**
	 * This is reused to keep from allocating/deallocating.
	 */
	private Segment drawSeg;

	/**
	 * Another variable initialized once to keep from allocating/deallocating.
	 */
	private Rectangle tempRect;

	/**
	 * Cached for each paint() call so each drawView() call has access to it.
	 */
	private RSyntaxTextArea host;
	private FontMetrics metrics;
	private TokenImpl tempToken;
	private TokenImpl lineCountTempToken;

	/**
	 * The width of this view cannot be below this amount, as if the width
	 * is ever 0 (really a bug), we'll go into an infinite loop.
	 */
	private static final int MIN_WIDTH = 20;

	/**
	 * Whether {@link #calculateBreakPosition(int, Token, float)} has been
	 * overridden.  If it has, we can't use {@link #fitsOnOneRow(int, int)}
	 * since the subclass may break lines differently.
	 */
	private final boolean breakPositionOverridden;

	/**
	 * Used by {@link #fitsOnOneRow(int, int)}.
	 */
	private final Segment fitSeg;


	/**
	 * Creates a new WrappedSyntaxView.
	 *
	 * @param elem the element underlying the view
	 */
	public WrappedSyntaxView(Element elem) {
		super(elem, Y_AXIS);
		tempToken = new TokenImpl();
		s = new Segment();
		drawSeg = new Segment();
		fitSeg = new Segment();
		tempRect = new Rectangle();
		lineCountTempToken = new TokenImpl();
		breakPositionOverridden = overridesCalculateBreakPosition(getClass());
	}



	/**
	 * This is called by the nested wrapped line
	 * views to determine the break location.  This can
	 * be reimplemented to alter the breaking behavior.
	 * Long tokens are split at whitespace where possible.
	 */
	protected int calculateBreakPosition(int p0, Token tokenList, float x0) {
		//System.err.println("------ beginning calculateBreakPosition() --------");
		int p = p0;
		RSyntaxTextArea textArea = (RSyntaxTextArea)getContainer();
		float currentWidth = getWrapWidth();
		Token t = tokenList;
		while (t!=null && t.isPaintable()) {
			float tokenWidth = getWidthOrMoreThan(t, textArea, x0, currentWidth);
			if (tokenWidth>currentWidth) {
				if (p==p0) {
					int fitOffset = t.getOffsetBeforeX(textArea, this, 0, currentWidth);
					return findBreakInToken(t, fitOffset);
				}
				// Return the first non-whitespace char (i.e., don't start
				// off the continuation of a wrapped line with whitespace).
				return t.isWhitespace() ? p+t.length() : p;
			}
			currentWidth -= tokenWidth;
			x0 += tokenWidth;
			p += t.length();
			//System.err.println("*** *** *** token fit entirely (width==" + tokenWidth + "), adding " +
			// t.textCount + " to p, now p==" + p);
			t = t.getNextToken();
		}
		//System.err.println("... ... whole line fits; returning p==" + p);
		//System.err.println("------ ending calculateBreakPosition() --------");

		//		return p;
		return p + 1;
	}

	/**
	 * Returns a token's width, or, if it's wider than {@code maxWidth}, any
	 * width greater than that.  A long token is measured only until a prefix
	 * is wider than {@code maxWidth}, so breaking a very long token into rows
	 * doesn't measure all of it for every row.  This assumes that adding
	 * chars never makes a prefix narrower.
	 *
	 * @param t The token.
	 * @param textArea The text area.
	 * @param x0 The x-coordinate at which the token starts.
	 * @param maxWidth The width beyond which the exact width isn't needed.
	 * @return The token's width, or a width greater than {@code maxWidth}.
	 */
	private float getWidthOrMoreThan(Token t, RSyntaxTextArea textArea, float x0, float maxWidth) {
		int length = t.length();
		for (int n = LONG_TOKEN_PREFIX_LENGTH; n < length; n *= 2) {
			float prefixWidth = t.getWidthUpTo(n, textArea, this, x0);
			if (prefixWidth > maxWidth) {
				return prefixWidth;
			}
		}
		return t.getWidth(textArea, this, x0);
	}

	/**
	 * Returns whether the text in a range of the document is guaranteed to
	 * fit on a single row.  This is decided from upper bounds on character
	 * widths, without tokenizing or measuring the text, so it is much faster
	 * than {@link #calculateBreakPosition(int, Token, float)}.  It
	 * returns {@code false} whenever it can't be sure; the caller should then
	 * measure the line.
	 *
	 * @param p0 The start offset of the text.
	 * @param p1 The end offset of the text (exclusive), not including the
	 *        line's newline.
	 * @return Whether the text is guaranteed to fit on one row.
	 */
	boolean fitsOnOneRow(int p0, int p1) {

		if (breakPositionOverridden) {
			return false;
		}
		RSyntaxTextArea textArea = (RSyntaxTextArea)getContainer();
		if (textArea == null) {
			return false;
		}

		// Lines are measured from x == 0, which may be left of tabBase
		TextWidthUpperBound bound = TextWidthUpperBound.create(textArea,
			tabSize + Math.max(0, tabBase));
		if (bound == null) {
			return false;
		}

		try {
			getDocument().getText(p0, p1 - p0, fitSeg);
		} catch (BadLocationException ble) { // Never happens
			return false;
		}

		float available = getWrapWidth();
		return bound.getUpperBound(fitSeg, available) <= available;
	}

	/**
	 * Returns whether a class overrides
	 * {@link #calculateBreakPosition(int, Token, float)}.
	 *
	 * @param clazz The class, which is this class or a subclass.
	 * @return Whether the method is overridden.
	 */
	private static boolean overridesCalculateBreakPosition(Class<?> clazz) {
		for (Class<?> c = clazz; c != WrappedSyntaxView.class; c = c.getSuperclass()) {
			try {
				c.getDeclaredMethod("calculateBreakPosition", int.class, Token.class, float.class);
				return true;
			} catch (NoSuchMethodException e) {
				// Keep looking up the hierarchy
			}
		}
		return false;
	}

	/**
	 * Returns the width available for each row of wrapped text.
	 *
	 * @return The width.
	 */
	float getWrapWidth() {
		float width = getWidth();
		if (width==Integer.MAX_VALUE) {
			width = getPreferredSpan(X_AXIS);
		}
		// Make sure width>0; this is a huge hack to fix a bug where
		// loading text into an RTextArea before it is visible if word wrap
		// is enabled causes an infinite loop in calculateBreakPosition()
		// because of the 0-width!  We cannot simply check in setSize()
		// because the width is set to 0 somewhere else too somehow...
		return Math.max(width, MIN_WIDTH);
	}

	private static int findBreakInToken(Token token, int fitOffset) {
		int tokenStart = token.getOffset();
		int wordBreak = -1;
		// Include whitespace at the right edge, as we do for whitespace tokens.
		for (int i = Math.min(fitOffset - tokenStart, token.length() - 1); i >= 0; i--) {
			if (RSyntaxUtilities.isWhitespace(token.charAt(i))) {
				if (wordBreak < 0) {
					wordBreak = tokenStart + i + 1;
				}
			}
			else if (wordBreak >= 0) {
				// There is a word before this break, so the row is not just indentation.
				return wordBreak;
			}
		}
		return fitOffset;
	}

	/**
	 * Gives notification from the document that attributes were changed
	 * in a location that this view is responsible for.
	 *
	 * @param e the change information from the associated document
	 * @param a the current allocation of the view
	 * @param f the factory to use to rebuild if the view has children
	 * @see View#changedUpdate
	 */
	@Override
	public void changedUpdate(DocumentEvent e, Shape a, ViewFactory f) {
		updateChildren(e, a);
	}


	/**
	 * Sets the allocation rectangle for a given line's view, but sets the
	 * y value to the passed-in value.  This should be used instead of
	 * {@link #childAllocation(int, Rectangle)} since it allows you to account
	 * for hidden lines in collapsed fold regions.
	 *
	 * @param line The line to get the view allocation for.
	 * @param y The y-offset to set for the allocation.
	 * @param alloc The set allocation value.
	 */
	private void childAllocation2(int line, int y, Rectangle alloc) {
		alloc.x += getOffset(X_AXIS, line);
		alloc.y = y;
		alloc.width = getSpan(X_AXIS, line);
		alloc.height = getSpan(Y_AXIS, line);

	}


	/**
	 * Returns the total height of the lines above a line that are hidden by
	 * collapsed folds.  This uses the y-offsets from the last layout, so it
	 * takes time proportional to the number of folds above the line, not the
	 * number of lines.
	 *
	 * @param fm The fold manager.
	 * @param line The line, or the line count for all hidden lines.
	 * @return The height of the hidden lines above {@code line}.
	 */
	private int getHiddenSpanAbove(FoldManager fm, int line) {
		int span = 0;
		for (int i = 0; i < fm.getFoldCount(); i++) {
			Fold fold = fm.getFold(i);
			if (fold.getStartLine() >= line) {
				break;
			}
			span += getSpanHiddenByFoldAboveLine(fold, line);
		}
		return span;
	}


	/**
	 * Returns the total height of the lines above a line that are hidden by a
	 * fold or its collapsed descendants.
	 *
	 * @param fold The fold.
	 * @param line The line.
	 * @return The height of the lines above {@code line} hidden by
	 *         {@code fold}.
	 */
	private int getSpanHiddenByFoldAboveLine(Fold fold, int line) {

		if (fold.isCollapsed()) {
			// A collapsed fold hides all lines after its first one
			int first = fold.getStartLine() + 1;
			int last = Math.min(fold.getEndLine(), line - 1);
			if (last < first) {
				return 0;
			}
			return getOffset(Y_AXIS, last) + getSpan(Y_AXIS, last) - getOffset(Y_AXIS, first);
		}

		int span = 0;
		if (fold.getCollapsedLineCount() > 0) { // Some descendant is collapsed
			for (int i = 0; i < fold.getChildCount(); i++) {
				Fold child = fold.getChild(i);
				if (child.getStartLine() >= line) {
					break;
				}
				span += getSpanHiddenByFoldAboveLine(child, line);
			}
		}
		return span;
	}


	/**
	 * Returns the y-coordinate of the top of a line, accounting for lines
	 * hidden by collapsed folds.  A hidden line gets the y-coordinate of the
	 * next visible line.
	 *
	 * @param alloc The inside allocation of this view.
	 * @param fm The fold manager.
	 * @param line The line.
	 * @return The y-coordinate.
	 */
	private int getVisibleY(Rectangle alloc, FoldManager fm, int line) {
		return alloc.y + getOffset(Y_AXIS, line) - getHiddenSpanAbove(fm, line);
	}


	/**
	 * Draws a single view (i.e., a line of text for a wrapped view),
	 * wrapping the text onto multiple lines if necessary.
	 *
	 * @param painter The painter to use to render tokens.
	 * @param g The graphics context in which to paint.
	 * @param r The rectangle in which to paint.
	 * @param view The <code>View</code> to paint.
	 * @param fontHeight The height of the font being used.
	 * @param y The y-coordinate at which to begin painting.
	 */
	protected void drawView(TokenPainter painter, Graphics2D g, Rectangle r,
						View view, int fontHeight, int y, int line) {

		float x = r.x;

		RSyntaxTextAreaHighlighter h =
			(RSyntaxTextAreaHighlighter)host.getHighlighter();

		RSyntaxDocument document = (RSyntaxDocument)getDocument();
		Element map = getElement();

		int p0 = view.getStartOffset();
		int lineNumber = map.getElementIndex(p0);
		int p1 = view.getEndOffset();// - 1;

		setSegment(p0,p1-1, document, drawSeg);
		//System.err.println("drawSeg=='" + drawSeg + "' (p0/p1==" + p0 + "/" + p1 + ")");
		int start = p0 - drawSeg.offset;
		Token token = document.getTokenListForLine(lineNumber);

		// If this line is an empty line, then the token list is simply a
		// null token.  In this case, the line highlight will be skipped in
		// the loop below, so unfortunately we must manually do it here.
		if (token!=null && token.getType()==TokenTypes.NULL) {
			h.paintLayeredHighlights(g, p0,p1, r, host, this);
			return;
		}

		// Only rows that intersect the clip are painted.  The others are
		// still walked, since each row's break depends on the rows above it
		Rectangle clip = g.getClipBounds();
		boolean belowClip = false;

		// Loop through all tokens in this view and paint them!
		while (token!=null && token.isPaintable()) {

			if (isRowBelowClip(clip, y, fontHeight)) {
				belowClip = true;
				break;
			}

			int p = calculateBreakPosition(p0, token, x);
			x = r.x;

			if (isRowAboveClip(clip, y, fontHeight)) {
				token = skipRow(token, p);
				p0 = (p==p0) ? p1 : p;
				y += fontHeight;
				continue;
			}

			// Paint token backgrounds first, so they don't cover highlights
			if (host.getPaintTokenBackgrounds(line, y)) {
				SyntaxView.paintTokenBackgrounds(painter, token, p, g, x, y,
					host, this, r.x, Float.MAX_VALUE);
			}

			h.paintLayeredHighlights(g, p0,p, r, host, this);

			while (token!=null && token.isPaintable() && token.getEndOffset()-1<p) {//<=p) {
				x = painter.paint(token, g, x,y, host, this, 0, false);
				token = token.getNextToken();
			}

			if (token!=null && token.isPaintable() && token.getOffset()<p) {
				int tokenOffset = token.getOffset();
				tempToken.set(drawSeg.array, tokenOffset-start, p-1-start,
						tokenOffset, token.getType());
				tempToken.setLanguageIndex(token.getLanguageIndex());
				painter.paint(tempToken, g, x,y, host, this, 0, false);
				tempToken.copyFrom(token);
				tempToken.makeStartAt(p);
				token = new TokenImpl(tempToken);
			}

			// Paint parser (e.g. squiggle underline) highlights after
			// text and selection
			h.paintParserHighlights(g, p0,p, r, host, this);

			p0 = (p==p0) ? p1 : p;
			y += fontHeight;

		} // End of while (token!=null && token.isPaintable()).

		if (host.getEOLMarkersVisible() && !belowClip) {
			SyntaxView.drawEOLMarker(host, g, x, (float) y-fontHeight);
		}
	}


	/**
	 * Returns whether a row, being painted, is entirely above the clip.  This
	 * is conservative: a row within one line height of the clip is painted,
	 * in case glyphs extend beyond their row.
	 *
	 * @param clip The clip bounds, or {@code null} for none.
	 * @param y The row's baseline.
	 * @param fontHeight The height of a row.
	 * @return Whether the row is above the clip.
	 */
	private static boolean isRowAboveClip(Rectangle clip, int y, int fontHeight) {
		return clip != null && y + fontHeight < clip.y;
	}


	/**
	 * Returns whether a row, being painted, is entirely below the clip.  This
	 * is conservative: a row within one line height of the clip is painted,
	 * in case glyphs extend beyond their row.
	 *
	 * @param clip The clip bounds, or {@code null} for none.
	 * @param y The row's baseline.
	 * @param fontHeight The height of a row.
	 * @return Whether the row is below the clip.
	 */
	private static boolean isRowBelowClip(Rectangle clip, int y, int fontHeight) {
		return clip != null && y - fontHeight > clip.y + clip.height;
	}


	/**
	 * Skips a row of a wrapped line without painting it.
	 *
	 * @param token The first token in the row.
	 * @param p The offset at which the next row starts.
	 * @return The first token in the next row, starting at {@code p}.
	 */
	private static Token skipRow(Token token, int p) {
		while (token!=null && token.isPaintable() && token.getEndOffset()-1<p) {
			token = token.getNextToken();
		}
		if (token!=null && token.isPaintable() && token.getOffset()<p) {
			TokenImpl rest = new TokenImpl(token);
			rest.makeStartAt(p);
			token = rest;
		}
		return token;
	}


	/**
	 * Draws a single view (i.e., a line of text for a wrapped view), wrapping
	 * the text onto multiple lines if necessary.  Any selected text is
	 * rendered with the editor's "selected text" color.
	 *
	 * @param painter The painter to use to render tokens.
	 * @param g The graphics context in which to paint.
	 * @param r The rectangle in which to paint.
	 * @param view The <code>View</code> to paint.
	 * @param fontHeight The height of the font being used.
	 * @param y The y-coordinate at which to begin painting.
	 * @param selStart The start of the selection.
	 * @param selEnd The end of the selection.
	 */
	protected void drawViewWithSelection(TokenPainter painter, Graphics2D g,
				Rectangle r, View view, int fontHeight, int y, int selStart,
				int selEnd) {

		float x = r.x;
		boolean useSTC = host.getUseSelectedTextColor();

		RSyntaxTextAreaHighlighter h =
			(RSyntaxTextAreaHighlighter)host.getHighlighter();

		RSyntaxDocument document = (RSyntaxDocument)getDocument();
		Element map = getElement();

		int p0 = view.getStartOffset();
		int lineNumber = map.getElementIndex(p0);
		int p1 = view.getEndOffset();// - 1;

		setSegment(p0,p1-1, document, drawSeg);
		//System.err.println("drawSeg=='" + drawSeg + "' (p0/p1==" + p0 + "/" + p1 + ")");
		int start = p0 - drawSeg.offset;
		Token token = document.getTokenListForLine(lineNumber);

		// If this line is an empty line, then the token list is simply a
		// null token.  In this case, the line highlight will be skipped in
		// the loop below, so unfortunately we must manually do it here.
		if (token!=null && token.getType()==TokenTypes.NULL) {
			h.paintLayeredHighlights(g, p0,p1, r, host, this);
			return;
		}

		// Only rows that intersect the clip are painted.  The others are
		// still walked, since each row's break depends on the rows above it
		Rectangle clip = g.getClipBounds();
		boolean belowClip = false;

		// Loop through all tokens in this view and paint them!
		while (token!=null && token.isPaintable()) {

			if (isRowBelowClip(clip, y, fontHeight)) {
				belowClip = true;
				break;
			}

			int p = calculateBreakPosition(p0, token, x);
			x = r.x;

			if (isRowAboveClip(clip, y, fontHeight)) {
				token = skipRow(token, p);
				p0 = (p==p0) ? p1 : p;
				y += fontHeight;
				continue;
			}

			// Paint token backgrounds first, so they don't cover highlights
			SyntaxView.paintTokenBackgrounds(painter, token, p, g, x, y,
				host, this, r.x, Float.MAX_VALUE);

			h.paintLayeredHighlights(g, p0,p, r, host, this);

			while (token!=null && token.isPaintable() && token.getEndOffset()-1<p) {//<=p) {
				x = SyntaxView.drawTokenWithSelection(painter, token, g, x, y, selStart, selEnd,
					host, this, 0, false);
				token = token.getNextToken();
			}

			// If there's a token that's going to be split onto the next line
			if (token!=null && token.isPaintable() && token.getOffset()<p) {

				int tokenOffset = token.getOffset();
				Token orig = token;
				token = new TokenImpl(drawSeg, tokenOffset-start, p-1-start,
						tokenOffset, token.getType(), token.getLanguageIndex());
				token.setLanguageIndex(token.getLanguageIndex());

				// Selection starts in this token
				if (token.containsPosition(selStart)) {

					if (selStart>token.getOffset()) {
						tempToken.copyFrom(token);
						tempToken.textCount = selStart - tempToken.getOffset();
						x = painter.paint(tempToken,g,x,y,host, this, 0, false);
						tempToken.textCount = token.length();
						tempToken.makeStartAt(selStart);
						// Clone required since token and tempToken must be
						// different tokens for else statement below
						token = new TokenImpl(tempToken);
					}

					int selCount = Math.min(token.length(), selEnd-token.getOffset());
					if (selCount==token.length()) {
						x = painter.paintSelected(token, g, x,y, host, this, 0, useSTC);
					}
					else {
						tempToken.copyFrom(token);
						tempToken.textCount = selCount;
						x = painter.paintSelected(tempToken, g, x,y, host,
								this, 0, useSTC);
						tempToken.textCount = token.length();
						tempToken.makeStartAt(token.getOffset() + selCount);
						token = tempToken;
						x = painter.paint(token, g, x,y, host, this, 0, false);
					}

				}

				// Selection ends in this token
				else if (token.containsPosition(selEnd)) {
					tempToken.copyFrom(token);
					tempToken.textCount = selEnd - tempToken.getOffset();
					x = painter.paintSelected(tempToken, g, x,y, host, this, 0, useSTC);
					tempToken.textCount = token.length();
					tempToken.makeStartAt(selEnd);
					token = tempToken;
					x = painter.paint(token, g, x,y, host, this, 0, false);
				}

				// This token is entirely selected
				else if (token.getOffset()>=selStart &&
						token.getEndOffset()<=selEnd) {
					x = painter.paintSelected(token, g, x,y, host, this, 0, useSTC);
				}

				// This token is entirely unselected
				else {
					x = painter.paint(token, g, x,y, host, this, 0, false);
				}

				token = new TokenImpl(orig);
				((TokenImpl)token).makeStartAt(p);

			}

			// Paint parser (e.g. squiggle underline) highlights after
			// text and selection
			h.paintParserHighlights(g, p0,p, r, host, this);

			p0 = (p==p0) ? p1 : p;
			y += fontHeight;

		} // End of while (token!=null && token.isPaintable()).

		if (host.getEOLMarkersVisible() && !belowClip) {
			SyntaxView.drawEOLMarker(host, g, x, (float) y-fontHeight);
		}
	}


	/**
	 * Fetches the allocation for the given child view.<p>
	 * Overridden to account for code folding.
	 *
	 * @param index The index of the child, &gt;= 0 &amp;&amp;&lt; getViewCount().
	 * @param a The allocation to this view
	 * @return The allocation to the child; or <code>null</code> if
	 *         <code>a</code> is <code>null</code>; or <code>null</code> if the
	 *         layout is invalid
	 */
	@Override
	public Shape getChildAllocation(int index, Shape a) {
		if (a != null) {
			Shape ca = getChildAllocationImpl(index, a);
			if ((ca != null) && (!isAllocationValid())) {
				// The child allocation may not have been set yet.
				Rectangle r = (ca instanceof Rectangle) ? (Rectangle) ca : ca
						.getBounds();
				if ((r.width == 0) && (r.height == 0)) {
					return null;
				}
			}
			return ca;
		}
		return null;
	}

	/**
	 * Fetches the allocation for the given child view to render into.<p>
	 * Overridden to account for lines hidden by collapsed folded regions.
	 *
	 * @param line The index of the child, &gt;= 0 &amp;&amp;&lt; getViewCount()
	 * @param a The allocation to this view
	 * @return The allocation to the child
	 */
	public Shape getChildAllocationImpl(int line, Shape a) {

		Rectangle alloc = getInsideAllocation(a);
		host = (RSyntaxTextArea)getContainer();
		int y = getVisibleY(alloc, host.getFoldManager(), line);
		childAllocation2(line, y, alloc);
		return alloc;

	}


	/**
	 * Returns the width of the EOL marker when it is rendered.
	 *
	 * @param textArea The text area being rendered.
	 * @return The width of the EOL marker.
	 */
	private float getEOLMarkerWidth(RSyntaxTextArea textArea) {
		if (textArea == null) {
			textArea = (RSyntaxTextArea)getContainer();
		}
		return metrics.stringWidth(textArea.getEOLMarker());
	}


	/**
	 * Determines the maximum span for this view along an
	 * axis.  This is implemented to provide the superclass
	 * behavior after first making sure that the current font
	 * metrics are cached (for the nested lines which use
	 * the metrics to determine the height of the potentially
	 * wrapped lines).
	 *
	 * @param axis may be either View.X_AXIS or View.Y_AXIS
	 * @return  the span the view would like to be rendered into.
	 *           Typically, the view is told to render into the span
	 *           that is returned, although there is no guarantee.
	 *           The parent may choose to resize or break the view.
	 * @see View#getMaximumSpan
	 */
	@Override
	public float getMaximumSpan(int axis) {
		updateMetrics();
		float span = super.getPreferredSpan(axis);
		if (axis==View.X_AXIS) { // EOL marker
			span += getEOLMarkerWidth(host);
		}
		return span;
	}


	/**
	 * Determines the minimum span for this view along an
	 * axis.  This is implemented to provide the superclass
	 * behavior after first making sure that the current font
	 * metrics are cached (for the nested lines which use
	 * the metrics to determine the height of the potentially
	 * wrapped lines).
	 *
	 * @param axis may be either View.X_AXIS or View.Y_AXIS
	 * @return  the span the view would like to be rendered into.
	 *           Typically, the view is told to render into the span
	 *           that is returned, although there is no guarantee.
	 *           The parent may choose to resize or break the view.
	 * @see View#getMinimumSpan
	 */
	@Override
	public float getMinimumSpan(int axis) {
		updateMetrics();
		float span = super.getPreferredSpan(axis);
		if (axis==View.X_AXIS) { // EOL marker
			span += getEOLMarkerWidth(host);
		}
		return span;
	}


	/**
	 * Overridden to move the caret up or down a row without calling
	 * {@code modelToView()} for every character in the rows involved.<p>
	 *
	 * Swing's default implementation, {@code Utilities.getPositionAbove()}
	 * and {@code getPositionBelow()}, calls {@code modelToView()} once per
	 * character in the current row and in the target row, and each of those
	 * calls measures the line from its start.  For long wrapped lines that's
	 * very slow.  It also treats lines hidden by collapsed folds as part of
	 * the next visible row, which is slow for large folds, and can return an
	 * offset in hidden text.<p>
	 *
	 * This computes the same result, except that it skips hidden lines: the
	 * offset in the row above or below whose x-coordinate is closest to the
	 * caret's, ties going to the rightmost offset when moving up and the
	 * leftmost when moving down.
	 * It computes the rows of the lines involved once, then binary searches
	 * the target row.
	 *
	 * @param pos The position to convert.
	 * @param b The bias.
	 * @param a The allocated region to render into.
	 * @param direction The direction to move.
	 * @param biasRet Returns the bias of the returned position.
	 * @return The next visual position.
	 * @throws BadLocationException If {@code pos} is invalid.
	 */
	@Override
	public int getNextVisualPositionFrom(int pos, Position.Bias b, Shape a,
			int direction, Position.Bias[] biasRet) throws BadLocationException {

		host = (RSyntaxTextArea)getContainer();
		if ((direction == NORTH || direction == SOUTH) && pos >= 0 &&
				b == Position.Bias.Forward && a != null && host != null) {
			int next = getNextNorthSouthPosition(pos, a, direction == NORTH);
			if (next != NO_FAST_POSITION) {
				biasRet[0] = Position.Bias.Forward;
				return next;
			}
		}

		return super.getNextVisualPositionFrom(pos, b, a, direction, biasRet);
	}


	/**
	 * Returns the position in the row above or below the one containing
	 * {@code pos} that's closest to the caret's x-coordinate.  This matches
	 * {@code Utilities.getPositionAbove()} and {@code getPositionBelow()},
	 * except that lines hidden by collapsed folds are skipped.  Those methods
	 * treat hidden lines as part of the next visible row, so they can return
	 * offsets in hidden text.
	 *
	 * @param pos The caret position.
	 * @param a The allocation of this view.
	 * @param north Whether to move up ({@code true}) or down.
	 * @return The new position, {@code -1} if moving up from the first row,
	 *         {@code pos} if moving down from the last row, or
	 *         {@link #NO_FAST_POSITION} if the default implementation
	 *         should be used.
	 * @throws BadLocationException If {@code pos} is invalid.
	 */
	private int getNextNorthSouthPosition(int pos, Shape a, boolean north)
			throws BadLocationException {

		if (!isAllocationValid()) {
			Rectangle alloc = a.getBounds();
			setSize(alloc.width, alloc.height);
		}

		// The x-coordinate to aim for.  Done first since modelToView()
		// re-tokenizes lines, which invalidates token lists we fetch below.
		Point magic = host.getCaret() != null ?
			host.getCaret().getMagicCaretPosition() : null;
		int x;
		if (magic != null) {
			x = magic.x;
		}
		else {
			Rectangle r = SwingUtils.getBounds(host, pos);
			x = r == null ? 0 : r.x;
		}

		Element map = getElement();
		int line = map.getElementIndex(pos);
		Shape lineAlloc = getChildAllocation(line, a);
		if (lineAlloc == null) {
			return NO_FAST_POSITION;
		}
		float lineX = (float)lineAlloc.getBounds2D().getX();

		List<int[]> rows = ((WrappedLine)getView(line)).getRows(lineX);
		int row = -1;
		for (int i = 0; i < rows.size(); i++) {
			int[] r = rows.get(i);
			if (pos >= r[0] && pos <= r[1]) {
				row = i;
				break;
			}
		}
		if (row == -1) {
			return NO_FAST_POSITION;
		}

		if (north && row > 0) {
			int[] target = rows.get(row - 1);
			return getClosestOffsetInRow(line, target[0], target[1], lineX, x, true);
		}
		if (!north && row < rows.size() - 1) {
			int[] target = rows.get(row + 1);
			return getClosestOffsetInRow(line, target[0], target[1], lineX, x, false);
		}

		int targetLine = north ? getVisibleLineAbove(line) : getVisibleLineBelow(line);
		if (targetLine < 0) {
			// Like Utilities.getPositionAbove() and getPositionBelow()
			return north ? -1 : pos;
		}
		List<int[]> targetRows = ((WrappedLine)getView(targetLine)).getRows(lineX);
		if (targetRows.isEmpty()) {
			return NO_FAST_POSITION;
		}
		int[] target = targetRows.get(north ? targetRows.size() - 1 : 0);
		return getClosestOffsetInRow(targetLine, target[0], target[1], lineX, x, north);
	}


	/**
	 * Returns the offset in a row whose x-coordinate, as returned by
	 * {@code modelToView()}, is closest to {@code x}.  Ties go to the
	 * rightmost offset if {@code preferRight} is {@code true}, otherwise the
	 * leftmost, matching the order in which {@code Utilities} scans a row.
	 * Assumes x-coordinates don't decrease as offsets increase.
	 *
	 * @param line The line containing the row.
	 * @param first The row's first offset.
	 * @param last The row's last offset, inclusive.
	 * @param lineX The x-coordinate at which the line's rows start.
	 * @param x The x-coordinate to aim for.
	 * @param preferRight How to break ties.
	 * @return The closest offset.
	 */
	private int getClosestOffsetInRow(int line, int first, int last, float lineX,
			int x, boolean preferRight) {

		RSyntaxDocument doc = (RSyntaxDocument)getDocument();
		Token rowTokens = TokenUtils.getSubTokenList(doc.getTokenListForLine(line),
			first, new TokenImpl());
		Rectangle2D.Float rect = new Rectangle2D.Float();

		// First offset whose x is >= the target x
		int lo = first;
		int hi = last + 1;
		while (lo < hi) {
			int mid = (lo + hi) >>> 1;
			if (getRowOffsetX(rowTokens, mid, lineX, rect) >= x) {
				hi = mid;
			}
			else {
				lo = mid + 1;
			}
		}

		boolean hasLeft = lo > first;
		boolean hasRight = lo <= last;
		int leftX = hasLeft ? getRowOffsetX(rowTokens, lo - 1, lineX, rect) : 0;
		int rightX = hasRight ? getRowOffsetX(rowTokens, lo, lineX, rect) : 0;

		if (preferRight) {
			if (hasRight && (!hasLeft || rightX - x <= x - leftX)) {
				// Rightmost offset at rightX
				int offs = lo;
				while (offs < last && getRowOffsetX(rowTokens, offs + 1, lineX, rect) == rightX) {
					offs++;
				}
				return offs;
			}
			return lo - 1; // Already the rightmost offset at leftX
		}

		if (hasLeft && (!hasRight || x - leftX <= rightX - x)) {
			// Leftmost offset at leftX
			int offs = lo - 1;
			while (offs > first && getRowOffsetX(rowTokens, offs - 1, lineX, rect) == leftX) {
				offs--;
			}
			return offs;
		}
		return lo; // Already the leftmost offset at rightX
	}


	/**
	 * Returns the x-coordinate of an offset in a row, exactly as
	 * {@code modelToView()} would after rounding to a {@code Rectangle}.
	 *
	 * @param rowTokens The tokens of the line, starting at the row's start.
	 * @param offs The offset.
	 * @param lineX The x-coordinate at which the row starts.
	 * @param rect A scratch rectangle.
	 * @return The x-coordinate.
	 */
	private int getRowOffsetX(Token rowTokens, int offs, float lineX, Rectangle2D.Float rect) {
		rect.setRect(lineX, 0, 1, 1);
		return (int)Math.floor(rowTokens.listOffsetToView(host, this, offs, lineX, rect).getX());
	}


	/**
	 * Returns the closest line above another that isn't hidden by a collapsed
	 * fold.
	 *
	 * @param line The line.
	 * @return The line above it, or {@code -1} if there isn't one.
	 */
	private int getVisibleLineAbove(int line) {
		return hasHiddenLines() ? host.getFoldManager().getVisibleLineAbove(line) : line - 1;
	}


	/**
	 * Returns the closest line below another that isn't hidden by a collapsed
	 * fold.
	 *
	 * @param line The line.
	 * @return The line below it, or {@code -1} if there isn't one.
	 */
	private int getVisibleLineBelow(int line) {
		if (hasHiddenLines()) {
			return host.getFoldManager().getVisibleLineBelow(line);
		}
		return line < getViewCount() - 1 ? line + 1 : -1;
	}


	private boolean hasHiddenLines() {
		return host.isCodeFoldingEnabled() && host.getFoldManager().getHiddenLineCount() > 0;
	}


	/**
	 * Determines the preferred span for this view along an
	 * axis.  This is implemented to provide the superclass
	 * behavior after first making sure that the current font
	 * metrics are cached (for the nested lines which use
	 * the metrics to determine the height of the potentially
	 * wrapped lines).
	 *
	 * @param axis may be either View.X_AXIS or View.Y_AXIS
	 * @return  the span the view would like to be rendered into.
	 *           Typically, the view is told to render into the span
	 *           that is returned, although there is no guarantee.
	 *           The parent may choose to resize or break the view.
	 * @see View#getPreferredSpan
	 */
	@Override
	public float getPreferredSpan(int axis) {
		updateMetrics();
		float span;
		if (axis==View.X_AXIS) { // Add EOL marker
			span = super.getPreferredSpan(axis);
			span += getEOLMarkerWidth(host);
		}
		else {
			span = super.getPreferredSpan(axis);
			host = (RSyntaxTextArea)getContainer();
			if (host.isCodeFoldingEnabled()) {
				span -= getHiddenSpanAbove(host.getFoldManager(), getViewCount());
			}
		}
		return span;
	}


	/**
	 * Returns the tab size set for the document, defaulting to 5.
	 *
	 * @return the tab size
	 */
	protected int getTabSize() {
		Integer i = (Integer) getDocument().
							getProperty(PlainDocument.tabSizeAttribute);
		int size = (i != null) ? i : 5;
		return size;
	}


	/**
	 * Overridden to allow for folded regions.
	 */
	@Override
	protected View getViewAtPoint(int x, int y, Rectangle alloc) {

		host = (RSyntaxTextArea)getContainer();
		FoldManager fm = host.getFoldManager();

		// Find the last line starting at or above y.  A line's y-coordinate
		// never decreases as the line index increases, and lines hidden by
		// a collapsed fold have the same y-coordinate as the next visible
		// line, so the last such line is visible (unless it's the last line).
		int low = 0;
		int high = getViewCount() - 1;
		while (low <= high) {
			int mid = (low + high) >>> 1;
			if (getVisibleY(alloc, fm, mid) <= y) {
				low = mid + 1;
			}
			else {
				high = mid - 1;
			}
		}
		int line = Math.max(high, 0);

		int lineY = getVisibleY(alloc, fm, line);
		childAllocation2(line, lineY, alloc);
		return getView(line);
	}



	/**
	 * Gives notification that something was inserted into the
	 * document in a location that this view is responsible for.
	 * This is implemented to simply update the children.
	 *
	 * @param changes The change information from the associated document.
	 * @param a the current allocation of the view
	 * @param f the factory to use to rebuild if the view has children
	 * @see View#insertUpdate
	 */
	@Override
	public void insertUpdate(DocumentEvent changes, Shape a, ViewFactory f) {
		updateChildren(changes, a);
		Rectangle alloc = ((a != null) && isAllocationValid()) ?
									getInsideAllocation(a) : null;
		int pos = changes.getOffset();
		View v = getViewAtPosition(pos, alloc);
		if (v != null) {
			v.insertUpdate(changes, alloc, f);
		}
	}


	/**
	 * Loads all of the children to initialize the view.
	 * This is called by the <code>setParent</code> method.
	 * Subclasses can re-implement this to initialize their
	 * child views in a different manner.  The default
	 * implementation creates a child view for each
	 * child element.
	 *
	 * @param f the view factory
	 */
	@Override
	protected void loadChildren(ViewFactory f) {
		Element e = getElement();
		int n = e.getElementCount();
		if (n > 0) {
			View[] added = new View[n];
			for (int i = 0; i < n; i++) {
				added[i] = new WrappedLine(e.getElement(i));
			}
			replace(0, 0, added);
		}
	}


	@Override
	public Shape modelToView(int pos, Shape a, Position.Bias b)
			throws BadLocationException {

		if (! isAllocationValid()) {
			Rectangle alloc = a.getBounds();
			setSize(alloc.width, alloc.height);
		}

		boolean isBackward = (b == Position.Bias.Backward);
		int testPos = (isBackward) ? Math.max(0, pos - 1) : pos;
		if (isBackward && testPos < getStartOffset()) {
			return null;
		}

		int vIndex = getViewIndexAtPosition(testPos);
		if ((vIndex != -1) && (vIndex < getViewCount())) {
			View v = getView(vIndex);
			if (v != null && testPos >= v.getStartOffset() &&
					testPos < v.getEndOffset()) {
				Shape childShape = getChildAllocation(vIndex, a);
				if (childShape == null) {
					// We are likely invalid, fail.
					return null;
				}
				Shape retShape = v.modelToView(pos, childShape, b);
				if (retShape == null && v.getEndOffset() == pos) {
					if (++vIndex < getViewCount()) {
						v = getView(vIndex);
						retShape = v.modelToView(pos, getChildAllocation(vIndex, a), b);
					}
				}
				return retShape;
			}
		}

		throw new BadLocationException("Position not represented by view", pos);

	}


	/**
	 * Provides a mapping, for a given region, from the document model
	 * coordinate space to the view coordinate space. The specified region is
	 * created as a union of the first and last character positions.<p>
	 *
	 * This is implemented to subtract the width of the second character, as
	 * this view's <code>modelToView</code> actually returns the width of the
	 * character instead of "1" or "0" like the View implementations in
	 * <code>javax.swing.text</code>.  Thus, if we don't override this method,
	 * the <code>View</code> implementation will return one character's width
	 * too much for its consumers (implementations of
	 * <code>javax.swing.text.Highlighter</code>).
	 *
	 * @param p0 the position of the first character (&gt;=0)
	 * @param b0 The bias of the first character position, toward the previous
	 *        character or the next character represented by the offset, in
	 *        case the position is a boundary of two views; <code>b0</code>
	 *        will have one of these values:
	 *        <ul>
	 *           <li> <code>Position.Bias.Forward</code>
	 *           <li> <code>Position.Bias.Backward</code>
	 *        </ul>
	 * @param p1 the position of the last character (&gt;=0)
	 * @param b1 the bias for the second character position, defined
	 *        one of the legal values shown above
	 * @param a the area of the view, which encompasses the requested region
	 * @return the bounding box which is a union of the region specified
	 *         by the first and last character positions
	 * @throws BadLocationException  if the given position does
	 *         not represent a valid location in the associated document
	 * @throws IllegalArgumentException if <code>b0</code> or
	 *		   <code>b1</code> are not one of the
	 *		   legal <code>Position.Bias</code> values listed above
	 * @see View#viewToModel
	 */
	@Override
	public Shape modelToView(int p0, Position.Bias b0,
							int p1, Position.Bias b1,
							Shape a) throws BadLocationException {

		Shape s0 = modelToView(p0, a, b0);
		Shape s1;
		if (p1 ==getEndOffset()) {
			try {
				s1 = modelToView(p1, a, b1);
			} catch (BadLocationException ble) {
				s1 = null;
			}
			if (s1 == null) {
				// Assume extends left to right.
				Rectangle alloc = (a instanceof Rectangle) ? (Rectangle)a :
								a.getBounds();
				s1 = new Rectangle(alloc.x + alloc.width - 1, alloc.y,
								1, alloc.height);
			}
		}
		else {
			s1 = modelToView(p1, a, b1);
		}
		Rectangle r0 = s0.getBounds();
		Rectangle r1 = (s1 instanceof Rectangle) ? (Rectangle) s1 :
													s1.getBounds();
		if (r0.y != r1.y) {
			// If it spans lines, force it to be the width of the view.
			Rectangle alloc = (a instanceof Rectangle) ? (Rectangle)a :
								a.getBounds();
			r0.x = alloc.x;
			r0.width = alloc.width;
		}

		r0.add(r1);
		// The next line is the only difference between this method and
		// View's implementation.  We're subtracting the width of the second
		// character.  This is because this method is used by Highlighter
		// implementations to get the area to "highlight", and if we don't do
		// this, one character too many is highlighted thanks to our
		// modelToView() implementation returning the actual width of the
		// character requested!
		if (p1>p0) {
			r0.width -= r1.width;
		}
		return r0;

	}


	/**
	 * Returns the next tab stop position after a given reference position.
	 * This implementation does not support things like centering so it
	 * ignores the tabOffset argument.
	 *
	 * @param x the current position &gt;= 0
	 * @param tabOffset the position within the text stream
	 *        that the tab occurred at &gt;= 0.
	 * @return the tab stop, measured in points &gt;= 0
	 */
	@Override
	public float nextTabStop(float x, int tabOffset) {
		if (tabSize == 0) {
			return x;
		}
		int ntabs = (int) ((x - tabBase) / tabSize);
		return tabBase + ((ntabs + 1) * tabSize);
	}


	/**
	 * Paints the word-wrapped text.
	 *
	 * @param g The graphics context in which to paint.
	 * @param a The shape (usually a rectangle) in which to paint.
	 */
	@Override
	public void paint(Graphics g, Shape a) {

		Rectangle alloc = (a instanceof Rectangle) ?
							(Rectangle)a : a.getBounds();
		tabBase = alloc.x;

		Graphics2D g2d = (Graphics2D)g;
		host = (RSyntaxTextArea)getContainer();
		int fontHeight = host.getLineHeight();
		// Each row's baseline, centering the text in rows taller than the font
		int baseline = (fontHeight - host.getActualLineHeight()) / 2 + host.getMaxAscent();
		FoldManager fm = host.getFoldManager();
		TokenPainter painter = host.getTokenPainter();
		Element root = getElement();

		// Whether token styles should always be painted, even in selections
		int selStart = host.getSelectionStart();
		int selEnd = host.getSelectionEnd();

		int n = getViewCount();	// Number of lines.
		int x = alloc.x + getLeftInset();
		tempRect.y = alloc.y + getTopInset();
		Rectangle clip = g.getClipBounds();
		for (int i = 0; i < n; i++) {

			tempRect.x = x + getOffset(X_AXIS, i);
			//tempRect.y = y + getOffset(Y_AXIS, i);
			tempRect.width = getSpan(X_AXIS, i);
			tempRect.height = getSpan(Y_AXIS, i);
			//System.err.println("For line " + i + ": tempRect==" + tempRect);

			Fold possibleFold = fm.getFoldForLine(i);
			boolean isFoldCollapsed = possibleFold != null && possibleFold.isCollapsed();

			if (tempRect.intersects(clip)) {
				Element lineElement = root.getElement(i);
				// Paint indicator of collapsed background
				if (isFoldCollapsed) {
					Color c = RSyntaxUtilities.getFoldedIndicatorBackground(host);
					if (c != null) {
						g.setColor(c);
						g.fillRect(x, tempRect.y, host.getWidth(), tempRect.height);
					}
				}

				int startOffset = lineElement.getStartOffset();
				int endOffset = lineElement.getEndOffset()-1; // Why always "-1"?
				View view = getView(i);
				if (selStart==selEnd || startOffset>=selEnd ||
						endOffset<selStart) {
					drawView(painter, g2d, alloc, view, fontHeight,
							tempRect.y + baseline, i);
				}
				else {
					//System.out.println("Drawing line with selection: " + i);
					drawViewWithSelection(painter, g2d, alloc, view, fontHeight,
							tempRect.y + baseline, selStart, selEnd);
				}
			}

			tempRect.y += tempRect.height;

			if (isFoldCollapsed) {
				i += possibleFold.getCollapsedLineCount();
				// Visible indicator of collapsed lines
				Color c = RSyntaxUtilities.getFoldedLineBottomColor(host);
				if (c!=null) {
					g.setColor(c);
					g.drawLine(x,tempRect.y-1, host.getWidth(),tempRect.y-1);
				}
			}

		}

	}


	/**
	 * Gives notification that something was removed from the
	 * document in a location that this view is responsible for.
	 * This is implemented to simply update the children.
	 *
	 * @param changes The change information from the associated document.
	 * @param a the current allocation of the view
	 * @param f the factory to use to rebuild if the view has children
	 * @see View#removeUpdate
	 */
	@Override
	public void removeUpdate(DocumentEvent changes, Shape a, ViewFactory f) {

		updateChildren(changes, a);

		Rectangle alloc = ((a != null) && isAllocationValid()) ?
									getInsideAllocation(a) : null;
		int pos = changes.getOffset();
		View v = getViewAtPosition(pos, alloc);
		if (v != null) {
			v.removeUpdate(changes, alloc, f);
		}

	}


	/**
	 * Makes a <code>Segment</code> point to the text in our
	 * document between the given positions.  Note that the positions MUST be
	 * valid positions in the document.
	 *
	 * @param p0 The first position in the document.
	 * @param p1 The second position in the document.
	 * @param document The document from which you want to get the text.
	 * @param seg The segment in which to load the text.
	 */
	private void setSegment(int p0, int p1, Document document,
							Segment seg) {
		try {
			//System.err.println("... in setSharedSegment, p0/p1==" + p0 + "/" + p1);
			document.getText(p0, p1-p0, seg);
			//System.err.println("... in setSharedSegment: s=='" + s + "'; line/numLines==" + line + "/" + numLines);
		} catch (BadLocationException ble) { // Never happens
			ble.printStackTrace();
		}
	}


	/**
	 * Sets the size of the view.  This should cause layout of the view along
	 * the given axis, if it has any layout duties.
	 *
	 * @param width the width &gt;= 0
	 * @param height the height &gt;= 0
	 */
	@Override
	public void setSize(float width, float height) {
		updateMetrics();
		if ((int) width != getWidth()) {
			// invalidate the view itself since the children's
			// desired widths will be based upon this view's width.
			preferenceChanged(null, true, true);
			setWidthChangePending(true);
		}
		super.setSize(width, height);
		setWidthChangePending(false);
	}


	/**
	 * Overridden to recompute each line's row count, since how lines wrap
	 * depends on the font metrics.
	 */
	@Override
	public void fontMetricsChanged() {
		updateMetrics();
		int count = getViewCount();
		for (int i = 0; i < count; i++) {
			View v = getView(i);
			if (v instanceof WrappedLine) {
				((WrappedLine) v).nlines = 0;
			}
		}
		preferenceChanged(null, true, true);
		getContainer().repaint();
	}


	private void setWidthChangePending(boolean widthChangePending) {
		int count = getViewCount();
		for (int i = 0; i < count; i++) {
			View v = getView(i);
			if (v instanceof WrappedLine) {
				((WrappedLine) v).widthChangePending = widthChangePending;
			}
		}
	}


	/**
	 * Update the child views in response to a
	 * document event.
	 */
	void updateChildren(DocumentEvent e, Shape a) {

		Element elem = getElement();
		DocumentEvent.ElementChange ec = e.getChange(elem);

		// This occurs when syntax highlighting only changes on lines
		// (i.e. beginning a multiline comment).
		if (e.getType()==DocumentEvent.EventType.CHANGE) {
			//System.err.println("Updating the damage due to a CHANGE event...");
			// FIXME:  Make me repaint more intelligently.
			getContainer().repaint();
			//damageLineRange(startLine,endLine, a, host);
		}

		else if (ec != null) {

			// the structure of this element changed.
			Element[] removedElems = ec.getChildrenRemoved();
			Element[] addedElems = ec.getChildrenAdded();
			View[] added = new View[addedElems.length];

			for (int i = 0; i < addedElems.length; i++) {
				added[i] = new WrappedLine(addedElems[i]);
			}
			//System.err.println("Replacing " + removedElems.length +
			// " children with " + addedElems.length);
			replace(ec.getIndex(), removedElems.length, added);

			// should damge a little more intelligently.
			if (a != null) {
				preferenceChanged(null, true, true);
				getContainer().repaint();
			}

		}

		// update font metrics which may be used by the child views
		updateMetrics();

	}


	final void updateMetrics() {
		Component host = getContainer();
		Font f = host.getFont();
		metrics = host.getFontMetrics(f); // Metrics for the default font.
		FontRenderContext frc = metrics.getFontRenderContext();
		float tabWidth = (float) f.getStringBounds("m", frc).getWidth();
		tabSize = getTabSize() * tabWidth;
	}


	@Override
	public int viewToModel(float x, float y, Shape a, Position.Bias[] bias) {

		int offs = -1;

		if (! isAllocationValid()) {
			Rectangle alloc = a.getBounds();
			setSize(alloc.width, alloc.height);
		}

		// Get the child view for the line at (x,y), and ask it for the
		// specific offset.
		Rectangle alloc = getInsideAllocation(a);
		View v = getViewAtPoint((int) x, (int) y, alloc);
		if (v != null) {
			offs = v.viewToModel(x, y, alloc, bias);

            // Code folding may have hidden the last line.  If so, return the last
            // visible offset instead of the last offset.
            if (host.isCodeFoldingEnabled() && v == getView(getViewCount() - 1) &&
                    offs == v.getEndOffset() - 1) {
                offs = host.getLastVisibleOffset();
            }
        }
		return offs;

	}


	@Override
	public int yForLine(Rectangle alloc, int line) throws BadLocationException {
		return yForLineContaining(alloc,
				getElement().getElement(line).getStartOffset());
		//return alloc.y + getOffset(Y_AXIS, line);
	}


	@Override
	public int yForLineContaining(Rectangle alloc, int offs)
								throws BadLocationException {
		if (isAllocationValid()) {
			// TODO: make cached Y_AXIS offsets valid even with folding enabled
			// to speed this back up!
			Rectangle r = (Rectangle)modelToView(offs, alloc, Bias.Forward);
			if (r!=null) {
				if (host.isCodeFoldingEnabled()) {
					int line = host.getLineOfOffset(offs);
					FoldManager fm = host.getFoldManager();
					if (fm.isLineHidden(line)) {
						return -1;
					}
				}
				return r.y;
			}
		}
		return -1;
	}


	/**
	 * Simple view of a line that wraps if it doesn't
	 * fit within the horizontal space allocated.
	 * This class tries to be lightweight by carrying little
	 * state of its own and sharing the state of the outer class
	 * with its siblings.
	 */
	class WrappedLine extends View {

		private int nlines;
		private boolean widthChangePending;

		WrappedLine(Element elem) {
			super(elem);
		}

		/**
		 * Calculate the number of lines that will be rendered
		 * by logical line when it is wrapped.
		 */
		final int calculateLineCount() {

			int nlines = 0;
			int startOffset = getStartOffset();
			int p1 = getEndOffset();

			// Most lines in most documents are short enough that they
			// obviously fit; skip tokenizing and measuring them.
			if (fitsOnOneRow(startOffset, p1 - 1)) {
				return 1;
			}

			// Get the token list for this line so we don't have to keep
			// recomputing it if this logical line spans multiple physical
			// lines.
			RSyntaxDocument doc = (RSyntaxDocument)getDocument();
			Element map = doc.getDefaultRootElement();
			int line = map.getElementIndex(startOffset);
			Token tokenList = doc.getTokenListForLine(line);

			// Each row starts at the left edge, as when painting
			float x0 = tabBase;

			for (int p0=startOffset; p0<p1;) {
				nlines += 1;
				tokenList = TokenUtils.getSubTokenList(tokenList, p0, lineCountTempToken);
				int p = calculateBreakPosition(p0, tokenList, x0);

				//System.err.println("... ... ... break position p==" + p);
				// This is the fix of #4410243 - width is too small and
				// break position is calculated incorrectly
				p0 = (p == p0) ? ++p : p;
				//System.err.println("... ... ... new p0==" + p0);
			}
			return nlines;
		}

		/**
		 * Returns the rows of this line, as {@link #modelToView(int, Shape,
		 * Position.Bias)} maps offsets to them.  Each row is the range of
		 * offsets {@code [first, last]}, inclusive, that it maps to that row.
		 * Rows that no offset maps to aren't included.
		 *
		 * @param allocX The x-coordinate of this line's allocation.
		 * @return The rows.
		 */
		List<int[]> getRows(float allocX) {

			// This must break rows exactly as modelToView() does
			List<int[]> rows = new ArrayList<>();
			int p0 = getStartOffset();
			int p1 = getEndOffset();
			RSyntaxDocument doc = (RSyntaxDocument)getDocument();
			Element map = doc.getDefaultRootElement();
			Token tokenList = doc.getTokenListForLine(map.getElementIndex(p0));

			while (p0 < p1) {
				tokenList = TokenUtils.getSubTokenList(tokenList, p0, lineCountTempToken);
				int p = calculateBreakPosition(p0, tokenList, allocX);
				if (p == p1 - 1) {
					// modelToView() maps the newline to the end of this row
					rows.add(new int[] { p0, p1 - 1 });
					break;
				}
				if (p > p0) {
					rows.add(new int[] { p0, Math.min(p, p1) - 1 });
				}
				p0 = (p == p0) ? p1 : p;
			}

			return rows;
		}

		/**
		 * Determines the preferred span for this view along an
		 * axis.
		 *
		 * @param axis may be either X_AXIS or Y_AXIS
		 * @return   the span the view would like to be rendered into.
		 *           Typically, the view is told to render into the span
		 *           that is returned, although there is no guarantee.
		 *           The parent may choose to resize or break the view.
		 * @see View#getPreferredSpan
		 */
		@Override
		public float getPreferredSpan(int axis) {
			switch (axis) {
				case View.X_AXIS:
					float width = getWidth();
					if (width == Integer.MAX_VALUE) {
						// We have been initially set to MAX_VALUE, but we don't
						// want this as our preferred.
						return 100f;
					}
					return width;
				case View.Y_AXIS:
					if (nlines == 0 || widthChangePending) {
						nlines = calculateLineCount();
						widthChangePending = false;
					}
					return nlines * ((RSyntaxTextArea)getContainer()).getLineHeight();
				default:
					throw new IllegalArgumentException("Invalid axis: " + axis);
			}
		}

		/**
		 * Renders using the given rendering surface and area on that
		 * surface.  The view may need to do layout and create child
		 * views to enable itself to render into the given allocation.
		 *
		 * @param g the rendering surface to use
		 * @param a the allocated region to render into
		 * @see View#paint
		 */
		@Override
		public void paint(Graphics g, Shape a) {
			// This is done by drawView() above.
		}

		/**
		 * Provides a mapping from the document model coordinate space
		 * to the coordinate space of the view mapped to it.
		 *
		 * @param pos the position to convert
		 * @param a the allocated region to render into
		 * @return the bounding box of the given position is returned
		 * @exception BadLocationException  if the given position does not
		 *            represent a valid location in the associated document.
		 */
		@Override
		public Shape modelToView(int pos, Shape a, Position.Bias b)
										throws BadLocationException {

			//System.err.println("--- begin modelToView ---");
			Rectangle2D alloc = a.getBounds2D();
			RSyntaxTextArea textArea = (RSyntaxTextArea)getContainer();
			SwingUtils.setHeight(alloc, textArea.getLineHeight());//metrics.getHeight();
			SwingUtils.setWidth(alloc, 1.0f);
			int p0 = getStartOffset();
			int p1 = getEndOffset();
			int testP = (b == Position.Bias.Forward) ? pos :
											Math.max(p0, pos - 1);

			// Get the token list for this line so we don't have to keep
			// recomputing it if this logical line spans multiple physical
			// lines.
			RSyntaxDocument doc = (RSyntaxDocument)getDocument();
			Element map = doc.getDefaultRootElement();
			int line = map.getElementIndex(p0);
			Token tokenList = doc.getTokenListForLine(line);
			float x0 = (float) alloc.getX(); // Each row starts here

			while (p0 < p1) {
				tokenList = TokenUtils.getSubTokenList(tokenList, p0, lineCountTempToken);
				int p = calculateBreakPosition(p0, tokenList, x0);
				if ((pos >= p0) && (testP<p)) {//pos < p)) {
					// it's in this line
					alloc = RSyntaxUtilities.getLineWidthUpTo(
									textArea, s, p0, pos,
									WrappedSyntaxView.this,
									alloc, (float) alloc.getX());
					//System.err.println("--- end modelToView ---");
					return alloc;
				}
				//if (p == p1 && pos == p1) {
				if (p==p1-1 && pos==p1-1) {
					// Wants end.
					if (pos > p0) {
						alloc = RSyntaxUtilities.getLineWidthUpTo(
									textArea, s, p0, pos,
									WrappedSyntaxView.this,
									alloc, (float) alloc.getX());
					}
					//System.err.println("--- end modelToView ---");
					return alloc;
				}

				p0 = (p == p0) ? p1 : p;
				//System.err.println("... ... Incrementing y");
				SwingUtils.setY(alloc, alloc.getY() + alloc.getHeight());

			}

			throw new BadLocationException(null, pos);

		}

		/**
		 * Provides a mapping from the view coordinate space to the logical
		 * coordinate space of the model.
		 *
		 * @param fx the X coordinate
		 * @param fy the Y coordinate
		 * @param a the allocated region to render into
		 * @return the location within the model that best represents the
		 *         given point in the view
		 * @see View#viewToModel
		 */
		@Override
		public int viewToModel(float fx, float fy, Shape a, Position.Bias[] bias) {

			// PENDING(prinz) implement bias properly
			bias[0] = Position.Bias.Forward;

			Rectangle alloc = (Rectangle) a;
			RSyntaxDocument doc = (RSyntaxDocument)getDocument();
			int x = (int) fx;
			int y = (int) fy;
			if (y < alloc.y) {
				// above the area covered by this icon, so the the position
				// is assumed to be the start of the coverage for this view.
				return getStartOffset();
			}
			else if (y > alloc.y + alloc.height) {
				// below the area covered by this icon, so the the position
				// is assumed to be the end of the coverage for this view.
				return getEndOffset() - 1;
			}
			else {

				// positioned within the coverage of this view vertically,
				// so we figure out which line the point corresponds to.
				// if the line is greater than the number of lines
				// contained, then simply use the last line as it represents
				// the last possible place we can position to.

				RSyntaxTextArea textArea = (RSyntaxTextArea)getContainer();
				alloc.height = textArea.getLineHeight();
				int p1 = getEndOffset();

				// Get the token list for this line so we don't have to keep
				// recomputing it if this logical line spans multiple
				// physical lines.
				Element map = doc.getDefaultRootElement();
				int p0 = getStartOffset();
				int line = map.getElementIndex(p0);
				Token tlist = doc.getTokenListForLine(line);

				// Look at each physical line-chunk of this logical line.
				while (p0<p1) {

					// We can always use alloc.x since we always break
					// lines so they start at the beginning of a physical
					// line.
					tlist = TokenUtils.getSubTokenList(tlist, p0, lineCountTempToken);
					int p = calculateBreakPosition(p0, tlist, alloc.x);

					// If desired view position is in this physical chunk.
					if ((y>=alloc.y) && (y<(alloc.y+alloc.height))) {

						// Point is to the left of the line
						if (x < alloc.x) {
							return p0;
						}

						// Point is to the right of the line
						else if (x > alloc.x + alloc.width) {
							return p - 1;
						}

						// Point is in this physical line!
						else if (tlist != null) {

							// Start at alloc.x since this chunk starts
							// at the beginning of a physical line.
							int n = tlist.getListOffset(textArea,
										WrappedSyntaxView.this,
										alloc.x, x);

							// NOTE:  We needed to add the max() with
							// p0 as getTokenListForLine returns -1
							// for empty lines (just a null token).
							// How did this work before?
							// FIXME:  Have null tokens have their
							// offset but a -1 length.
							return Math.max(Math.min(n, p - 1), p0);

						}  // End of else.

					} // End of if ((y>=alloc.y) && ...

					p0 = (p == p0) ? p1 : p;
					alloc.y += alloc.height;

				} // End of while (p0<p1).

				return getEndOffset() - 1;

			} // End of else.

		}

		private void handleDocumentEvent(DocumentEvent e, Shape a,
											ViewFactory f) {
			int n = calculateLineCount();
			if (this.nlines != n) {
				this.nlines = n;
				WrappedSyntaxView.this.preferenceChanged(this, false, true);
				// have to repaint any views after the receiver.
				RSyntaxTextArea textArea = (RSyntaxTextArea)getContainer();
				textArea.repaint();
				// Must also revalidate container so gutter components, such
				// as line numbers, get updated for this line's new height
				Gutter gutter = RSyntaxUtilities.getGutter(textArea);
				if (gutter!=null) {
					gutter.revalidate();
					gutter.repaint();
				}
			}
			else if (a != null) {
				Component c = getContainer();
				Rectangle alloc = (Rectangle) a;
				c.repaint(alloc.x, alloc.y, alloc.width, alloc.height);
			}
		}

		@Override
		public void insertUpdate(DocumentEvent e, Shape a, ViewFactory f) {
			handleDocumentEvent(e, a, f);
		}

		@Override
		public void removeUpdate(DocumentEvent e, Shape a, ViewFactory f) {
			handleDocumentEvent(e, a, f);
		}

	}


}
