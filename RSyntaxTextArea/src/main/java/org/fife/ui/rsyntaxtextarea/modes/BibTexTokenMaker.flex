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
 * Scanner for BibTeX files (.bib).<p>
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
 * </p>
 *
 * It understands regular entries (<code>@article{key, field = value, ...}</code>),
 * entries delimited by parentheses, <code>@string</code>, <code>@preamble</code>
 * and <code>@comment</code>, values in quotes or braces (with nested braces),
 * <code>#</code> concatenation, numbers and string macros.  Text outside entries
 * is ignored by BibTeX, so it's highlighted as a comment.
 *
 * @author Mattia Marelli
 * @version 1.0
 */
%%

%public
%class BibTexTokenMaker
%extends AbstractJFlexTokenMaker
%unicode
%type org.fife.ui.rsyntaxtextarea.Token


%{

	/** Token types of the BibTeX elements; themes decide their colors. */
	private static final int ENTRY_TYPE_TOKEN_TYPE = Token.VARIABLE;		// @article
	private static final int CITATION_KEY_TOKEN_TYPE = Token.DATA_TYPE;	// einstein1905
	private static final int FIELD_NAME_TOKEN_TYPE = Token.REGEX;		// author, title...
	private static final int TEX_COMMAND_TOKEN_TYPE = Token.FUNCTION;	// \emph

	/** Token type of field values, whether in quotes or braces. */
	private static final int VALUE_TOKEN_TYPE = Token.LITERAL_STRING_DOUBLE_QUOTE;

	/**
	 * The lexical states a line can end in.  The index of the state is
	 * encoded in the type of the (empty) token ending each line, so this
	 * order must not change between the lines of a document.
	 */
	private static final int[] LINE_END_STATES = {
		YYINITIAL, OPEN_ENTRY, OPEN_STRING, OPEN_PREAMBLE, OPEN_COMMENT,
		KEY, FIELDS, VALUE, QUOTED, BRACED, COMMENT_ENTRY,
	};

	/** Nesting of braces in a value or an <code>@comment</code>. */
	private int depth;

	/** Whether the current entry is delimited by ( ) rather than { }. */
	private boolean parenEntry;


	/**
	 * Constructor. This must be here because JFlex does not generate a no-parameter constructor.
	 */
	public BibTexTokenMaker() {
	}


	/**
	 * Adds the matched text as a token.
	 */
	private void addToken(int tokenType) {
		addToken(zzBuffer, zzStartRead, zzMarkedPos - 1, tokenType, zzStartRead + offsetShift);
	}


	/**
	 * Adds the empty, non-paintable token ending the line.  Its type encodes
	 * the lexical state, whether the entry uses parentheses, and the brace
	 * depth: <code>-(1 + stateIndex + 16 * paren + 32 * depth)</code>, or
	 * <code>Token.NULL</code> outside entries.
	 */
	private void addEndToken() {
		int index = 0;
		while (LINE_END_STATES[index] != yystate()) {
			index++;
		}
		if (index == 0) {
			addNullToken();
		}
		else {
			int type = -(1 + index + (parenEntry ? 16 : 0) + 32 * Math.min(depth, 1 << 20));
			addToken(zzBuffer, zzEndRead, zzEndRead - 1, type, zzEndRead + offsetShift);
		}
	}


	/**
	 * Handles the <code>{</code> or <code>(</code> opening an entry.
	 */
	private void openEntry() {
		addToken(Token.SEPARATOR);
		parenEntry = zzBuffer[zzStartRead] == '(';
		depth = 0;
		switch (yystate()) {
			case OPEN_STRING:
				yybegin(FIELDS);
				break;
			case OPEN_PREAMBLE:
				yybegin(VALUE);
				break;
			case OPEN_COMMENT:
				yybegin(COMMENT_ENTRY);
				break;
			default:
				yybegin(KEY);
				break;
		}
	}


	/**
	 * Returns whether the matched <code>}</code> or <code>)</code> is the one
	 * closing the current entry.
	 */
	private boolean closesEntry() {
		return zzBuffer[zzStartRead] == (parenEntry ? ')' : '}');
	}


	/**
	 * Adds the matched <code>}</code> or <code>)</code>: if it closes the
	 * entry, goes back to the text outside entries.
	 */
	private void addEntryDelimiter() {
		if (closesEntry()) {
			addToken(Token.SEPARATOR);
			parenEntry = false;
			depth = 0;
			yybegin(YYINITIAL);
		}
		else {
			addToken(Token.IDENTIFIER);
		}
	}


	/**
	 * An entry type where a field name or value was expected: the previous
	 * entry is missing its closing brace.  Recover by starting a new entry,
	 * so the rest of the file isn't highlighted as part of the broken one.
	 */
	private void recoverFromUnclosedEntry() {
		yypushback(yylength());
		parenEntry = false;
		depth = 0;
		yybegin(YYINITIAL);
	}


	@Override
	public String getBracketPairs() {
		return "{}()";
	}


	/**
	 * Braces delimit entries, so <code>CurlyFoldParser</code> can fold them,
	 * and the editor indents the line after a <code>{</code>.
	 */
	@Override
	public boolean getCurlyBracesDenoteCodeBlocks(int languageIndex) {
		return true;
	}


	@Override
	public String[] getLineCommentStartAndEnd(int languageIndex) {
		return new String[] { "%", null };
	}


	@Override
	public Token getTokenList(Segment text, int initialTokenType, int startOffset) {

		text = stripTrailingNewlines(text);
		resetTokenList();
		s = text;
		start = startOffset;
		offsetShift = -text.offset + startOffset;

		int state = YYINITIAL;
		depth = 0;
		parenEntry = false;
		if (initialTokenType < 0) {
			int value = -(initialTokenType + 1);
			int index = value % 16;
			if (index < LINE_END_STATES.length) {
				state = LINE_END_STATES[index];
				parenEntry = (value & 16) != 0;
				depth = value >>> 5;
			}
		}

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

Letter				= [A-Za-z]
Whitespace			= [ \t\f]+
LineComment			= "%" .*

EntryType			= "@" {Letter}+
StringEntry			= "@" [Ss][Tt][Rr][Ii][Nn][Gg]
PreambleEntry		= "@" [Pp][Rr][Ee][Aa][Mm][Bb][Ll][Ee]
CommentEntry		= "@" [Cc][Oo][Mm][Mm][Ee][Nn][Tt]

CitationKey			= [^,\{\}\(\) \t\f]+
/* Field names can contain digits and punctuation, e.g. "bdsk-url-1" or "date-added". */
FieldName			= {Letter} [A-Za-z0-9_\-:.+]*
MacroName			= [A-Za-z_] [A-Za-z0-9_\-:.+]*
Number				= [0-9]+
TexCommand			= "\\" ([A-Za-z@]+ | [^A-Za-z@])

%state OPEN_ENTRY
%state OPEN_STRING
%state OPEN_PREAMBLE
%state OPEN_COMMENT
%state KEY
%state FIELDS
%state VALUE
%state QUOTED
%state BRACED
%state COMMENT_ENTRY

%%

/* Every line ends with a token carrying the state to the next one. */
<<EOF>>							{ addEndToken(); return firstToken; }

/* Outside entries: BibTeX ignores everything but "@type{...}". */
<YYINITIAL> {
	{Whitespace}				{ addToken(Token.WHITESPACE); }
	{LineComment}				{ addToken(Token.COMMENT_EOL); }
	{StringEntry}				{ addToken(ENTRY_TYPE_TOKEN_TYPE); yybegin(OPEN_STRING); }
	{PreambleEntry}				{ addToken(ENTRY_TYPE_TOKEN_TYPE); yybegin(OPEN_PREAMBLE); }
	{CommentEntry}				{ addToken(ENTRY_TYPE_TOKEN_TYPE); yybegin(OPEN_COMMENT); }
	{EntryType}					{ addToken(ENTRY_TYPE_TOKEN_TYPE); yybegin(OPEN_ENTRY); }
	[^@% \t\f]+					{ addToken(Token.COMMENT_EOL); }
	[^]							{ addToken(Token.COMMENT_EOL); }
}

/* After "@type", before its "{" or "(". */
<OPEN_ENTRY, OPEN_STRING, OPEN_PREAMBLE, OPEN_COMMENT> {
	{Whitespace}				{ addToken(Token.WHITESPACE); }
	[\{\(]						{ openEntry(); }
	/* Not an entry after all */
	[^]							{ yypushback(yylength()); yybegin(YYINITIAL); }
}

<KEY> {
	{Whitespace}				{ addToken(Token.WHITESPACE); }
	{CitationKey}				{ addToken(CITATION_KEY_TOKEN_TYPE); }
	","							{ addToken(Token.IDENTIFIER); yybegin(FIELDS); }
	[\}\)]						{ addEntryDelimiter(); /* An entry with just a key */ }
	[^]							{ addToken(Token.IDENTIFIER); }
}

/* Expecting a field name (or the end of the entry). */
<FIELDS> {
	{Whitespace}				{ addToken(Token.WHITESPACE); }
	{LineComment}				{ addToken(Token.COMMENT_EOL); }
	{EntryType}					{ recoverFromUnclosedEntry(); }
	{FieldName}					{ addToken(FIELD_NAME_TOKEN_TYPE); }
	"="							{ addToken(Token.OPERATOR); yybegin(VALUE); }
	","							{ addToken(Token.IDENTIFIER); }
	[\}\)]						{ addEntryDelimiter(); }
	[^]							{ addToken(Token.IDENTIFIER); }
}

/* After "=": quoted or braced strings, numbers and macros, joined by "#". */
<VALUE> {
	{Whitespace}				{ addToken(Token.WHITESPACE); }
	"\""						{ addToken(VALUE_TOKEN_TYPE); depth = 0; yybegin(QUOTED); }
	"{"							{ addToken(Token.SEPARATOR); depth = 1; yybegin(BRACED); }
	{EntryType}					{ recoverFromUnclosedEntry(); }
	{Number}					{ addToken(Token.LITERAL_NUMBER_DECIMAL_INT); }
	{MacroName}					{ addToken(Token.IDENTIFIER); }
	"#"							{ addToken(Token.OPERATOR); }
	","							{ addToken(Token.IDENTIFIER); yybegin(FIELDS); }
	[\}\)]						{ addEntryDelimiter(); }
	[^]							{ addToken(Token.IDENTIFIER); }
}

/* "...": a quote inside braces doesn't end the string, e.g. "{"}a". */
<QUOTED> {
	"\""						{ addToken(VALUE_TOKEN_TYPE); if (depth == 0) yybegin(VALUE); }
	"{"							{ addToken(Token.SEPARATOR); depth++; }
	"}"							{ addToken(Token.SEPARATOR); if (depth > 0) depth--; }
	{TexCommand}				{ addToken(TEX_COMMAND_TOKEN_TYPE); }
	[^\"\{\}\\]+				{ addToken(VALUE_TOKEN_TYPE); }
	[^]							{ addToken(VALUE_TOKEN_TYPE); }
}

/* {...}, with nested braces. */
<BRACED> {
	"{"							{ addToken(Token.SEPARATOR); depth++; }
	"}"							{ addToken(Token.SEPARATOR); if (--depth == 0) yybegin(VALUE); }
	{TexCommand}				{ addToken(TEX_COMMAND_TOKEN_TYPE); }
	[^\{\}\\]+					{ addToken(VALUE_TOKEN_TYPE); }
	[^]							{ addToken(VALUE_TOKEN_TYPE); }
}

/* @comment{...}: ignored, up to the matching brace. */
<COMMENT_ENTRY> {
	"{"							{ addToken(Token.COMMENT_MULTILINE); depth++; }
	"}" | ")"					{ if (depth == 0 && closesEntry()) {
									  addEntryDelimiter();
								  }
								  else {
									  if (zzBuffer[zzStartRead] == '}' && depth > 0) depth--;
									  addToken(Token.COMMENT_MULTILINE);
								  }
								}
	[^\{\}\)]+					{ addToken(Token.COMMENT_MULTILINE); }
}
