/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import javax.swing.plaf.TextUI;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.Highlighter.Highlight;
import javax.swing.text.JTextComponent;
import javax.swing.text.LayeredHighlighter.LayerPainter;
import javax.swing.text.TabExpander;
import javax.swing.text.View;

import org.fife.ui.rsyntaxtextarea.parser.Parser;
import org.fife.ui.rsyntaxtextarea.parser.ParserNotice;
import org.fife.ui.rtextarea.DocumentRange;
import org.fife.ui.rtextarea.RTextAreaHighlighter;
import org.fife.ui.rtextarea.SmartHighlightPainter;


/**
 * The highlighter implementation used by {@link RSyntaxTextArea}s.  It knows to
 * always paint "marked occurrences" highlights below selection highlights,
 * and squiggle underline highlights above all other highlights.<p>
 *
 * Most of this code is copied from javax.swing.text.DefaultHighlighter;
 * unfortunately, we cannot re-use much of it since it is package private.
 *
 * @author Robert Futrell
 * @version 1.0
 */
public class RSyntaxTextAreaHighlighter extends RTextAreaHighlighter {

	/**
	 * Marked occurrences in the document (to be painted separately from
	 * other highlights).  These don't overlap, and are kept sorted by offset
	 * so painting a line can binary search for the ones on it.  Document
	 * edits move their positions without reordering them, so their end
	 * offsets stay sorted too.
	 */
	private List<SyntaxLayeredHighlightInfoImpl> markedOccurrences;

	/**
	 * Highlights from document parsers.  These should be painted "on top of"
	 * all other highlights to ensure they are always above the selection.
	 */
	private List<SyntaxLayeredHighlightInfoImpl> parserHighlights;
	private final HighlightRanges occurrenceRanges = new HighlightRanges();
	private final HighlightRanges markAllRanges = new HighlightRanges();
	private final HighlightRanges swingRanges = new HighlightRanges();
	private int paintDepth;
	private boolean rangesReady;

	/**
	 * The default color used for parser notices when none is specified.
	 */
	private static final Color DEFAULT_PARSER_NOTICE_COLOR = Color.RED;


	/**
	 * Constructor.
	 */
	public RSyntaxTextAreaHighlighter() {
		markedOccurrences = new ArrayList<>();
		parserHighlights = new ArrayList<>(0); // Often unused
	}


	/**
	 * Adds a special "marked occurrence" highlight.
	 *
	 * @param start The start offset.
	 * @param end  The end offset, exclusive.
	 * @param p The painter to use.
	 * @return A tag to reference the highlight later.
	 * @throws BadLocationException If the specified range is invalid.
	 * @see #clearMarkOccurrencesHighlights()
	 */
	Object addMarkedOccurrenceHighlight(int start, int end,
			SmartHighlightPainter p) throws BadLocationException {
		Document doc = textArea.getDocument();
		TextUI mapper = textArea.getUI();
		// Always layered highlights for marked occurrences.
		SyntaxLayeredHighlightInfoImpl i = new SyntaxLayeredHighlightInfoImpl();
		i.setPainter(p);
		i.setStartOffset(doc.createPosition(start));
		// HACK: Use "end-1" to prevent chars the user types at the "end" of
		// the highlight to be absorbed into the highlight (default Highlight
		// behavior).
		i.setEndOffset(doc.createPosition(end-1));
		// Occurrences are usually added in document order, but e.g. the
		// markup markers add a closing tag before its opening tag
		int index = markedOccurrences.size();
		while (index > 0 && markedOccurrences.get(index - 1).getStartOffset() > start) {
			index--;
		}
		markedOccurrences.add(index, i);
		mapper.damageRange(textArea, start, end);
		return i;
	}


	/**
	 * Adds a highlight from a parser.
	 *
	 * @param notice The notice from a {@link Parser}.
	 * @return A tag with which to reference the highlight.
	 * @throws BadLocationException If the specified notice references
	 *         invalid offsets.
	 * @see #clearParserHighlights()
	 * @see #clearParserHighlights(Parser)
	 */
	HighlightInfo addParserHighlight(ParserNotice notice, HighlightPainter p)
								throws BadLocationException {

		Document doc = textArea.getDocument();
		TextUI mapper = textArea.getUI();

		int start = notice.getOffset();
		int end = 0;
		if (start==-1) { // Could just define an invalid line number
			int line = notice.getLine();
			Element root = doc.getDefaultRootElement();
			if (line>=0 && line<root.getElementCount()) {
				Element elem = root.getElement(line);
				start = elem.getStartOffset();
				end = elem.getEndOffset();
			}
		}
		else {
			end = start + notice.getLength();
		}

		// Always layered highlights for parser highlights.
		SyntaxLayeredHighlightInfoImpl i = new SyntaxLayeredHighlightInfoImpl();
		i.setPainter(p);
		i.setStartOffset(doc.createPosition(start));
		// HACK: Use "end-1" to prevent chars the user types at the "end" of
		// the highlight to be absorbed into the highlight (default Highlight
		// behavior).
		i.setEndOffset(doc.createPosition(end-1));
		i.notice = notice;//i.color = notice.getColor();

		parserHighlights.add(i);
		mapper.damageRange(textArea, start, end);
		return i;

	}


	/**
	 * Removes all "marked occurrences" highlights from the view.
	 *
	 * @return Whether any highlights were removed.
	 * @see #addMarkedOccurrenceHighlight(int, int, SmartHighlightPainter)
	 */
	boolean clearMarkOccurrencesHighlights() {
		boolean changed = !markedOccurrences.isEmpty();
		// Don't remove via an iterator; since our List is an ArrayList, this
		// implies tons of System.arrayCopy()s
		for (HighlightInfo info : markedOccurrences) {
			repaintListHighlight(info);
		}
		markedOccurrences.clear();
		return changed;
	}


	/**
	 * Removes all parser highlights.
	 *
	 * @see #addParserHighlight(ParserNotice, javax.swing.text.Highlighter.HighlightPainter)
	 */
	void clearParserHighlights() {
		// Don't remove via an iterator; since our List is an ArrayList, this
		// implies tons of System.arrayCopy()s
		for (SyntaxLayeredHighlightInfoImpl parserHighlight : parserHighlights) {
			repaintListHighlight(parserHighlight);
		}
		parserHighlights.clear();
	}


	/**
	 * Removes all the highlights for a specific parser.
	 *
	 * @param parser The parser.
	 */
	public void clearParserHighlights(Parser parser) {

		Iterator<SyntaxLayeredHighlightInfoImpl> i = parserHighlights.iterator();
		while (i.hasNext()) {

			SyntaxLayeredHighlightInfoImpl info = i.next();

			if (info.notice.getParser()==parser) {
			    if (info.width > 0 && info.height > 0) {
			    	textArea.repaint(info.x, info.y, info.width, info.height);
			    }
				i.remove();
			}

		}

	}


	@Override
	public void deinstall(JTextComponent c) {
		super.deinstall(c);
		markedOccurrences.clear();
		parserHighlights.clear();
	}


	/**
	 * Returns a list of "marked occurrences" in the text area.  If there are
	 * no marked occurrences, this will be an empty list.
	 *
	 * @return The list of marked occurrences, or an empty list if none.  The
	 *         contents of this list will be of type {@link DocumentRange}.
	 */
	public List<DocumentRange> getMarkedOccurrences() {
		List<DocumentRange> list = new ArrayList<>(markedOccurrences.size());
		for (HighlightInfo info : markedOccurrences) {
			int start = info.getStartOffset();
			int end = info.getEndOffset() + 1; // HACK
			if (start <= end) {
				// Occasionally a Marked Occurrence can have a lost end offset
				// but not start offset (replacing entire text content with
				// new content, and a marked occurrence is on the last token
				// in the document).
				DocumentRange range = new DocumentRange(start, end);
				list.add(range);
			}
		}
		return list;
	}


	/**
	 * Paints the "marked occurrences" highlights, then any other standard
	 * layered highlights (e.g. the text selection).
	 *
	 * @param g The graphics context.
	 * @param lineStart The starting offset of the line.
	 * @param lineEnd The end offset of the line.
	 * @param viewBounds The bounds of the view.
	 * @param editor The parent text component.
	 * @param view The view instance being rendered.
	 * @see #paintParserHighlights(Graphics, int, int, Shape, JTextComponent, View)
	 */
	@Override
	public void paintLayeredHighlights(Graphics g, int lineStart, int lineEnd,
						Shape viewBounds, JTextComponent editor, View view) {
		paintMarkedOccurrences(g, lineStart, lineEnd, viewBounds, editor, view);
		super.paintLayeredHighlights(g, lineStart, lineEnd, viewBounds, editor, view);
	}


	TokenPainter paintRowHighlights(TokenPainter painter, Token token, Graphics2D g, float x, float y,
			int start, int end, Shape bounds, View view, DocumentRange backgroundSelection) {
		RSyntaxTextArea host = (RSyntaxTextArea)view.getContainer();
		if (backgroundSelection != null && (painter.getClass() == DefaultTokenPainter.class ||
				painter.getClass() == VisibleWhitespaceTokenPainter.class) && overlapsRow(start, end)) {
			DefaultTokenPainter builtIn = (DefaultTokenPainter)painter;
			builtIn.paintTokenBackgrounds(token, g, x, y, host, (TabExpander)view, end, backgroundSelection);
			painter = builtIn.withoutBackgrounds();
		}
		paintLayeredHighlights(g, start, end, bounds, host, view);
		return painter;
	}


	void paintWithHighlightRanges(Runnable paint) {
		paintDepth++;
		rangesReady = false;
		try {
			paint.run();
		} finally {
			paintDepth--;
			rangesReady = false;
		}
	}


	private boolean overlapsRow(int start, int end) {
		if (!rangesReady) {
			occurrenceRanges.collect(markedOccurrences, 1);
			markAllRanges.collect(markAllHighlights(), 1);
			swingRanges.collect(Arrays.asList(getHighlights()), 0);
			rangesReady = paintDepth > 0;
		}
		return occurrenceRanges.overlaps(start, end) || markAllRanges.overlaps(start, end) ||
			swingRanges.overlaps(start, end);
	}


	private static final class HighlightRanges {
		private long[] offsets = new long[16];
		private int size;

		void collect(Iterable<? extends Highlight> highlights, int endAdjustment) {
			size = 0;
			for (Highlight highlight : highlights) {
				int start = highlight.getStartOffset();
				int end = highlight.getEndOffset() + endAdjustment;
				if (start <= end && (endAdjustment != 0 || highlight.getPainter() instanceof LayerPainter)) {
					if (size == offsets.length) {
						offsets = Arrays.copyOf(offsets, 2 * size);
					}
					offsets[size++] = ((long)start << 32) | end;
				}
			}
			Arrays.sort(offsets, 0, size);
			// Pair each start with the greatest end among that range and its predecessors.
			int greatestEnd = 0;
			for (int i = 0; i < size; i++) {
				greatestEnd = Math.max(greatestEnd, (int)offsets[i]);
				offsets[i] = (offsets[i] & 0xFFFFFFFF00000000L) | greatestEnd;
			}
		}

		boolean overlaps(int start, int end) {
			int index = Arrays.binarySearch(offsets, 0, size, ((long)end << 32) - 1);
			return index < -1 && start < (int)offsets[-index - 2];
		}
	}


	/**
	 * Paints the "marked occurrences" highlights on a line.  This paints the
	 * same highlights as {@code paintListLayered()} would, but since
	 * {@link #markedOccurrences} is sorted, it only looks at the ones on the
	 * line, instead of all of them.  A large file can have many thousands.
	 *
	 * @param g The graphics context.
	 * @param lineStart The starting offset of the line.
	 * @param lineEnd The end offset of the line.
	 * @param viewBounds The bounds of the view.
	 * @param editor The parent text component.
	 * @param view The view instance being rendered.
	 */
	private void paintMarkedOccurrences(Graphics g, int lineStart, int lineEnd,
			Shape viewBounds, JTextComponent editor, View view) {

		// Find the first occurrence ending after the line starts
		int low = 0;
		int high = markedOccurrences.size();
		while (low < high) {
			int mid = (low + high) >>> 1;
			if (markedOccurrences.get(mid).getEndOffset() + 1 > lineStart) { // "+1" as in paintListLayered()
				high = mid;
			}
			else {
				low = mid + 1;
			}
		}

		// Paint the ones that start before the line ends
		int startsBefore = Math.max(lineEnd, lineStart + 1);
		for (int i = low; i < markedOccurrences.size(); i++) {
			SyntaxLayeredHighlightInfoImpl info = markedOccurrences.get(i);
			int highlightStart = info.getStartOffset();
			if (highlightStart >= startsBefore) {
				break;
			}
			int highlightEnd = info.getEndOffset() + 1;
			if ((lineStart < highlightStart && lineEnd > highlightStart) ||
					(lineStart >= highlightStart && lineStart < highlightEnd)) {
				info.paintLayeredHighlights(g, lineStart, lineEnd, viewBounds, editor, view);
			}
		}
	}


	/**
	 * Paints any highlights from {@code Parser}s.
	 *
	 * @param g The graphics context.
	 * @param lineStart The starting offset of the line.
	 * @param lineEnd The end offset of the line.
	 * @param viewBounds The bounds of the view.
	 * @param editor The parent text component.
	 * @param view The view instance being rendered.
	 * @see #paintLayeredHighlights(Graphics, int, int, Shape, JTextComponent, View)
	 */
	public void paintParserHighlights(Graphics g, int lineStart, int lineEnd,
									   Shape viewBounds, JTextComponent editor, View view) {
		paintListLayered(g, lineStart,lineEnd, viewBounds, editor, view, parserHighlights);
	}


	/**
	 * Removes a parser highlight from this view.
	 *
	 * @param tag The reference to the highlight.
	 * @see #addParserHighlight(ParserNotice, javax.swing.text.Highlighter.HighlightPainter)
	 */
	void removeParserHighlight(HighlightInfo tag) {
		repaintListHighlight(tag);
		parserHighlights.remove(tag);
	}


	/**
	 * Highlight info implementation used for parser notices and marked
	 * occurrences.
	 */
	private static final class SyntaxLayeredHighlightInfoImpl extends
			LayeredHighlightInfoImpl {

		private ParserNotice notice;

		@Override
		public Color getColor() {
			Color color = null;
			if (notice!=null) {
				color = notice.getColor();
				if (color==null) {
					color = DEFAULT_PARSER_NOTICE_COLOR;
				}
			}
			return color;
		}

		@Override
		public String toString() {
			return "[SyntaxLayeredHighlightInfoImpl: " +
					"startOffs=" + getStartOffset() +
					", endOffs=" + getEndOffset() +
					", color=" + getColor() +
					"]";
		}

	}


}
