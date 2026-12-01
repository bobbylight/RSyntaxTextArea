/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.io.*;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.*;


/**
 * Scanner for <code>.env</code> files.<p>
 *
 * This implementation was created using
 * <a href="https://www.jflex.de/">JFlex</a> 1.4.1; however, the generated file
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
 * @version 1.0
 *
 */
%%

%public
%class EnvTokenMaker
%extends AbstractJFlexTokenMaker
%unicode
%type org.fife.ui.rsyntaxtextarea.Token


%{

	/**
	 * The text position at the last state to be included in yytext.
	 * The generated scanner uses this for lookahead.
	 */
	private int zzPushbackPos;


	/**
	 * Constructor.  This must be here because JFlex does not generate a
	 * no-parameter constructor.
	 */
	public EnvTokenMaker() {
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


	@Override
	public String[] getLineCommentStartAndEnd(int languageIndex) {
		return new String[] { "#", null };
	}


	/**
	 * Returns whether tokens of the specified type should have "mark
	 * occurrences" enabled for the current programming language.
	 *
	 * @param type The token type.
	 * @return Whether tokens of this type should have "mark occurrences"
	 *         enabled.
	 */
	@Override
	public boolean getMarkOccurrencesOfTokenType(int type) {
		return type == TokenTypes.VARIABLE;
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

		text = stripTrailingNewlines(text);
		resetTokenList();
		this.offsetShift = -text.offset + startOffset;

		// Env files are always scanned one line at a time; a key/value pair
		// never spans multiple lines, so we always start fresh.
		s = text;
		try {
			yyreset(zzReader);
			yybegin(YYINITIAL);
			return yylex();
		} catch (IOException ioe) {
			ioe.printStackTrace();
			return new TokenImpl();
		}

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
		/*
		 * We replaced the line below with the two below it because zzRefill
		 * no longer "refills" the buffer (since the way we do it, it's always
		 * "full" the first time through, since it points to the segment's
		 * array).  So, we assign zzEndRead here.
		 */
		//zzStartRead = zzEndRead = s.offset;
		zzStartRead = s.offset;
		zzEndRead = zzStartRead + s.count - 1;
		zzCurrentPos = zzMarkedPos = zzPushbackPos = s.offset;
		zzLexicalState = YYINITIAL;
		zzReader = reader;
		zzAtEOF  = false;
	}


%}

Letter						= ([A-Za-z])
Digit						= ([0-9])
KeyStart					= ({Letter}|"_")
KeyChar						= ({KeyStart}|{Digit})
Key							= ({KeyStart}{KeyChar}*)
Whitespace					= ([ \t]+)

IntegerLiteral				= ("-"?{Digit}+)
FloatLiteral				= ({IntegerLiteral}"."{Digit}+([eE][+\-]?{Digit}+)?)
BooleanLiteral				= ([tT][rR][uU][eE]|[fF][aA][lL][sS][eE])

UnquotedValueChar			= ([^ \t\n\"\'#])
UnquotedValue				= ({UnquotedValueChar}+)

URLGenDelim					= ([:\/\?#\[\]@])
URLSubDelim					= ([\!\$&'\(\)\*\+,;=])
URLUnreserved				= ({Letter}|{Digit}|[_\-\.\~])
URLCharacter				= ({URLGenDelim}|{URLSubDelim}|{URLUnreserved}|[%])
URLCharacters				= ({URLCharacter}*)
URLEndCharacter				= ([\/\$]|{Letter}|{Digit})
URL							= (((https?|f(tp|ile))"://"|"www.")({URLCharacters}{URLEndCharacter})?)

%state VALUE
%state DOUBLE_QUOTE
%state SINGLE_QUOTE
%state EOL_COMMENT

%%

<YYINITIAL> {
	{Whitespace}				{ addToken(TokenTypes.WHITESPACE); }
	"export"/{Whitespace}		{ addToken(TokenTypes.RESERVED_WORD); }
	{Key}						{ addToken(TokenTypes.VARIABLE); }
	"="							{ addToken(TokenTypes.OPERATOR); start = zzMarkedPos; yybegin(VALUE); }
	"#"							{ start = zzMarkedPos-1; yybegin(EOL_COMMENT); }
	\n |
	<<EOF>>						{ addNullToken(); return firstToken; }

	/* Catch any other (unhandled) characters and flag them as identifiers. */
	.							{ addToken(TokenTypes.IDENTIFIER); }
}

<VALUE> {
	{Whitespace}				{ addToken(TokenTypes.WHITESPACE); }
	\"							{ start = zzMarkedPos-1; yybegin(DOUBLE_QUOTE); }
	\'							{ start = zzMarkedPos-1; yybegin(SINGLE_QUOTE); }
	"#"							{ start = zzMarkedPos-1; yybegin(EOL_COMMENT); }
	{BooleanLiteral}			{ addToken(TokenTypes.LITERAL_BOOLEAN); }
	{FloatLiteral}				{ addToken(TokenTypes.LITERAL_NUMBER_FLOAT); }
	{IntegerLiteral}			{ addToken(TokenTypes.LITERAL_NUMBER_DECIMAL_INT); }
	{UnquotedValue}				{ addToken(TokenTypes.IDENTIFIER); }
	\n |
	<<EOF>>						{ addNullToken(); return firstToken; }
}

<DOUBLE_QUOTE> {
	[^\n\\\"]+					{}
	\\.?						{ /* Skip escaped chars (double quote). */ }
	\"							{ yybegin(VALUE); addToken(start,zzStartRead, TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); }
	\n |
	<<EOF>>						{ addToken(start,zzStartRead-1, TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); return firstToken; }
}

<SINGLE_QUOTE> {
	[^\n\\\']+					{}
	\\.?						{ /* Skip escaped chars (single quote). */ }
	\'							{ yybegin(VALUE); addToken(start,zzStartRead, TokenTypes.LITERAL_CHAR); }
	\n |
	<<EOF>>						{ addToken(start,zzStartRead-1, TokenTypes.LITERAL_CHAR); return firstToken; }
}

<EOL_COMMENT> {
	[^hwf\n]+					{}
	{URL}						{ int temp=zzStartRead; addToken(start,zzStartRead-1, TokenTypes.COMMENT_EOL); addHyperlinkToken(temp,zzMarkedPos-1, TokenTypes.COMMENT_EOL); start = zzMarkedPos; }
	[hwf]						{}
	\n |
	<<EOF>>						{ addToken(start,zzStartRead-1, TokenTypes.COMMENT_EOL); addNullToken(); return firstToken; }
}
