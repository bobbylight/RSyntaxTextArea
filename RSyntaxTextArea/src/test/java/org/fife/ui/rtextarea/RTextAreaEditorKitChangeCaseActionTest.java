/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;

import java.awt.event.ActionEvent;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@link RTextAreaEditorKit.ChangeCaseAction} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class RTextAreaEditorKitChangeCaseActionTest {


	/**
	 * Replaces text with "x"s, and records whether it was called.
	 */
	private static class TestChangeCaseAction extends RTextAreaEditorKit.ChangeCaseAction {

		private boolean called;

		TestChangeCaseAction() {
			super("test");
		}

		@Override
		protected String changeCase(String text) {
			called = true;
			return "x".repeat(text.length());
		}
	}


	@Test
	void testActionPerformedImpl_happyPath() {

		RTextArea textArea = new RTextArea("hello world");
		textArea.setSelectionStart(2);
		textArea.setSelectionEnd(5);

		TestChangeCaseAction action = new TestChangeCaseAction();
		action.actionPerformedImpl(new ActionEvent(textArea, 0, "command"), textArea);

		Assertions.assertTrue(action.called);
		Assertions.assertEquals("hexxx world", textArea.getText());
	}


	@Test
	void testActionPerformedImpl_noSelection() {

		RTextArea textArea = new RTextArea("hello world");
		textArea.setCaretPosition(2);

		TestChangeCaseAction action = new TestChangeCaseAction();
		action.actionPerformedImpl(new ActionEvent(textArea, 0, "command"), textArea);

		Assertions.assertEquals("hello world", textArea.getText());
	}


	@Test
	void testActionPerformedImpl_notEditable() {

		RTextArea textArea = new RTextArea("hello world");
		textArea.setSelectionStart(2);
		textArea.setSelectionEnd(5);
		textArea.setEditable(false);

		TestChangeCaseAction action = new TestChangeCaseAction();
		action.actionPerformedImpl(new ActionEvent(textArea, 0, "command"), textArea);

		Assertions.assertFalse(action.called);
		Assertions.assertEquals("hello world", textArea.getText());
	}


	@Test
	void testGetMacroID() {
		Assertions.assertEquals("test", new TestChangeCaseAction().getMacroID());
	}
}
