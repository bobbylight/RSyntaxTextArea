/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.folding;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.text.BadLocationException;

import org.fife.ui.SwingRunnerExtension;
import org.fife.ui.rsyntaxtextarea.AbstractRSyntaxTextAreaTest;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;


/**
 * Unit tests for the {@link DefaultFoldManager} class.
 */
@ExtendWith(SwingRunnerExtension.class)
class DefaultFoldManagerTest extends AbstractRSyntaxTextAreaTest {

	private static final String CODE =
		"void f() {\n" +          // 0: fold (0-13)
		"  if (a) {\n" +          // 1: child fold (1-5)
		"    x();\n" +            // 2
		"  } else {\n" +          // 3
		"    y();\n" +            // 4
		"  }\n" +                 // 5
		"  while (b) {\n" +       // 6: child fold (6-10)
		"    if (c) {\n" +        // 7: grandchild fold (7-9)
		"      z();\n" +          // 8
		"    }\n" +               // 9
		"  }\n" +                 // 10
		"} void g() {\n" +        // 11
		"  w();\n" +              // 12
		"}\n" +                   // 13
		"int i;\n" +              // 14
		"void h() {\n" +          // 15: fold (15-17)
		"  v();\n" +              // 16
		"}";                      // 17

	private static final int LINE_COUNT = 18;


	private static FoldManager createFoldManager(String code) {
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_JAVA, code);
		FoldManager fm = textArea.getFoldManager();
		fm.reparse();
		return fm;
	}


	/**
	 * Returns a fold manager whose folds share lines: top-level folds A
	 * (lines 1-3) and B (3-5), and in fold C (6-12), children D (7-9) and
	 * E (9-11).  Fold parsers can create these, e.g. for "} else {", if they
	 * don't merge such folds as the curly brace parser does.
	 */
	private static FoldManager createFoldManagerWithSharedLines() throws BadLocationException {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 14; i++) {
			sb.append("line ").append(i).append('\n');
		}
		RSyntaxTextArea textArea = createTextArea(SyntaxConstants.SYNTAX_STYLE_NONE, sb.toString());
		List<Fold> folds = new ArrayList<>();
		folds.add(createFold(textArea, 1, 3));
		folds.add(createFold(textArea, 3, 5));
		Fold c = createFold(textArea, 6, 12);
		createChild(textArea, c, 7, 9);
		createChild(textArea, c, 9, 11);
		folds.add(c);
		FoldManager fm = textArea.getFoldManager();
		fm.setFolds(folds);
		return fm;
	}


	private static Fold createFold(RSyntaxTextArea textArea, int startLine, int endLine)
			throws BadLocationException {
		Fold fold = new Fold(FoldType.CODE, textArea, textArea.getLineStartOffset(startLine));
		fold.setEndOffset(textArea.getLineStartOffset(endLine));
		return fold;
	}


	private static void createChild(RSyntaxTextArea textArea, Fold parent, int startLine, int endLine)
			throws BadLocationException {
		Fold child = parent.createChild(FoldType.CODE, textArea.getLineStartOffset(startLine));
		child.setEndOffset(textArea.getLineStartOffset(endLine));
	}


	private static void assertHiddenLines(FoldManager fm, int lineCount, int... expected) {
		List<Integer> actual = new ArrayList<>();
		for (int line = 0; line < lineCount; line++) {
			if (fm.isLineHidden(line)) {
				actual.add(line);
			}
		}
		List<Integer> expectedList = new ArrayList<>();
		for (int line : expected) {
			expectedList.add(line);
		}
		Assertions.assertEquals(expectedList, actual);
	}


	/**
	 * A simple reference implementation, scanning the folds in order, to
	 * compare {@code isLineHidden()} against, e.g. if it's optimized.
	 */
	private static boolean isLineHiddenLinear(List<Fold> folds, int line) {
		for (Fold fold : folds) {
			if (fold.containsLine(line)) {
				return fold.isCollapsed() ||
					(fold.getChildren() != null && isLineHiddenLinear(fold.getChildren(), line));
			}
		}
		return false;
	}


	@Test
	void testIsLineHidden_foldStructure() {
		FoldManager fm = createFoldManager(CODE);
		Assertions.assertEquals(2, fm.getFoldCount());
		Fold f = fm.getFold(0);
		Assertions.assertEquals(0, f.getStartLine());
		Assertions.assertEquals(13, f.getEndLine());
		Assertions.assertEquals(2, f.getChildCount());
		Assertions.assertEquals(7, f.getChild(1).getChild(0).getStartLine());
		Assertions.assertEquals(15, fm.getFold(1).getStartLine());
	}


	@Test
	void testIsLineHidden_nothingCollapsed() {
		FoldManager fm = createFoldManager(CODE);
		assertHiddenLines(fm, LINE_COUNT);
	}


	@Test
	void testIsLineHidden_topLevelFoldCollapsed() {
		FoldManager fm = createFoldManager(CODE);
		fm.getFold(1).setCollapsed(true);
		assertHiddenLines(fm, LINE_COUNT, 16, 17);
	}


	@Test
	void testIsLineHidden_childCollapsed() {
		FoldManager fm = createFoldManager(CODE);
		fm.getFold(0).getChild(0).setCollapsed(true);
		assertHiddenLines(fm, LINE_COUNT, 2, 3, 4, 5);
	}


	@Test
	void testIsLineHidden_grandchildCollapsed() {
		FoldManager fm = createFoldManager(CODE);
		fm.getFold(0).getChild(1).getChild(0).setCollapsed(true);
		assertHiddenLines(fm, LINE_COUNT, 8, 9);
	}


	@Test
	void testIsLineHidden_sharedLine_earlierTopLevelFoldCollapsed() throws BadLocationException {
		FoldManager fm = createFoldManagerWithSharedLines();
		fm.getFold(0).setCollapsed(true);
		assertHiddenLines(fm, 14, 2, 3);
	}


	@Test
	void testIsLineHidden_sharedLine_laterTopLevelFoldCollapsed() throws BadLocationException {
		FoldManager fm = createFoldManagerWithSharedLines();
		fm.getFold(1).setCollapsed(true);
		assertHiddenLines(fm, 14, 4, 5);
	}


	@Test
	void testIsLineHidden_sharedLine_earlierChildCollapsed() throws BadLocationException {
		FoldManager fm = createFoldManagerWithSharedLines();
		fm.getFold(2).getChild(0).setCollapsed(true);
		assertHiddenLines(fm, 14, 8, 9);
	}


	@Test
	void testIsLineHidden_sharedLine_laterChildCollapsed() throws BadLocationException {
		FoldManager fm = createFoldManagerWithSharedLines();
		fm.getFold(2).getChild(1).setCollapsed(true);
		assertHiddenLines(fm, 14, 10, 11);
	}


	@Test
	void testIsLineHidden_matchesLinearScan_randomCollapsedFolds() {

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 30; i++) {
			sb.append(CODE.replace("int i;", "int i" + i + ";")).append('\n');
		}
		String code = sb.toString();
		int lineCount = code.split("\n", -1).length;

		Random random = new Random(42);
		for (int round = 0; round < 20; round++) {
			FoldManager fm = createFoldManager(code);
			List<Fold> all = new ArrayList<>();
			for (int i = 0; i < fm.getFoldCount(); i++) {
				addAll(fm.getFold(i), all);
			}
			for (Fold fold : all) {
				if (random.nextInt(6) == 0) {
					fold.setCollapsed(true);
				}
			}
			List<Fold> topLevel = new ArrayList<>();
			for (int i = 0; i < fm.getFoldCount(); i++) {
				topLevel.add(fm.getFold(i));
			}
			for (int line = 0; line < lineCount; line++) {
				Assertions.assertEquals(isLineHiddenLinear(topLevel, line), fm.isLineHidden(line),
					"Round " + round + ", line " + line);
			}
		}
	}


	private static void addAll(Fold fold, List<Fold> all) {
		all.add(fold);
		for (int i = 0; i < fold.getChildCount(); i++) {
			addAll(fold.getChild(i), all);
		}
	}
}
