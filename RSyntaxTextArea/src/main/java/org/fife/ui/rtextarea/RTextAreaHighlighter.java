/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.Shape;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.TextUI;
import javax.swing.plaf.basic.BasicTextUI.BasicHighlighter;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Highlighter;
import javax.swing.text.JTextComponent;
import javax.swing.text.LayeredHighlighter;
import javax.swing.text.Position;
import javax.swing.text.View;


/**
 * The highlighter implementation used by {@link RTextArea}s.  It knows to
 * always paint "mark all" highlights below selection highlights.<p>
 *
 * Most of this code is copied from javax.swing.text.DefaultHighlighter;
 * unfortunately, we cannot re-use much of it since it is package private.
 *
 * @author Robert Futrell
 * @version 1.0
 */
public class RTextAreaHighlighter extends BasicHighlighter {

	/**
	 * The text component we are the highlighter for.
	 */
	protected RTextArea textArea;

	/**
	 * The "mark all" highlights (to be painted separately from other
	 * highlights).
	 */
	private final List<MarkAllHighlightInfo> markAllHighlights;
	private final MarkAllDocumentListener markAllListener = new MarkAllDocumentListener();

	/**
	 * Constructor.
	 */
	public RTextAreaHighlighter() {
		markAllHighlights = new ArrayList<>();
	}


	/**
	 * Adds a special "marked occurrence" highlight.
	 *
	 * @param start The start offset of the highlight.
	 * @param end The end offset of the highlight.
	 * @param p The highlight painter.
	 * @return A tag to reference the highlight later.
	 * @throws BadLocationException If one of the offsets specified is invalid.
	 * @see #clearMarkAllHighlights()
	 */
	Object addMarkAllHighlight(int start, int end, HighlightPainter p)
			throws BadLocationException {
		Document doc = textArea.getDocument();
		if (start < 0 || end < start || end > doc.getLength()) {
			throw new BadLocationException("Invalid mark all range", start);
		}
		TextUI mapper = textArea.getUI();
		MarkAllHighlightInfo i = new MarkAllHighlightInfo(doc.createPosition(start), end);
		i.setPainter(p);
		markAllHighlights.add(i);
		mapper.damageRange(textArea, start, end);
		return i;
	}


	/**
	 * Removes all "mark all" highlights from the view.
	 *
	 * @see #addMarkAllHighlight(int, int, javax.swing.text.Highlighter.HighlightPainter)
	 */
	void clearMarkAllHighlights() {
		// Don't remove via an iterator; since our List is an ArrayList, this
		// implies tons of System.arrayCopy()s
		for (HighlightInfo info : markAllHighlights) {
			repaintListHighlight(info);
		}
		markAllHighlights.clear();
	}


	@Override
	public void deinstall(JTextComponent c) {
		c.removePropertyChangeListener("document", markAllListener);
		c.getDocument().removeDocumentListener(markAllListener);
		this.textArea = null;
		markAllHighlights.clear();
	}


	/**
	 * Returns the number of "mark all" highlights currently shown in the
	 * editor.
	 *
	 * @return The "mark all" highlight count.
	 */
	public int getMarkAllHighlightCount() {
		return markAllHighlights.size();
	}


	/**
	 * Returns a list of "mark all" highlights in the text area.  If there are
	 * no such highlights, this will be an empty list.
	 *
	 * @return The list of "mark all" highlight ranges.
	 */
	public List<DocumentRange> getMarkAllHighlightRanges() {
		List<DocumentRange> list = new ArrayList<>(
			markAllHighlights.size());
		for (MarkAllHighlightInfo info : markAllHighlights) {
			list.add(new DocumentRange(info.getStartOffset(), info.endOffset));
		}
		return list;
	}

	protected Iterable<? extends Highlight> markAllHighlights() {
		return markAllHighlights;
	}


	@Override
	public void install(JTextComponent c) {
		super.install(c);
		this.textArea = (RTextArea)c;
		c.getDocument().addDocumentListener(markAllListener);
		c.addPropertyChangeListener("document", markAllListener);
	}


	/**
	 * When leaf Views (such as LabelView) are rendering they should
	 * call into this method. If a highlight is in the given region it will
	 * be drawn immediately.
	 *
	 * @param g Graphics used to draw
	 * @param lineStart starting offset of view
	 * @param lineEnd ending offset of view
	 * @param viewBounds Bounds of View
	 * @param editor JTextComponent
	 * @param view View instance being rendered
	 */
	@Override
	public void paintLayeredHighlights(Graphics g, int lineStart, int lineEnd,
						Shape viewBounds, JTextComponent editor, View view) {
		paintListLayered(g, lineStart,lineEnd, viewBounds, editor, view,
				markAllHighlights);
		super.paintLayeredHighlights(g, lineStart, lineEnd, viewBounds, editor,
				view);
	}


	protected void paintListLayered(Graphics g, int lineStart, int lineEnd,
			Shape viewBounds, JTextComponent editor, View view,
			List<? extends HighlightInfo> highlights) {
		for (int i=highlights.size()-1; i>=0; i--) {
			HighlightInfo tag = highlights.get(i);
			if (tag instanceof LayeredHighlightInfo) {
				LayeredHighlightInfo lhi = (LayeredHighlightInfo)tag;
				int highlightStart = lhi.getStartOffset();
				int highlightEnd = lhi.getEndOffset() + 1; // "+1" workaround for Java highlight issues
				if ((lineStart < highlightStart && lineEnd > highlightStart) ||
						(lineStart >= highlightStart && lineStart < highlightEnd)) {
					lhi.paintLayeredHighlights(g, lineStart, lineEnd, viewBounds,
									editor, view);
				}
			}
		}
	}


	protected void repaintListHighlight(HighlightInfo info) {
		// Note: We're relying on implementation here, not interface.  Yuck...
		if (info instanceof LayeredHighlightInfoImpl) {
			LayeredHighlightInfoImpl lhi = (LayeredHighlightInfoImpl)info;
		    if (lhi.width > 0 && lhi.height > 0) {
		    	textArea.repaint(lhi.x, lhi.y, lhi.width, lhi.height);
		    }
		}
		else {
			TextUI ui = textArea.getUI();
			ui.damageRange(textArea, info.getStartOffset(),info.getEndOffset());
			//safeDamageRange(info.p0, info.p1);
		}
	}


	private final class MarkAllDocumentListener implements DocumentListener, PropertyChangeListener {

		@Override
		public void insertUpdate(DocumentEvent e) {
			int offset = e.getOffset();
			int length = e.getLength();
			for (MarkAllHighlightInfo highlight : markAllHighlights) {
				// Swing positions at offset zero stay fixed when text is inserted there.
				if (offset == 0 && highlight.getStartOffset() == 0) {
					try {
						highlight.start = e.getDocument().createPosition(length);
					} catch (BadLocationException ble) {
						throw new IllegalStateException("Invalid document insertion length", ble);
					}
				}
				// The end of an empty range moves with its start.
				if (offset < highlight.endOffset || offset < highlight.getStartOffset()) {
					highlight.endOffset += length;
				}
			}
		}

		@Override
		public void removeUpdate(DocumentEvent e) {
			int start = e.getOffset();
			int end = start + e.getLength();
			markAllHighlights.removeIf(highlight -> {
				int newEnd = offsetAfterRemoval(highlight.endOffset, start, end);
				if (newEnd == start && highlight.getStartOffset() >= newEnd) {
					repaintListHighlight(highlight);
					return true;
				}
				highlight.endOffset = newEnd;
				return false;
			});
		}

		private int offsetAfterRemoval(int offset, int start, int end) {
			int removedBeforeOffset = Math.min(end, offset) - start;
			return offset - Math.max(0, removedBeforeOffset);
		}

		@Override
		public void changedUpdate(DocumentEvent e) {
		}

		@Override
		public void propertyChange(PropertyChangeEvent e) {
			((Document)e.getOldValue()).removeDocumentListener(this);
			markAllHighlights.clear();
			((Document)e.getNewValue()).addDocumentListener(this);
		}
	}


	private static final class MarkAllHighlightInfo extends LayeredHighlightInfoImpl {

		private Position start;
		// Track the exclusive end explicitly so a deleted match can collapse to zero length
		// without pulling in text that was inserted at its end.
		private int endOffset;

		MarkAllHighlightInfo(Position start, int end) {
			this.start = start;
			endOffset = end;
		}

		@Override
		public int getStartOffset() {
			return start.getOffset();
		}

		@Override
		public int getEndOffset() {
			return endOffset - 1; // LayeredHighlightInfoImpl expects an inclusive end.
		}
	}


	/**
	 * Information about a highlight being painted by this highlighter.
	 */
	public interface HighlightInfo extends Highlighter.Highlight {}


	/**
	 * Information about a layered highlight being painted by this highlighter.
	 */
	public interface LayeredHighlightInfo extends HighlightInfo {

		/**
		 * Restricts the region based on the receivers offsets and messages
		 * the painter to paint the region.
		 *
		 * @param g The graphics context to use.
		 * @param p0 The start offset.
		 * @param p1 The end offset.
		 * @param viewBounds T?he view bounds.
		 * @param editor The text component that contains the highlights.
		 * @param view The view being rendered.
		 */
		void paintLayeredHighlights(Graphics g, int p0, int p1,
					Shape viewBounds, JTextComponent editor, View view);

	}


	/**
	 * A straightforward implementation of <code>HighlightInfo</code>.
	 */
	protected static class HighlightInfoImpl implements HighlightInfo {

		private Position p0;
		private Position p1;
		private Highlighter.HighlightPainter painter;

		/** To be extended by subclasses. */
		public Color getColor() {
			return null;
		}

		@Override
		public int getStartOffset() {
			return p0.getOffset();
		}

		@Override
		public int getEndOffset() {
			return p1.getOffset();
		}

		@Override
		public Highlighter.HighlightPainter getPainter() {
			return painter;
		}

		public void setStartOffset(Position startOffset) {
			this.p0 = startOffset;
		}

		public void setEndOffset(Position endOffset) {
			this.p1 = endOffset;
		}

		public void setPainter(Highlighter.HighlightPainter painter) {
			this.painter = painter;
		}

	}


	/**
	 * A straightforward implementation of <code>HighlightInfo</code> for
	 * painting layered highlights.
	 */
	@SuppressWarnings("checkstyle:visibilitymodifier")
	protected static class LayeredHighlightInfoImpl extends HighlightInfoImpl
			implements LayeredHighlightInfo {

		/*
		 * NOTE: This implementation is a "hack" so typing at the "end" of the highlight
		 * does not extend it to include the newly-typed chars, which is the standard
		 * behavior of Swing Highlights.  It assumes that the "p1" Position set is
		 * actually 1 char too short, and will render the selection as if that "extra"
		 * char should be highlighted.
		 */

		public int x;
		public int y;
		public int width;
		public int height;

		void union(Shape bounds) {
			if (bounds == null) {
				return;
			}
			Rectangle alloc = (bounds instanceof Rectangle) ?
					(Rectangle)bounds : bounds.getBounds();
			if (width == 0 || height == 0) {
				x = alloc.x;
				y = alloc.y;
				width = alloc.width;
				height = alloc.height;
			}
			else {
				width = Math.max(x + width, alloc.x + alloc.width);
				height = Math.max(y + height, alloc.y + alloc.height);
				x = Math.min(x, alloc.x);
				width -= x;
				y = Math.min(y, alloc.y);
				height -= y;
			}
		}

		@Override
		public void paintLayeredHighlights(Graphics g, int p0, int p1,
									Shape viewBounds, JTextComponent editor,
									View view) {
			int start = getStartOffset();
			int end = getEndOffset();
			end++; // Workaround for Java highlight issues
			// Restrict the region to what we represent
			p0 = Math.max(start, p0);
			p1 = Math.min(end, p1);
			if (getColor()!=null &&
					getPainter() instanceof ChangeableHighlightPainter) {
				((ChangeableHighlightPainter)getPainter()).setPaint(getColor());
			}
			// Paint the appropriate region using the painter and union
			// the effected region with our bounds.
			union(((LayeredHighlighter.LayerPainter)getPainter()).paintLayer(
								g, p0, p1, viewBounds, editor, view));
		}

		@Override
		public String toString() {
			return "[LayeredHighlightInfo: " +
				"x = " + x +
				", y = " + y +
				", width = " + width +
				", height = " + height +
				", p0 = " + getStartOffset() +
				", p1 = " + getEndOffset() +
				"]";
		}
	}


}
