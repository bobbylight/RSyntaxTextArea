/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import javax.swing.text.BadLocationException;

import org.fife.ui.SwingRunnerExtension;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for {@code RTextAreaUI}.
 */
@ExtendWith(SwingRunnerExtension.class)
class RTextAreaUITest extends AbstractRTextAreaTest {

	@Test
	void testCreateUI_error_notRTextArea() {
		Assertions.assertThrows(IllegalArgumentException.class,
			() -> RTextAreaUI.createUI(new JTextArea()));
	}

	@Test
	void testCreateUI_happyPath() {
		Assertions.assertDoesNotThrow(() -> RTextAreaUI.createUI(new RTextArea()));
	}

	@Test
	void testInstallDefaults_doesNotOverrideRegularFont() {

		RTextArea textArea = new RTextArea();
		Font oldFont = new Font(FontUIResource.DIALOG, FontUIResource.ITALIC, 23);
		textArea.setFont(oldFont);

		RTextAreaUI ui = (RTextAreaUI)textArea.getUI();
		ui.installDefaults();
		Assertions.assertEquals(oldFont, textArea.getFont());
	}

	@Test
	void testInstallDefaults_overridesFontUIResource() {

		RTextArea textArea = new RTextArea();
		Font oldFont = new FontUIResource(FontUIResource.DIALOG, FontUIResource.ITALIC, 23);
		textArea.setFont(oldFont);

		RTextAreaUI ui = (RTextAreaUI)textArea.getUI();
		ui.installDefaults();
		Assertions.assertEquals(RTextArea.getDefaultFont(), textArea.getFont());
	}

	@Test
	void testInstallDefaults_overridesNullFont() {

		RTextArea textArea = new RTextArea();
		textArea.setFont(null);

		RTextAreaUI ui = (RTextAreaUI)textArea.getUI();
		ui.installDefaults();
		Assertions.assertEquals(RTextArea.getDefaultFont(), textArea.getFont());
	}

	@Test
	void testInstallUI_error_notRTextArea() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			RTextAreaUI ui = new RTextAreaUI(new RTextArea());
			ui.installUI(new JTextArea());
		}, "RTextAreaUI needs an instance of RTextArea!");
	}

	@Test
	void testInstallUI_happyPath() {
		Assertions.assertDoesNotThrow(() -> {
			RTextArea textArea = new RTextArea();
			RTextAreaUI ui = new RTextAreaUI(textArea);
			ui.installUI(textArea);
		});
	}

	@Test
	void testPaintBackground_nullBackground_noError() {
		Assertions.assertDoesNotThrow(() -> {
			RTextArea textArea = new RTextArea();
			RTextAreaUI ui = new RTextAreaUI(textArea);
			ui.installUI(textArea);
			textArea.setBackground(null);
			ui.paintBackground(createTestGraphics());
		});
	}

	@Test
	void testPaintCurrentLineHighlight_false() {
		Assertions.assertDoesNotThrow(() -> {
			RTextArea textArea = new RTextArea();
			RTextAreaUI ui = new RTextAreaUI(textArea);
			ui.installUI(textArea);
			textArea.setHighlightCurrentLine(false);
			ui.paintCurrentLineHighlight(createTestGraphics(), textArea.getVisibleRect());
		});
	}

	@Test
	void testPaintCurrentLineHighlight_true() {
		Assertions.assertDoesNotThrow(() -> {
			RTextArea textArea = new RTextArea();
			RTextAreaUI ui = new RTextAreaUI(textArea);
			ui.installUI(textArea);
			textArea.setHighlightCurrentLine(true);
			ui.paintCurrentLineHighlight(createTestGraphics(), textArea.getVisibleRect());
		});
	}

	@Test
	void testPaintCurrentLineHighlight_true_andFadeCurrentLineHighlight() {
		Assertions.assertDoesNotThrow(() -> {
			RTextArea textArea = new RTextArea();
			RTextAreaUI ui = new RTextAreaUI(textArea);
			ui.installUI(textArea);
			textArea.setHighlightCurrentLine(true);
			textArea.setFadeCurrentLineHighlight(true);
			ui.paintCurrentLineHighlight(createTestGraphics(), textArea.getVisibleRect());
		});
	}

	/**
	 * Paints a text area with a highlight on its first line, and the caret on
	 * that line.
	 *
	 * @param lineHighlight The line highlight's color.
	 * @param overCurrentLine Whether it's painted over the current line highlight.
	 * @return The color of the first line's background.
	 */
	private static Color paintHighlightedCurrentLine(Color lineHighlight, boolean overCurrentLine)
			throws BadLocationException {

		RTextArea textArea = new RTextArea("one\ntwo");
		textArea.setSize(200, 200);
		textArea.setCaretPosition(0);
		textArea.setCurrentLineHighlightColor(Color.BLUE);
		textArea.setLineHighlightsOverCurrentLine(overCurrentLine);
		textArea.addLineHighlight(0, lineHighlight);

		BufferedImage image = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		textArea.paint(g);
		g.dispose();
		return new Color(image.getRGB(190, textArea.getInsets().top + 2));
	}

	@Test
	void testPaintEditorAugmentations_lineHighlightOverCurrentLine() throws BadLocationException {
		Assertions.assertEquals(Color.RED, paintHighlightedCurrentLine(Color.RED, true));
	}

	@Test
	void testPaintEditorAugmentations_lineHighlightOverCurrentLine_translucent() throws BadLocationException {
		Color actual = paintHighlightedCurrentLine(new Color(255, 0, 0, 128), true);
		Assertions.assertEquals(128, actual.getRed(), 2);
		Assertions.assertEquals(0, actual.getGreen(), 2);
		Assertions.assertEquals(127, actual.getBlue(), 2);
	}

	@Test
	void testPaintEditorAugmentations_currentLineOverLineHighlight() throws BadLocationException {
		Assertions.assertEquals(Color.BLUE, paintHighlightedCurrentLine(Color.RED, false));
	}

	@Test
	void testPaintMarginLine_false() {
		Assertions.assertDoesNotThrow(() -> {
			RTextArea textArea = new RTextArea();
			RTextAreaUI ui = new RTextAreaUI(textArea);
			ui.installUI(textArea);
			textArea.setMarginLineEnabled(false);
			ui.paintMarginLine(createTestGraphics(), textArea.getVisibleRect());
		});
	}

	@Test
	void testPaintMarginLine_true() {
		Assertions.assertDoesNotThrow(() -> {
			RTextArea textArea = new RTextArea();
			RTextAreaUI ui = new RTextAreaUI(textArea);
			ui.installUI(textArea);
			textArea.setMarginLineEnabled(true);
			ui.paintMarginLine(createTestGraphics(), textArea.getVisibleRect());
		});
	}
}
