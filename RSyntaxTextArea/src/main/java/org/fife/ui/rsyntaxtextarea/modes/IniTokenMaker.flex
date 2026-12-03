/*
 * 11/04/2016
 *
 * IniTokenMaker.java - Scanner for .ini files.
 * 
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.io.*;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.*;


/**
 * This class splits up text into tokens representing a .ini file.<p>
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
 * @version 0.4
 *
 */
%%

%public
%class IniTokenMaker
%extends AbstractJFlexTokenMaker
%unicode
%type org.fife.ui.rsyntaxtextarea.Token


%{


	/**
	 * Constructor.  This must be here because JFlex does not generate a
	 * no-parameter constructor.
	 */
	public IniTokenMaker() {
		super();
	}

	void addToken(int tokenType) {
        super.addToken(s.array, zzStartRead, zzMarkedPos - 1, tokenType, start + zzStartRead - s.offset);
    }

    @Override
    public String[] getLineCommentStartAndEnd(int languageIndex) {
        return new String[]{";", null};
    }

    @Override
    public Token getTokenList(Segment text, int initialTokenType, int startOffset) {
        text = stripTrailingNewlines(text);
        resetTokenList();

        try {
            super.s = text;
            super.start = startOffset;
            yyreset(zzReader);
            yylex();
        } catch (IOException e) {
            e.printStackTrace();
            return new TokenImpl();
        }

        return firstToken;
    }

    /**
     * Refills the input buffer.
     *
     * @return <code>true</code> if EOF was reached, otherwise
     *         <code>false</code>.
     */
    private boolean zzRefill() {
        return zzCurrentPos >= s.offset + s.count;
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
        // The buffer is the segment's array, so it's always "full".  zzEndRead
        // is one past the line's last character.
        zzStartRead = s.offset;
        zzEndRead = zzStartRead + s.count;
        zzCurrentPos = zzMarkedPos = s.offset;
        zzLexicalState = YYINITIAL;
        zzReader = reader;
        zzAtEOF  = false;
    }

    int idStart = -1;
    int idEnd = -1;

    void updateIdentifier() {
        if (idStart < 0) {
            idStart = zzStartRead;
        }

        idEnd = zzMarkedPos - 1;
    }

    void addIdentifier(int type) {
        if (idStart >= 0) {
            super.addToken(s.array, idStart, idEnd, type, start + idStart - s.offset);
            idStart = idEnd = -1;
        }
    }
%}

Equals				= ([=])
Escaped             = "\\"[tnr\"f0;#'\\]
Identifier			= ([^ \t\n#;\[=]+)
Whitespace			= ([ \t]+)
Comment				= ([#;].*)
Section				= ([\[][^\]]*[\]]?)

%state VALUE
%state STRING
%state SINGLE_QUOTE_STRING
%state PRE_VALUE

%%

<YYINITIAL> {
	{Identifier}		{ addToken(TokenTypes.DATA_TYPE); }
	{Equals}			{ addToken(TokenTypes.OPERATOR); yybegin(PRE_VALUE); }
	{Whitespace}		{ addToken(TokenTypes.WHITESPACE); }
	{Comment}			{ addToken(TokenTypes.COMMENT_EOL); }
	{Section}			{ addToken(TokenTypes.PREPROCESSOR); }
    \n                  { addNullToken(); return firstToken; }
	<<EOF>>				{ addNullToken(); return firstToken; }
}

<PRE_VALUE> {
    {Whitespace}        { addToken(TokenTypes.WHITESPACE); }
    [\"]                { addToken(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); yybegin(STRING); }
    [']                 { addToken(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); yybegin(SINGLE_QUOTE_STRING); }
    [^] 				{ yypushback(1); yybegin(VALUE); }
    <<EOF>>				{ addNullToken(); return firstToken; }
}

<STRING> {
    [\"]                { addIdentifier(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); addToken(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); yybegin(VALUE); }
}

<SINGLE_QUOTE_STRING> {
    [']                 { addIdentifier(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); addToken(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); yybegin(VALUE); }
}

<STRING, SINGLE_QUOTE_STRING> {
    {Escaped}           { addIdentifier(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); addToken(TokenTypes.REGEX); }
    {Whitespace}        { addIdentifier(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); addToken(TokenTypes.WHITESPACE); }
    [^]                 { updateIdentifier(); }
    <<EOF>>				{ addIdentifier(TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); addNullToken(); return firstToken; }
}

<VALUE> {
    {Comment}			{ addIdentifier(TokenTypes.IDENTIFIER); addToken(TokenTypes.COMMENT_EOL); }
    {Whitespace}        { addIdentifier(TokenTypes.IDENTIFIER); addToken(TokenTypes.WHITESPACE); }
	[^]                 { updateIdentifier(); }
	<<EOF>>				{ addIdentifier(TokenTypes.IDENTIFIER); addNullToken(); return firstToken; }
}
