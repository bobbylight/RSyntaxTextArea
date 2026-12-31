/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputMethodEvent;
import java.awt.font.TextHitInfo;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.text.AttributedString;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultEditorKit;

import org.fife.ui.SwingRunnerExtension;
import org.fife.ui.rtextarea.ConfigurableCaret;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the caret moving before the view knows about a change to the
 * document.  Swing doesn't guarantee the order document listeners are notified
 * in, and it changes if the caret is replaced, which Swing itself does
 * temporarily when composing text, e.g. with dead keys (issue 352).
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class CaretNotifiedBeforeViewTest extends AbstractRSyntaxTextAreaTest {

	private static final String CODE = "one\ntwo\nthree\nfour";

	private PrintStream origErr;
	private ByteArrayOutputStream err;


	@BeforeEach
	void setUp() {
		origErr = System.err;
		err = new ByteArrayOutputStream();
		System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
	}


	@AfterEach
	void tearDown() {
		System.setErr(origErr);
	}


	/**
	 * Verifies nothing was logged, and the current line highlight is on the
	 * caret's line.
	 */
	private void assertHighlightCorrect(TestTextArea textArea) throws BadLocationException {
		Assertions.assertEquals("", err.toString(StandardCharsets.UTF_8));
		Assertions.assertEquals(textArea.yForLineContaining(textArea.getCaretPosition()),
			textArea.getHighlightY());
	}


	/**
	 * Simulates typing a dead key.
	 *
	 * @param committed Whether the text is final, or still being composed.
	 */
	private static void compose(TestTextArea textArea, String text, boolean committed) {
		textArea.dispatchEvent(new InputMethodEvent(textArea, InputMethodEvent.INPUT_METHOD_TEXT_CHANGED,
			new AttributedString(text).getIterator(), committed ? text.length() : 0,
			TextHitInfo.leading(0), null));
	}


	private static TestTextArea createTextArea(int caretPosition) {
		TestTextArea textArea = new TestTextArea();
		textArea.setLineWrap(true);
		RTextScrollPane scrollPane = new RTextScrollPane(textArea); // Adds a gutter
		scrollPane.setBounds(0, 0, 400, 400);
		scrollPane.doLayout();
		textArea.setBounds(0, 0, 300, 300);
		textArea.addNotify();
		textArea.setCaretPosition(caretPosition);
		return textArea;
	}


	private static void paint(TestTextArea textArea) {
		Graphics g = createTestGraphics(300, 300);
		textArea.paintComponent(g);
		g.dispose();
	}


	private static void pressEnter(TestTextArea textArea) {
		textArea.getActionMap().get(DefaultEditorKit.insertBreakAction).actionPerformed(
			new ActionEvent(textArea, ActionEvent.ACTION_PERFORMED, "\n"));
	}


	/**
	 * Replaces the caret, after which it's notified of document changes before
	 * the view is.
	 */
	private static void replaceCaret(TestTextArea textArea) {
		int dot = textArea.getCaretPosition();
		textArea.setCaret(new ConfigurableCaret());
		textArea.setCaretPosition(dot);
	}


	private static void runPendingEvents() {
		SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
		SwingUtilities.invokeLater(loop::exit);
		loop.enter();
	}


	@Test
	void testEnter_afterDeadKey_atEnd() throws BadLocationException {
		TestTextArea textArea = createTextArea(CODE.length());
		compose(textArea, "^", false);
		compose(textArea, "^", true);
		pressEnter(textArea);
		Assertions.assertEquals(CODE + "^\n", textArea.getText());
		runPendingEvents();
		assertHighlightCorrect(textArea);
	}


	@Test
	void testEnter_whileComposing() throws BadLocationException {
		TestTextArea textArea = createTextArea(CODE.length());
		compose(textArea, "^", false);
		pressEnter(textArea);
		runPendingEvents();
		assertHighlightCorrect(textArea);
	}


	@Test
	void testEnter_afterCaretReplaced_inMiddle() throws BadLocationException {
		TestTextArea textArea = createTextArea(5); // Inside "two"
		replaceCaret(textArea);
		pressEnter(textArea);
		runPendingEvents();
		assertHighlightCorrect(textArea);
	}


	@Test
	void testEnter_afterCaretReplaced_highlightCorrectWhenPaintedFirst() throws BadLocationException {
		TestTextArea textArea = createTextArea(5);
		replaceCaret(textArea);
		pressEnter(textArea);
		paint(textArea); // Before any pending events run
		assertHighlightCorrect(textArea);
	}


	@Test
	void testRemoveLines_afterCaretReplaced() throws BadLocationException {
		TestTextArea textArea = createTextArea(CODE.length());
		replaceCaret(textArea);
		textArea.replaceRange(null, 2, 10);
		runPendingEvents();
		assertHighlightCorrect(textArea);
	}


	@Test
	void testMoveCaret_afterCaretReplaced_highlightUpdatedImmediately() throws BadLocationException {
		TestTextArea textArea = createTextArea(0);
		replaceCaret(textArea);
		textArea.setCaretPosition(CODE.length());
		assertHighlightCorrect(textArea);
	}


	@Test
	void testEnter_caretNotReplaced_highlightUpdatedImmediately() throws BadLocationException {
		TestTextArea textArea = createTextArea(CODE.length());
		pressEnter(textArea);
		assertHighlightCorrect(textArea);
	}


	/**
	 * A text area that exposes where the current line highlight is painted.
	 */
	private static final class TestTextArea extends RSyntaxTextArea {

		TestTextArea() {
			super(CODE);
		}

		int getHighlightY() {
			return getCurrentCaretY();
		}

		@Override
		public Graphics getGraphics() {
			return createTestGraphics(300, 300);
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
		}
	}

}
