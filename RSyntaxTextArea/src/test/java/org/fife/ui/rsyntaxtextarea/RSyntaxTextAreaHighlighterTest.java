/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.Graphics;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.JTextComponent;
import javax.swing.text.View;

import org.fife.ui.rtextarea.DocumentRange;
import org.fife.ui.rtextarea.SmartHighlightPainter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link RSyntaxTextAreaHighlighter} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class RSyntaxTextAreaHighlighterTest extends AbstractRSyntaxTextAreaTest {


	/**
	 * A painter that records the ranges it's asked to paint, instead of
	 * painting them.
	 */
	private static final class RecordingPainter extends SmartHighlightPainter {

		private final List<DocumentRange> painted = new ArrayList<>();

		@Override
		public Shape paintLayer(Graphics g, int p0, int p1, Shape viewBounds,
								JTextComponent c, View view) {
			painted.add(new DocumentRange(p0, p1));
			return null;
		}
	}


	/**
	 * Returns the ranges painted for each line, painting each line the way
	 * {@code SyntaxView} does.  Each line's ranges are sorted, since the order
	 * non-overlapping highlights are painted in doesn't matter.
	 */
	private static List<List<DocumentRange>> paintEachLine(RSyntaxTextArea textArea,
			RecordingPainter painter) {
		RSyntaxTextAreaHighlighter h = (RSyntaxTextAreaHighlighter)textArea.getHighlighter();
		Element root = textArea.getDocument().getDefaultRootElement();
		List<List<DocumentRange>> result = new ArrayList<>();
		for (int line = 0; line < root.getElementCount(); line++) {
			Element elem = root.getElement(line);
			painter.painted.clear();
			h.paintLayeredHighlights(null, elem.getStartOffset(), elem.getEndOffset() - 1,
				null, textArea, null);
			List<DocumentRange> painted = new ArrayList<>(painter.painted);
			painted.sort(Comparator.comparingInt(DocumentRange::getStartOffset)
				.thenComparingInt(DocumentRange::getEndOffset));
			result.add(painted);
		}
		return result;
	}


	/**
	 * Returns the ranges that should be painted for each line: every marked
	 * occurrence that a line overlaps, clipped to the line.  This checks
	 * every occurrence against every line, the way all highlights were
	 * painted before marked occurrences were sorted.
	 */
	private static List<List<DocumentRange>> expectedForEachLine(RSyntaxTextArea textArea) {
		Element root = textArea.getDocument().getDefaultRootElement();
		List<DocumentRange> occurrences = textArea.getMarkedOccurrences();
		List<List<DocumentRange>> result = new ArrayList<>();
		for (int line = 0; line < root.getElementCount(); line++) {
			Element elem = root.getElement(line);
			int lineStart = elem.getStartOffset();
			int lineEnd = elem.getEndOffset() - 1;
			List<DocumentRange> expected = new ArrayList<>();
			for (DocumentRange range : occurrences) {
				int start = range.getStartOffset();
				int end = range.getEndOffset();
				if ((lineStart < start && lineEnd > start) ||
						(lineStart >= start && lineStart < end)) {
					expected.add(new DocumentRange(Math.max(start, lineStart), Math.min(end, lineEnd)));
				}
			}
			expected.sort(Comparator.comparingInt(DocumentRange::getStartOffset)
				.thenComparingInt(DocumentRange::getEndOffset));
			result.add(expected);
		}
		return result;
	}


	private static void markOccurrencesOf(RSyntaxTextArea textArea, String identifier,
			RecordingPainter painter) {
		RSyntaxDocument doc = (RSyntaxDocument)textArea.getDocument();
		char[] chars = identifier.toCharArray();
		Token token = new TokenImpl(chars, 0, chars.length - 1, 0, TokenTypes.IDENTIFIER, 0);
		DefaultOccurrenceMarker.markOccurrencesOfToken(doc, token,
			(RSyntaxTextAreaHighlighter)textArea.getHighlighter(), painter);
	}


	@Test
	void testPaintLayeredHighlights_markedOccurrences_onlyThoseOnEachLine() {

		String code = "int foo = 1;\n" +
			"\n" +
			"foo = foo + bar;\n" +
			"bar = 2;\n" +
			"foo++;";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, code);
		RecordingPainter painter = new RecordingPainter();
		markOccurrencesOf(textArea, "foo", painter);

		List<List<DocumentRange>> actual = paintEachLine(textArea, painter);

		Assertions.assertEquals(List.of(new DocumentRange(4, 7)), actual.get(0));
		Assertions.assertEquals(List.of(), actual.get(1));
		Assertions.assertEquals(List.of(new DocumentRange(14, 17), new DocumentRange(20, 23)), actual.get(2));
		Assertions.assertEquals(List.of(), actual.get(3));
		Assertions.assertEquals(List.of(new DocumentRange(40, 43)), actual.get(4));
	}


	@Test
	void testPaintLayeredHighlights_markedOccurrences_atLineBoundaries() {

		// Occurrences at the very start and end of lines, and filling a line
		String code = "foo\n" +
			"foo bar foo\n" +
			"bar\n" +
			"foo";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, code);
		RecordingPainter painter = new RecordingPainter();
		markOccurrencesOf(textArea, "foo", painter);

		Assertions.assertEquals(4, textArea.getMarkedOccurrences().size());
		Assertions.assertEquals(expectedForEachLine(textArea), paintEachLine(textArea, painter));
	}


	@Test
	void testPaintLayeredHighlights_markedOccurrences_afterEdits() throws BadLocationException {

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 50; i++) {
			sb.append("foo(bar").append(i).append(", foo);\n");
		}
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, sb.toString());
		RecordingPainter painter = new RecordingPainter();
		markOccurrencesOf(textArea, "foo", painter);
		Assertions.assertEquals(100, textArea.getMarkedOccurrences().size());

		// Edits move the occurrences' positions, so they must still be painted
		// on the right lines: typing inside an occurrence, adding lines,
		// removing lines, and joining lines
		RSyntaxDocument doc = (RSyntaxDocument)textArea.getDocument();
		doc.insertString(textArea.getLineStartOffset(3) + 1, "xx", null);
		doc.insertString(textArea.getLineStartOffset(10), "new line\nfoo foo\n", null);
		doc.remove(textArea.getLineStartOffset(20), textArea.getLineStartOffset(25) - textArea.getLineStartOffset(20));
		doc.remove(textArea.getLineEndOffset(30) - 1, 1);
		doc.remove(textArea.getLineStartOffset(40) + 2, 6);

		Assertions.assertEquals(expectedForEachLine(textArea), paintEachLine(textArea, painter));
	}


	@Test
	void testPaintLayeredHighlights_markedOccurrences_addedOutOfOrder() {

		// The HTML marker adds the closing tag's highlight before the opening
		// tag's
		String code = "<html>\n" +
			"<body>\n" +
			"</body>\n" +
			"</html>";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_HTML, code);
		char[] chars = code.toCharArray();
		Token token = new TokenImpl(chars, 1, 4, 1, TokenTypes.MARKUP_TAG_NAME, 0);
		RecordingPainter painter = new RecordingPainter();
		new HtmlOccurrenceMarker().markOccurrences((RSyntaxDocument)textArea.getDocument(), token,
			(RSyntaxTextAreaHighlighter)textArea.getHighlighter(), painter);

		Assertions.assertEquals(List.of(new DocumentRange(1, 5), new DocumentRange(24, 28)),
			textArea.getMarkedOccurrences());
		List<List<DocumentRange>> actual = paintEachLine(textArea, painter);
		Assertions.assertEquals(List.of(new DocumentRange(1, 5)), actual.get(0));
		Assertions.assertEquals(List.of(), actual.get(1));
		Assertions.assertEquals(List.of(), actual.get(2));
		Assertions.assertEquals(List.of(new DocumentRange(24, 28)), actual.get(3));
	}


	@Test
	void testPaintLayeredHighlights_noMarkedOccurrences() {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, "int foo = 1;\nfoo++;");
		RecordingPainter painter = new RecordingPainter();

		for (List<DocumentRange> painted : paintEachLine(textArea, painter)) {
			Assertions.assertEquals(List.of(), painted);
		}
	}
}
