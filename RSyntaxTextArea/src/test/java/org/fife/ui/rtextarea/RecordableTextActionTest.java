/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;

import java.awt.event.ActionEvent;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link RecordableTextAction} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class RecordableTextActionTest {


	/**
	 * A minimal action that does nothing.
	 */
	private static class TestAction extends RecordableTextAction {

		TestAction(String name) {
			super(name);
		}

		TestAction(String name, Integer mnemonic) {
			super(name, null, null, mnemonic, null);
		}

		@Override
		public void actionPerformedImpl(ActionEvent e, RTextArea textArea) {
			// Do nothing
		}
	}


	@Test
	void testGetMacroID_defaultsToConstructionName() {
		Assertions.assertEquals("test-action", new TestAction("test-action").getMacroID());
	}


	@Test
	void testGetMacroID_fullConstructor() {
		Assertions.assertEquals("test-action", new TestAction("test-action", 0).getMacroID());
	}


	@Test
	void testGetMacroID_unchangedWhenRenamed() {
		TestAction action = new TestAction("test-action");
		action.setName("Test Action");
		Assertions.assertEquals("Test Action", action.getName());
		Assertions.assertEquals("test-action", action.getMacroID());
	}
}
