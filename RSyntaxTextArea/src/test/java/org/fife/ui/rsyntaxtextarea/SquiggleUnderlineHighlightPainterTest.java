/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@code SquiggleUnderlineHighlightPainter} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class SquiggleUnderlineHighlightPainterTest extends AbstractRSyntaxTextAreaTest {


	@Test
	void testPaintLayer_emptyLayerEgNoSelection_opaque() {
		testPaintLayerImpl(5, 5, 1f, null, true);
	}


	@Test
	void testPaintLayer_highlightOnSingleLine_opaque() {

		// A text snippet not on the first line
		int offs0 = DEFAULT_CODE.indexOf("println");
		int offs1 = offs0 + 7;

		testPaintLayerImpl(offs0, offs1, 1f, null, false);
	}


	@Test
	void testPaintLayer_highlightOnSingleLine_opaque_withPaint() {

		// A text snippet not on the first line
		int offs0 = DEFAULT_CODE.indexOf("println");
		int offs1 = offs0 + 7;

		testPaintLayerImpl(offs0, offs1, 1f, Color.RED, true);
	}


	@Test
	void testPaintLayer_highlightOnSingleLine_translucent() {

		// A text snippet not on the first line
		int offs0 = DEFAULT_CODE.indexOf("println");
		int offs1 = offs0 + 7;

		testPaintLayerImpl(offs0, offs1, 0.5f, null, false);
	}


	@Test
	void testPaintLayer_highlightOnMultipleLines_opaque() {
		// Entire view is a special case
		testPaintLayerImpl(0, DEFAULT_CODE.length() + 1, 1f, null, true);
	}


	@Test
	void testPaintLayer_highlightOnMultipleLines_opaque_withPaint() {
		testPaintLayerImpl(0, 20, 1f, Color.RED, true);
	}


	@Test
	void testPaintLayer_highlightOnMultipleLines_translucent() {
		// Entire view is a special case
		testPaintLayerImpl(0, DEFAULT_CODE.length() + 1, 0.5f, null, false);
	}


	@Test
	void testPaintLayer_defaultLineHeight_squiggleIsAtBottomOfLine() {
		RSyntaxTextArea textArea = createTextArea();
		List<Rectangle> squiggles = new ArrayList<>();

		Rectangle line = paintSquiggleUnder(textArea, "println", squiggles);

		Assertions.assertEquals(1, squiggles.size());
		Assertions.assertEquals(line, squiggles.get(0));
	}


	@Test
	void testPaintLayer_tallerLines_squiggleIsUnderText() {
		RSyntaxTextArea textArea = createTextArea();
		textArea.setLineHeightMultiplier(2f);
		int lineHeight = textArea.getLineHeight();
		int textHeight = textArea.getActualLineHeight();
		List<Rectangle> squiggles = new ArrayList<>();

		Rectangle line = paintSquiggleUnder(textArea, "println", squiggles);

		Assertions.assertEquals(1, squiggles.size());
		Rectangle squiggle = squiggles.get(0);
		Assertions.assertEquals(line.y + (lineHeight - textHeight) / 2, squiggle.y);
		Assertions.assertEquals(textHeight, squiggle.height);
		Assertions.assertEquals(line.x, squiggle.x);
		Assertions.assertEquals(line.width, squiggle.width);
	}


	/**
	 * Paints a squiggle under the first occurrence of some text, recording
	 * the area passed to {@code paintSquiggle()}.
	 *
	 * @return The highlighted area returned by {@code paintLayer()}.
	 */
	private static Rectangle paintSquiggleUnder(RSyntaxTextArea textArea, String text,
			List<Rectangle> squiggles) {

		textArea.setBounds(0, 0, 300, 300);
		int offs0 = textArea.getText().indexOf(text);

		SquiggleUnderlineHighlightPainter painter = new SquiggleUnderlineHighlightPainter(Color.RED) {
			@Override
			protected void paintSquiggle(Graphics g, Rectangle r) {
				squiggles.add(new Rectangle(r));
			}
		};
		Shape line = painter.paintLayer(createTestGraphics(), offs0, offs0 + text.length(),
			textArea.getBounds(), textArea, textArea.getUI().getRootView(textArea));
		return line.getBounds();
	}


	private static void testPaintLayerImpl(int offs0, int offs1, float alpha, Color paint,
										   boolean roundedEdges) {

		RSyntaxTextArea textArea = createTextArea();
		Graphics g = createTestGraphics();

		SquiggleUnderlineHighlightPainter painter = new SquiggleUnderlineHighlightPainter(Color.RED);
		painter.setAlpha(alpha);
		painter.setPaint(paint);
		painter.setRoundedEdges(roundedEdges);
		painter.paintLayer(g, offs0, offs1, textArea.getBounds(), textArea,
			textArea.getUI().getRootView(textArea));
	}

}
