/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.Position;

import org.fife.ui.SwingRunnerExtension;
import org.fife.ui.rtextarea.DocumentRange;
import org.fife.ui.rtextarea.SmartHighlightPainter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@code SyntaxView} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class SyntaxViewTest extends AbstractRSyntaxTextAreaTest {


	@Test
	void testGetNextVisualPositionFrom_north_onFirstLine() throws BadLocationException {

		String content = "This is the text";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE, content);
		textArea.setCaretPosition(content.indexOf("is"));

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Position.Bias[] biasRet = new Position.Bias[1];

		// Pressing the up arrow on the top line moves the caret to offset 0
		int actual = view.getNextVisualPositionFrom(textArea.getCaretPosition(),
			Position.Bias.Backward, textArea.getBounds(), SwingConstants.NORTH, biasRet);
		Assertions.assertEquals(0, actual);
	}


	@Test
	void testGetNextVisualPositionFrom_south_onLastLine() throws BadLocationException {

		String content = "This is the text";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE, content);
		textArea.setCaretPosition(content.indexOf("is"));

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Position.Bias[] biasRet = new Position.Bias[1];

		// Pressing the up arrow on the top line moves the caret to offset 0
		int actual = view.getNextVisualPositionFrom(textArea.getCaretPosition(),
			Position.Bias.Forward, textArea.getBounds(), SwingConstants.SOUTH, biasRet);
		Assertions.assertEquals(content.length(), actual);
	}


	@Test
	void testGetTokenListForPhysicalLineAbove_foldingEnabled() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2");

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineAbove(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "1"));
	}


	@Test
	void testGetTokenListForPhysicalLineAbove_noFolding() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2");
		textArea.setCodeFoldingEnabled(false);

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineAbove(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "1"));
	}


	@Test
	void testGetTokenListForPhysicalLineBelow_foldingEnabled() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineBelow(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "3"));
	}


	@Test
	void testGetTokenListForPhysicalLineBelow_noFolding() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);

		int line2StartOffs = textArea.getLineStartOffset(2);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);
		Token token = view.getTokenListForPhysicalLineBelow(line2StartOffs);

		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "line"));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.WHITESPACE, " "));
		token = token.getNextToken();
		Assertions.assertTrue(token.is(TokenTypes.IDENTIFIER, "3"));
	}


	@Test
	void testModelToView_fiveArg_endOfText() throws BadLocationException {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);

		SyntaxView view = (SyntaxView)textArea.getUI().getRootView(textArea).getView(0);

		int offs0 = textArea.getText().indexOf("line 1");
		int offs1 = textArea.getText().length() + 1;
		Rectangle r = textArea.getVisibleRect();
		Shape result = view.modelToView(offs0, Position.Bias.Forward,
			offs1, Position.Bias.Backward,
			r);

		Assertions.assertNotNull(result);
	}


	@Test
	void testNextTabStop_offset0() {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);
		textArea.setCaretPosition(0);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		Assertions.assertTrue(view.nextTabStop(0, 0) > 0);
	}


	@Test
	void testNextTabStop_tabSize0() {

		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE,
			"line 0\nline 1\nline 2\nline 3");
		textArea.setCodeFoldingEnabled(false);
		textArea.setCaretPosition(0);
		textArea.setTabSize(0);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		Assertions.assertEquals(0, view.nextTabStop(0, 0), 0.001);
	}


	@Test
	void testPaintAppHighlightOverEmbeddedBackground() throws BadLocationException {
		String text = "<script>\ncount += 2;\nother += 3;\n</script>";
		RSyntaxTextArea textArea = createScriptTextArea(text);
		int start = text.indexOf("count");
		int nextLine = text.indexOf("other");
		SmartHighlightPainter painter = new SmartHighlightPainter(Color.MAGENTA);
		textArea.getHighlighter().addHighlight(start + 1, start + 2, painter);
		textArea.getHighlighter().addHighlight(start, nextLine + "other".length(), painter);
		int closingTag = text.indexOf("</script>");
		textArea.getHighlighter().addHighlight(closingTag, closingTag + 2, painter);

		BufferedImage image = paintTextArea(textArea);
		Assertions.assertEquals(Color.MAGENTA.getRGB(), getBackgroundPixel(textArea, image, start));
		Assertions.assertEquals(Color.MAGENTA.getRGB(), getBackgroundPixel(textArea, image, nextLine));
	}


	@Test
	void testPaintZeroLengthAppHighlightOverEmbeddedBackground() throws BadLocationException {
		String text = "<script>\ncount += 2;\n</script>";
		RSyntaxTextArea textArea = createScriptTextArea(text);
		int offset = text.indexOf("count") + 1;
		textArea.getHighlighter().addHighlight(offset, offset, new SmartHighlightPainter(Color.MAGENTA));

		BufferedImage image = paintTextArea(textArea);
		Rectangle bounds = textArea.modelToView2D(offset).getBounds();
		Assertions.assertEquals(Color.MAGENTA.getRGB(), image.getRGB(bounds.x, bounds.y + 1));
	}


	@Test
	void testPaintMarkAllOverSyntaxStyleBackground() throws BadLocationException {
		String text = "int count = (2);";
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, text);
		textArea.setSize(300, 80);
		textArea.setHighlightCurrentLine(false);
		textArea.setHighlightSecondaryLanguages(false);
		textArea.getSyntaxScheme().getStyle(TokenTypes.IDENTIFIER).background = Color.CYAN;
		textArea.getSyntaxScheme().getStyle(TokenTypes.SEPARATOR).background = Color.CYAN;
		textArea.setMarkAllHighlightColor(Color.MAGENTA);
		int start = text.indexOf("count");
		textArea.markAll(List.of(new DocumentRange(start, start + "count".length())));
		textArea.setAnimateBracketMatching(false);
		textArea.setMatchedBracketBGColor(Color.YELLOW);
		textArea.setMatchedBracketBorderColor(Color.YELLOW);
		textArea.setCaretPosition(text.indexOf('(') + 1);
		textArea.doBracketMatching();

		BufferedImage image = paintTextArea(textArea);
		Assertions.assertEquals(Color.MAGENTA.getRGB(), getBackgroundPixel(textArea, image, start));
		Assertions.assertEquals(Color.YELLOW.getRGB(), getBackgroundPixel(textArea, image, text.indexOf(')')));
	}


	@Test
	void testPaintWithCustomTokenPainterKeepsExistingPaintOrder() throws BadLocationException {
		String text = "<script>\ncount += 2;\n</script>";
		for (boolean wrap : new boolean[] { false, true }) {
			RSyntaxTextArea textArea = createScriptTextArea(text);
			textArea.setLineWrap(wrap);
			textArea.setTokenPainterFactory(area -> new DefaultTokenPainter() { });
			int start = text.indexOf("count");
			textArea.getHighlighter().addHighlight(start, start + "count".length(),
				new SmartHighlightPainter(Color.MAGENTA));

			Assertions.assertEquals(Color.CYAN.getRGB(), getBackgroundPixel(textArea, paintTextArea(textArea), start));
		}
	}


	@Test
	void testPaintKeepsEmbeddedBackgroundOnRowWithoutHighlights() throws BadLocationException {
		String text = "<script>\ncount += 2;\nother += 3;\n</script>";
		RSyntaxTextArea textArea = createScriptTextArea(text);
		int unmarked = text.indexOf("other");
		BufferedImage before = paintTextArea(textArea);

		int start = text.indexOf("count");
		textArea.getHighlighter().addHighlight(start, start + "count".length(),
			new SmartHighlightPainter(Color.MAGENTA));
		BufferedImage after = paintTextArea(textArea);

		Assertions.assertEquals(Color.CYAN.getRGB(), getBackgroundPixel(textArea, before, unmarked));
		Assertions.assertEquals(Color.CYAN.getRGB(), getBackgroundPixel(textArea, after, unmarked));
	}


	private static RSyntaxTextArea createScriptTextArea(String text) {
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_HTML, text);
		textArea.setSize(300, 100);
		textArea.setMarkOccurrences(false);
		textArea.setHighlightCurrentLine(false);
		textArea.setHighlightSecondaryLanguages(true);
		textArea.setSecondaryLanguageBackground(1, Color.CYAN);
		return textArea;
	}


	@Test
	void testPaint_foldedFolds() {

		RSyntaxTextArea textArea = createTextArea();
		// Fold one child fold so there is a mix of expanded and collapsed folds,
		// and there is > 1 line at all
		textArea.getFoldManager().getFold(0).getChild(0).setCollapsed(true);
		textArea.setCaretPosition(1);
		textArea.moveCaretPosition(textArea.getDocument().getLength() - 1);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		view.paint(createTestGraphics(), textArea.getVisibleRect());
	}


	@Test
	void testPaint_noSelection() {

		RSyntaxTextArea textArea = createTextArea("one two three");
		textArea.setEOLMarkersVisible(true);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		view.paint(createTestGraphics(), textArea.getVisibleRect());
	}


	@Test
	void testPaint_selection_selectionStartingInOneTokenAndEndingInAnother() {

		RSyntaxTextArea textArea = createTextArea("one two three");
		textArea.setCaretPosition(1);
		textArea.moveCaretPosition(5); // Between 't' and 'w'
		textArea.setEOLMarkersVisible(true);

		SyntaxView view = (SyntaxView) textArea.getUI().getRootView(textArea).getView(0);
		view.paint(createTestGraphics(), textArea.getVisibleRect());
	}
}
