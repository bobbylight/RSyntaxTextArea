/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.awt.event.ActionEvent;
import javax.swing.text.DefaultEditorKit;

import org.fife.ui.SwingRunnerExtension;
import org.fife.ui.rtextarea.RTextAreaEditorKit;
import org.fife.ui.rtextarea.RecordableTextAction;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Verifies that the word-related actions in {@link RSyntaxTextAreaEditorKit}
 * use the identifier characters of the language at the caret, in files that
 * contain more than one language (see #847).
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class RSyntaxTextAreaEditorKitWordActionsLanguageTest {

	/**
	 * Syntax styles, and text that starts a language in them in which '$' is
	 * an identifier character, but '.' and '-' aren't.
	 */
	private static final String[][] EMBEDDED_LANGUAGES = {
		{ SyntaxConstants.SYNTAX_STYLE_HTML, "<script>" },
		{ SyntaxConstants.SYNTAX_STYLE_HANDLEBARS, "<script>" },
		{ SyntaxConstants.SYNTAX_STYLE_JSP, "<script>" },
		{ SyntaxConstants.SYNTAX_STYLE_JSP, "<% " },
		{ SyntaxConstants.SYNTAX_STYLE_PHP, "<script>" },
		{ SyntaxConstants.SYNTAX_STYLE_PHP, "<?php " },
	};

	private static final String[] MARKUP_STYLES = {
		SyntaxConstants.SYNTAX_STYLE_HTML, SyntaxConstants.SYNTAX_STYLE_HANDLEBARS,
		SyntaxConstants.SYNTAX_STYLE_JSP, SyntaxConstants.SYNTAX_STYLE_PHP,
	};


	/**
	 * Runs an action on some code.
	 *
	 * @param style The syntax style.
	 * @param code The code, with the caret's position marked with '|'.
	 * @param action The action to run.
	 * @return The resulting text, with the caret's position marked with '|',
	 *         or the selection surrounded with '[' and ']'.
	 */
	private static String run(String style, String code, RecordableTextAction action) {

		RSyntaxTextArea textArea = new RSyntaxTextArea(code.replace("|", ""));
		textArea.setSyntaxEditingStyle(style);
		textArea.setCaretPosition(code.indexOf('|'));
		action.actionPerformedImpl(new ActionEvent(textArea, 0, "command"), textArea);

		StringBuilder sb = new StringBuilder(textArea.getText());
		int start = textArea.getSelectionStart();
		int end = textArea.getSelectionEnd();
		if (start == end) {
			return sb.insert(start, '|').toString();
		}
		return sb.insert(end, ']').insert(start, '[').toString();
	}


	/**
	 * Verifies an action in each embedded language, both on the line that
	 * starts it and on the line after that.
	 */
	private static void assertInEmbeddedLanguages(String expected, String code, RecordableTextAction action) {
		for (String[] language : EMBEDDED_LANGUAGES) {
			for (String prefix : new String[] { language[1], language[1] + "\n" }) {
				Assertions.assertEquals(prefix + expected, run(language[0], prefix + code, action),
					"Style: " + language[0]);
			}
		}
	}


	private static void assertInMarkup(String expected, String code, RecordableTextAction action) {
		for (String style : MARKUP_STYLES) {
			Assertions.assertEquals(expected, run(style, code, action), "Style: " + style);
		}
	}


	@Test
	void testSelectWord() {
		RecordableTextAction action = new RSyntaxTextAreaEditorKit.SelectWordAction();
		assertInEmbeddedLanguages("[$total] = 1", "$to|tal = 1", action);
		assertInEmbeddedLanguages("[$total] = 1", "|$total = 1", action);
		assertInEmbeddedLanguages("x = [$total]", "x = $total|", action);
		assertInEmbeddedLanguages("[user].name", "us|er.name", action);
		assertInEmbeddedLanguages("user.[name]", "user.na|me", action);
		assertInEmbeddedLanguages("[$a]-$b", "$|a-$b", action);
		assertInMarkup("<p [data-id]='x'>", "<p da|ta-id='x'>", action);
	}


	@Test
	void testBeginWord() {
		RecordableTextAction action = new RSyntaxTextAreaEditorKit.BeginWordAction(
			DefaultEditorKit.beginWordAction, false);
		assertInEmbeddedLanguages("|$total = 1", "$tot|al = 1", action);
		assertInEmbeddedLanguages("user.|name", "user.na|me", action);
		assertInMarkup("<p |data-id='x'>", "<p data-i|d='x'>", action);
	}


	@Test
	void testEndWord() {
		RecordableTextAction action = new RSyntaxTextAreaEditorKit.EndWordAction(
			DefaultEditorKit.endWordAction, false);
		assertInEmbeddedLanguages("$total| = 1", "|$total = 1", action);
		assertInEmbeddedLanguages("user|.name", "us|er.name", action);
		assertInMarkup("<p data-id|='x'>", "<p da|ta-id='x'>", action);
	}


	@Test
	void testNextWord() {
		RecordableTextAction action = new RSyntaxTextAreaEditorKit.NextWordAction(
			DefaultEditorKit.nextWordAction, false);
		assertInEmbeddedLanguages("$total |= 1", "|$total = 1", action);
		assertInEmbeddedLanguages("user|.name", "|user.name", action);
		assertInEmbeddedLanguages("x = |$total", "x |= $total", action);
		assertInMarkup("<p data-id|='x'>", "<p |data-id='x'>", action);
	}


	@Test
	void testPreviousWord() {
		RecordableTextAction action = new RSyntaxTextAreaEditorKit.PreviousWordAction(
			DefaultEditorKit.previousWordAction, false);
		assertInEmbeddedLanguages("|$total = 1", "$total| = 1", action);
		assertInEmbeddedLanguages("|$total = 1", "$total |= 1", action);
		assertInEmbeddedLanguages("user.|name", "user.name|", action);
		assertInMarkup("<p |data-id='x'>", "<p data-id|='x'>", action);
	}


	@Test
	void testDeletePrevWord() {
		RecordableTextAction action = new RSyntaxTextAreaEditorKit.DeletePrevWordAction();
		Assertions.assertEquals(RTextAreaEditorKit.rtaDeletePrevWordAction, action.getMacroID());
		assertInEmbeddedLanguages("x = |", "x = $total|", action);
		assertInEmbeddedLanguages("x = |", "x = $total  |", action);
		assertInEmbeddedLanguages("user.|", "user.name|", action);
		assertInMarkup("<p |='x'>", "<p data-id|='x'>", action);
	}


	/**
	 * Skipping whitespace can move into another language, whose identifier
	 * characters are then used.
	 */
	@Test
	void testWordAfterWhitespaceInAnotherLanguage() {
		String php = SyntaxConstants.SYNTAX_STYLE_PHP;
		Assertions.assertEquals("a |<?php $x ?>", run(php, "a a-b |<?php $x ?>",
			new RSyntaxTextAreaEditorKit.DeletePrevWordAction()));
		Assertions.assertEquals("a |a-b <?php $x ?>", run(php, "a a-b |<?php $x ?>",
			new RSyntaxTextAreaEditorKit.PreviousWordAction(DefaultEditorKit.previousWordAction, false)));
		Assertions.assertEquals("<?php |$x ?>", run(php, "<?|php $x ?>",
			new RSyntaxTextAreaEditorKit.NextWordAction(DefaultEditorKit.nextWordAction, false)));
	}
}
