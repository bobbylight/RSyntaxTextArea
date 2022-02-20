/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.fife.ui.SwingRunnerExtension;
import org.fife.ui.rsyntaxtextarea.AbstractRSyntaxTextAreaTest;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;


/**
 * Unit tests for the {@link LineNumberList} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class LineNumberListTest extends AbstractRSyntaxTextAreaTest {


	@Test
	void testGetSetCurrentLineNumberColor() {

		String code = "if (true) {\n" +
			"   println('Do work');\n" +
			"}";

		// Set properties that complicate line number rendering so we
		// exercise more code
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_CSHARP, code);

		LineNumberList list = new LineNumberList(textArea, Color.RED, Color.GREEN);
		Assertions.assertEquals(Color.GREEN, list.getCurrentLineNumberColor());

		// Verify changing to a non-null value works
		list.setCurrentLineNumberColor(Color.BLUE);
		Assertions.assertEquals(Color.BLUE, list.getCurrentLineNumberColor());

		// Verify changing to a null value also works
		list.setCurrentLineNumberColor(null);
		Assertions.assertNull(list.getCurrentLineNumberColor());
	}


	@Test
	void testPaintComponent_noLineWrap_happyPath() {

		String code = "if (true) {\n" +
			"   println('Do work');\n" +
			"}";

		// Set properties that complicate line number rendering so we
		// exercise more code
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_CSHARP, code);

		LineNumberList list = new LineNumberList(textArea);

		list.paintComponent(createTestGraphics());
	}


	@Test
	void testPaintComponent_tallerLines_lineWrap() {
		RSyntaxTextArea textArea = createTextArea();
		textArea.setLineWrap(true);
		textArea.setLineHeightMultiplier(2f);

		LineNumberList list = new LineNumberList(textArea);

		list.paintComponent(createTestGraphics(80, 400));
	}


	@Test
	void testPaintComponent_tallerLines_noLineWrap() {
		RSyntaxTextArea textArea = createTextArea();
		textArea.setLineHeightMultiplier(2f);

		LineNumberList list = new LineNumberList(textArea);

		list.paintComponent(createTestGraphics(80, 400));
	}


	@Test
	void testPaintComponent_lineWrap_happyPath() {

		String code = "if (true) {\n" +
			"   println('Do work');\n" +
			"}";

		// Set properties that complicate line number rendering so we
		// exercise more code
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_CSHARP, code);
		textArea.setLineWrap(true);

		LineNumberList list = new LineNumberList(textArea);

		list.paintComponent(createTestGraphics());
	}


	@Test
	void testPaintLineNumber_customFormatterWithoutWrapLeftToRight() {
		assertCustomFormatter(false, true);
	}


	@Test
	void testPaintLineNumber_customFormatterWithoutWrapRightToLeft() {
		assertCustomFormatter(false, false);
	}


	@Test
	void testPaintLineNumber_customFormatterWithWrapLeftToRight() {
		assertCustomFormatter(true, true);
	}


	@Test
	void testPaintLineNumber_customFormatterWithWrapRightToLeft() {
		assertCustomFormatter(true, false);
	}


	private void assertCustomFormatter(boolean wrap, boolean leftToRight) {

		RSyntaxTextArea textArea = createTextArea("A long first line that can wrap\nSecond\nThird");
		textArea.setCodeFoldingEnabled(false);
		textArea.setLineWrap(wrap);
		textArea.setSize(80, 320);

		LineNumberList list = Mockito.spy(new LineNumberList(textArea));
		if (!leftToRight) {
			list.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
		}
		list.setLineNumberingStartIndex(10);
		LineNumberFormatter formatter = Mockito.mock(LineNumberFormatter.class);
		Mockito.when(formatter.getMaxLength(Mockito.anyInt())).thenReturn(3);
		Mockito.when(formatter.format(Mockito.anyInt())).thenAnswer(
			invocation -> "L" + invocation.getArgument(0));
		list.setLineNumberFormatter(formatter);
		list.setSize(list.getPreferredSize().width, 320);

		Graphics2D graphics = createTestGraphics(list.getWidth(), 320);
		try {
			list.paintComponent(graphics);
		} finally {
			graphics.dispose();
		}

		for (int line = 0; line < 3; line++) {
			Mockito.verify(list).paintLineNumber(Mockito.same(graphics), Mockito.eq(line),
				Mockito.anyInt(), Mockito.anyInt(), Mockito.eq(leftToRight));
			Mockito.verify(formatter).format(line + 10);
		}
	}


	@Test
	void testPaintLineNumber_currentLineWithCustomStartIndex() {

		RSyntaxTextArea textArea = createTextArea("First\nSecond");
		textArea.setCaretPosition(0);
		LineNumberList list = new LineNumberList(textArea, Color.RED, Color.GREEN);
		list.setLineNumberingStartIndex(10);
		Graphics2D graphics = createTestGraphics();
		try {
			graphics.setFont(list.getFont());
			list.paintLineNumber(graphics, 0, 40, 20, true);
			Assertions.assertEquals(Color.GREEN, graphics.getColor());
			list.paintLineNumber(graphics, 1, 40, 40, true);
			Assertions.assertEquals(Color.RED, graphics.getColor());
		} finally {
			graphics.dispose();
		}
	}


	@Test
	void testPaintLineNumber_currentLineAfterTogglingWrap() {

		RSyntaxTextArea textArea = createTextArea("First\nSecond");
		textArea.setCaretPosition(0);
		textArea.setLineWrap(true);
		LineNumberList list = new LineNumberList(textArea, Color.RED, Color.GREEN);
		textArea.setCaretPosition(1);
		textArea.setLineWrap(false);
		textArea.setCaretPosition(6);
		textArea.setLineWrap(true);
		textArea.setCaretPosition(0);

		Graphics2D graphics = createTestGraphics();
		try {
			graphics.setFont(list.getFont());
			list.paintLineNumber(graphics, 0, 40, 20, true);
			Assertions.assertEquals(Color.GREEN, graphics.getColor());
			list.paintLineNumber(graphics, 1, 40, 40, true);
			Assertions.assertEquals(Color.RED, graphics.getColor());
		} finally {
			graphics.dispose();
		}
	}


	@Test
	void testRefreshLineNumberLayout_mutableFormatter() {

		LineNumberList list = new LineNumberList(createTextArea("First\nSecond"));
		LineNumberFormatter formatter = Mockito.mock(LineNumberFormatter.class);
		Mockito.when(formatter.getMaxLength(Mockito.anyInt())).thenReturn(2);
		list.setLineNumberFormatter(formatter);
		int originalWidth = list.getPreferredSize().width;

		Mockito.when(formatter.getMaxLength(Mockito.anyInt())).thenReturn(8);
		list.refreshLineNumberLayout();
		Assertions.assertTrue(list.getPreferredSize().width > originalWidth);

		Mockito.when(formatter.getMaxLength(Mockito.anyInt())).thenReturn(2);
		list.refreshLineNumberLayout();
		Assertions.assertEquals(originalWidth, list.getPreferredSize().width);
	}


	/**
	 * Verifies that shrinking the document while the caret is on its last line
	 * doesn't cause a {@code BadLocationException} to be logged from a stale
	 * "current line" (issue 738).
	 */
	@Test
	void testCaretUpdate_documentShrinksWhileCaretOnLastLine() {

		RTextArea textArea = new RTextArea("This is a test\nwith 2 lines.\n");
		new LineNumberList(textArea); // Installs a caret listener on the text area
		textArea.setCaretPosition(textArea.getDocument().getLength());

		PrintStream origErr = System.err;
		ByteArrayOutputStream err = new ByteArrayOutputStream();
		System.setErr(new PrintStream(err));
		try {
			textArea.setText("One line");
		} finally {
			System.setErr(origErr);
		}

		Assertions.assertEquals("", err.toString());
	}
}
