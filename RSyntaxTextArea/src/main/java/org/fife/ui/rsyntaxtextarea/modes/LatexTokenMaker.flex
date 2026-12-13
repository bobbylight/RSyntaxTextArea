/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.io.IOException;
import javax.swing.text.Segment;

import org.fife.ui.rsyntaxtextarea.AbstractJFlexTokenMaker;
import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenImpl;


/**
 * Scanner for the LaTeX.<p>
 *
 * This implementation was created using
 * <a href="https://www.jflex.de/">JFlex</a>; however, the generated file
 * was modified for performance.  Memory allocation needs to be almost
 * completely removed to be competitive with the handwritten lexers (subclasses
 * of <code>AbstractTokenMaker</code>), so this class has been modified so that
 * Strings are never allocated (via yytext()), and the scanner never has to
 * worry about refilling its buffer (needlessly copying chars around).
 * We can achieve this because RSTA always scans exactly 1 line of tokens at a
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
 * @author Mattia Marelli
 * @version 2.0
 *
 */
/*
 * 08/12/2025
 *
 * LatexTokenMaker.java - Scanner for LaTeX.
 *
 * This library is distributed under a modified BSD license. See the included
 * LICENSE file for details.
 */
%%

%public
%class LatexTokenMaker
%extends AbstractJFlexTokenMaker
%unicode
%type org.fife.ui.rsyntaxtextarea.Token


%{

	/*
	 * State carried from one line to the next.  It is encoded in the type of
	 * the (empty, non-paintable) token ending each line:
	 *
	 *     type = -(sub | mathMode << 3 | verbKind << 6)
	 *
	 * or Token.NULL when all three are 0.
	 */

	/** Sub-states: what the line is in the middle of, besides math. */
	private static final int SUB_NONE = 0;
	private static final int SUB_CMD_ARGS = 1;	// after \label, \cite, ...
	private static final int SUB_OPT = 2;		// inside [...]
	private static final int SUB_ARG = 3;		// inside {...}
	private static final int SUB_VERBATIM = 4;	// inside a verbatim environment

	/** Math modes, i.e. how the current math block was opened. */
	private static final int MATH_NONE = 0;
	private static final int MATH_DOLLAR = 1;			// $ ... $
	private static final int MATH_PAREN = 2;			// \( ... \)
	private static final int MATH_DOLLAR_DOLLAR = 3;	// $$ ... $$
	private static final int MATH_BRACKET = 4;			// \[ ... \]
	private static final int MATH_ENV = 5;				// \begin{equation} ...

	/**
	 * Verbatim environments; the index is the <code>verbKind</code>.  Must
	 * match {VerbatimEnvName} below, and have at most 8 entries.
	 */
	private static final String[] VERBATIM_ENVS = {
		"verbatim", "verbatim*", "Verbatim", "Verbatim*", "BVerbatim",
		"lstlisting", "minted", "comment",
	};
	private static final int VERB_KIND_COMMENT = 7;

	/** Token type of verbatim text (<code>\verb</code>, verbatim environments). */
	private static final int VERBATIM_TOKEN_TYPE = Token.LITERAL_BACKQUOTE;

	private int mathMode;
	private int verbKind;

	/** Start of the comment being scanned (comments are added as few tokens as possible). */
	private int commentStart;

	/** End token type to use if the line ends in the comment being scanned. */
	private int commentCarry;

	/** Nesting of braces inside an argument (not carried between lines). */
	private int argDepth;


	/**
	 * Constructor. This must be here because JFlex does not generate a
	 * no-parameter constructor.
	 */
	public LatexTokenMaker() {
	}


	/**
	 * Adds the token specified to the current linked list of tokens.  Math
	 * blocks use language index 1, so they get the secondary language
	 * background.
	 *
	 * @param start The token's start, as an index into <code>zzBuffer</code>.
	 * @param end The token's end (inclusive).  If it's before
	 *        <code>start</code>, nothing is added.
	 * @param tokenType The token's type.
	 * @param hyperlink Whether the token is a hyperlink.
	 */
	private void addToken(int start, int end, int tokenType, boolean hyperlink) {
		if (end >= start) {
			setLanguageIndex(mathMode != MATH_NONE ? 1 : 0);
			addToken(zzBuffer, start, end, tokenType, start + offsetShift, hyperlink);
		}
	}


	private void addToken(int start, int end, int tokenType) {
		addToken(start, end, tokenType, false);
	}


	/**
	 * Adds the matched text as a token.
	 *
	 * @param tokenType The token's type.
	 */
	private void addToken(int tokenType) {
		addToken(zzStartRead, zzMarkedPos - 1, tokenType, false);
	}


	/**
	 * Adds the matched text as a math delimiter: always in language 1, so the
	 * secondary language background covers the delimiters too.
	 */
	private void addMathDelimiter() {
		setLanguageIndex(1);
		addToken(zzBuffer, zzStartRead, zzMarkedPos - 1, Token.SEPARATOR,
				zzStartRead + offsetShift, false);
	}


	private void openMath(int mode) {
		addMathDelimiter();
		mathMode = mode;
		yybegin(MATH);
	}


	private void closeMath() {
		addMathDelimiter();
		mathMode = MATH_NONE;
		yybegin(YYINITIAL);
	}


	/**
	 * Adds the empty, non-paintable token ending the line, whose type carries
	 * the state to the next line.
	 */
	private void addEndToken(int tokenType) {
		if (tokenType == Token.NULL) {
			addNullToken();
		}
		else {
			addToken(zzBuffer, zzEndRead, zzEndRead - 1, tokenType, zzEndRead + offsetShift);
		}
	}


	/**
	 * Returns the end token type for a line ending in sub-state <code>sub</code>.
	 */
	private int encodeState(int sub) {
		int value = sub | (mathMode << 3) | (verbKind << 6);
		return value == 0 ? Token.NULL : -value;
	}


	/**
	 * Returns the sub-state for the current lexical state.  Only called when
	 * a comment starts, which can't happen in a verbatim environment.
	 */
	private int currentSubState() {
		switch (yystate()) {
			case CMD_ARGS:
				return SUB_CMD_ARGS;
			case OPT:
				return SUB_OPT;
			case ARG:
				return SUB_ARG;
			default:
				return SUB_NONE;
		}
	}


	/**
	 * Goes back to plain text or math, whichever we're in.
	 */
	private void returnToBase() {
		yybegin(mathMode != MATH_NONE ? MATH : YYINITIAL);
	}


	private void startComment() {
		commentStart = zzStartRead;
		commentCarry = encodeState(currentSubState());
		yybegin(EOL_COMMENT);
	}


	/**
	 * Returns the start of the environment name in a matched
	 * <code>\begin{name}</code> or <code>\end{name}</code>.
	 */
	private int envNameStart() {
		int p = zzStartRead + 1;
		while (zzBuffer[p] != '{') {
			p++;
		}
		return p + 1;
	}


	/**
	 * Adds a matched <code>\begin{name}</code> or <code>\end{name}</code> as
	 * <code>\begin</code>, <code>{</code>, <code>name</code>, <code>}</code>.
	 * <code>LatexFoldParser</code> relies on the command and the name both
	 * being <code>RESERVED_WORD</code>s, and on the brace being a separator.
	 */
	private void addEnvTokens(int nameStart) {
		// The command is \begin or \end
		int p = zzStartRead + (zzBuffer[zzStartRead + 1] == 'b' ? 6 : 4);
		addToken(zzStartRead, p - 1, Token.RESERVED_WORD);
		addToken(p, nameStart - 2, Token.WHITESPACE);
		addToken(nameStart - 1, nameStart - 1, Token.SEPARATOR);
		addToken(nameStart, zzMarkedPos - 2, Token.RESERVED_WORD);
		addToken(zzMarkedPos - 1, zzMarkedPos - 1, Token.SEPARATOR);
	}


	/**
	 * Adds a matched <code>[...]</code> or <code>{...}</code>: the delimiters
	 * as separators, what's between them as <code>tokenType</code>.
	 */
	private void addDelimited(int tokenType) {
		addToken(zzStartRead, zzStartRead, Token.SEPARATOR);
		addToken(zzStartRead + 1, zzMarkedPos - 2, tokenType);
		addToken(zzMarkedPos - 1, zzMarkedPos - 1, Token.SEPARATOR);
	}


	/**
	 * Handles <code>\verb|...|</code> and friends: the matched text ends with
	 * the opening delimiter, and the verbatim text runs to the closing one
	 * (or to the end of the line, since it can't span lines).
	 *
	 * @param braces Whether <code>{</code> is closed by <code>}</code>
	 *        (<code>\lstinline</code>) rather than by itself (<code>\verb</code>).
	 */
	private void addInlineVerbatim(boolean braces) {
		int open = zzMarkedPos - 1;
		char close = zzBuffer[open];
		if (braces && close == '{') {
			close = '}';
		}
		addToken(zzStartRead, open - 1, Token.FUNCTION);
		int end = open + 1;
		while (end < zzEndRead && zzBuffer[end] != close) {
			end++;
		}
		if (end < zzEndRead) {
			end++; // Include the closing delimiter
		}
		addToken(open, end - 1, VERBATIM_TOKEN_TYPE);
		zzMarkedPos = end;
	}


	private int verbatimTokenType() {
		return verbKind == VERB_KIND_COMMENT ? Token.COMMENT_MULTILINE : VERBATIM_TOKEN_TYPE;
	}


	/**
	 * Returns the index in {@link #VERBATIM_ENVS} of the name in
	 * <code>zzBuffer[start, end)</code>, which must be one of them (it
	 * matched {VerbatimEnvName}).
	 */
	private int verbatimKind(int start, int end) {
		int kind = 0;
		while (!regionEquals(start, end, VERBATIM_ENVS[kind])) {
			kind++;
		}
		return kind;
	}


	/**
	 * Compares <code>zzBuffer[start, end)</code> to <code>str</code>, without
	 * allocating.
	 */
	private boolean regionEquals(int start, int end, String str) {
		int len = str.length();
		if (end - start != len) {
			return false;
		}
		for (int i = 0; i < len; i++) {
			if (zzBuffer[start + i] != str.charAt(i)) {
				return false;
			}
		}
		return true;
	}


	@Override
	public String getBracketPairs() {
		return "{}[]";
	}


	@Override
	public String[] getLineCommentStartAndEnd(int languageIndex) {
		return new String[] { "%", null };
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
		s = text;
		start = startOffset;
		offsetShift = -text.offset + startOffset;

		int sub = SUB_NONE;
		mathMode = MATH_NONE;
		verbKind = 0;
		argDepth = 0;
		if (initialTokenType < 0) {
			int value = -initialTokenType;
			sub = value & 7;
			mathMode = (value >>> 3) & 7;
			verbKind = (value >>> 6) & 7;
			if (sub > SUB_VERBATIM || mathMode > MATH_ENV || (value >>> 9) != 0) {
				// Not one of ours (e.g. the syntax style just changed)
				sub = SUB_NONE;
				mathMode = MATH_NONE;
				verbKind = 0;
			}
		}

		int state;
		switch (sub) {
			case SUB_CMD_ARGS:
				state = CMD_ARGS;
				break;
			case SUB_OPT:
				state = OPT;
				break;
			case SUB_ARG:
				state = ARG;
				break;
			case SUB_VERBATIM:
				state = VERBATIM;
				break;
			default:
				state = mathMode != MATH_NONE ? MATH : YYINITIAL;
				break;
		}
		setLanguageIndex(0);

		try {
			yyreset(zzReader); // Sets the state to YYINITIAL...
			yybegin(state);    // ... so this must come after it
			return yylex();
		} catch (IOException ioe) {
			ioe.printStackTrace();
			return new TokenImpl();
		}

	}
%}

Letter					= ([A-Za-z])
Digit					= ([0-9])
Whitespace				= ([ \t\f])
LineCommentBegin		= "%"

/* TeX command names are letters only ("\alpha_1" is "\alpha" "_" "1"); "@" is a letter in packages and after \makeatletter. */
ControlWord				= ("\\" [A-Za-z@]+)
ControlSymbol			= ("\\" [^A-Za-z@])

Integer					= ({Digit}+)
Float					= ({Digit}* "." {Digit}+)
Unit					= ("pt"|"mm"|"cm"|"in"|"ex"|"em"|"mu"|"sp"|"bp"|"dd"|"cc"|"pc"|"px")

/* Plain text: everything that isn't the start of something else. */
TextChar				= ([^\\\{\}\[\]$%&~# \t\f])

EnvName					= ([A-Za-z@*0-9:.\-]+)
MathEnvName				= (("equation"|"align"|"gather"|"multline"|"flalign"|"alignat"|"xalignat"|"xxalignat"|"eqnarray"|"math"|"displaymath"|"dmath"|"dseries"|"dgroup"|"darray") "*"?)
VerbatimEnvName			= ((("verbatim"|"Verbatim") "*"?) | "BVerbatim" | "lstlisting" | "minted" | "comment")
BeginEnv				= ("\\begin" {Whitespace}* "{")
EndEnv					= ("\\end" {Whitespace}* "{")

Sectioning				= ("\\" (("part" | "chapter" | "section" | "subsection" | "subsubsection" | "paragraph" | "subparagraph") "*"? | "appendix" | "frontmatter" | "mainmatter" | "backmatter"))
SpecialCommand			= ("\\" ("newcommand" | "renewcommand" | "providecommand" | "newenvironment" | "renewenvironment"
							| "NewDocumentCommand" | "RenewDocumentCommand" | "ProvideDocumentCommand" | "NewDocumentEnvironment"
							| "DeclareMathOperator" | "newtheorem" | "newcounter" | "newlength" | "setlength" | "setcounter"
							| "def" | "edef" | "gdef" | "xdef" | "let" | "makeatletter" | "makeatother"
							| "begin" | "end") "*"?)

/* Commands whose arguments are keys, file names or package names rather than text. */
ArgCommandReserved		= ("\\" ("label" | "usepackage" | "RequirePackage" | "documentclass" | "LoadClass"))
RefName					= (("eq"|"page"|"auto"|"name"|"hyper"|"c"|"C"|"cpage"|"Cpage"|"v"|"V"|"vpage")? "ref")
CiteName				= (([Pp]"aren"|[Tt]"ext"|[Aa]"uto"|[Ff]"oot"|[Ss]"mart"|[Ss]"uper"|"full"|"no")? [Cc] "ite" ([pt]|"alp"|"alt"|"author"|"year"|"yearpar"|"num"|"title"|"url"|"date")?)
ArgCommandFunction		= ("\\" ({RefName} | {CiteName} | "input" | "include" | "includeonly" | "includegraphics"
							| "bibliography" | "bibliographystyle" | "addbibresource" | "url" | "href" | "subfile") "*"?)

URLGenDelim				= ([:\/\?#\[\]@])
URLSubDelim				= ([\!\$&'\(\)\*\+,;=])
URLUnreserved			= ([A-Za-z_]|{Digit}|[\-\.\~])
URLCharacter			= ({URLGenDelim}|{URLSubDelim}|{URLUnreserved}|[%])
URLCharacters			= ({URLCharacter}*)
URLEndCharacter			= ([\/\$]|{Letter}|{Digit})
URL						= (((https?|f(tp|ile))"://"|"www.")({URLCharacters}{URLEndCharacter})?)


%state MATH
%state CMD_ARGS
%state OPT
%state ARG
%state EOL_COMMENT
%state VERB_ARGS
%state VERBATIM

%%

/* Rule order matters: for matches of the same length, the first rule wins. */

<YYINITIAL> {
	{BeginEnv} {MathEnvName} "}"		{ addEnvTokens(envNameStart()); mathMode = MATH_ENV; yybegin(MATH); }
	{BeginEnv} {VerbatimEnvName} "}"	{ int nameStart = envNameStart();
										  verbKind = verbatimKind(nameStart, zzMarkedPos - 1);
										  addEnvTokens(nameStart);
										  yybegin(VERB_ARGS);
										}
}

<MATH> {
	{EndEnv} {MathEnvName} "}"	{ if (mathMode == MATH_ENV) {
									  mathMode = MATH_NONE;
									  yybegin(YYINITIAL);
								  }
								  addEnvTokens(envNameStart());
								}
}

<YYINITIAL, MATH> {
	({BeginEnv}|{EndEnv}) {EnvName} "}"	{ addEnvTokens(envNameStart()); }

	"\\verb" "*"? [^A-Za-z* \t\f]		{ addInlineVerbatim(false); }
	"\\lstinline" [^A-Za-z \t\f\[]		{ addInlineVerbatim(true); }

	{ArgCommandReserved}		{ addToken(Token.RESERVED_WORD); yybegin(CMD_ARGS); }
	{ArgCommandFunction}		{ addToken(Token.FUNCTION); yybegin(CMD_ARGS); }
	{Sectioning}				{ addToken(Token.VARIABLE); }
	{SpecialCommand}			{ addToken(Token.RESERVED_WORD); }

	"\\\\" "*"?					{ addToken(Token.OPERATOR); }
	"#"+ [1-9]					{ addToken(Token.VARIABLE); }

	{LineCommentBegin}			{ startComment(); }
}

<YYINITIAL> {
	"$$"						{ openMath(MATH_DOLLAR_DOLLAR); }
	"$"							{ openMath(MATH_DOLLAR); }
	"\\["						{ openMath(MATH_BRACKET); }
	"\\("						{ openMath(MATH_PAREN); }
	"\\]" |
	"\\)"						{ addMathDelimiter(); /* Unbalanced */ }

	{ControlWord} "*"?			{ addToken(Token.FUNCTION); }
	{ControlSymbol}				{ addToken(Token.FUNCTION); }

	[\{\}\[\]]					{ addToken(Token.SEPARATOR); }
	[&~]						{ addToken(Token.OPERATOR); }
	{Whitespace}+				{ addToken(Token.WHITESPACE); }
	{TextChar}+					{ addToken(Token.IDENTIFIER); }

	<<EOF>>						{ addEndToken(encodeState(SUB_NONE)); return firstToken; }

	/* Catch any other (unhandled) characters and flag them as identifiers. */
	[^]							{ addToken(Token.IDENTIFIER); }
}

<MATH> {
	"$$"						{ if (mathMode == MATH_DOLLAR_DOLLAR) {
									  closeMath();
								  }
								  else if (mathMode == MATH_DOLLAR) {
									  // "$a$$b$" is two inline formulas
									  yypushback(1);
									  closeMath();
								  }
								  else {
									  addMathDelimiter();
								  }
								}
	"$"							{ if (mathMode == MATH_DOLLAR) closeMath(); else addMathDelimiter(); }
	"\\)"						{ if (mathMode == MATH_PAREN) closeMath(); else addMathDelimiter(); }
	"\\]"						{ if (mathMode == MATH_BRACKET) closeMath(); else addMathDelimiter(); }
	"\\(" |
	"\\["						{ addMathDelimiter(); /* Already in math */ }

	{ControlWord}				{ addToken(Token.FUNCTION); }
	{ControlSymbol}				{ addToken(Token.FUNCTION); }

	{Integer}					{ addToken(Token.LITERAL_NUMBER_DECIMAL_INT); }
	{Float}						{ addToken(Token.LITERAL_NUMBER_FLOAT); }
	{Letter}+					{ addToken(Token.IDENTIFIER); }
	[\^_&'=+\-*/<>|!:;,.]		{ addToken(Token.OPERATOR); }
	[\{\}\[\]()]				{ addToken(Token.SEPARATOR); }
	{Whitespace}+				{ addToken(Token.WHITESPACE); }

	<<EOF>>						{ addEndToken(encodeState(SUB_NONE)); return firstToken; }

	[^]							{ addToken(Token.IDENTIFIER); }
}

/* After a command taking keys/file names: optional [...] arguments, then {...}. */
<CMD_ARGS> {
	{Whitespace}+				{ addToken(Token.WHITESPACE); }
	"["							{ addToken(Token.SEPARATOR); yybegin(OPT); }
	"{"							{ addToken(Token.SEPARATOR); argDepth = 0; yybegin(ARG); }
	{LineCommentBegin}			{ startComment(); }
	<<EOF>>						{ addEndToken(encodeState(SUB_CMD_ARGS)); return firstToken; }
	/* No (more) arguments */
	[^]							{ yypushback(yylength()); returnToBase(); }
}

<OPT> {
	{Whitespace}+				{ addToken(Token.WHITESPACE); }
	"]"							{ addToken(Token.SEPARATOR); yybegin(CMD_ARGS); }
	[,=]						{ addToken(Token.OPERATOR); }
	[\{\}]						{ addToken(Token.SEPARATOR); }
	{ControlWord} | {ControlSymbol}	{ addToken(Token.FUNCTION); }
	{Integer} {Unit}?			{ addToken(Token.LITERAL_NUMBER_DECIMAL_INT); }
	{Float} {Unit}?				{ addToken(Token.LITERAL_NUMBER_FLOAT); }
	{LineCommentBegin}			{ startComment(); }
	[^\],=\{\}%\\ \t\f]+		{ addToken(Token.PREPROCESSOR); }
	<<EOF>>						{ addEndToken(encodeState(SUB_OPT)); return firstToken; }
	[^]							{ addToken(Token.PREPROCESSOR); }
}

<ARG> {
	{URL}						{ addToken(zzStartRead, zzMarkedPos - 1, Token.REGEX, true); }
	{Whitespace}+				{ addToken(Token.WHITESPACE); }
	","							{ addToken(Token.OPERATOR); }
	"{"							{ addToken(Token.SEPARATOR); argDepth++; }
	"}"							{ addToken(Token.SEPARATOR);
								  if (argDepth > 0) {
									  argDepth--;
								  }
								  else {
									  returnToBase();
								  }
								}
	{ControlWord} | {ControlSymbol}	{ addToken(Token.FUNCTION); }
	{LineCommentBegin}			{ startComment(); }
	[^\{\},%\\ \t\f]+			{ addToken(Token.REGEX); }
	<<EOF>>						{ addEndToken(encodeState(SUB_ARG)); return firstToken; }
	[^]							{ addToken(Token.REGEX); }
}

<EOL_COMMENT> {
	[^hwf]+						{}
	{URL}						{ addToken(commentStart, zzStartRead - 1, Token.COMMENT_EOL);
								  addToken(zzStartRead, zzMarkedPos - 1, Token.COMMENT_EOL, true);
								  commentStart = zzMarkedPos;
								}
	[hwf]						{}
	<<EOF>>						{ addToken(commentStart, zzStartRead - 1, Token.COMMENT_EOL);
								  addEndToken(commentCarry);
								  return firstToken;
								}
}

/* Rest of the \begin{verbatim} line: options of lstlisting, language of minted... */
<VERB_ARGS> {
	{Whitespace}+				{ addToken(Token.WHITESPACE); }
	"[" [^\]]* "]"				{ addDelimited(Token.PREPROCESSOR); }
	"{" [^\}]* "}"				{ addDelimited(Token.REGEX); }
	<<EOF>>						{ addEndToken(encodeState(SUB_VERBATIM)); return firstToken; }
	[^]							{ yypushback(yylength()); yybegin(VERBATIM); }
}

<VERBATIM> {
	{EndEnv} {VerbatimEnvName} "}"	{ int nameStart = envNameStart();
										  if (verbatimKind(nameStart, zzMarkedPos - 1) == verbKind) {
											  verbKind = 0;
											  returnToBase();
											  addEnvTokens(nameStart);
										  }
										  else {
											  addToken(verbatimTokenType());
										  }
										}
	[^\\]+ | "\\"				{ addToken(verbatimTokenType()); }
	<<EOF>>						{ addEndToken(encodeState(SUB_VERBATIM)); return firstToken; }
}
