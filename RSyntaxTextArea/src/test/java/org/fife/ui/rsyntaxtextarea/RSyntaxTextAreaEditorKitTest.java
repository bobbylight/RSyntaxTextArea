/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.event.ActionEvent;
import javax.swing.Action;
import javax.swing.text.DefaultEditorKit;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@code RSyntaxTextAreaEditorKit} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class RSyntaxTextAreaEditorKitTest {

	@Test
	void testCreateDefaultDocument() {
		RSyntaxTextAreaEditorKit kit = new RSyntaxTextAreaEditorKit();
		Assertions.assertInstanceOf(RSyntaxDocument.class, kit.createDefaultDocument());
	}

	@Test
	void testGetString_validString() {
		Assertions.assertNotNull(RSyntaxTextAreaEditorKit.getString("ContextMenu.Folding"));
	}

	@Test
	void testEndWordAction_movesCaretWithoutSelecting() {
		RSyntaxTextArea textArea = new RSyntaxTextArea("hello world");
		textArea.setCaretPosition(1);
		performAction(textArea, DefaultEditorKit.endWordAction);
		Assertions.assertEquals(5, textArea.getCaretPosition());
		Assertions.assertNull(textArea.getSelectedText());
	}

	@Test
	void testSelectionEndWordAction_extendsSelection() {
		RSyntaxTextArea textArea = new RSyntaxTextArea("hello world");
		textArea.setCaretPosition(1);
		performAction(textArea, DefaultEditorKit.selectionEndWordAction);
		Assertions.assertEquals(5, textArea.getCaretPosition());
		Assertions.assertEquals("ello", textArea.getSelectedText());
	}

	/**
	 * Performs the action registered under the given name in a text area's
	 * action map, the way a key binding would.
	 */
	private static void performAction(RSyntaxTextArea textArea, String name) {
		Action action = textArea.getActionMap().get(name);
		Assertions.assertNotNull(action, "No action named " + name);
		action.actionPerformed(new ActionEvent(textArea, ActionEvent.ACTION_PERFORMED, name));
	}
}
