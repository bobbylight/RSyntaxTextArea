/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;


import java.awt.*;
import java.util.List;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.View;
import javax.swing.undo.UndoManager;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the {@code RTextAreaHighlighter} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class RTextAreaHighlighterTest extends AbstractRTextAreaTest {

	private RTextArea textArea;
	private RTextAreaHighlighter h;

	private static final String CONTENT = "This is the test content";


	@BeforeEach
	void setUp() {
		h = new RTextAreaHighlighter();
		textArea = new RTextArea(CONTENT);
		textArea.setSize(80, 80);
	}


	@Test
	void testAddMarkAllHighlight() throws BadLocationException {
		textArea.setHighlighter(h);
		Assertions.assertEquals(0, h.getMarkAllHighlightCount());
		h.addMarkAllHighlight(1, 3, new ChangeableHighlightPainter());
		Assertions.assertEquals(1, h.getMarkAllHighlightCount());
	}


	@Test
	void testAddMarkAllHighlightRejectsInvalidRanges() {
		textArea.setHighlighter(h);
		ChangeableHighlightPainter painter = new ChangeableHighlightPainter();
		int pastEnd = textArea.getDocument().getLength() + 1;

		Assertions.assertThrows(BadLocationException.class, () -> h.addMarkAllHighlight(-1, 3, painter));
		Assertions.assertThrows(BadLocationException.class, () -> h.addMarkAllHighlight(3, 2, painter));
		Assertions.assertThrows(BadLocationException.class, () -> h.addMarkAllHighlight(1, pastEnd, painter));
		Assertions.assertEquals(0, h.getMarkAllHighlightCount());
	}


	@Test
	void testClearMarkAllHighlights() throws BadLocationException {
		textArea.setHighlighter(h);
		h.addMarkAllHighlight(1, 3, new ChangeableHighlightPainter());
		Assertions.assertEquals(1, h.getMarkAllHighlightCount());
		h.clearMarkAllHighlights();
		Assertions.assertEquals(0, h.getMarkAllHighlightCount());
	}


	@Test
	void testInstallDeinstall() {
		RTextArea textArea = new RTextArea();
		h.install(textArea);
		h.deinstall(textArea);
	}


	@Test
	void testGetMarkAllHighlightCount() throws BadLocationException {
		textArea.setHighlighter(h);
		Assertions.assertEquals(0, h.getMarkAllHighlightCount());
		h.addMarkAllHighlight(1, 3, new ChangeableHighlightPainter());
		Assertions.assertEquals(1, h.getMarkAllHighlightCount());
	}


	@Test
	void testGetMarkAllHighlightRanges() throws BadLocationException {

		textArea.setHighlighter(h);
		Assertions.assertEquals(0, h.getMarkAllHighlightRanges().size());

		h.addMarkAllHighlight(1, 3, new ChangeableHighlightPainter());
		List<DocumentRange> ranges = h.getMarkAllHighlightRanges();
		Assertions.assertEquals(1, ranges.size());
		DocumentRange range = ranges.getFirst();
		Assertions.assertEquals(new DocumentRange(1, 3), range);
	}


	@Test
	void testInsertingBeforeMatchAtDocumentStart() {
		textArea.setHighlighter(h);
		textArea.setText("needle tail");
		SearchContext context = new SearchContext("needle");
		context.setMarkAll(true);
		SearchEngine.markAll(textArea, context);

		textArea.insert("new ", 0);

		Assertions.assertEquals(List.of(new DocumentRange(4, 10)), h.getMarkAllHighlightRanges());
	}


	@Test
	void testUndoDeletionAcrossHighlightStartRestoresRange() throws BadLocationException {
		textArea.setHighlighter(h);
		textArea.setText("left needle tail");
		h.addMarkAllHighlight(5, 11, new ChangeableHighlightPainter());
		Document doc = textArea.getDocument();
		UndoManager undoManager = new UndoManager();
		doc.addUndoableEditListener(undoManager);

		doc.remove(3, 4);
		Assertions.assertEquals(List.of(new DocumentRange(3, 7)), h.getMarkAllHighlightRanges());

		undoManager.undo();
		Assertions.assertEquals(List.of(new DocumentRange(5, 11)), h.getMarkAllHighlightRanges());
	}


	@Test
	void testMarkAllHighlightTracksEditsInsideRange() throws BadLocationException {
		textArea.setHighlighter(h);
		textArea.setText("left needle tail");
		h.addMarkAllHighlight(5, 11, new ChangeableHighlightPainter());

		textArea.insert("x", 8);
		Assertions.assertEquals(List.of(new DocumentRange(5, 12)), h.getMarkAllHighlightRanges());

		textArea.replaceRange("", 7, 10);
		Assertions.assertEquals(List.of(new DocumentRange(5, 9)), h.getMarkAllHighlightRanges());
	}


	@Test
	void testReplacingDocumentDiscardsOldHighlights() throws BadLocationException {
		textArea.setHighlighter(h);
		h.addMarkAllHighlight(1, 3, new ChangeableHighlightPainter());
		Document original = textArea.getDocument();

		textArea.setDocument(new RDocument());
		textArea.setText(CONTENT);
		Assertions.assertEquals(0, h.getMarkAllHighlightCount());

		h.addMarkAllHighlight(1, 3, new ChangeableHighlightPainter());
		original.remove(0, 3);
		Assertions.assertEquals(List.of(new DocumentRange(1, 3)), h.getMarkAllHighlightRanges());

		textArea.replaceRange("", 1, 3);
		Assertions.assertEquals(0, h.getMarkAllHighlightCount());
	}


	@Test
	void testPaintLayeredHighlights() throws BadLocationException {
		textArea.setHighlighter(h);
		h.addMarkAllHighlight(1, 3, new ChangeableHighlightPainter());

		Rectangle viewBounds = textArea.getBounds();
		View view = textArea.getUI().getRootView(textArea);
		h.paintLayeredHighlights(createTestGraphics(), 0, 2, viewBounds,
			textArea, view);
	}
}
