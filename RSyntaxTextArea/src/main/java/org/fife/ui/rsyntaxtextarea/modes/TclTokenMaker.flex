/*
 * 10/03/2007
 *
 * TclTokenMaker.java - Scanner for the Tcl programming language.
 *
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.io.*;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.*;


/**
 * Scanner for the Tcl programming language.<p>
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
 * @version 0.5
 *
 */
%%

%public
%class TclTokenMaker
%extends AbstractJFlexCTokenMaker
%unicode
%type org.fife.ui.rsyntaxtextarea.Token


%{


	/**
	 * Constructor.  This must be here because JFlex does not generate a
	 * no-parameter constructor.
	 */
	public TclTokenMaker() {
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
	@Override
	public Token getTokenList(Segment text, int initialTokenType, int startOffset) {

		text = stripTrailingNewlines(text);
		resetTokenList();
		this.offsetShift = -text.offset + startOffset;

		// Start off in the proper state.
		int state = YYINITIAL;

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
	public final void yyreset(Reader reader) {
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
		zzCurrentPos = zzMarkedPos = s.offset;
		zzLexicalState = YYINITIAL;
		zzReader = reader;
		zzAtEOF  = false;
	}


%}

Letter							= [A-Za-z]
NonzeroDigit						= [1-9]
Digit							= ("0"|{NonzeroDigit})
HexDigit							= ({Digit}|[A-Fa-f])
OctalDigit						= ([0-7])
EscapedSourceCharacter				= ("u"{HexDigit}{HexDigit}{HexDigit}{HexDigit})
NonSeparator						= ([^\t\f\r\n\ \(\)\{\}\[\]\;\,\.\=\>\<\!\~\?\:\+\-\*\/\&\|\^\%\"\']|"#"|"\\")
IdentifierStart					= ({Letter}|"_"|"$")
IdentifierPart						= ({IdentifierStart}|{Digit}|("\\"{EscapedSourceCharacter}))

LineTerminator				= (\n)
WhiteSpace				= ([ \t\f])

UnclosedStringLiteral		= ([\"]([\\].|[^\\\"])*[^\"]?)
StringLiteral				= ({UnclosedStringLiteral}[\"])

LineCommentBegin			= "#"

IntegerHelper1				= (({NonzeroDigit}{Digit}*)|"0")
IntegerHelper2				= ("0"(([xX]{HexDigit}+)|({OctalDigit}*)))
IntegerLiteral				= ({IntegerHelper1}[lL]?)
HexLiteral				= ({IntegerHelper2}[lL]?)
FloatHelper1				= ([fFdD]?)
FloatHelper2				= ([eE][+-]?{Digit}+{FloatHelper1})
FloatLiteral1				= ({Digit}+"."({FloatHelper1}|{FloatHelper2}|{Digit}+({FloatHelper1}|{FloatHelper2})))
FloatLiteral2				= ("."{Digit}+({FloatHelper1}|{FloatHelper2}))
FloatLiteral3				= ({Digit}+{FloatHelper2})
FloatLiteral				= ({FloatLiteral1}|{FloatLiteral2}|{FloatLiteral3}|({Digit}+[fFdD]))
ErrorNumberFormat			= (({IntegerLiteral}|{HexLiteral}|{FloatLiteral}){NonSeparator}+)

Separator					= ([\(\)\{\}\[\]])
Separator2				= ([\;,.])

Operator					= ("="|"!"|"+"|"-"|"*"|"/"|">"=?|"<"=?|"%"|"&"|"|"|"^"|"~")

Identifier				= ({IdentifierStart}{IdentifierPart}*)
ErrorIdentifier			= ({NonSeparator}+)


%%

/* Keywords */
<YYINITIAL> "append"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "array"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "auto_mkindex"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "concat"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "console"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "eval"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "expr"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "format"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "global"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "set"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "trace"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "unset"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "upvar"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "join"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "lappend"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "lindex"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "linsert"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "list"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "llength"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "lrange"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "lreplace"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "lsearch"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "lsort"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "split"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "scan"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "string"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "regexp"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "regsub"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "if"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "else"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "elseif"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "switch"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "for"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "foreach"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "while"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "break"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "continue"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "proc"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "return"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "source"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "unkown"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "uplevel"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "cd"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "close"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "eof"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "file"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "flush"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "gets"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "glob"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "open"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "read"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "puts"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "pwd"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "seek"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "tell"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "catch"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "error"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "exec"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "pid"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "after"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "time"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "exit"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "history"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "rename"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "info"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "ceil"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "floor"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "round"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "incr"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "hypot"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "abs"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "acos"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "cos"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "cosh"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "asin"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "sin"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "sinh"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "atan"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "atan2"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "tan"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "tanh"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "log"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "log10"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "fmod"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "pow"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "hypot"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "sqrt"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "double"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "int"				{ addToken(TokenTypes.RESERVED_WORD); }

<YYINITIAL> "bind"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "button"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "canvas"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "checkbutton"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "destroy"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "entry"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "focus"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "frame"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "grab"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "image"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "label"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "listbox"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "lower"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "menu"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "menubutton"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "message"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "option"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "pack"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "placer"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "radiobutton"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "raise"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "scale"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "scrollbar"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "selection"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "send"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "text"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "tk"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "tkerror"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "tkwait"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "toplevel"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "update"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "winfo"				{ addToken(TokenTypes.RESERVED_WORD); }
<YYINITIAL> "wm"				{ addToken(TokenTypes.RESERVED_WORD); }


<YYINITIAL> {

	{LineTerminator}				{ addNullToken(); return firstToken; }

	{Identifier}					{ addToken(TokenTypes.IDENTIFIER); }

	{WhiteSpace}+					{ addToken(TokenTypes.WHITESPACE); }

	/* String/Character literals. */
	{StringLiteral}				{ addToken(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); }
	{UnclosedStringLiteral}			{ addToken(TokenTypes.ERROR_STRING_DOUBLE); addNullToken(); return firstToken; }

	/* Comment literals. */
	{LineCommentBegin}.*			{ addToken(TokenTypes.COMMENT_EOL); addNullToken(); return firstToken; }

	/* Separators. */
	{Separator}					{ addToken(TokenTypes.SEPARATOR); }
	{Separator2}					{ addToken(TokenTypes.IDENTIFIER); }

	/* Operators. */
	{Operator}					{ addToken(TokenTypes.OPERATOR); }

	/* Numbers */
	{IntegerLiteral}				{ addToken(TokenTypes.LITERAL_NUMBER_DECIMAL_INT); }
	{HexLiteral}					{ addToken(TokenTypes.LITERAL_NUMBER_HEXADECIMAL); }
	{FloatLiteral}					{ addToken(TokenTypes.LITERAL_NUMBER_FLOAT); }
	{ErrorNumberFormat}				{ addToken(TokenTypes.ERROR_NUMBER_FORMAT); }

	{ErrorIdentifier}				{ addToken(TokenTypes.ERROR_IDENTIFIER); }

	/* Ended with a line not in a string or comment. */
	<<EOF>>						{ addNullToken(); return firstToken; }

	/* Catch any other (unhandled) characters and flag them as bad. */
	.							{ addToken(TokenTypes.ERROR_IDENTIFIER); }

}
