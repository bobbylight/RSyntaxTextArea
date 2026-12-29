/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.io.*;
import javax.swing.text.Segment;
import java.util.Stack;

import org.fife.ui.rsyntaxtextarea.*;


/**
 * Scanner for JavaScript files.  Most of its rules are in the
 * <code>js-*.inc</code> files, which it shares with the specs for TypeScript
 * and the languages JavaScript can be embedded in.  The rules for E4X are in the
 * <code>e4x-*.inc</code> files, which it only shares with TypeScript.<p>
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
 * @version 0.9
 */
%%

%public
%class JavaScriptTokenMaker
%extends AbstractJFlexCTokenMaker
%unicode
%type org.fife.ui.rsyntaxtextarea.Token


%{

    /**
     * The lexical state for JavaScript outside of any string or comment.  The
     * shared JavaScript rules use this name for it.
     */
    private static final int JAVASCRIPT = YYINITIAL;

    /**
     * Internal type denoting a line ending in JavaScript, outside of any string
     * or comment.
     */
    private static final int INTERNAL_IN_JS				= TokenTypes.NULL;

	/**
     * Token type specifying we're in a JavaScript multiline comment.
     */
    static final int INTERNAL_IN_JS_MLC				= -8;

    /**
     * Token type specifying we're in a JavaScript documentation comment.
     */
    static final int INTERNAL_IN_JS_COMMENT_DOCUMENTATION = -9;

    /**
     * Token type specifying we're in an invalid multi-line JS string.
     */
    static final int INTERNAL_IN_JS_STRING_INVALID	= -10;

    /**
     * Token type specifying we're in a valid multi-line JS string.
     */
    static final int INTERNAL_IN_JS_STRING_VALID		= -11;

    /**
     * Token type specifying we're in an invalid multi-line JS single-quoted string.
     */
    static final int INTERNAL_IN_JS_CHAR_INVALID	= -12;

    /**
     * Token type specifying we're in a valid multi-line JS single-quoted string.
     */
    static final int INTERNAL_IN_JS_CHAR_VALID		= -13;

    static final int INTERNAL_E4X = -14;

    static final int INTERNAL_E4X_INTAG = -15;

    static final int INTERNAL_E4X_MARKUP_PROCESSING_INSTRUCTION = -16;

	static final int INTERNAL_E4X_COMMENT = -(1<<11);

    static final int INTERNAL_E4X_DTD = -18;

    static final int INTERNAL_E4X_DTD_INTERNAL = -19;

    static final int INTERNAL_E4X_ATTR_SINGLE = -20;

    static final int INTERNAL_E4X_ATTR_DOUBLE = -21;

    static final int INTERNAL_E4X_MARKUP_CDATA = -22;

    /**
     * Token type specifying we're in a valid multi-line template literal.
     */
    static final int INTERNAL_IN_JS_TEMPLATE_LITERAL_VALID = -23;

    /**
     * Token type specifying we're in an invalid multi-line template literal.
     */
    static final int INTERNAL_IN_JS_TEMPLATE_LITERAL_INVALID = -24;

    /**
     * Token type specifying we're in a JavaScript template literal's <code>${...}</code>
     * expression, in a template literal that is valid so far.  The number of
     * nested <code>${</code> is embedded in the actual end token type.
     */
    static final int INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_VALID = -(2<<11);

    /**
     * Token type specifying we're in a JavaScript template literal's <code>${...}</code>
     * expression, in a template literal that is invalid.  The number of
     * nested <code>${</code> is embedded in the actual end token type.
     */
    static final int INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_INVALID = -(3<<11);

%include js-code.inc

%include e4x-code.inc

    /**
     * The version of JavaScript being highlighted.
     */
    private static String jsVersion;

    /**
     * Language state set on JS tokens.  Must be 0.
     */
    private static final int LANG_INDEX_DEFAULT	= 0;


    /**
     * Constructor.  This must be here because JFlex does not generate a
     * no-parameter constructor.
     */
    public JavaScriptTokenMaker() {
        super();
    }


    static {
        jsVersion = "1.7"; // Many folks using JS tend to be bleeding edge
    }


    /**
     * Adds the token specified to the current linked list of tokens as an
     * "end token;" that is, at <code>zzMarkedPos</code>.
     *
     * @param tokenType The token's type.
     */
    private void addEndToken(int tokenType) {
        if (tokenType == TokenTypes.NULL) {
            addNullToken();
        }
        else {
            addToken(zzMarkedPos,zzMarkedPos, tokenType);
        }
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
     * Returns the closest {@link TokenTypes} "standard" token type for a given
     * "internal" token type (e.g. one whose value is <code>&lt; 0</code>).
     */
    @Override
    public int getClosestStandardTokenTypeForInternalType(int type) {
        switch (type) {
            case INTERNAL_IN_JS_MLC:
                return TokenTypes.COMMENT_MULTILINE;
            case INTERNAL_IN_JS_COMMENT_DOCUMENTATION:
                return TokenTypes.COMMENT_DOCUMENTATION;
            case INTERNAL_IN_JS_STRING_INVALID:
            case INTERNAL_IN_JS_STRING_VALID:
            case INTERNAL_IN_JS_CHAR_INVALID:
            case INTERNAL_IN_JS_CHAR_VALID:
                return TokenTypes.LITERAL_STRING_DOUBLE_QUOTE;
            case INTERNAL_IN_JS_TEMPLATE_LITERAL_VALID:
                return TokenTypes.LITERAL_BACKQUOTE;
            case INTERNAL_IN_JS_TEMPLATE_LITERAL_INVALID:
                return TokenTypes.ERROR_STRING_DOUBLE;
        }
        return type;
    }


    /**
     * Returns the JavaScript version being highlighted.
     *
     * @return Supported JavaScript version.
     * @see #isJavaScriptCompatible(String)
     */
    public static String getJavaScriptVersion() {
        return jsVersion;
    }


    @Override
    public String[] getLineCommentStartAndEnd(int languageIndex) {
        return new String[] { "//", null };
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
        validJSString = true;
        e4x_prevState = YYINITIAL;
        e4x_inInternalDtd = false;
        int languageIndex = LANG_INDEX_DEFAULT;

        // Start off in the proper state.
        int state;
        switch (initialTokenType) {
            case INTERNAL_IN_JS_MLC:
                state = JS_MLC;
                break;
            case INTERNAL_IN_JS_COMMENT_DOCUMENTATION:
                state = JS_DOCCOMMENT;
                start = text.offset;
                break;
            case INTERNAL_IN_JS_STRING_INVALID:
                state = JS_STRING;
                validJSString = false;
                break;
            case INTERNAL_IN_JS_STRING_VALID:
                state = JS_STRING;
                break;
            case INTERNAL_IN_JS_CHAR_INVALID:
                state = JS_CHAR;
                validJSString = false;
                break;
            case INTERNAL_IN_JS_CHAR_VALID:
                state = JS_CHAR;
                break;
            case INTERNAL_E4X:
                state = E4X;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_E4X_INTAG:
                state = E4X_INTAG;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_E4X_MARKUP_PROCESSING_INSTRUCTION:
                state = E4X_PI;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_E4X_DTD:
                state = E4X_DTD;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_E4X_DTD_INTERNAL:
                state = E4X_DTD;
                e4x_inInternalDtd = true;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_E4X_ATTR_SINGLE:
                state = E4X_INATTR_SINGLE;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_E4X_ATTR_DOUBLE:
                state = E4X_INATTR_DOUBLE;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_E4X_MARKUP_CDATA:
                state = E4X_CDATA;
                languageIndex = LANG_INDEX_E4X;
                break;
            case INTERNAL_IN_JS_TEMPLATE_LITERAL_VALID:
                state = JS_TEMPLATE_LITERAL;
                validJSString = true;
                break;
            case INTERNAL_IN_JS_TEMPLATE_LITERAL_INVALID:
                state = JS_TEMPLATE_LITERAL;
                validJSString = false;
                break;
            default:
                if (initialTokenType<-1024) { // INTERNAL_E4X_COMMENT - prevState, or INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_xxx - depth
                    int main = -(-initialTokenType & 0xffffff00);
                    switch (main) {
                        case INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_VALID:
                        case INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_INVALID:
                            state = JS_TEMPLATE_LITERAL_EXPR;
                            validJSString = main==INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_VALID;
                            setTemplateLiteralExprDepth(-initialTokenType&0xff);
                            break;
                        default: // Should never happen
                        case INTERNAL_E4X_COMMENT:
                            state = E4X_COMMENT;
                            e4x_prevState = -initialTokenType&0xff;
                            languageIndex = LANG_INDEX_E4X;
                            break;
                    }
                }
                else { // Shouldn't happen
                    state = YYINITIAL;
                }
        }

        setLanguageIndex(languageIndex);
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
     * Returns whether features for a specific JS version should be honored
     * while highlighting.
     *
     * @param version JavaScript version required
     * @return Whether the JavaScript version is the same or greater than
     *         version required.
     */
    public static boolean isJavaScriptCompatible(String version) {
        return jsVersion.compareTo(version) >= 0;
    }


    /**
     * Set the supported JavaScript version because some keywords were
     * introduced on or after this version.
     *
     * @param javaScriptVersion The version of JavaScript to support, such as
     *        "<code>1.5</code>" or "<code>1.6</code>".
     * @see #isJavaScriptCompatible(String)
     * @see #getJavaScriptVersion()
     */
    public static void setJavaScriptVersion(String javaScriptVersion) {
        jsVersion = javaScriptVersion;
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

Whitespace			= ([ \t\f]+)

Letter							= [A-Za-z]
NonzeroDigit						= [1-9]
Digit							= ("0"|{NonzeroDigit})
HexDigit							= ({Digit}|[A-Fa-f])
OctalDigit						= ([0-7])
LetterOrDigit					= ({Letter}|{Digit})
EscapedSourceCharacter				= ("u"{HexDigit}{HexDigit}{HexDigit}{HexDigit})
NonSeparator						= ([^\t\f\r\n\ \(\)\{\}\[\]\;\,\.\=\>\<\!\~\?\:\+\-\*\/\&\|\^\%\"\'\`]|"#"|"\\")
IdentifierStart					= ({Letter}|"_"|"$")
IdentifierPart						= ({IdentifierStart}|{Digit}|("\\"{EscapedSourceCharacter}))
%include js-macros.inc

%include e4x-macros.inc

%include url-macros.inc


%state JS_STRING
%state JS_CHAR
%state JS_MLC
%state JS_DOCCOMMENT
%state JS_EOL_COMMENT
%state E4X
%state E4X_COMMENT
%state E4X_PI
%state E4X_DTD
%state E4X_INTAG
%state E4X_INATTR_DOUBLE
%state E4X_INATTR_SINGLE
%state E4X_CDATA
%state JS_TEMPLATE_LITERAL
%state JS_TEMPLATE_LITERAL_EXPR

%%

<YYINITIAL> {
%include e4x-main-rules.inc

%include js-keywords.inc

%include js-main-rules.inc
}

%include js-rules.inc

%include e4x-rules.inc
