/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;

import java.awt.*;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.beans.PropertyChangeEvent;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.event.CaretEvent;
import javax.swing.text.BadLocationException;
import javax.swing.text.Caret;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.Document;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@link RTextArea} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class RTextAreaTest {

	private IconGroup origIconGroup;


	@BeforeEach
	void setUp() {
		origIconGroup = RTextArea.getIconGroup();
	}


	@AfterEach
	void tearDown() {
		if (origIconGroup != null) {
			RTextArea.setIconGroup(origIconGroup);
		}
		RTextArea.loadMacro(null);
	}


	@Test
	void testAddLineHighlight_happyPath() throws BadLocationException {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		Object tag = textArea.addLineHighlight(1, Color.BLUE);
		Assertions.assertNotNull(tag);
	}


	@Test
	void testAddLineHighlight_errorOnInvalidLine() {
		RTextArea textArea = new RTextArea();
		Assertions.assertThrows(BadLocationException.class,
			() -> textArea.addLineHighlight(1, Color.BLUE));
	}


	@Test
	void testCanRedo() {
		RTextArea textArea = new RTextArea();
		Assertions.assertFalse(textArea.canRedo());
		textArea.replaceSelection("Hi");
		Assertions.assertFalse(textArea.canRedo());
		textArea.undoLastAction();
		Assertions.assertTrue(textArea.canRedo());
		textArea.redoLastAction();
		Assertions.assertFalse(textArea.canRedo());
	}


	@Test
	void testCanUndo() {
		RTextArea textArea = new RTextArea();
		Assertions.assertFalse(textArea.canUndo());
		textArea.replaceSelection("Hi");
		Assertions.assertTrue(textArea.canUndo());
		textArea.undoLastAction();
		Assertions.assertFalse(textArea.canUndo());
	}


	@Test
	void testCreateDefaultModel() {
		RTextArea textArea = new RTextArea();
		Assertions.assertInstanceOf(RDocument.class, textArea.createDefaultModel());
	}


	@Test
	void testDiscardAllEdits() {
		RTextArea textArea = new RTextArea();
		textArea.replaceSelection("Hi");
		Assertions.assertTrue(textArea.canUndo());
		textArea.discardAllEdits();
		Assertions.assertFalse(textArea.canUndo());
	}


	@Test
	void testGetAction_invalidActionValue() {
		Assertions.assertNull(RTextArea.getAction(-1));
		Assertions.assertNull(RTextArea.getAction(1000));
	}


	@Test
	void testGetAction_validActionValues() {

		// Actions are lazily instantiated on first RSTA creation
		new RTextArea();

		Assertions.assertNotNull(RTextArea.getAction(RTextArea.COPY_ACTION));
		Assertions.assertNotNull(RTextArea.getAction(RTextArea.CUT_ACTION));
		Assertions.assertNotNull(RTextArea.getAction(RTextArea.DELETE_ACTION));
		Assertions.assertNotNull(RTextArea.getAction(RTextArea.PASTE_ACTION));
		Assertions.assertNotNull(RTextArea.getAction(RTextArea.REDO_ACTION));
		Assertions.assertNotNull(RTextArea.getAction(RTextArea.SELECT_ALL_ACTION));
		Assertions.assertNotNull(RTextArea.getAction(RTextArea.UNDO_ACTION));
	}


	@Test
	void testGetCurrentMacro_nothingBeingRecorded() {
		Assertions.assertNull(RTextArea.getCurrentMacro());
	}


	@Test
	void testGetPopupMenu() {
		RTextArea textArea = new RTextArea();
		Assertions.assertNotNull(textArea.getPopupMenu());
	}


	@Test
	void testGetSetIconGroup() {
		RTextArea.setIconGroup(new IconGroup("test", "group"));
	}


	@Test
	void testGetSetToolTipSupplier() {
		RTextArea textArea = new RTextArea();
		Assertions.assertNull(textArea.getToolTipSupplier());
		textArea.setToolTipSupplier((textArea1, e) -> null);
		Assertions.assertNotNull(textArea.getToolTipSupplier());
	}


	@Test
	void testGetToolTipText_noToolTipSupplier() {
		RTextArea textArea = new RTextArea();
		MouseEvent e = new MouseEvent(textArea, 0, 0, 0, 3, 3, 1, false);
		Assertions.assertNull(textArea.getToolTipText(e));
	}


	@Test
	void testGetToolTipText_withToolTipSupplier() {

		String tip = "Tool tip text";
		RTextArea textArea = new RTextArea();
		textArea.setToolTipSupplier((textArea1, e) -> tip);

		MouseEvent e = new MouseEvent(textArea, 0, 0, 0, 3, 3, 1, false);
		Assertions.assertEquals(tip, textArea.getToolTipText(e));
	}


	@Test
	void testGetUndoManager() {
		final RUndoManager[] undoManager = new RUndoManager[1];
		RTextArea textArea = new RTextArea() {
			@Override
			protected RUndoManager createUndoManager() {
				RUndoManager um = new RUndoManager(this);
				return undoManager[0] = um;
			}
		};
		Assertions.assertEquals(undoManager[0], textArea.getUndoManager());
	}


	@Test
	void testMarkAllOnOccurrenceSearches() {
		RTextArea textArea = new RTextArea();
		Assertions.assertTrue(textArea.getMarkAllOnOccurrenceSearches());
		textArea.setMarkAllOnOccurrenceSearches(false);
		Assertions.assertFalse(textArea.getMarkAllOnOccurrenceSearches());
	}


	@Test
	void testRead_withDesc() throws IOException {

		StringReader sr = new StringReader("Test content");
		RTextArea textArea = new RTextArea();
		textArea.read(sr, "desc");

		Assertions.assertEquals("desc", textArea.getDocument().
			getProperty(Document.StreamDescriptionProperty));
		Assertions.assertEquals("Test content", textArea.getText());
	}


	@Test
	void testRecordingMacro_happyPath() {
		Assertions.assertFalse(RTextArea.isRecordingMacro());
		RTextArea.beginRecordingMacro();
		Assertions.assertTrue(RTextArea.isRecordingMacro());
		RTextArea.endRecordingMacro();
		Assertions.assertFalse(RTextArea.isRecordingMacro());
	}


	@Test
	void testRecordingMacro_endWhileNotRecording() {
		Assertions.assertFalse(RTextArea.isRecordingMacro());
		RTextArea.endRecordingMacro();
		Assertions.assertFalse(RTextArea.isRecordingMacro());
	}


	@Test
	void testRemoveAllLineHighlights() throws BadLocationException {

		RTextArea textArea = new RTextArea("line 1\nline 2");
		textArea.addLineHighlight(0, Color.BLUE);

		LineHighlightManager lhm = textArea.getLineHighlightManager();
		Assertions.assertEquals(1, lhm.getCurrentLineHighlightTags().size());

		textArea.removeAllLineHighlights();
		Assertions.assertEquals(0, lhm.getCurrentLineHighlightTags().size());
	}


	@Test
	void testRemoveLineHighlight() throws BadLocationException {

		RTextArea textArea = new RTextArea("line 1\nline 2");
		Object tag = textArea.addLineHighlight(0, Color.BLUE);

		LineHighlightManager lhm = textArea.getLineHighlightManager();
		Assertions.assertEquals(1, lhm.getCurrentLineHighlightTags().size());

		textArea.removeLineHighlight(tag);
		Assertions.assertEquals(0, lhm.getCurrentLineHighlightTags().size());
	}


	@Test
	void testReplaceRange_error_endBeforeStart() {
		RTextArea textArea = new RTextArea();
		Assertions.assertThrows(IllegalArgumentException.class,
			() -> textArea.replaceRange("replacement", 2, 1));
	}


	@Test
	void testReplaceRange_happyPath() {
		RTextArea textArea = new RTextArea("111");
		textArea.replaceRange("2", 1, 2);
		Assertions.assertEquals("121", textArea.getText());
	}


	@Test
	void testReplaceSelection_null() {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		textArea.setSelectionStart(1);
		textArea.setSelectionEnd(3);
		textArea.replaceSelection(null);
		Assertions.assertEquals("le 1\nline 2", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulatedWithWhiteSpace_insertMode() {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);
		textArea.setCaretPosition(0);
		textArea.replaceSelection("\t");
		Assertions.assertEquals("    line 1\nline 2", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulatedWithWhiteSpace_unevenOffset() {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);
		textArea.setCaretPosition(1);
		textArea.replaceSelection("\t");
		Assertions.assertEquals("l   ine 1\nline 2", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulatedWithWhiteSpace_twoTabs() {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);
		textArea.setCaretPosition(0);
		textArea.replaceSelection("\t\t");
		Assertions.assertEquals("        line 1\nline 2", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulatedWithWhiteSpace_mixedContent() {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);
		textArea.setCaretPosition(0);
		textArea.replaceSelection("\t\nadded");
		Assertions.assertEquals("    \naddedline 1\nline 2", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulatedWithWhiteSpace_overwriteMode() {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		textArea.setTabsEmulated(true);
		textArea.setTextMode(TextMode.OVERWRITE);
		textArea.setTabSize(4);
		textArea.setCaretPosition(0);
		textArea.replaceSelection("\t");
		Assertions.assertEquals("     1\nline 2", textArea.getText());
	}


	@Test
	void testConstructor_caretNotVisibleUntilFocused() {
		// Regression test for #727: a caret made visible at construction
		// starts a blink timer that is never stopped, keeping the JVM alive
		RTextArea textArea = new RTextArea("text");
		Assertions.assertFalse(textArea.getCaret().isVisible());
	}


	@Test
	void testSetTextMode_unfocused_doesNotMakeCaretVisible() {
		RTextArea textArea = new RTextArea("text");
		textArea.setTextMode(TextMode.OVERWRITE);
		Assertions.assertFalse(textArea.getCaret().isVisible());
		textArea.setTextMode(TextMode.INSERT);
		Assertions.assertFalse(textArea.getCaret().isVisible());
	}


	@Test
	void testSetActionProperties_charMnemonic_doNothingForInvalidAction() {
		RTextArea.setActionProperties(-1, "foo", 'x', null);
	}


	@Test
	void testSetActionProperties_intMnemonic_doNothingForInvalidAction() {
		RTextArea.setActionProperties(-1, "foo", -1, null);
	}


	@Test
	void testSetCaret() {
		RTextArea textArea = new RTextArea();
		Caret newCaret = new ConfigurableCaret();
		textArea.setCaret(newCaret);
		Assertions.assertEquals(newCaret, textArea.getCaret());
	}


	@Test
	void testSetCaretStyle_nullDoesntThrowException() {
		RTextArea textArea = new RTextArea();
		textArea.setCaretStyle(TextMode.INSERT, null);
	}


	@Test
	void testSetDocument_errorIfIncorrectType() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			RTextArea textArea = new RTextArea();
			textArea.setDocument(new DefaultStyledDocument());
		});
	}


	@Test
	void testSetPopupMenu() {
		RTextArea textArea = new RTextArea();
		JPopupMenu popup = new JPopupMenu();
		textArea.setPopupMenu(popup);
		Assertions.assertEquals(popup, textArea.getPopupMenu());
	}


	/**
	 * Returns the menu item in a popup menu for the given action.
	 */
	private static JMenuItem getMenuItem(JPopupMenu popup, int action) {
		Action a = RTextArea.getAction(action);
		for (Component c : popup.getComponents()) {
			if (c instanceof JMenuItem && ((JMenuItem)c).getAction() == a) {
				return (JMenuItem)c;
			}
		}
		throw new IllegalArgumentException("No menu item for action: " + action);
	}


	private static final int[] TYPING_ACTIONS = { RTextArea.UNDO_ACTION, RTextArea.REDO_ACTION,
		RTextArea.CUT_ACTION, RTextArea.PASTE_ACTION, RTextArea.DELETE_ACTION };


	@Test
	void testConfigurePopupMenu_editable_menuItemsMatchActionState() {
		RTextArea textArea = new RTextArea("text");
		JPopupMenu popup = textArea.getPopupMenu();

		textArea.configurePopupMenu(popup);

		for (int action : TYPING_ACTIONS) {
			Assertions.assertEquals(RTextArea.getAction(action).isEnabled(),
				getMenuItem(popup, action).isEnabled(), "Action: " + action);
		}
	}


	@Test
	void testConfigurePopupMenu_notEditable_disablesTypingActions() {
		RTextArea textArea = new RTextArea("text");
		textArea.setEditable(false);
		JPopupMenu popup = textArea.getPopupMenu();

		textArea.configurePopupMenu(popup);

		for (int action : TYPING_ACTIONS) {
			Assertions.assertFalse(getMenuItem(popup, action).isEnabled(), "Action: " + action);
		}
	}


	@Test
	void testConfigurePopupMenu_notEnabled_disablesTypingActions() {
		RTextArea textArea = new RTextArea("text");
		textArea.setEnabled(false);
		JPopupMenu popup = textArea.getPopupMenu();

		textArea.configurePopupMenu(popup);

		for (int action : TYPING_ACTIONS) {
			Assertions.assertFalse(getMenuItem(popup, action).isEnabled(), "Action: " + action);
		}
	}


	@Test
	void testConfigurePopupMenu_customPopupMenu() {
		RTextArea textArea = new RTextArea("text");
		JPopupMenu popup = new JPopupMenu();
		textArea.setPopupMenu(popup);

		// The default menu items were never created, so this is a no-op
		textArea.configurePopupMenu(popup);
		Assertions.assertEquals(0, popup.getComponentCount());
	}


	@Test
	void testSetActionProperties_validActions() {

		new RTextArea(); // Ensure shared actions are created
		int[] actions = { RTextArea.CUT_ACTION, RTextArea.COPY_ACTION, RTextArea.PASTE_ACTION,
			RTextArea.DELETE_ACTION, RTextArea.SELECT_ALL_ACTION };
		KeyStroke ks = KeyStroke.getKeyStroke("ctrl shift F12");

		for (int action : actions) {

			Action a = RTextArea.getAction(action);
			Object origName = a.getValue(Action.NAME);
			Object origDesc = a.getValue(Action.SHORT_DESCRIPTION);
			Object origAccelerator = a.getValue(Action.ACCELERATOR_KEY);
			Object origMnemonic = a.getValue(Action.MNEMONIC_KEY);

			try {
				RTextArea.setActionProperties(action, "New name", 'N', ks);
				Assertions.assertEquals("New name", a.getValue(Action.NAME));
				Assertions.assertEquals("New name", a.getValue(Action.SHORT_DESCRIPTION));
				Assertions.assertEquals(ks, a.getValue(Action.ACCELERATOR_KEY));
				Assertions.assertEquals((int)'N', a.getValue(Action.MNEMONIC_KEY));
			} finally {
				a.putValue(Action.NAME, origName);
				a.putValue(Action.SHORT_DESCRIPTION, origDesc);
				a.putValue(Action.ACCELERATOR_KEY, origAccelerator);
				a.putValue(Action.MNEMONIC_KEY, origMnemonic);
			}
		}
	}


	@Test
	void testSetActionProperties_undoAndRedoAreIgnored() {

		new RTextArea(); // Ensure shared actions are created

		for (int action : new int[] { RTextArea.UNDO_ACTION, RTextArea.REDO_ACTION }) {
			Action a = RTextArea.getAction(action);
			Object origName = a.getValue(Action.NAME);
			RTextArea.setActionProperties(action, "New name", 'N', null);
			Assertions.assertEquals(origName, a.getValue(Action.NAME));
		}
	}


	@Test
	void testPrint() {
		RTextArea textArea = new RTextArea("line 1\nline 2");
		Graphics2D g = new BufferedImage(800, 1000,
			BufferedImage.TYPE_INT_ARGB).createGraphics();
		PageFormat pageFormat = new PageFormat();

		try {
			Assertions.assertEquals(Printable.PAGE_EXISTS,
				textArea.print(g, pageFormat, 0));
			Assertions.assertEquals(Printable.NO_SUCH_PAGE,
				textArea.print(g, pageFormat, 1));
		} finally {
			g.dispose();
		}
	}


	/**
	 * A text area that records calls to {@code setDragEnabled()} instead of
	 * changing the real value, since enabling drag throws in headless
	 * environments.
	 */
	private static final class DragTrackingTextArea extends RTextArea {

		private final List<Boolean> dragEnabledCalls = new ArrayList<>();
		private boolean dragEnabled;

		DragTrackingTextArea(boolean dragEnabled) {
			super("line 1\nline 2");
			setBounds(0, 0, 200, 200);
			this.dragEnabled = dragEnabled;
		}

		@Override
		public boolean getDragEnabled() {
			return dragEnabled;
		}

		@Override
		public void setDragEnabled(boolean enabled) {
			// Called from the super constructor before our fields are set
			if (dragEnabledCalls != null) {
				dragEnabledCalls.add(enabled);
				dragEnabled = enabled;
			}
		}
	}


	private static MouseEvent createMouseEvent(Component source, int id, int modifiers,
			int clickCount, boolean popupTrigger) {
		return new MouseEvent(source, id, 0, modifiers, 5, 5, clickCount, popupTrigger,
			MouseEvent.BUTTON1);
	}


	@Test
	void testProcessMouseEvent_tripleClick_disablesDragTemporarily() {
		DragTrackingTextArea textArea = new DragTrackingTextArea(true);

		textArea.processMouseEvent(createMouseEvent(textArea, MouseEvent.MOUSE_PRESSED,
			MouseEvent.BUTTON1_DOWN_MASK, 3, false));

		Assertions.assertEquals(List.of(false, true), textArea.dragEnabledCalls);
		Assertions.assertTrue(textArea.getDragEnabled());
	}


	@Test
	void testProcessMouseEvent_singleClick_dragUntouched() {
		DragTrackingTextArea textArea = new DragTrackingTextArea(true);

		textArea.processMouseEvent(createMouseEvent(textArea, MouseEvent.MOUSE_PRESSED,
			MouseEvent.BUTTON1_DOWN_MASK, 1, false));

		Assertions.assertTrue(textArea.dragEnabledCalls.isEmpty());
	}


	@Test
	void testProcessMouseEvent_tripleClick_dragDisabled_dragUntouched() {
		DragTrackingTextArea textArea = new DragTrackingTextArea(false);

		textArea.processMouseEvent(createMouseEvent(textArea, MouseEvent.MOUSE_PRESSED,
			MouseEvent.BUTTON1_DOWN_MASK, 3, false));

		Assertions.assertTrue(textArea.dragEnabledCalls.isEmpty());
	}


	/**
	 * A popup menu that records when it's shown, rather than actually
	 * showing (which requires a showing invoker).
	 */
	private static final class RecordingPopupMenu extends JPopupMenu {

		private boolean shown;

		@Override
		public void show(Component invoker, int x, int y) {
			shown = true;
		}
	}


	@Test
	void testMouseListener_focusGained_withSelection_enablesCutAndCopy() {
		RTextArea textArea = new RTextArea("text");
		textArea.select(0, 2);

		textArea.createMouseListener().focusGained(new FocusEvent(
			textArea, FocusEvent.FOCUS_GAINED));

		Assertions.assertTrue(RTextArea.getAction(RTextArea.CUT_ACTION).isEnabled());
		Assertions.assertTrue(RTextArea.getAction(RTextArea.COPY_ACTION).isEnabled());
	}


	@Test
	void testMouseListener_focusGained_noSelection_disablesCutAndCopy() {
		RTextArea textArea = new RTextArea("text");

		textArea.createMouseListener().focusGained(new FocusEvent(
			textArea, FocusEvent.FOCUS_GAINED));

		Assertions.assertFalse(RTextArea.getAction(RTextArea.CUT_ACTION).isEnabled());
		Assertions.assertFalse(RTextArea.getAction(RTextArea.COPY_ACTION).isEnabled());
	}


	@Test
	void testMouseListener_mouseDraggedAndPressed_firesCaretUpdateOnlyForButton1() {
		RTextArea textArea = new RTextArea("text");
		textArea.select(1, 3);
		List<CaretEvent> events = new ArrayList<>();
		textArea.addCaretListener(events::add);
		RTextAreaBase.RTAMouseListener listener = textArea.createMouseListener();

		listener.mouseDragged(createMouseEvent(textArea, MouseEvent.MOUSE_DRAGGED,
			MouseEvent.BUTTON1_DOWN_MASK, 0, false));
		listener.mousePressed(createMouseEvent(textArea, MouseEvent.MOUSE_PRESSED,
			MouseEvent.BUTTON1_DOWN_MASK, 1, false));
		Assertions.assertEquals(2, events.size());
		Assertions.assertEquals(3, events.get(0).getDot());
		Assertions.assertEquals(1, events.get(0).getMark());

		// Other buttons don't fire caret events
		listener.mouseDragged(createMouseEvent(textArea, MouseEvent.MOUSE_DRAGGED,
			MouseEvent.BUTTON3_DOWN_MASK, 0, false));
		listener.mousePressed(createMouseEvent(textArea, MouseEvent.MOUSE_PRESSED,
			MouseEvent.BUTTON3_DOWN_MASK, 1, false));
		Assertions.assertEquals(2, events.size());
	}


	@Test
	void testMouseListener_mousePressed_popupTrigger_showsPopup() {
		RTextArea textArea = new RTextArea("text");
		RecordingPopupMenu popup = new RecordingPopupMenu();
		textArea.setPopupMenu(popup);
		MouseEvent e = createMouseEvent(textArea, MouseEvent.MOUSE_PRESSED, 0, 1, true);

		textArea.createMouseListener().mousePressed(e);

		Assertions.assertTrue(popup.shown);
		Assertions.assertTrue(e.isConsumed());
	}


	@Test
	void testMouseListener_mouseReleased_popupTrigger_showsPopup() {
		RTextArea textArea = new RTextArea("text");
		RecordingPopupMenu popup = new RecordingPopupMenu();
		textArea.setPopupMenu(popup);
		MouseEvent e = createMouseEvent(textArea, MouseEvent.MOUSE_RELEASED, 0, 1, true);

		textArea.createMouseListener().mouseReleased(e);

		Assertions.assertTrue(popup.shown);
		Assertions.assertTrue(e.isConsumed());
	}


	@Test
	void testMouseListener_mouseReleased_notPopupTrigger_doesNothing() {
		RTextArea textArea = new RTextArea("text");
		RecordingPopupMenu popup = new RecordingPopupMenu();
		textArea.setPopupMenu(popup);
		MouseEvent e = createMouseEvent(textArea, MouseEvent.MOUSE_RELEASED, 0, 1, false);

		textArea.createMouseListener().mouseReleased(e);

		Assertions.assertFalse(popup.shown);
		Assertions.assertFalse(e.isConsumed());
	}


	@Test
	void testMouseListener_popupTrigger_noPopupMenu() {
		RTextArea textArea = new RTextArea("text");
		textArea.setPopupMenu(null);
		MouseEvent e = createMouseEvent(textArea, MouseEvent.MOUSE_RELEASED, 0, 1, true);

		textArea.createMouseListener().mouseReleased(e);

		Assertions.assertFalse(e.isConsumed());
	}


	@Test
	void testReplaceRange_error_invalidRange() {
		RTextArea textArea = new RTextArea("abc");
		Assertions.assertThrows(IllegalArgumentException.class,
			() -> textArea.replaceRange("x", 2, 10));
	}


	@Test
	void testReplaceSelection_overwriteMode_notLastLine_doesNotOverwriteNewline() {
		RTextArea textArea = new RTextArea("abc\ndef");
		textArea.setTextMode(TextMode.OVERWRITE);

		textArea.setCaretPosition(1);
		textArea.replaceSelection("XY");
		Assertions.assertEquals("aXY\ndef", textArea.getText());

		textArea.setCaretPosition(1);
		textArea.replaceSelection("WXYZ");
		Assertions.assertEquals("aWXYZ\ndef", textArea.getText());
	}


	@Test
	void testReplaceSelection_overwriteMode_lastLine() {
		RTextArea textArea = new RTextArea("abc\ndef");
		textArea.setTextMode(TextMode.OVERWRITE);

		textArea.setCaretPosition(5);
		textArea.replaceSelection("XYZW");
		Assertions.assertEquals("abc\ndXYZW", textArea.getText());
	}


	@Test
	void testReplaceSelection_overwriteMode_atEndOfLine_inserts() {
		RTextArea textArea = new RTextArea("abc\ndef");
		textArea.setTextMode(TextMode.OVERWRITE);

		textArea.setCaretPosition(3);
		textArea.replaceSelection("Q");
		Assertions.assertEquals("abcQ\ndef", textArea.getText());
	}


	@Test
	void testReplaceSelection_overwriteMode_withSelection_replacesSelection() {
		RTextArea textArea = new RTextArea("abcdef");
		textArea.setTextMode(TextMode.OVERWRITE);

		textArea.select(1, 4);
		textArea.replaceSelection("X");
		Assertions.assertEquals("aXef", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulated_tabEarlierInLine() {
		RTextArea textArea = new RTextArea("x\ty");
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);
		textArea.setCaretPosition(3);

		textArea.replaceSelection("\t");

		// "y" is 1 char past the existing tab stop, so 3 spaces to the next
		Assertions.assertEquals("x\ty   ", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulated_textBeforeFirstTab() {
		RTextArea textArea = new RTextArea();
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);

		textArea.replaceSelection("ab\tc");

		Assertions.assertEquals("ab  c", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulated_textBeforeFirstTab_unevenOffset() {
		RTextArea textArea = new RTextArea("x");
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);
		textArea.setCaretPosition(1);

		textArea.replaceSelection("a\tb\tc");

		Assertions.assertEquals("xa  b   c", textArea.getText());
	}


	@Test
	void testReplaceSelection_tabsEmulated_newlineBeforeFirstTab() {
		RTextArea textArea = new RTextArea("xyz");
		textArea.setTabsEmulated(true);
		textArea.setTabSize(4);
		textArea.setCaretPosition(3);

		textArea.replaceSelection("ab\ncde\tf");

		Assertions.assertEquals("xyzab\ncde f", textArea.getText());
	}


	@Test
	void testSetMarkAllHighlightColor_firesPropertyChange() {
		RTextArea textArea = new RTextArea("foo bar foo");
		textArea.markAll(List.of(new DocumentRange(0, 3)));
		List<PropertyChangeEvent> events = new ArrayList<>();
		textArea.addPropertyChangeListener(RTextArea.MARK_ALL_COLOR_PROPERTY, events::add);

		textArea.setMarkAllHighlightColor(Color.RED);

		Assertions.assertEquals(Color.RED, textArea.getMarkAllHighlightColor());
		Assertions.assertEquals(1, events.size());

		// Setting the same color again does nothing
		textArea.setMarkAllHighlightColor(Color.RED);
		Assertions.assertEquals(1, events.size());
	}


	@Test
	void testUpdateUI_withPopupMenu() {
		RTextArea textArea = new RTextArea("text");
		JPopupMenu popup = textArea.getPopupMenu();

		textArea.updateUI();

		Assertions.assertSame(popup, textArea.getPopupMenu());
		Assertions.assertNotNull(textArea.getUI());
	}


}
