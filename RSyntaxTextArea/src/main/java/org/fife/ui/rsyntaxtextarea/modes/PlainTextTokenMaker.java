/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.text.BreakIterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenMakerBase;
import org.fife.ui.rsyntaxtextarea.TokenTypes;


/**
 * Scanner for plain text files.<p>
 *
 * Text is split into tokens at the places a line may be broken, as determined
 * by a {@link BreakIterator} for the default locale.  This lets word wrap
 * break lines in a language-appropriate way, for example between any two
 * characters of Chinese or Japanese text.  URLs are kept together as single
 * hyperlink tokens.
 *
 * @author Robert Futrell
 * @version 1.0
 */
public class PlainTextTokenMaker extends TokenMakerBase {

	private static final String LETTER_OR_DIGIT = "\\p{L}\\p{Nd}";

	/**
	 * Matches URLs.  A URL can't start in the middle of a word, and must end
	 * with a letter, digit, '/' or '$', so trailing punctuation such as a
	 * period ending a sentence isn't part of it.
	 */
	private static final Pattern URL_PATTERN = Pattern.compile(
		"(?<![" + LETTER_OR_DIGIT + "])" +
		"(?:(?:https?|f(?:tp|ile))://|www\\.)" +
		"(?:[" + LETTER_OR_DIGIT + ":/?#\\[\\]@!$&'()*+,;=_\\-.~%]*" +
		"[" + LETTER_OR_DIGIT + "/$])?");

	private final BreakIterator breakIterator;
	private final Matcher urlMatcher;

	/**
	 * The next line break boundary not yet passed while scanning a line.
	 * Boundaries are only ever walked forward with {@code next()}, since
	 * {@code BreakIterator.following()} rescans from earlier in the text on
	 * every call, which is quadratic in the line's length.
	 */
	private int boundary;


	/**
	 * Constructor.
	 */
	public PlainTextTokenMaker() {
		breakIterator = BreakIterator.getLineInstance();
		urlMatcher = URL_PATTERN.matcher("");
	}


	/**
	 * Adds tokens for a range of text containing no URLs, one per segment
	 * between places a line may be broken.
	 *
	 * @param text The line being scanned.
	 * @param start The start of the range, as an index into
	 *        {@code text.array}.
	 * @param end The end of the range (exclusive), as an index into
	 *        {@code text.array}.
	 * @param offsetShift The amount to add to an index into
	 *        {@code text.array} to get its offset in the document.
	 */
	private void addBreakTokens(Segment text, int start, int end, int offsetShift) {
		while (start < end) {
			while (boundary != BreakIterator.DONE && boundary <= start) {
				boundary = breakIterator.next();
			}
			int next = boundary == BreakIterator.DONE || boundary > end ? end : boundary;
			int type = Character.isWhitespace(text.array[start]) ?
				TokenTypes.WHITESPACE : TokenTypes.IDENTIFIER;
			addToken(text.array, start, next - 1, type, start + offsetShift, false);
			start = next;
		}
	}


	/**
	 * Always returns {@code TokenTypes.NULL}, as there are no multi-line
	 * tokens in plain text.
	 *
	 * @param text The line of tokens to examine.
	 * @param initialTokenType The token type to start with.
	 * @return {@code TokenTypes.NULL}.
	 */
	@Override
	public int getLastTokenTypeOnLine(Segment text, int initialTokenType) {
		return TokenTypes.NULL;
	}


	/**
	 * Always returns {@code false}, as you never want "mark occurrences"
	 * working in plain text files.
	 *
	 * @param type The token type.
	 * @return Whether tokens of this type should have "mark occurrences"
	 *         enabled.
	 */
	@Override
	public boolean getMarkOccurrencesOfTokenType(int type) {
		return false;
	}


	@Override
	public Token getTokenList(Segment text, int initialTokenType, int startOffset) {

		resetTokenList();

		int end = text.offset + text.count;
		while (end > text.offset && (text.array[end - 1] == '\n' || text.array[end - 1] == '\r')) {
			end--;
		}

		if (end > text.offset) {

			int offsetShift = startOffset - text.offset;
			int pos = text.offset;
			breakIterator.setText(text);
			boundary = breakIterator.first();
			urlMatcher.reset(text);

			while (urlMatcher.find() && text.offset + urlMatcher.start() < end) {
				int urlStart = text.offset + urlMatcher.start();
				int urlEnd = Math.min(text.offset + urlMatcher.end(), end);
				addBreakTokens(text, pos, urlStart, offsetShift);
				addToken(text.array, urlStart, urlEnd - 1, TokenTypes.IDENTIFIER,
					urlStart + offsetShift, true);
				pos = urlEnd;
			}

			addBreakTokens(text, pos, end, offsetShift);
		}

		addNullToken();
		return firstToken;
	}
}
