/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import javax.swing.event.*;
import javax.swing.text.*;

import org.fife.ui.rsyntaxtextarea.folding.Fold;
import org.fife.ui.rsyntaxtextarea.folding.FoldManager;
import org.fife.util.SwingUtils;


/**
 * The <code>javax.swing.text.View</code> object used by {@link RSyntaxTextArea}
 * when word wrap is disabled.  It implements syntax highlighting for
 * programming languages using the colors and font styles specified by the
 * <code>RSyntaxTextArea</code>.<p>
 *
 * You don't really have to do anything to use this class, as
 * {@link RSyntaxTextAreaUI} automatically sets the text area's view to be
 * an instance of this class if word wrap is disabled.<p>
 *
 * The tokens that specify how to paint the syntax-highlighted text are gleaned
 * from the text area's {@link RSyntaxDocument}.
 *
 * @author Robert Futrell
 * @version 0.3
 */
public class SyntaxView extends View implements TabExpander,
											TokenOrientedView, RSTAView {

	/**
	 * The default font used by the text area.  If this changes we need to
	 * recalculate the longest line.
	 */
	private Font font;

	/**
	 * Font metrics for the current font.
	 */
	private FontMetrics metrics;

	/**
	 * The current longest line.  This is used to calculate the preferred width
	 * of the view.  Since the calculation is potentially expensive, we try to
	 * avoid it by stashing which line is currently the longest.
	 */
	private Element longLine;
	private float longLineWidth;

	private float tabSize;
	private float tabBase;

	/**
	 * Cached for each paint() call so each drawLine() call has access to it.
	 */
	private RSyntaxTextArea host;

	/**
	 * Cached values to speed up the painting a tad.
	 */
	private int lineHeight;
	private int ascent;
	private float clipStart;
	private float clipEnd;

	/**
	 * Temporary token used when we need to "modify" tokens for rendering
	 * purposes.  Since tokens returned from RSyntaxDocuments are treated as
	 * immutable, we use this temporary token to do that work.
	 */
	private TokenImpl tempToken;


	/**
	 * Constructs a new <code>SyntaxView</code> wrapped around an element.
	 *
	 * @param elem The element representing the text to display.
	 */
	public SyntaxView(Element elem) {
		super(elem);
		tempToken = new TokenImpl();
	}


	/**
	 * Iterate over the lines represented by the child elements
	 * of the element this view represents, looking for the line
	 * that is the longest.  The <em>longLine</em> variable is updated to
	 * represent the longest line contained.  The <em>font</em> variable
	 * is updated to indicate the font used to calculate the
	 * longest line.
	 */
	private void calculateLongestLine() {
		Component c = getContainer();
		font = c.getFont();
		metrics = c.getFontMetrics(font);
		tabSize = (float) getTabSize() * SwingUtils.charWidth(metrics, ' ');
		possiblyUpdateLongLines(0, getElement().getElementCount());
	}


	/**
	 * Gives notification from the document that attributes were changed
	 * in a location that this view is responsible for.
	 *
	 * @param changes the change information from the associated document
	 * @param a the current allocation of the view
	 * @param f the factory to use to rebuild if the view has children
	 * @see View#changedUpdate
	 */
	@Override
	public void changedUpdate(DocumentEvent changes, Shape a, ViewFactory f) {
		updateDamage(changes, a, f);
	}


	/**
	 * Repaint the given line range.
	 *
	 * @param line0 The starting line number to repaint.  This must
	 *        be a valid line number in the model.
	 * @param line1 The ending line number to repaint.  This must
	 *        be a valid line number in the model.
	 * @param a The region allocated for the view to render into.
	 * @param host The component hosting the view (used to call repaint).
	 */
	protected void damageLineRange(int line0, int line1, Shape a,
												Component host) {
		if (a != null) {
			Rectangle2D area0 = lineToRect(a, line0);
			Rectangle2D area1 = lineToRect(a, line1);
			if ((area0 != null) && (area1 != null)) {
				Rectangle2D dmg = new Rectangle2D.Float();
				Rectangle2D.union(area0, area1, dmg); // damage.
				host.repaint((int) dmg.getX(), (int) dmg.getY(), (int) dmg.getWidth(), (int) dmg.getHeight());
			}
			else {
				host.repaint();
			}
		}
	}


	/**
	 * Renders the EOL marker for this view.
	 *
	 * @param textArea The text area being rendered.
	 * @param g The graphics context.
	 * @param x The x-coordinate at which to render.
	 * @param y The y-coordinate at which to render.
	 */
	static void drawEOLMarker(RSyntaxTextArea textArea, Graphics2D g, float x, float y) {
		g.setColor(textArea.getForegroundForTokenType(TokenTypes.WHITESPACE));
		g.setFont(textArea.getFontForTokenType(TokenTypes.WHITESPACE));
		g.drawString(textArea.getEOLMarker(), x, y);
	}


	/**
	 * Draws the passed-in text using syntax highlighting for the current
	 * language.  It is assumed that the entire line is either not in a
	 * selected region, or painting with a selection-foreground color is turned
	 * off.  Token backgrounds are not painted; see
	 * {@link #paintTokenBackgrounds}.
	 *
	 * @param painter The painter to render the tokens.
	 * @param token The list of tokens to draw.
	 * @param g The graphics context in which to draw.
	 * @param x The x-coordinate at which to draw.
	 * @param y The y-coordinate at which to draw.
	 * @return The x-coordinate representing the end of the painted text.
	 */
	private float drawLine(TokenPainter painter, Token token, Graphics2D g,
			float x, float y) {

		float nextX = x;	// The x-value at the end of our text.

		while (token!=null && token.isPaintable() && nextX<clipEnd) {
			nextX = painter.paint(token, g, nextX,y, host, this, clipStart,
					false);
			token = token.getNextToken();
		}

		if (host.getEOLMarkersVisible()) {
			drawEOLMarker(host, g, nextX, y);
		}

		// Return the x-coordinate at the end of the painted text.
		return nextX;
	}


	/**
	 * Draws the passed-in text using syntax highlighting for the current
	 * language.  Tokens are checked for being in a selected region, and are
	 * rendered appropriately if they are.
	 *
	 * @param painter The painter to render the tokens.
	 * @param token The list of tokens to draw.
	 * @param g The graphics context in which to draw.
	 * @param x The x-coordinate at which to draw.
	 * @param y The y-coordinate at which to draw.
	 * @param selStart The start of the selection.
	 * @param selEnd The end of the selection.
	 * @return The x-coordinate representing the end of the painted text.
	 */
	private float drawLineWithSelection(TokenPainter painter, Token token,
			Graphics2D g, float x, float y, int selStart, int selEnd) {

		while (token!=null && token.isPaintable() && x<clipEnd) {
			x = drawTokenWithSelection(painter, token, g, x, y, selStart, selEnd, host, this,
				clipStart, false);
			token = token.getNextToken();
		}

		if (host.getEOLMarkersVisible()) {
			drawEOLMarker(host, g, x, y);
		}

		// Return the x-coordinate at the end of the painted text.
		return x;
	}


	/**
	 * Renders a token with some amount of it selected.
	 *
	 * @param painter The painter to render the tokens.
	 * @param token The list of tokens to draw.
	 * @param g The graphics context in which to draw.
	 * @param x The x-coordinate at which to draw.
	 * @param y The y-coordinate at which to draw.
	 * @param selStart The start of the selection.
	 * @param selEnd The end of the selection.
	 * @param host The parent text area.
	 * @param e The tab expander.
	 * @param clipStart Whether to start clipping, or {@code 0} to clip nothing.
	 * @return The x-coordinate representing the end of the painted text.
	 * @deprecated This is no longer used by text areas.  It will be removed
	 *             in 5.0 with no replacement.
	 */
	@Deprecated(since = "4.2.0")
	public static float drawTokenWithSelection(TokenPainter painter, Token token,
				Graphics2D g, float x, float y, int selStart, int selEnd,
				RSyntaxTextArea host, TabExpander e, float clipStart) {
		return drawTokenWithSelection(painter, token, g, x, y, selStart, selEnd,
			host, e, clipStart, true);
	}


	/**
	 * Renders a token with some amount of it selected.
	 *
	 * @param painter The painter to render the tokens.
	 * @param token The list of tokens to draw.
	 * @param g The graphics context in which to draw.
	 * @param x The x-coordinate at which to draw.
	 * @param y The y-coordinate at which to draw.
	 * @param selStart The start of the selection.
	 * @param selEnd The end of the selection.
	 * @param host The parent text area.
	 * @param e The tab expander.
	 * @param clipStart Whether to start clipping, or {@code 0} to clip nothing.
	 * @param paintBG Whether to paint the background of the unselected part of
	 *        the token.
	 * @return The x-coordinate representing the end of the painted text.
	 */
	@SuppressWarnings("checkstyle:ParameterNumber")
	static float drawTokenWithSelection(TokenPainter painter, Token token,
				Graphics2D g, float x, float y, int selStart, int selEnd,
				RSyntaxTextArea host, TabExpander e, float clipStart,
				boolean paintBG) {

		boolean useSTC = host.getUseSelectedTextColor();

		// The token might be before or after the entire selection
		if (selEnd <= token.getOffset() || selStart >= token.getEndOffset()) {
			x = painter.paint(token, g, x,y, host, e, clipStart, paintBG);
		}

		// If any part of a token is selected, we'll paint the entire thing multiple
		// times, but with different clip regions. This is the only way to properly
		// render partially-selected ligatures with e.g. our "system selection"
		// (special selected text color).

		// If the start of the token is selected
		else if (selStart <= token.getOffset()) {

			// And the end of the selection is somewhere in the token
			if (token.containsPosition(selEnd)) {
				Rectangle origClip = g.getClipBounds();

				// Render all selected chars
				int selectedCharCount = Math.min(token.length(), selEnd - token.getOffset());
				float selEndX = painter.nextX(token, selectedCharCount, x, host, e);
				g.setClip((int)x, origClip.y, (int)(selEndX - x), origClip.height);
				painter.paintSelected(token, g, x, y, host, e, clipStart, useSTC);

				// Render any chars not selected
				g.setClip((int)selEndX, origClip.y, origClip.width - (int)(selEndX - origClip.x), origClip.height);
				x = painter.paint(token, g, x, y, host, e, clipStart, paintBG);

				g.setClip(origClip);
			}

			// Otherwise, the entire token is selected
			else {
				x = painter.paintSelected(token, g, x, y, host, e,
					clipStart, useSTC);
			}
		}

		// The selection starts somewhere in this token
		else {

			float tokenX = x;
			Rectangle origClip = g.getClipBounds();

			// Render all unselected chars
			int unselectedCharCount = Math.min(token.length(), selStart - token.getOffset());
			float selStartX = painter.nextX(token, unselectedCharCount, tokenX, host, e);
			g.setClip((int)tokenX, origClip.y, (int)(selStartX - tokenX), origClip.height);
			painter.paint(token, g, tokenX, y, host, e, clipStart, paintBG);

			// Render any chars selected
			int selectedCharCount = Math.min(token.getEndOffset(), selEnd) - token.getOffset() - unselectedCharCount;
			float selEndX = painter.nextX(token, selectedCharCount + unselectedCharCount, tokenX, host, e);
			g.setClip((int)selStartX, origClip.y, (int)(selEndX - selStartX), origClip.height);
			painter.paintSelected(token, g, tokenX, y, host, e, clipStart, useSTC);
			x = selEndX;

			// Render any trailing chars unselected
			if (token.getEndOffset() > selEnd) {
				g.setClip((int)x, origClip.y, origClip.width - (int)(x - origClip.x), origClip.height);
				x = painter.paint(token, g, tokenX, y, host, e, clipStart, paintBG);
			}

			g.setClip(origClip);
		}

		return x;
	}


	@Override
	public void fontMetricsChanged() {
		calculateLongestLine();
	}


	/**
	 * Paints the backgrounds of a line's (or wrapped row's) tokens.  This is
	 * done before painting highlights such as marked occurrences, since token
	 * backgrounds are usually opaque and would hide them.  The tokens' text
	 * should then be painted without backgrounds.
	 *
	 * @param painter The painter used to render the tokens.
	 * @param token The first token to paint.
	 * @param end The offset at which to stop, exclusive.
	 * @param g The graphics context in which to paint.
	 * @param x The x-coordinate of the first token.
	 * @param y The baseline of the tokens.
	 * @param host The parent text area.
	 * @param e The tab expander.
	 * @param clipStart The left edge of the area to paint.
	 * @param clipEnd The right edge of the area to paint.
	 */
	static void paintTokenBackgrounds(TokenPainter painter, Token token, int end,
			Graphics2D g, float x, float y, RSyntaxTextArea host, TabExpander e,
			float clipStart, float clipEnd) {

		DefaultTokenPainter bgPainter = null;

		// Tokens are only measured once one with a background is found, since
		// most lines don't have any
		Token unmeasured = token;

		while (token!=null && token.isPaintable() && token.getOffset()<end) {

			Color bg = host.getBackgroundForToken(token);
			if (bg!=null) {

				while (unmeasured!=token) {
					x += unmeasured.getWidth(host, e, x);
					unmeasured = unmeasured.getNextToken();
				}
				if (x>=clipEnd) {
					return;
				}

				// The last token in a wrapped row may continue on the next row
				int charCount = Math.min(token.length(), end - token.getOffset());
				float width = token.getWidthUpTo(charCount, host, e, x);

				if (x+width>=clipStart) {
					if (bgPainter==null) {
						bgPainter = painter instanceof DefaultTokenPainter ?
							(DefaultTokenPainter)painter : new DefaultTokenPainter();
					}
					FontMetrics fm = host.getFontMetricsForTokenType(token.getType());
					bgPainter.paintBackground(x, y, width, fm.getHeight(), g,
						fm.getAscent(), host, bg);

					// The matched bracket was painted before this background
					Rectangle match = host.getMatchRectangle();
					if (token.length()==1 && match!=null && match.x==x) {
						((RSyntaxTextAreaUI)host.getUI()).paintMatchedBracketImpl(
							g, host, match);
					}
				}

				x += width;
				unmeasured = token.getNextToken();
			}

			token = token.getNextToken();
		}
	}


	/**
	 * Returns the width of the EOL marker when it is rendered.
	 *
	 * @param textArea The text area being rendered.
	 * @return The width of the EOL marker.
	 */
	private float getEOLMarkerWidth(RSyntaxTextArea textArea) {
		return metrics.stringWidth(textArea.getEOLMarker());
	}


	/**
	 * Returns the width of the longest line.  This is package-private for
	 * unit tests.
	 *
	 * @return The width of the longest line.
	 */
	float getLongLineWidth() {
		return longLineWidth;
	}


	/**
	 * Calculates the width of the line represented by the given element.
	 *
	 * @param lineNumber The line number of the specified line in the document.
	 * @return The width of the line.
	 */
	private float getLineWidth(int lineNumber) {
		Token tokenList = ((RSyntaxDocument)getDocument()).
									getTokenListForLine(lineNumber);
		return RSyntaxUtilities.getTokenListWidth(tokenList,
								(RSyntaxTextArea)getContainer(),
								this);
	}


	/**
	 * Provides a way to determine the next visually represented model
	 * location that one might place a caret.  Some views may not be visible,
	 * they might not be in the same order found in the model, or they just
	 * might not allow access to some locations in the model.
	 *
	 * @param pos the position to convert &gt;= 0
	 * @param a the allocated region to render into
	 * @param direction the direction from the current position that can
	 *        be thought of as the arrow keys typically found on a keyboard.
	 *        This may be {@code SwingConstants.WEST}, {@code SwingConstants.EAST},
	 *        {@code SwingConstants.NORTH}, or {@code SwingConstants.SOUTH}.
	 * @return the location within the model that best represents the next
	 *         location visual position.
	 * @exception BadLocationException If the offset specified is invalid.
	 * @exception IllegalArgumentException for an invalid direction
	 */
	@Override
	public int getNextVisualPositionFrom(int pos, Position.Bias b, Shape a,
							int direction, Position.Bias[] biasRet)
							throws BadLocationException {
		return RSyntaxUtilities.getNextVisualPositionFrom(pos, b, a,
										direction, biasRet, this);
	}


	/**
	 * Determines the preferred span for this view along an
	 * axis.
	 *
	 * @param axis may be either View.X_AXIS or View.Y_AXIS
	 * @return   the span the view would like to be rendered into &gt;= 0.
	 *           Typically, the view is told to render into the span
	 *           that is returned, although there is no guarantee.
	 *           The parent may choose to resize or break the view.
	 * @exception IllegalArgumentException for an invalid axis
	 */
	@Override
	public float getPreferredSpan(int axis) {
		updateMetrics();
		switch (axis) {
			case View.X_AXIS:
				float span = longLineWidth + getRhsCorrection(); // fudge factor
				if (host.getEOLMarkersVisible()) {
					span += getEOLMarkerWidth(host);
				}
				return span;
			case View.Y_AXIS:
				// We update lineHeight here as when this method is first
				// called, lineHeight isn't initialized.  If we don't do it
				// here, we get no vertical scrollbar (as lineHeight==0).
				lineHeight = host!=null ? host.getLineHeight() : lineHeight;
				// return getElement().getElementCount() * lineHeight;
				int visibleLineCount = getElement().getElementCount();
				if (host.isCodeFoldingEnabled()) {
					visibleLineCount -= host.getFoldManager().getHiddenLineCount();
				}
				return visibleLineCount * (float) lineHeight;
			default:
				throw new IllegalArgumentException("Invalid axis: " + axis);
		}
	}


	/**
	 * Workaround for JTextComponents allowing the caret to be rendered
	 * entirely off-screen if the entire "previous" character fit entirely.
	 *
	 * @return The amount of space to add to the x-axis preferred span.
	 */
	private int getRhsCorrection() {
		int rhsCorrection = 10;
		if (host!=null) {
			rhsCorrection = host.getRightHandSideCorrection();
		}
		return rhsCorrection;
	}


	/**
	 * Returns the tab size set for the document, defaulting to 5.
	 *
	 * @return The tab size.
	 */
	private int getTabSize() {
		Integer i = (Integer)getDocument().getProperty(
									PlainDocument.tabSizeAttribute);
		int size = (i != null) ? i : 5;
		return size;
	}


	/**
	 * Returns a token list for the <i>physical</i> line above the physical
	 * line containing the specified offset into the document.  Note that for
	 * this plain (non-wrapped) view, this is simply the token list for the
	 * logical line above the line containing <code>offset</code>, since lines
	 * are not wrapped.
	 *
	 * @param offset The offset in question.
	 * @return A token list for the physical (and in this view, logical) line
	 *         before this one.  If <code>offset</code> is in the first line in
	 *         the document, <code>null</code> is returned.
	 */
	@Override
	public Token getTokenListForPhysicalLineAbove(int offset) {
		RSyntaxDocument document = (RSyntaxDocument)getDocument();
		Element map = document.getDefaultRootElement();
		int line = host.getFoldManager().getVisibleLineAbove(map.getElementIndex(offset));
		return line >= 0 ? document.getTokenListForLine(line) : null;
	}


	/**
	 * Returns a token list for the <i>physical</i> line below the physical
	 * line containing the specified offset into the document.  Note that for
	 * this plain (non-wrapped) view, this is simply the token list for the
	 * logical line below the line containing <code>offset</code>, since lines
	 * are not wrapped.
	 *
	 * @param offset The offset in question.
	 * @return A token list for the physical (and in this view, logical) line
	 *         after this one.  If <code>offset</code> is in the last physical
	 *         line in the document, <code>null</code> is returned.
	 */
	@Override
	public Token getTokenListForPhysicalLineBelow(int offset) {
		RSyntaxDocument document = (RSyntaxDocument)getDocument();
		Element map = document.getDefaultRootElement();
		int line = host.getFoldManager().getVisibleLineBelow(map.getElementIndex(offset));
		return line >= 0 ? document.getTokenListForLine(line) : null;
	}


	/**
	 * Gives notification that something was inserted into the document
	 * in a location that this view is responsible for.
	 *
	 * @param changes The change information from the associated document.
	 * @param a The current allocation of the view.
	 * @param f The factory to use to rebuild if the view has children.
	 */
	@Override
	public void insertUpdate(DocumentEvent changes, Shape a, ViewFactory f) {
		updateDamage(changes, a, f);
	}


	/**
	 * Determine the rectangle that represents the given line.
	 *
	 * @param a The region allocated for the view to render into
	 * @param line The line number to find the region of.  This must
	 *        be a valid line number in the model.
	 */
	protected Rectangle2D lineToRect(Shape a, int line) {
		Rectangle2D r = null;
		updateMetrics();
		if (metrics != null) {
			Rectangle2D alloc = a.getBounds2D();
			// NOTE:  lineHeight is not initially set here, leading to the
			// current line not being highlighted when a document is first
			// opened.  So, we set it here just in case.
			lineHeight = host!=null ? host.getLineHeight() : lineHeight;
			if (host != null && host.isCodeFoldingEnabled()) {
				FoldManager fm = host.getFoldManager();
				int hiddenCount = fm.getHiddenLineCountAbove(line);
				line -= hiddenCount;
			}
			r = new Rectangle2D.Float((float) alloc.getX(), (float) (alloc.getY() + line*lineHeight),
				(float) alloc.getWidth(), lineHeight);
		}
		return r;
	}


	/**
	 * Returns the bounding box for an offset in the document.
	 *
	 * @param pos the position to convert &gt;= 0
	 * @param a the allocated region to render into
	 * @return the bounding box of the given position
	 * @throws BadLocationException  if the given position does not
	 *         represent a valid location in the associated document
	 * @see View#modelToView
	 */
	@Override
	public Shape modelToView(int pos, Shape a, Position.Bias b)
										throws BadLocationException {

		// line coordinates
		Element map = getElement();
		RSyntaxDocument doc = (RSyntaxDocument)getDocument();
		int lineIndex = map.getElementIndex(pos);
		Token tokenList = doc.getTokenListForLine(lineIndex);
		Rectangle2D lineArea = lineToRect(a, lineIndex);
		tabBase = (float) lineArea.getX();

		return tokenList.listOffsetToView(
						(RSyntaxTextArea)getContainer(), this, pos,
						tabBase, lineArea);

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
		Rectangle r0 = s0 instanceof Rectangle ? (Rectangle)s0 : s0.getBounds();
		Rectangle r1 = s1 instanceof Rectangle ? (Rectangle)s1 : s1.getBounds();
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
		if (tabSize < 1f) {
			return x;
		}
		int tabCount = (int) ((x - tabBase) / tabSize);
		float offset = 1f;   // prevent next tab from occurring on the same pixel as the preceding character ends
		return offset + tabBase + ((tabCount + 1f) * tabSize);
	}


	/**
	 * Actually paints the text area.  Only lines that have been damaged are
	 * repainted.
	 *
	 * @param g The graphics context with which to paint.
	 * @param a The allocated region in which to render.
	 */
	@Override
	public void paint(Graphics g, Shape a) {
		Graphics2D g2d = (Graphics2D) g;

		RSyntaxDocument document = (RSyntaxDocument)getDocument();

		Rectangle alloc = a.getBounds();

		tabBase = alloc.x;
		host = (RSyntaxTextArea)getContainer();

		Rectangle2D clip = g.getClip().getBounds2D();
		// An attempt to speed things up for files with long lines.  Note that
		// this will actually slow things down a bit for the common case of
		// regular-length lines, but it doesn't make a perceivable difference.
		clipStart = (float) clip.getX();
		clipEnd = (float) (clipStart + clip.getWidth());
		lineHeight = host.getLineHeight();
		ascent = host.getMaxAscent();//metrics.getAscent();
		double heightAbove = clip.getY() - alloc.y;
		int linesAbove = (int) Math.max(0, heightAbove / lineHeight);

		// Top and bottom spacing around font if line height > font size
		int verticalSpacing = (lineHeight - host.getActualLineHeight()) / 2;

		FoldManager fm = host.getFoldManager();
		linesAbove += fm.getHiddenLineCountAbove(linesAbove, true);
		Rectangle2D lineArea = lineToRect(a, linesAbove);
		int y = (int) (lineArea.getY() + verticalSpacing + ascent);
		int x = (int) lineArea.getX();
		Element map = getElement();
		int lineCount = map.getElementCount();

		// Whether token styles should always be painted, even in selections
		int selStart = host.getSelectionStart();
		int selEnd = host.getSelectionEnd();

		RSyntaxTextAreaHighlighter h =
					(RSyntaxTextAreaHighlighter)host.getHighlighter();

		Token token;
		//System.err.println("Painting lines: " + linesAbove + " to " + (endLine-1));

		TokenPainter painter = host.getTokenPainter();
		int line = linesAbove;
		int clipBottom = (int)(clip.getY() + clip.getHeight()) + ascent;
		//int count = 0;
		while (y < clipBottom && line < lineCount) {

			Fold fold = fm.getFoldForLine(line);
			boolean isFoldCollapsed = fold != null && fold.isCollapsed();

			// Paint indicator of collapsed background
			if (isFoldCollapsed) {
				Color c = RSyntaxUtilities.getFoldedIndicatorBackground(host);
				if (c != null) {
					g.setColor(c);
					g.fillRect(x, y - ascent, host.getWidth(), lineHeight);
				}
			}

			Element lineElement = map.getElement(line);
			int startOffset = lineElement.getStartOffset();
			//int endOffset = (line==lineCount ? lineElement.getEndOffset()-1 :
			//							lineElement.getEndOffset()-1);
			int endOffset = lineElement.getEndOffset()-1; // Why always "-1"?
			token = document.getTokenListForLine(line);
			boolean inSelection = selStart!=selEnd && startOffset<selEnd &&
				endOffset>=selStart;

			// Paint token backgrounds first, so they don't cover highlights
			if (inSelection || host.getPaintTokenBackgrounds(line, y)) {
				paintTokenBackgrounds(painter, token, endOffset, g2d, x, y,
					host, this, clipStart, clipEnd);
			}

			h.paintLayeredHighlights(g2d, startOffset, endOffset,
								a, host, this);

			// Paint a line of text.
			if (!inSelection) {
				drawLine(painter, token, g2d, x,y);
			}
			else {
				drawLineWithSelection(painter,token,g2d, x,y, selStart, selEnd);
			}

			// Paint parser highlights (typically squiggle-underlines) after
			// text and selection
			h.paintParserHighlights(g2d, startOffset, endOffset,
				a, host, this);

			if (isFoldCollapsed) {

				// Visible indicator of collapsed lines
				Color c = RSyntaxUtilities.getFoldedLineBottomColor(host);
				if (c!=null) {
					g2d.setColor(c);
					int lineY = y - verticalSpacing - ascent + lineHeight - 1;
					g2d.drawLine(x, lineY, host.getWidth(), lineY);
				}

				// Skip to next line to paint, taking extra care for lines with
				// block ends and begins together, e.g. "} else {"
				do {
					int hiddenLineCount = fold.getLineCount();
					if (hiddenLineCount==0) {
						// Fold parser identified a zero-line fold region.
						// This is really a bug, but we'll be graceful here
						// and avoid an infinite loop.
						break;
					}
					line += hiddenLineCount;
					fold = fm.getFoldForLine(line);
				} while (fold!=null && fold.isCollapsed());

			}

			y += lineHeight;
			line++;
			//count++;

		}

		//System.out.println("SyntaxView: lines painted=" + count);

	}


	/**
	 * If the passed-in line is longer than the current longest line, then
	 * the longest line is updated.
	 *
	 * @param line The line to test against the current longest.
	 * @param lineNumber The line number of the passed-in line.
	 * @return <code>true</code> iff the current longest line was updated.
	 */
	private boolean possiblyUpdateLongLine(Element line, int lineNumber) {
		float w = getLineWidth(lineNumber);
		if (w > longLineWidth) {
			longLineWidth = w;
			longLine = line;
			return true;
		}
		return false;
	}


	/**
	 * If any line in a range is longer than the current longest line, then
	 * the longest line is updated.<p>
	 *
	 * Measuring lines is expensive, so this first computes a cheap upper
	 * bound on each line's width, and only measures the lines that could be
	 * wider than the longest line found so far.  The line with the largest
	 * bound is measured first, since it's likely the longest, so that most
	 * other lines can be skipped.
	 *
	 * @param firstLine The first line in the range.
	 * @param count The number of lines in the range.
	 * @return <code>true</code> iff the current longest line was updated.
	 */
	private boolean possiblyUpdateLongLines(int firstLine, int count) {

		Element lines = getElement();
		boolean updated = false;

		// Lines are measured from x == 0, which may be left of tabBase, and
		// nextTabStop() adds an extra pixel per tab.
		TextWidthUpperBound bound = TextWidthUpperBound.create(
			(RSyntaxTextArea)getContainer(), tabSize + 1 + Math.max(0, tabBase));
		if (bound == null || count <= 1) {
			for (int i = firstLine; i < firstLine + count; i++) {
				updated |= possiblyUpdateLongLine(lines.getElement(i), i);
			}
			return updated;
		}

		float[] upperBounds = new float[count];
		int widest = 0;
		Document doc = getDocument();
		Segment seg = new Segment();
		for (int i = 0; i < count; i++) {
			Element line = lines.getElement(firstLine + i);
			int start = line.getStartOffset();
			try {
				doc.getText(start, line.getEndOffset() - 1 - start, seg);
				upperBounds[i] = bound.getUpperBound(seg);
			} catch (BadLocationException ble) { // Never happens
				upperBounds[i] = Float.POSITIVE_INFINITY;
			}
			if (upperBounds[i] > upperBounds[widest]) {
				widest = i;
			}
		}

		updated = possiblyUpdateLongLine(lines.getElement(firstLine + widest),
			firstLine + widest);
		for (int i = 0; i < count; i++) {
			if (i != widest && upperBounds[i] > longLineWidth) {
				updated |= possiblyUpdateLongLine(lines.getElement(firstLine + i),
					firstLine + i);
			}
		}
		return updated;
	}


	/**
	 * Gives notification that something was removed from the document
	 * in a location that this view is responsible for.
	 *
	 * @param changes the change information from the associated document
	 * @param a the current allocation of the view
	 * @param f the factory to use to rebuild if the view has children
	 */
	@Override
	public void removeUpdate(DocumentEvent changes, Shape a, ViewFactory f) {
		updateDamage(changes, a, f);
	}


	@Override
	public void setSize(float width, float height) {
		super.setSize(width, height);
		updateMetrics();
	}


	/**
	 * Repaint the region of change covered by the given document
	 * event.  Damages the line that begins the range to cover
	 * the case when the insert/remove is only on one line.
	 * If lines are added or removed, damages the whole
	 * view.  The longest line is checked to see if it has
	 * changed.
	 */
	protected void updateDamage(DocumentEvent changes, Shape a, ViewFactory f) {
		Component host = getContainer();
		updateMetrics();
		Element elem = getElement();
		DocumentEvent.ElementChange ec = changes.getChange(elem);
		Element[] added = (ec != null) ? ec.getChildrenAdded() : null;
		Element[] removed = (ec != null) ? ec.getChildrenRemoved() : null;
		if (((added != null) && (added.length > 0)) ||
			((removed != null) && (removed.length > 0))) {
			// lines were added or removed...
			if (added != null) {
				int addedAt = ec.getIndex(); // FIXME: Is this correct?????
				possiblyUpdateLongLines(addedAt, added.length);
			}
			if (removed != null) {
				for (Element element : removed) {
					if (element == longLine) {
						longLineWidth = -1; // Must do this!!
						calculateLongestLine();
						break;
					}
				}
			}
			preferenceChanged(null, true, true);
			host.repaint();
		}

		// This occurs when syntax highlighting only changes on lines
		// (i.e. beginning a multiline comment).
		else if (changes.getType()==DocumentEvent.EventType.CHANGE) {
			//System.err.println("Updating the damage due to a CHANGE event...");
			int startLine = changes.getOffset();
			int endLine = changes.getLength();
			damageLineRange(startLine,endLine, a, host);
		}

		else {
			Element map = getElement();
			int line = map.getElementIndex(changes.getOffset());
			damageLineRange(line, line, a, host);
			if (changes.getType() == DocumentEvent.EventType.INSERT) {
				// check to see if the line is longer than current
				// longest line.
				Element e = map.getElement(line);
				if (e == longLine) {
					// We must recalculate the longest line's width here
					// because it has gotten longer.
					longLineWidth = getLineWidth(line);
					preferenceChanged(null, true, false);
				}
				else {
					// If long line gets updated, update the status bars too.
					if (possiblyUpdateLongLine(e, line)) {
						preferenceChanged(null, true, false);
					}
				}
			}
			else if (changes.getType() == DocumentEvent.EventType.REMOVE) {
				if (map.getElement(line) == longLine) {
					// removed from the longest line... recalc
					longLineWidth = -1; // Must do this!
					calculateLongestLine();
					preferenceChanged(null, true, false);
				}
			}
		}
	}


	/**
	 * Checks to see if the font metrics and longest line are up-to-date.
	 */
	private void updateMetrics() {
		host = (RSyntaxTextArea)getContainer();
		Font f = host.getFont();
		if (font != f) {
			// The font changed, we need to recalculate the longest line!
			// This also updates cached font and tab size.
			calculateLongestLine();
		}
	}


	/**
	 * Provides a mapping from the view coordinate space to the logical
	 * coordinate space of the model.
	 *
	 * @param fx the X coordinate &gt;= 0
	 * @param fy the Y coordinate &gt;= 0
	 * @param a the allocated region to render into
	 * @return the location within the model that best represents the
	 *         given point in the view &gt;= 0
	 */
	@Override
	public int viewToModel(float fx, float fy, Shape a, Position.Bias[] bias) {

		bias[0] = Position.Bias.Forward;

		Rectangle alloc = a.getBounds();
		RSyntaxDocument doc = (RSyntaxDocument)getDocument();
		int x = (int) fx;
		int y = (int) fy;

		// If they're asking about a view position above the area covered by
		// this view, then the position is assumed to be the starting position
		// of this view.
		if (y < alloc.y) {
			return getStartOffset();
		}

		// If they're asking about a position below this view, the position
		// is assumed to be the ending position of this view.
		else if (y > alloc.y + alloc.height) {
			return host.getLastVisibleOffset();
		}

		// They're asking about a position within the coverage of this view
		// vertically.  So, we figure out which line the point corresponds to.
		// If the line is greater than the number of lines contained, then
		// simply use the last line as it represents the last possible place
		// we can position to.
		else {

			Element map = doc.getDefaultRootElement();
			lineHeight = host.getLineHeight();
			int lineIndex = (y - alloc.y) / lineHeight;//metrics.getHeight() );
			FoldManager fm = host.getFoldManager();
			//System.out.print("--- " + lineIndex);
			lineIndex += fm.getHiddenLineCountAbove(lineIndex, true);
			//System.out.println(" => " + lineIndex);
			if (lineIndex >= map.getElementCount()) {
				return host.getLastVisibleOffset();
			}

			Element line = map.getElement(lineIndex);

			// If the point is to the left of the line...
			if (x < alloc.x) {
				return line.getStartOffset();
			}
			else if (x > alloc.x + alloc.width) {
				return line.getEndOffset() - 1;
			}
			else {
				// Determine the offset into the text
				int p0 = line.getStartOffset();
				Token tokenList = doc.getTokenListForLine(lineIndex);
				tabBase = alloc.x;
				int offs = tokenList.getListOffset(
									(RSyntaxTextArea)getContainer(),
									this, tabBase, x);
				return offs!=-1 ? offs : p0;
			}

		} // End of else.

	}


	@Override
	public int yForLine(Rectangle alloc, int line) {

		//Rectangle lineArea = lineToRect(alloc, lineIndex);
		updateMetrics();
		if (metrics != null) {
			// NOTE:  lineHeight is not initially set here, leading to the
			// current line not being highlighted when a document is first
			// opened.  So, we set it here just in case.
			lineHeight = host!=null ? host.getLineHeight() : lineHeight;
			if (host != null) {
				FoldManager fm = host.getFoldManager();
				if (!fm.isLineHidden(line)) {
					line -= fm.getHiddenLineCountAbove(line);
					return alloc.y + line * lineHeight;
				}
			}
		}

		return -1;

	}


	@Override
	public int yForLineContaining(Rectangle alloc, int offs)
							throws BadLocationException {
		Element map = getElement();
		int line = map.getElementIndex(offs);
		return yForLine(alloc, line);
	}


}
