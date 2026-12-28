/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import javax.swing.text.Segment;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link TokenMakerBase} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class TokenMakerBaseTest {


	@Test
	void testStripTrailingNewlines_noTrailingNewline_returnsSameSegment() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment text = segment("foo\nbar", 0, 7);
		Assertions.assertSame(text, tm.stripTrailingNewlines(text));
	}


	@Test
	void testStripTrailingNewlines_emptySegment_returnsSameSegment() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment empty = new Segment();
		Assertions.assertSame(empty, tm.stripTrailingNewlines(empty));
		Segment emptyLine = segment("foo\n", 4, 0);
		Assertions.assertSame(emptyLine, tm.stripTrailingNewlines(emptyLine));
	}


	@Test
	void testStripTrailingNewlines_oneTrailingNewline() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment text = segment("foo\n", 0, 4);
		Segment result = tm.stripTrailingNewlines(text);
		assertSegment(text.array, 0, 3, result);
		Assertions.assertEquals(4, text.count, "The caller's segment shouldn't be modified");
	}


	@Test
	void testStripTrailingNewlines_multipleTrailingNewlines_nonZeroOffset() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment text = segment("xxfoo\n\n\nyy", 2, 6);
		assertSegment(text.array, 2, 3, tm.stripTrailingNewlines(text));
	}


	@Test
	void testStripTrailingNewlines_onlyNewlines() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment text = segment("\n\n", 0, 2);
		assertSegment(text.array, 0, 0, tm.stripTrailingNewlines(text));
	}


	@Test
	void testStripTrailingNewlines_crlf() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment text = segment("foo\r\n", 0, 5);
		Segment result = tm.stripTrailingNewlines(text);
		assertSegment(text.array, 0, 3, result);
		Assertions.assertEquals(5, text.count, "The caller's segment shouldn't be modified");
	}


	@Test
	void testStripTrailingNewlines_carriageReturn() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment text = segment("foo\r", 0, 4);
		assertSegment(text.array, 0, 3, tm.stripTrailingNewlines(text));
	}


	@Test
	void testStripTrailingNewlines_mixedLineTerminators() {
		TestTokenMaker tm = new TestTokenMaker();
		Segment text = segment("foo\r\n\n\r", 0, 7);
		assertSegment(text.array, 0, 3, tm.stripTrailingNewlines(text));
		Segment onlyTerminators = segment("\r\n\r\n", 0, 4);
		assertSegment(onlyTerminators.array, 0, 0, tm.stripTrailingNewlines(onlyTerminators));
	}


	@Test
	void testStripTrailingNewlines_logsOncePerInstance() {

		Logger logger = Logger.getLogger(TokenMakerBase.class.getName());
		List<LogRecord> records = new ArrayList<>();
		Handler handler = new Handler() {
			@Override
			public void publish(LogRecord logRecord) {
				records.add(logRecord);
			}

			@Override
			public void flush() {
				// Do nothing
			}

			@Override
			public void close() {
				// Do nothing
			}
		};
		logger.addHandler(handler);

		try {

			TestTokenMaker tm = new TestTokenMaker();
			tm.stripTrailingNewlines(segment("foo", 0, 3));
			Assertions.assertEquals(0, records.size());

			tm.stripTrailingNewlines(segment("foo\n", 0, 4));
			tm.stripTrailingNewlines(segment("bar\n", 0, 4));
			Assertions.assertEquals(1, records.size());
			Assertions.assertEquals(Level.WARNING, records.get(0).getLevel());
			Assertions.assertTrue(records.get(0).getMessage().contains(TestTokenMaker.class.getName()));

			new TestTokenMaker().stripTrailingNewlines(segment("foo\n", 0, 4));
			Assertions.assertEquals(2, records.size());

			// Lines in a document can end in a carriage return, so that isn't logged
			tm = new TestTokenMaker();
			tm.stripTrailingNewlines(segment("foo\r", 0, 4));
			Assertions.assertEquals(2, records.size());
			tm.stripTrailingNewlines(segment("foo\r\n", 0, 5));
			Assertions.assertEquals(3, records.size());

		} finally {
			logger.removeHandler(handler);
		}
	}


	private static void assertSegment(char[] expectedArray, int expectedOffset, int expectedCount,
									  Segment actual) {
		Assertions.assertSame(expectedArray, actual.array);
		Assertions.assertEquals(expectedOffset, actual.offset);
		Assertions.assertEquals(expectedCount, actual.count);
	}


	private static Segment segment(String text, int offset, int count) {
		return new Segment(text.toCharArray(), offset, count);
	}


	/**
	 * A concrete implementation for test purposes.
	 */
	private static final class TestTokenMaker extends TokenMakerBase {

		@Override
		public Token getTokenList(Segment text, int initialTokenType, int startOffset) {
			return null;
		}
	}
}
