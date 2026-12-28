/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import javax.swing.text.Segment;


/**
 * Base class for token makers.
 *
 * @author Robert Futrell
 * @version 1.0
 */
public abstract class TokenMakerBase implements TokenMaker {

	private static final System.Logger LOGGER = System.getLogger(TokenMakerBase.class.getName());

	/**
	 * The first token in the returned linked list.
	 */
	protected TokenImpl firstToken;

	/**
	 * Used in the creation of the linked list.
	 */
	protected TokenImpl currentToken;

	/**
	 * Used in the creation of the linked list.
	 */
	protected TokenImpl previousToken;

	/**
	 * The factory that gives us our tokens to use.
	 */
	private TokenFactory tokenFactory;

	/**
	 * Highlights occurrences of the current token in the editor, if it is
	 * relevant.
	 */
	private OccurrenceMarker occurrenceMarker;

	/**
	 * "0" implies this is the "main" language being highlighted.  Positive
	 * values imply various "secondary" or "embedded" languages, such as CSS
	 * or JavaScript in HTML.  While this value is non-zero, tokens will be
	 * generated with this language index so they can (possibly) be painted
	 * differently, so "embedded" languages can be rendered with a special
	 * background.
	 */
	private int languageIndex;

	/**
	 * Whether {@link #stripTrailingNewlines(Segment)} has logged a warning
	 * for this instance yet.
	 */
	private boolean loggedTrailingNewline;


	/**
	 * Constructor.
	 */
	public TokenMakerBase() {
		firstToken = currentToken = previousToken = null;
		tokenFactory = new DefaultTokenFactory();
	}


	@Override
	public void addNullToken() {
		if (firstToken==null) {
			firstToken = tokenFactory.createToken();
			currentToken = firstToken;
		}
		else {
			TokenImpl next = tokenFactory.createToken();
			currentToken.setNextToken(next);
			previousToken = currentToken;
			currentToken = next;
		}
		currentToken.setLanguageIndex(languageIndex);
	}


	/**
	 * Adds the token specified to the current linked list of tokens.
	 *
	 * @param segment <code>Segment</code> to get text from.
	 * @param start Start offset in <code>segment</code> of token.
	 * @param end End offset in <code>segment</code> of token.
	 * @param tokenType The token's type.
	 * @param startOffset The offset in the document at which this token
	 *        occurs.
	 */
	public void addToken(Segment segment, int start, int end, int tokenType,
							int startOffset) {
		addToken(segment.array, start,end, tokenType, startOffset);
	}


	@Override
	public void addToken(char[] array, int start, int end, int tokenType,
						int startOffset) {
		addToken(array, start, end, tokenType, startOffset, false);
	}


	/**
	 * Adds the token specified to the current linked list of tokens.
	 *
	 * @param array The character array.
	 * @param start The starting offset in the array.
	 * @param end The ending offset in the array.
	 * @param tokenType The token's type.
	 * @param startOffset The offset in the document at which this token
	 *        occurs.
	 * @param hyperlink Whether this token is a hyperlink.
	 */
	public void addToken(char[] array, int start, int end, int tokenType,
						int startOffset, boolean hyperlink) {

		if (firstToken==null) {
			firstToken = tokenFactory.createToken(array, start, end,
									startOffset, tokenType);
			currentToken = firstToken; // previous token is still null.
		}
		else {
			TokenImpl next = tokenFactory.createToken(array, start,end,
													startOffset, tokenType);
			currentToken.setNextToken(next);
			previousToken = currentToken;
			currentToken = next;
		}

		currentToken.setLanguageIndex(languageIndex);
		currentToken.setHyperlink(hyperlink);

	}


	/**
	 * Returns the occurrence marker to use for this token maker.  Subclasses
	 * can override to use different implementations.
	 *
	 * @return The occurrence marker to use.
	 */
	protected OccurrenceMarker createOccurrenceMarker() {
		return new DefaultOccurrenceMarker();
	}


	/**
	 * Returns the current language index.
	 *
	 * @return The current language index.
	 * @see #setLanguageIndex(int)
	 */
	protected int getLanguageIndex() {
		return languageIndex;
	}


	/**
	 * Returns whether no tokens have been identified yet.  Should only be
	 * called by subclasses that need to identify tokens depending on whether
	 * they are the "first" token on the line or not.
	 *
	 * @return Whether no tokens have been identified yet.
	 */
	protected boolean getNoTokensIdentifiedYet() {
		return firstToken == null;
	}


	@Override
	public OccurrenceMarker getOccurrenceMarker() {
		if (occurrenceMarker==null) {
			occurrenceMarker = createOccurrenceMarker();
		}
		return occurrenceMarker;
	}


	/**
	 * Deletes the linked list of tokens so we can begin anew.  This should
	 * never have to be called by the programmer, as it is automatically
	 * called whenever the user calls
	 * {@link #getLastTokenTypeOnLine(Segment, int)} or
	 * {@link #getTokenList(Segment, int, int)}.
	 */
	protected void resetTokenList() {
		firstToken = currentToken = previousToken = null;
		tokenFactory.resetAllTokens();
	}


	/**
	 * Sets the language index to assign to tokens moving forward.  This
	 * property is used to designate tokens as being in "secondary" languages
	 * (such as CSS or JavaScript in HTML).
	 *
	 * @param languageIndex The new language index.  A value of
	 *        <code>0</code> denotes the "main" language, any positive value
	 *        denotes a specific secondary language.  Negative values will
	 *        be treated as <code>0</code>.
	 * @see #getLanguageIndex()
	 */
	protected void setLanguageIndex(int languageIndex) {
		this.languageIndex = Math.max(0, languageIndex);
	}


	/**
	 * Returns text without any trailing line terminator characters.
	 * {@link #getTokenList(Segment, int, int)} expects a single line of text
	 * without its line terminator.  {@code RSyntaxDocument} passes lines
	 * without their newline, but Swing documents only treat <code>\n</code> as
	 * a line terminator, so if text containing <code>\r\n</code> was added to
	 * the document, its lines still end in a carriage return.
	 * <p>
	 * Implementations call this first, so a line that still ends in one or
	 * more newlines or carriage returns gets the same tokens as for the line
	 * without them.  The first time an instance is passed a line that still
	 * ends in a newline, a warning is logged, since the caller should remove
	 * it.  Line terminators elsewhere in the text aren't removed, and newlines
	 * there aren't supported.
	 *
	 * @param text The text passed to {@code getTokenList()}.
	 * @return {@code text} itself if it doesn't end with a line terminator,
	 *         which is the usual case and allocates nothing.  Otherwise, a new
	 *         segment over the same array, without the trailing terminators.
	 */
	protected Segment stripTrailingNewlines(Segment text) {

		int count = text.count;
		int end = count;
		boolean newlineFound = false;
		while (count > 0) {
			char ch = text.array[text.offset + count - 1];
			if (ch != '\n' && ch != '\r') {
				break;
			}
			newlineFound |= ch == '\n';
			count--;
		}

		if (count == end) {
			return text;
		}

		if (newlineFound && !loggedTrailingNewline) {
			loggedTrailingNewline = true;
			LOGGER.log(System.Logger.Level.WARNING, () -> getClass().getName() +
				".getTokenList() was passed text ending in a newline.  Trailing newlines " +
				"are ignored; pass a single line of text without its newline.");
		}

		return new Segment(text.array, text.offset, count);
	}


}
