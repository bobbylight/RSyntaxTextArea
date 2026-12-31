/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;


import java.awt.*;
import javax.swing.*;

import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the {@code RTextScrollPane} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class RTextScrollPaneTest {


	@Test
	void testConstructor_zeroArg() {
		RTextScrollPane sp = new RTextScrollPane();
		Assertions.assertNull(sp.getTextArea());
		// Line numbers will be false if no text area is passed in
		Assertions.assertFalse(sp.getLineNumbersEnabled());
	}


	@Test
	void testConstructor_oneArg_textArea() {
		RTextArea textArea = new RTextArea();
		RTextScrollPane sp = new RTextScrollPane(textArea);
		Assertions.assertEquals(textArea, sp.getTextArea());
		Assertions.assertTrue(sp.getLineNumbersEnabled());
	}


	@Test
	void testConstructor_twoArg_textArea() {
		RTextArea textArea = new RTextArea();
		RTextScrollPane sp = new RTextScrollPane(textArea, false);
		Assertions.assertEquals(textArea, sp.getTextArea());
		Assertions.assertFalse(sp.getLineNumbersEnabled());
	}


	@Test
	void testConstructor_threeArg() {
		RTextArea textArea = new RTextArea();
		RTextScrollPane sp = new RTextScrollPane(textArea, false, Color.GREEN);
		Assertions.assertEquals(textArea, sp.getTextArea());
		Assertions.assertFalse(sp.getLineNumbersEnabled());
		Assertions.assertEquals(Color.GREEN, sp.getGutter().getLineNumberColor());
	}


	@Test
	void testGetSetLineNumbersEnabled() {
		RTextArea textArea = new RTextArea();
		RTextScrollPane sp = new RTextScrollPane(textArea);
		Assertions.assertTrue(sp.getLineNumbersEnabled());
		sp.setLineNumbersEnabled(false);
		Assertions.assertFalse(sp.getLineNumbersEnabled());
	}


	@Test
	void testGetTextAreaa() {
		RTextArea textArea = new RTextArea();
		RTextScrollPane sp = new RTextScrollPane(textArea);
		Assertions.assertEquals(textArea, sp.getTextArea());
	}


	@Test
	void testIsSetFoldIndicatorEnabled() {
		RTextArea textArea = new RTextArea();
		RTextScrollPane sp = new RTextScrollPane(textArea);
		Assertions.assertFalse(sp.isFoldIndicatorEnabled());
		sp.setFoldIndicatorEnabled(true);
		Assertions.assertTrue(sp.isFoldIndicatorEnabled());
	}


	@Test
	void testIsSetIconRowHeaaderEnabled() {
		RTextArea textArea = new RTextArea();
		RTextScrollPane sp = new RTextScrollPane(textArea);
		Assertions.assertFalse(sp.isIconRowHeaderEnabled());
		sp.setIconRowHeaderEnabled(true);
		Assertions.assertTrue(sp.isIconRowHeaderEnabled());
	}


	@Test
	void testSetViewportView_newTextArea() {
		RTextScrollPane sp = new RTextScrollPane(new RTextArea());
		RTextArea textArea = new RTextArea(); // Second, new text area
		sp.setViewportView(textArea);
		Assertions.assertEquals(textArea, sp.getTextArea());
	}


	@Test
	void testSetViewportView_containsTextArea() {
		RTextScrollPane sp = new RTextScrollPane(new RTextArea());
		RTextArea textArea = new RTextArea(); // Second, new text area
		JPanel wrapper = new JPanel();
		wrapper.add(textArea);
		sp.setViewportView(wrapper);
		Assertions.assertEquals(textArea, sp.getTextArea());
	}


	@Test
	void testSetViewportView_error_noTextArea() {
		RTextScrollPane sp = new RTextScrollPane(new RTextArea());
		Assertions.assertThrows(IllegalArgumentException.class,
			() -> sp.setViewportView(new JPanel()));
	}


	@Test
	void testSetViewportView_afterZeroArgConstructor() {
		RTextScrollPane sp = new RTextScrollPane();
		assertGutterShowing(sp, false);
		sp.setViewportView(createTextArea(true));
		Assertions.assertTrue(sp.getLineNumbersEnabled());
		Assertions.assertTrue(sp.isFoldIndicatorEnabled());
		Assertions.assertFalse(sp.isIconRowHeaderEnabled());
		assertGutterShowing(sp, true);
	}


	@Test
	void testSetViewportView_sameLayoutAsPassingToConstructor() {
		RTextScrollPane expected = new RTextScrollPane(createTextArea(true));
		RTextScrollPane actual = new RTextScrollPane();
		actual.setViewportView(createTextArea(true));
		Assertions.assertEquals(expected.getPreferredSize(), actual.getPreferredSize());
	}


	@Test
	void testSetViewportView_lineNumbersDisabledBeforehand() {
		RTextScrollPane sp = new RTextScrollPane((Component)null, false);
		sp.setViewportView(createTextArea(false));
		Assertions.assertFalse(sp.getLineNumbersEnabled());
		assertGutterShowing(sp, false);
	}


	@Test
	void testSetViewportView_lineNumbersReEnabledBeforehand() {
		RTextScrollPane sp = new RTextScrollPane((Component)null, false);
		sp.setLineNumbersEnabled(true);
		sp.setViewportView(createTextArea(false));
		Assertions.assertTrue(sp.getLineNumbersEnabled());
		assertGutterShowing(sp, true);
	}


	@Test
	void testSetViewportView_iconRowHeaderEnabledBeforehand() {
		RTextScrollPane sp = new RTextScrollPane((Component)null, false);
		sp.setIconRowHeaderEnabled(true);
		sp.setViewportView(createTextArea(false));
		Assertions.assertTrue(sp.isIconRowHeaderEnabled());
		assertGutterShowing(sp, true);
	}


	@Test
	void testSetViewportView_newTextArea_keepsLineNumbersAndIconRowHeader() {
		RTextScrollPane sp = new RTextScrollPane(createTextArea(false), false);
		sp.setIconRowHeaderEnabled(true);
		sp.setViewportView(createTextArea(false));
		Assertions.assertFalse(sp.getLineNumbersEnabled());
		Assertions.assertTrue(sp.isIconRowHeaderEnabled());
	}


	@Test
	void testSetViewportView_newTextArea_foldIndicatorMatchesTextArea() {
		RTextScrollPane sp = new RTextScrollPane(createTextArea(false), false);
		assertGutterShowing(sp, false);

		sp.setViewportView(createTextArea(true));
		Assertions.assertTrue(sp.isFoldIndicatorEnabled());
		assertGutterShowing(sp, true);

		sp.setViewportView(createTextArea(false));
		Assertions.assertFalse(sp.isFoldIndicatorEnabled());
		assertGutterShowing(sp, false);

		sp.setViewportView(createTextArea(true));
		sp.setViewportView(new RTextArea()); // Doesn't support folding
		Assertions.assertFalse(sp.isFoldIndicatorEnabled());
	}


	@Test
	void testSetViewportView_sameTextArea_keepsFoldIndicatorSetting() {
		RSyntaxTextArea textArea = createTextArea(true);
		RTextScrollPane sp = new RTextScrollPane(textArea);
		sp.setFoldIndicatorEnabled(false);
		JPanel wrapper = new JPanel();
		wrapper.add(textArea);
		sp.setViewportView(wrapper);
		Assertions.assertFalse(sp.isFoldIndicatorEnabled());
	}


	@Test
	void testTogglingCodeFolding_updatesGutterVisibility() {
		RSyntaxTextArea textArea = createTextArea(false);
		RTextScrollPane sp = new RTextScrollPane(textArea, false);
		assertGutterShowing(sp, false);
		textArea.setCodeFoldingEnabled(true);
		assertGutterShowing(sp, true);
		textArea.setCodeFoldingEnabled(false);
		assertGutterShowing(sp, false);
	}


	private static void assertGutterShowing(RTextScrollPane sp, boolean expected) {
		JViewport rowHeader = sp.getRowHeader();
		boolean actual = rowHeader != null && rowHeader.getView() == sp.getGutter();
		Assertions.assertEquals(expected, actual);
	}


	private static RSyntaxTextArea createTextArea(boolean codeFolding) {
		RSyntaxTextArea textArea = new RSyntaxTextArea(20, 60);
		textArea.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_JAVA);
		textArea.setCodeFoldingEnabled(codeFolding);
		return textArea;
	}
}
