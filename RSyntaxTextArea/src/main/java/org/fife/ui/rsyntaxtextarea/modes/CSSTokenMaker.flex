/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.io.*;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.*;


/**
 * This class splits up text into tokens representing a CSS 3 file.  Most of its
 * rules are in <code>.inc</code> files that it shares with
 * {@link LessTokenMaker} and the token makers for HTML, JSP, PHP and
 * Handlebars.<p>
 *
 * This implementation was created using
 * <a href="https://www.jflex.de/">JFlex</a>; however, the generated file
 * was modified for performance.  Memory allocation needs to be almost
 * completely removed to be competitive with the handwritten lexers (subclasses
 * of <code>AbstractTokenMaker</code>), so this class has been modified so that
 * Strings are never allocated (via yytext()), and the scanner never has to
 * worry about refilling its buffer (needlessly copying chars around).
 * We can achieve this because RText always scans exactly 1 line of tokens at a
 * time, and hands the scanner this line as an array of characters (a Segment
 * really).  Since tokens contain pointers to char arrays instead of Strings
 * holding their contents, there is no need for allocating new memory for
 * Strings.<p>
 *
 * The actual algorithm generated for scanning has, of course, not been
 * modified.<p>
 *
 * To regenerate this file, run
 * <code>./gradlew :RSyntaxTextArea:regenerateTokenMakers</code>.  Don't call
 * <code>yylex()</code> on the generated scanner directly; rather, use
 * <code>getTokenList</code> as you would with any other
 * <code>TokenMaker</code> instance.
 *
 * @author Robert Futrell
 * @version 0.5
 *
 */
%%

%public
%class CSSTokenMaker
%extends AbstractJFlexCTokenMaker
%unicode
%type org.fife.ui.rsyntaxtextarea.Token


%{

	/**
	 * The lexical state for CSS outside of any block.  The shared CSS rules
	 * use this name for it.
	 */
	private static final int CSS = YYINITIAL;

	/**
	 * Internal type denoting a line ending in CSS, outside of any block.
	 */
	private static final int INTERNAL_CSS					= TokenTypes.NULL;

	/**
	 * Internal type denoting a line ending in a CSS property.
	 */
	public static final int INTERNAL_CSS_PROPERTY			= -1;

	/**
	 * Internal type denoting a line ending in a CSS property value.
	 */
	public static final int INTERNAL_CSS_VALUE				= -2;

	/**
	 * Internal type denoting line ending in a CSS double-quote string.
	 * The state to return to is embedded in the actual end token type.
	 */
	public static final int INTERNAL_CSS_STRING				= -(1<<11);

	/**
	 * Internal type denoting line ending in a CSS single-quote string.
	 * The state to return to is embedded in the actual end token type.
	 */
	public static final int INTERNAL_CSS_CHAR				= -(2<<11);

	/**
	 * Internal type denoting line ending in a CSS multi-line comment.
	 * The state to return to is embedded in the actual end token type.
	 */
	public static final int INTERNAL_CSS_MLC				= -(3<<11);

	/**
	 * The state previous CSS-related state we were in before going into a CSS
	 * string, multi-line comment, etc.
	 */
	private int cssPrevState;

	/**
	 * Used if we're highlighting Less, or <code>null</code> if it's CSS.  This
	 * goes away with {@link #setHighlightingLess(boolean)}.
	 */
	private LessTokenMaker lessTokenMaker;


	/**
	 * Constructor.  This must be here because JFlex does not generate a
	 * no-parameter constructor.
	 */
	public CSSTokenMaker() {
		super();
	}


	/**
	 * Adds the token specified to the current linked list of tokens as an
	 * "end token;" that is, at <code>zzMarkedPos</code>.
	 *
	 * @param tokenType The token's type.
	 */
	private void addEndToken(int tokenType) {
		if (tokenType == INTERNAL_CSS) {
			addNullToken();
		}
		else {
			addToken(zzMarkedPos,zzMarkedPos, tokenType);
		}
	}


	/**
	 * Ends the current line in a CSS lexical state, so the next line starts
	 * in that state.
	 *
	 * @param state The lexical state, such as <code>CSS_VALUE</code>.
	 */
	private void addEndTokenForCssState(int state) {
		switch (state) {
			case CSS_PROPERTY:
				addEndToken(INTERNAL_CSS_PROPERTY);
				break;
			case CSS_VALUE:
				addEndToken(INTERNAL_CSS_VALUE);
				break;
			default: // Should be CSS
				addEndToken(INTERNAL_CSS);
				break;
		}
	}


	/**
	 * Handles text such as <code>a:hover</code> in a block.  In
	 * <code>&#64;media</code> rules and nested CSS it's a selector, which is
	 * added as one token.  Otherwise, it's a property and its value, as in
	 * <code>color:red</code>, so just the property is added, and scanning
	 * continues at the colon.
	 *
	 * @param pseudoClass Whether the text after the colon is a known
	 *        pseudo-class.  This decides if the rest of the line doesn't.
	 */
	private void addPropertyOrNestedSelector(boolean pseudoClass) {
		if (!isNestedSelector(pseudoClass)) {
			yypushback(yylength() - yytext().indexOf(':'));
		}
		addToken(TokenTypes.RESERVED_WORD);
	}


	/**
	 * Returns whether the current match is part of a selector, based on
	 * whether a block starts before the end of the current declaration.
	 *
	 * @param defaultValue The value to return if the line ends first.
	 * @return Whether the current match is part of a selector.
	 */
	private boolean isNestedSelector(boolean defaultValue) {
		for (int i = zzMarkedPos; i < zzEndRead; i++) {
			switch (zzBuffer[i]) {
				case '{':
					return true;
				case ';':
				case '}':
					return false;
				default:
					break;
			}
		}
		return defaultValue;
	}


	/**
	 * Adds the token specified to the current linked list of tokens.
	 *
	 * @param tokenType The token's type.
	 * @see #addToken(int, int, int)
	 */
	private void addHyperlinkToken(int start, int end, int tokenType) {
		int so = start + offsetShift;
		addToken(zzBuffer, start,end, tokenType, so, true);
	}


	/**
	 * Adds the token specified to the current linked list of tokens.
	 *
	 * @param tokenType The token's type.
	 */
	private void addToken(int tokenType) {
		addToken(zzStartRead, zzMarkedPos-1, tokenType);
	}


	/**
	 * Adds the token specified to the current linked list of tokens.
	 *
	 * @param tokenType The token's type.
	 */
	private void addToken(int start, int end, int tokenType) {
		int so = start + offsetShift;
		addToken(zzBuffer, start,end, tokenType, so);
	}


	/**
	 * Adds the token specified to the current linked list of tokens.
	 *
	 * @param array The character array.
	 * @param start The starting offset in the array.
	 * @param end The ending offset in the array.
	 * @param tokenType The token's type.
	 * @param startOffset The offset in the document at which this token
	 *                    occurs.
	 */
	@Override
	public void addToken(char[] array, int start, int end, int tokenType, int startOffset) {
		super.addToken(array, start,end, tokenType, startOffset);
		zzStartRead = zzMarkedPos;
	}


	/**
	 * Returns the closest {@link TokenTypes "standard" token type} for a given
	 * "internal" token type (e.g. one whose value is <code>&lt; 0</code>).
	 */
	@Override
	public int getClosestStandardTokenTypeForInternalType(int type) {
		switch (type) {
			case INTERNAL_CSS_STRING:
			case INTERNAL_CSS_CHAR:
				return TokenTypes.LITERAL_STRING_DOUBLE_QUOTE;
			case INTERNAL_CSS_MLC:
				return TokenTypes.COMMENT_MULTILINE;
		}
		return type;
	}


	@Override
	public String[] getLineCommentStartAndEnd(int languageIndex) {
        return new String[] { "/*", "*/" };
	}


	@Override
	public boolean getMarkOccurrencesOfTokenType(int type) {
		return type==TokenTypes.RESERVED_WORD; // Used for CSS keys
	}


	@Override
	public boolean getShouldIndentNextLineAfter(Token t) {
		if (t!=null && t.length()==1) {
			char ch = t.charAt(0);
			return ch=='{' || ch=='(';
		}
		return false;
	}


	/**
	 * Returns the first token in the linked list of tokens generated
	 * from <code>text</code>.  This method must be implemented by
	 * subclasses so they can correctly implement syntax highlighting.
	 *
	 * @param text The text from which to get tokens.
	 * @param initialTokenType The token type we should start with.
	 * @param startOffset The offset into the document at which
	 *        <code>text</code> starts.
	 * @return The first <code>Token</code> in a linked list representing
	 *         the syntax highlighted text.
	 */
	public Token getTokenList(Segment text, int initialTokenType, int startOffset) {

		if (lessTokenMaker != null) {
			return lessTokenMaker.getTokenList(text, initialTokenType, startOffset);
		}

		text = stripTrailingNewlines(text);
		resetTokenList();
		this.offsetShift = -text.offset + startOffset;
		cssPrevState = CSS; // Shouldn't be necessary

		// Start off in the proper state.
		int state;
		switch (initialTokenType) {
			case INTERNAL_CSS_PROPERTY:
				state = CSS_PROPERTY;
				break;
			case INTERNAL_CSS_VALUE:
				state = CSS_VALUE;
				break;
			default:
				if (initialTokenType<-1024) {
					int main = -(-initialTokenType & 0xffffff00);
					switch (main) {
						default: // Should never happen
						case INTERNAL_CSS_STRING:
							state = CSS_STRING;
							break;
						case INTERNAL_CSS_CHAR:
							state = CSS_CHAR_LITERAL;
							break;
						case INTERNAL_CSS_MLC:
							state = CSS_C_STYLE_COMMENT;
							break;
					}
					cssPrevState = -initialTokenType&0xff;
				}
				else {
					state = YYINITIAL;
				}
		}

		start = text.offset;
		s = text;
		try {
			yyreset(zzReader);
			yybegin(state);
			return yylex();
		} catch (IOException ioe) {
			ioe.printStackTrace();
			return new TokenImpl();
		}

	}


	/**
	 * Overridden to accept letters, digits, underscores, and hyphens.
	 */
	@Override
	public boolean isIdentifierChar(int languageIndex, char ch) {
		return Character.isLetterOrDigit(ch) || ch=='-' || ch=='.' || ch=='_';
	}


	/**
	 * Toggles whether we're highlighting less instead of just CSS.
	 *
	 * @param highlightingLess Whether we're highlighting less.
	 * @deprecated Use a {@link LessTokenMaker} instead.  This will be removed
	 *             in 5.0.0.
	 */
	@Deprecated(since = "4.2.0")
	public void setHighlightingLess(boolean highlightingLess) {
		lessTokenMaker = highlightingLess ? new LessTokenMaker() : null;
	}


	/**
	 * Refills the input buffer.
	 *
	 * @return      <code>true</code> if EOF was reached, otherwise
	 *              <code>false</code>.
	 */
	private boolean zzRefill() {
		return zzCurrentPos>=s.offset+s.count;
	}


	/**
	 * Resets the scanner to read from a new input stream.
	 * Does not close the old reader.
	 *
	 * All internal variables are reset, the old input stream
	 * <b>cannot</b> be reused (internal buffer is discarded and lost).
	 * Lexical state is set to <tt>YY_INITIAL</tt>.
	 *
	 * @param reader   the new input stream
	 */
	public final void yyreset(java.io.Reader reader) {
		// 's' has been updated.
		zzBuffer = s.array;
		// The buffer is the segment's array, so it's always "full".  zzEndRead
		// is one past the line's last character.
		zzStartRead = s.offset;
		zzEndRead = zzStartRead + s.count;
		zzCurrentPos = zzMarkedPos = s.offset;
		zzLexicalState = YYINITIAL;
		zzReader = reader;
		zzAtEOF  = false;
	}


%}

Whitespace					= ([ \t]+)
Digit						= ([0-9])
Letter						= ([A-Za-z])
LetterOrUnderscore			= ({Letter}|[_])
LetterOrUnderscoreOrDash	= ({LetterOrUnderscore}|[\-])

%include css-macros.inc

// A selector in a block, such as in an @media rule
CSS_NestedSelector			= (({CSS_SelectorPiece}{CSS_PseudoClass}*)|("&"{CSS_SelectorPiece}))

URLGenDelim				= ([:\/\?#\[\]@])
URLSubDelim				= ([\!\$&'\(\)\*\+,;=])
URLUnreserved			= ({LetterOrUnderscore}|{Digit}|[\-\.\~])
URLCharacter			= ({URLGenDelim}|{URLSubDelim}|{URLUnreserved}|[%])
URLCharacters			= ({URLCharacter}*)
URLEndCharacter			= ([\/\$]|{Letter}|{Digit})
URL						= (((https?|f(tp|ile))"://"|"www.")({URLCharacters}{URLEndCharacter})?)


%state CSS_PROPERTY
%state CSS_VALUE
%state CSS_STRING
%state CSS_CHAR_LITERAL
%state CSS_C_STYLE_COMMENT

%%

<YYINITIAL> {
	{CSS_Hex}				{ addToken(TokenTypes.IDENTIFIER); }
%include css-selector-rules.inc
	{CSS_Digits}			{ addToken(TokenTypes.IDENTIFIER); }
	"//"					{ addToken(TokenTypes.IDENTIFIER); }
}

%include css-rules.inc

<CSS_PROPERTY> {
	/* Either a selector in a nested block, or a property and value with no space between them. */
	{CSS_Property}{CSS_PseudoClass}+	{ addPropertyOrNestedSelector(true); }
	{CSS_Property}":"[\w]+	{ addPropertyOrNestedSelector(false); }
	{CSS_NestedSelector}	{ addToken(TokenTypes.IDENTIFIER); }
	"//"					{ addToken(TokenTypes.IDENTIFIER); }
}

<CSS_PROPERTY, CSS_VALUE> {
	{CSS_AtKeyword}			{ addToken(TokenTypes.IDENTIFIER); }
}
