/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.font.TextAttribute;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.Action;
import javax.swing.JFrame;
import javax.swing.JViewport;
import javax.swing.RepaintManager;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.Document;

import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextScrollPane;

/**
 * Profiles RSyntaxTextArea in a real window: each operation is timed on the
 * EDT together with Swing laying out and painting what it changed, as when a
 * user does it.  Uses only API available since RSTA 3.5, so one source file
 * profiles any version.
 *
 * <p>Usage: {@code java -Dbench.label=<label> ProfileBench <java-corpus-file>}.
 * Prints tab-separated lines: {@code id, description, median ms, runs, warn}.
 *
 * <p>System properties: {@code bench.runs} (default 20), {@code bench.budgetMs}
 * (per scenario, default 8000), {@code bench.label}.
 */
public final class ProfileBench {

	private static final int RUNS = Integer.getInteger("bench.runs", 20);
	private static final long BUDGET_NANOS = Long.getLong("bench.budgetMs", 8000) * 1_000_000L;
	private static final String SENTENCE = "the quick brown fox jumps over the lazy dog while seven " +
		"wizards box nimbly and a jovial sphinx judges every vow ";

	private static RSyntaxTextArea textArea;
	private static RTextScrollPane scrollPane;
	private static JFrame frame;

	/** An operation run on the EDT. */
	private interface Op {
		void run() throws Exception;
	}

	private ProfileBench() {
	}

	public static void main(String[] args) throws Exception {

		System.out.println("#label\t" + System.getProperty("bench.label", "?"));
		System.out.println("#java\t" + System.getProperty("java.version"));
		System.out.println("#runs\t" + RUNS);

		String java = createJavaText(args[0]);
		String plain100k = repeat(100_000);
		String plain15k = repeat(15_000);

		// Java source, 100K lines, one 420-char longest line, word wrap off (#810, #814)
		open("", SyntaxConstants.SYNTAX_STYLE_JAVA, false, null);
		measure("java.nowrap.settext", "Java 100K lines, wrap off: setText() + first paint", 1,
			() -> textArea.setText(java), null);
		int longest = textArea.getLineStartOffset(50_000);
		int mid = longest + 210;
		Document doc = textArea.getDocument();
		measure("java.nowrap.longest.delete", "Java 100K lines, wrap off: delete a char on the longest line", 3,
			() -> doc.remove(mid, 1), () -> doc.insertString(mid, "x", null));
		measure("java.nowrap.longest.split", "Java 100K lines, wrap off: split the longest line, then rejoin it", 3,
			() -> { doc.insertString(mid, "\n", null); flush(); doc.remove(mid, 1); }, null);
		String longestLine = doc.getText(longest, textArea.getLineEndOffset(50_000) - longest);
		measure("java.nowrap.longest.remove", "Java 100K lines, wrap off: delete the longest line, then re-insert it", 3,
			() -> { doc.remove(longest, longestLine.length()); flush(); doc.insertString(longest, longestLine, null); },
			null);
		int shortLine = textArea.getLineStartOffset(50_010) + 2;
		measure("java.nowrap.type", "Java 100K lines, wrap off: type and delete a char on another line", 3,
			() -> { doc.insertString(shortLine, "a", null); flush(); doc.remove(shortLine, 1); }, null);
		caretTo(shortLine);
		measure("java.nowrap.clicks", "Java 100K lines, wrap off: 100 clicks (viewToModel)", 3,
			ProfileBench::clicks, null);
		measure("java.nowrap.updown", "Java 100K lines, wrap off: caret down, then up", 3,
			() -> { action(DefaultEditorKit.downAction); flush(); action(DefaultEditorKit.upAction); }, null);
		measure("java.nowrap.leftright", "Java 100K lines, wrap off: caret right, then left", 3,
			() -> { action(DefaultEditorKit.forwardAction); flush(); action(DefaultEditorKit.backwardAction); }, null);

		// Same file, word wrap on (#814, short lines that provably fit)
		open("", SyntaxConstants.SYNTAX_STYLE_JAVA, true, null);
		measure("java.wrap.settext", "Java 100K lines, wrap on: setText() + first paint", 1,
			() -> textArea.setText(java), null);
		caretTo(shortLine);
		measure("java.wrap.m2v", "Java 100K lines, wrap on: 100 modelToView() calls", 3, () -> {
			int caret = textArea.getCaretPosition();
			for (int i = 0; i < 100; i++) {
				textArea.modelToView2D(caret - 50 + i);
			}
		}, null);
		measure("java.wrap.type", "Java 100K lines, wrap on: type and delete a char", 3,
			() -> { doc(textArea).insertString(shortLine, "a", null); flush(); doc(textArea).remove(shortLine, 1); },
			null);
		// Refreshes the font metrics, which can change how lines wrap (#388)
		measure("java.wrap.aatoggle", "Java 100K lines, wrap on: anti-aliasing off, then on", 1,
			() -> { textArea.setAntiAliasingEnabled(false); flush(); textArea.setAntiAliasingEnabled(true); },
			null);

		// Same file, word wrap and code folding on, caret near the end (#822)
		open("", SyntaxConstants.SYNTAX_STYLE_JAVA, true, null);
		edt(() -> textArea.setCodeFoldingEnabled(true));
		measure("java.wrap.folding.settext", "Java 100K lines, wrap + folding on: setText() + first paint", 1,
			() -> textArea.setText(java), null);
		edt(() -> textArea.getFoldManager().reparse());
		int nearEnd = textArea.getLineStartOffset(95_000) + 2;
		caretTo(nearEnd);
		measure("java.wrap.folding.type", "Java 100K lines, wrap + folding on: type and delete a char near the end",
			3, () -> { doc(textArea).insertString(nearEnd, "a", null); flush(); doc(textArea).remove(nearEnd, 1); },
			null);
		measure("java.wrap.folding.clicks", "Java 100K lines, wrap + folding on: 100 clicks near the end", 3,
			ProfileBench::clicks, null);

		// Same file, all top-level folds collapsed: moving the caret skips
		// the hidden lines, checking isLineHidden() for each
		foldedScenarios(java, false);
		foldedScenarios(java, true);
		largeFoldScenarios(false);
		largeFoldScenarios(true);

		// One 100K-char line of plain text, word wrap on (#814, #818, wrapped repaints)
		open(plain100k, SyntaxConstants.SYNTAX_STYLE_NONE, true, null);
		wrappedLineScenarios("plain100k.wrap", "100K-char line, wrap on", 50_000);

		// One 100K-char token (no spaces, like minified data), word wrap on (#159)
		StringBuilder token = new StringBuilder();
		while (token.length() < 100_000) {
			token.append("abcdefghijklmnopqrstuvwxyz0123456789");
		}
		token.setLength(100_000);
		open(token.toString(), SyntaxConstants.SYNTAX_STYLE_NONE, true, null);
		wrappedLineScenarios("token100k.wrap", "100K-char token, wrap on", 50_000);
		measure("token100k.wrap.clicks", "100K-char token, wrap on: 100 clicks", 3,
			ProfileBench::clicks, null);

		// One 15K-char line, word wrap on
		open(plain15k, SyntaxConstants.SYNTAX_STYLE_NONE, true, null);
		measure("plain15k.wrap.updown", "15K-char line, wrap on: caret down, then up", 3,
			() -> { action(DefaultEditorKit.downAction); flush(); action(DefaultEditorKit.upAction); }, null);

		// Same, with kerning and ligatures (slow TextLayout path)
		Map<TextAttribute, Object> attrs = new HashMap<>();
		attrs.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
		attrs.put(TextAttribute.LIGATURES, TextAttribute.LIGATURES_ON);
		open(plain15k, SyntaxConstants.SYNTAX_STYLE_NONE, true, attrs);
		wrappedLineScenarios("plain15k.wrap.ligatures", "15K-char line, wrap on, kerning + ligatures", 7_500);

		// One 100K-char line, word wrap off
		open(plain100k, SyntaxConstants.SYNTAX_STYLE_NONE, false, null);
		caretTo(99_000);
		measure("plain100k.nowrap.leftright", "100K-char line, wrap off: caret right, then left", 3,
			() -> { action(DefaultEditorKit.forwardAction); flush(); action(DefaultEditorKit.backwardAction); }, null);
		measure("plain100k.nowrap.endhome", "100K-char line, wrap off: End, then Home", 3,
			() -> { action(DefaultEditorKit.endLineAction); flush(); action(DefaultEditorKit.beginLineAction); }, null);
		measure("plain100k.nowrap.type", "100K-char line, wrap off: type and delete a char near the end", 3,
			() -> { doc(textArea).insertString(99_000, "a", null); flush(); doc(textArea).remove(99_000, 1); }, null);

		// One 40K-char SQL string literal: a single token (#815)
		StringBuilder sql = new StringBuilder("SELECT '");
		while (sql.length() < 40_000) {
			sql.append("114.1016958 38.1374169, ");
		}
		sql.setLength(40_000);
		sql.append('\'');
		open(sql.toString(), SyntaxConstants.SYNTAX_STYLE_SQL, false, null);
		measure("sql40k.nowrap.clicks", "40K-char token, wrap off: 10 clicks near its end (viewToModel)", 1, () -> {
			Rectangle r = textArea.modelToView2D(39_990).getBounds();
			for (int i = 0; i < 10; i++) {
				textArea.viewToModel2D(new Point(r.x - i * 7, r.y + r.height / 2));
			}
		}, null);

		edt(() -> frame.dispose());
		System.exit(0);
	}

	private static void foldedScenarios(String java, boolean wrap) throws Exception {
		String id = wrap ? "java.wrap.collapsed" : "java.nowrap.collapsed";
		String desc = "Java 100K lines, wrap " + (wrap ? "on" : "off") + ", all folds collapsed";
		open(java, SyntaxConstants.SYNTAX_STYLE_JAVA, wrap, null);
		edt(() -> {
			textArea.setCodeFoldingEnabled(true);
			textArea.getFoldManager().reparse();
			for (int i = 0; i < textArea.getFoldManager().getFoldCount(); i++) {
				textArea.getFoldManager().getFold(i).setCollapsed(true);
			}
		});
		// Start on the first line of the middle fold, which is visible
		int foldCount = textArea.getFoldManager().getFoldCount();
		caretTo(textArea.getLineStartOffset(textArea.getFoldManager().getFold(foldCount / 2).getStartLine()));
		measure(id + ".updown", desc + ": caret down, then up", 3,
			() -> { action(DefaultEditorKit.downAction); flush(); action(DefaultEditorKit.upAction); }, null);
	}

	/**
	 * Moves the caret up and down past a large collapsed fold.  The text is
	 * generated, so these don't depend on the Java corpus.
	 */
	private static void largeFoldScenarios(boolean wrap) throws Exception {
		StringBuilder sb = new StringBuilder("class A {\n");
		for (int i = 0; i < 3_000; i++) {
			sb.append("    int value = compute(1, 2); // text\n");
		}
		int classB = sb.append("}\n").length();
		sb.append("class B {\n    int x;\n}\n");
		open(sb.toString(), SyntaxConstants.SYNTAX_STYLE_JAVA, wrap, null);
		edt(() -> {
			textArea.setCodeFoldingEnabled(true);
			textArea.getFoldManager().reparse();
			textArea.getFoldManager().getFold(0).setCollapsed(true);
		});
		caretTo(classB);
		measure(wrap ? "bigfold.wrap.updown" : "bigfold.nowrap.updown",
			"3K-line collapsed fold, wrap " + (wrap ? "on" : "off") + ": caret up past it, then down", 3,
			() -> { action(DefaultEditorKit.upAction); flush(); action(DefaultEditorKit.downAction); }, null);
	}

	private static void wrappedLineScenarios(String id, String desc, int caret) throws Exception {
		caretTo(caret);
		measure(id + ".updown", desc + ": caret down, then up", 3,
			() -> { action(DefaultEditorKit.downAction); flush(); action(DefaultEditorKit.upAction); }, null);
		measure(id + ".leftright", desc + ": caret right, then left", 3,
			() -> { action(DefaultEditorKit.forwardAction); flush(); action(DefaultEditorKit.backwardAction); }, null);
		measure(id + ".scroll", desc + ": scroll down 40px, then up", 3, () -> {
			JViewport vp = scrollPane.getViewport();
			Point p = vp.getViewPosition();
			vp.setViewPosition(new Point(p.x, p.y + 40));
			flush();
			vp.setViewPosition(p);
		}, null);
		measure(id + ".type", desc + ": type and delete a char", 3,
			() -> { doc(textArea).insertString(caret, "a", null); flush(); doc(textArea).remove(caret, 1); }, null);
	}

	private static Document doc(RSyntaxTextArea ta) {
		return ta.getDocument();
	}

	private static String repeat(int length) {
		StringBuilder sb = new StringBuilder(length + SENTENCE.length());
		while (sb.length() < length) {
			sb.append(SENTENCE);
		}
		sb.setLength(length);
		return sb.toString();
	}

	/**
	 * Returns 100,000 lines of Java from the corpus file, with lines capped at
	 * 300 chars and a 420-char comment line at line 50,000, so that's the
	 * longest line.
	 */
	private static String createJavaText(String corpusFile) throws IOException {
		List<String> corpus = Files.readAllLines(Paths.get(corpusFile), StandardCharsets.UTF_8);
		StringBuilder longestLine = new StringBuilder("    // ");
		while (longestLine.length() < 420) {
			longestLine.append('x');
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 100_000; i++) {
			String line = i == 50_000 ? longestLine.toString() : corpus.get(i % corpus.size());
			if (line.length() > 300) {
				line = line.substring(0, 300);
			}
			sb.append(line).append('\n');
		}
		return sb.toString();
	}

	/**
	 * Sets the line height multiplier from the {@code bench.lineHeight}
	 * property, if it's set.  This is done by reflection, since only RSTA
	 * versions with configurable line heights (#160) have the method.
	 */
	private static void applyLineHeight() {
		String value = System.getProperty("bench.lineHeight");
		if (value != null) {
			try {
				RSyntaxTextArea.class.getMethod("setLineHeightMultiplier", float.class)
					.invoke(textArea, Float.parseFloat(value));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException("This RSTA version can't set the line height", e);
			}
		}
	}

	private static void open(String text, String style, boolean wrap, Map<TextAttribute, Object> fontAttrs)
			throws Exception {
		edt(() -> {
			if (frame != null) {
				frame.dispose();
			}
			textArea = new RSyntaxTextArea(text);
			textArea.setSyntaxEditingStyle(style);
			textArea.setLineWrap(wrap);
			if (fontAttrs != null) {
				textArea.setFont(textArea.getFont().deriveFont(fontAttrs));
			}
			textArea.getCaret().setBlinkRate(0); // Don't let blinking repaint mid-measurement
			applyLineHeight();
			scrollPane = new RTextScrollPane(textArea);
			frame = new JFrame("RSTA profile: " + System.getProperty("bench.label", "?"));
			frame.setContentPane(scrollPane);
			frame.setSize(1200, 800);
			frame.setLocation(60, 60);
			frame.setVisible(true);
		});
		settle();
	}

	private static void caretTo(int offset) throws Exception {
		edt(() -> {
			textArea.setCaretPosition(offset);
			textArea.scrollRectToVisible(textArea.modelToView2D(offset).getBounds());
		});
		settle();
	}

	private static void settle() throws Exception {
		for (int i = 0; i < 4; i++) {
			Thread.sleep(150);
			edt(ProfileBench::flush);
		}
	}

	private static void clicks() throws Exception {
		Rectangle visible = textArea.getVisibleRect();
		for (int i = 0; i < 100; i++) {
			int x = visible.x + (i * 37) % Math.max(1, visible.width);
			int y = visible.y + (i * 53) % Math.max(1, visible.height);
			textArea.viewToModel2D(new Point(x, y));
		}
	}

	private static void action(String name) {
		Action a = textArea.getActionMap().get(name);
		a.actionPerformed(new ActionEvent(textArea, ActionEvent.ACTION_PERFORMED, name));
	}

	/** Lays out and paints what's pending, synchronously, as Swing would next. */
	private static void flush() {
		RepaintManager rm = RepaintManager.currentManager(textArea);
		rm.validateInvalidComponents();
		rm.paintDirtyRegions();
		Toolkit.getDefaultToolkit().sync();
	}

	private static void edt(Op op) throws Exception {
		Exception[] error = new Exception[1];
		EventQueue.invokeAndWait(() -> {
			try {
				op.run();
			} catch (Exception e) {
				error[0] = e;
			}
		});
		if (error[0] != null) {
			throw error[0];
		}
	}

	/**
	 * Times {@code op} on the EDT, including painting what it changed, and
	 * prints the median.  {@code restore}, if given, runs untimed after each
	 * run.  Stops early when the scenario's time budget runs out.
	 */
	private static void measure(String id, String desc, int warmup, Op op, Op restore) {
		List<Long> times = new ArrayList<>();
		long start = System.nanoTime();
		String warn = "";
		try {
			for (int i = 0; i < warmup + RUNS; i++) {
				long[] elapsed = new long[1];
				edt(() -> {
					long t0 = System.nanoTime();
					op.run();
					flush();
					elapsed[0] = System.nanoTime() - t0;
					if (restore != null) {
						restore.run();
						flush();
					}
				});
				boolean overBudget = System.nanoTime() - start > BUDGET_NANOS;
				if (i >= warmup || (overBudget && times.isEmpty())) {
					times.add(elapsed[0]);
				}
				if (overBudget) {
					if (times.size() < RUNS) {
						warn = "budget";
					}
					break;
				}
			}
		} catch (Exception e) {
			System.out.println(id + "\t" + desc + "\t\t0\terror: " + e);
			return;
		}
		Collections.sort(times);
		double median = times.get(times.size() / 2) / 1e6;
		System.out.printf("%s\t%s\t%.2f\t%d\t%s%n", id, desc, median, times.size(), warn);
	}
}
