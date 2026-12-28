/*
 * Rules for CSS embedded in another language, such as in HTML's <style> tags.
 * Included by the HTML, JSP, PHP and Handlebars specs, along with
 * css-macros.inc.  CSSTokenMaker.flex, which also handles Less, has its own.
 *
 * The including spec must define:
 *   - The macros EndStyleTag, URL and Whitespace.
 *   - The states CSS, CSS_PROPERTY, CSS_VALUE, CSS_STRING, CSS_CHAR_LITERAL
 *     and CSS_C_STYLE_COMMENT.
 *   - The INTERNAL_CSS* end token types, LANG_INDEX_DEFAULT, the fields start
 *     and cssPrevState, and addEndTokenForCssState().
 *
 * To highlight other tags inside CSS, such as PHP's, add rules for these
 * states to the including spec.
 */
<CSS> {
	{EndStyleTag}		{
						  yybegin(YYINITIAL, LANG_INDEX_DEFAULT);
						  addToken(zzStartRead,zzStartRead+1, TokenTypes.MARKUP_TAG_DELIMITER);
						  addToken(zzMarkedPos-6,zzMarkedPos-2, TokenTypes.MARKUP_TAG_NAME);
						  addToken(zzMarkedPos-1,zzMarkedPos-1, TokenTypes.MARKUP_TAG_DELIMITER);
						}
	{CSS_SelectorPiece}	{ addToken(TokenTypes.DATA_TYPE); }
	{CSS_PseudoClass}	{ addToken(TokenTypes.RESERVED_WORD); }
	":"					{ /* Unknown pseudo class */ addToken(TokenTypes.DATA_TYPE); }
	{CSS_AtKeyword}		{ addToken(TokenTypes.REGEX); }
	{CSS_Id}			{ addToken(TokenTypes.VARIABLE); }
	"{"					{ addToken(TokenTypes.SEPARATOR); yybegin(CSS_PROPERTY); }
	[,]					{ addToken(TokenTypes.IDENTIFIER); }
	\"					{ start = zzMarkedPos-1; cssPrevState = zzLexicalState; yybegin(CSS_STRING); }
	\'					{ start = zzMarkedPos-1; cssPrevState = zzLexicalState; yybegin(CSS_CHAR_LITERAL); }
	[+>~\^$\|=]			{ addToken(TokenTypes.OPERATOR); }
	{CSS_Separator}		{ addToken(TokenTypes.SEPARATOR); }
	{Whitespace}		{ addToken(TokenTypes.WHITESPACE); }
	{CSS_MlcStart}		{ start = zzMarkedPos-2; cssPrevState = zzLexicalState; yybegin(CSS_C_STYLE_COMMENT); }
	.					{ /*System.out.println("CSS: " + yytext());*/ addToken(TokenTypes.IDENTIFIER); }
	<<EOF>>				{ addEndToken(INTERNAL_CSS); return firstToken; }
}

<CSS_PROPERTY> {
	{EndStyleTag}		{
						  yybegin(YYINITIAL, LANG_INDEX_DEFAULT);
						  addToken(zzStartRead,zzStartRead+1, TokenTypes.MARKUP_TAG_DELIMITER);
						  addToken(zzMarkedPos-6,zzMarkedPos-2, TokenTypes.MARKUP_TAG_NAME);
						  addToken(zzMarkedPos-1,zzMarkedPos-1, TokenTypes.MARKUP_TAG_DELIMITER);
						}
	{CSS_Property}		{ addToken(TokenTypes.RESERVED_WORD); }
	"{"					{ addToken(TokenTypes.SEPARATOR); /* helps with auto-closing curlies when editing CSS */ }
	"}"					{ addToken(TokenTypes.SEPARATOR); yybegin(CSS); }
	":"					{ addToken(TokenTypes.OPERATOR); yybegin(CSS_VALUE); }
	{Whitespace}		{ addToken(TokenTypes.WHITESPACE); }
	{CSS_MlcStart}		{ start = zzMarkedPos-2; cssPrevState = zzLexicalState; yybegin(CSS_C_STYLE_COMMENT); }
	.					{ /*System.out.println("css_property: " + yytext());*/ addToken(TokenTypes.IDENTIFIER); }
	<<EOF>>				{ addEndToken(INTERNAL_CSS_PROPERTY); return firstToken; }
}

<CSS_VALUE> {
	{EndStyleTag}		{
						  yybegin(YYINITIAL, LANG_INDEX_DEFAULT);
						  addToken(zzStartRead,zzStartRead+1, TokenTypes.MARKUP_TAG_DELIMITER);
						  addToken(zzMarkedPos-6,zzMarkedPos-2, TokenTypes.MARKUP_TAG_NAME);
						  addToken(zzMarkedPos-1,zzMarkedPos-1, TokenTypes.MARKUP_TAG_DELIMITER);
						}
	{CSS_ValueChar}+			{ addToken(TokenTypes.IDENTIFIER); }
	"!important"		{ addToken(TokenTypes.PREPROCESSOR); }
	{CSS_Function}		{ int temp = zzMarkedPos - 2;
						  addToken(zzStartRead, temp, TokenTypes.FUNCTION);
						  addToken(zzMarkedPos-1, zzMarkedPos-1, TokenTypes.SEPARATOR);
						  zzStartRead = zzCurrentPos = zzMarkedPos;
						}
	{CSS_Number}		{ addToken(TokenTypes.LITERAL_NUMBER_DECIMAL_INT); }
	\"					{ start = zzMarkedPos-1; cssPrevState = zzLexicalState; yybegin(CSS_STRING); }
	\'					{ start = zzMarkedPos-1; cssPrevState = zzLexicalState; yybegin(CSS_CHAR_LITERAL); }
	")"					{ /* End of a function */ addToken(TokenTypes.SEPARATOR); }
	[;]					{ addToken(TokenTypes.OPERATOR); yybegin(CSS_PROPERTY); }
	[,\.]				{ addToken(TokenTypes.IDENTIFIER); }
	"}"					{ addToken(TokenTypes.SEPARATOR); yybegin(CSS); }
	{Whitespace}		{ addToken(TokenTypes.WHITESPACE); }
	{CSS_MlcStart}		{ start = zzMarkedPos-2; cssPrevState = zzLexicalState; yybegin(CSS_C_STYLE_COMMENT); }
	.					{ /*System.out.println("css_value: " + yytext());*/ addToken(TokenTypes.IDENTIFIER); }
	<<EOF>>				{ addEndToken(INTERNAL_CSS_VALUE); return firstToken; }
}

<CSS_STRING> {
	[^\n\\\"<]+			{}
	"<"					{ /* Matched alone, so the including spec can match tags that start with it */ }
	\\.				{ /* Skip escaped chars. */ }
	\\					{ /* Line ending in '\' => the string continues on the next line. */
							addToken(start,zzStartRead, TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); addEndToken(INTERNAL_CSS_STRING - cssPrevState); return firstToken; }
	\"					{ addToken(start,zzStartRead, TokenTypes.LITERAL_STRING_DOUBLE_QUOTE); yybegin(cssPrevState); }
	<<EOF>>				{ /* An unescaped line end ends the string, making it invalid. */
							addToken(start,zzStartRead-1, TokenTypes.ERROR_STRING_DOUBLE); addEndTokenForCssState(cssPrevState); return firstToken; }
}

<CSS_CHAR_LITERAL> {
	[^\n\\\'<]+			{}
	"<"					{ /* Matched alone, so the including spec can match tags that start with it */ }
	\\.				{ /* Skip escaped chars. */ }
	\\					{ /* Line ending in '\' => the string continues on the next line. */
							addToken(start,zzStartRead, TokenTypes.LITERAL_CHAR); addEndToken(INTERNAL_CSS_CHAR - cssPrevState); return firstToken; }
	\'					{ addToken(start,zzStartRead, TokenTypes.LITERAL_CHAR); yybegin(cssPrevState); }
	<<EOF>>				{ /* An unescaped line end ends the string, making it invalid. */
							addToken(start,zzStartRead-1, TokenTypes.ERROR_CHAR); addEndTokenForCssState(cssPrevState); return firstToken; }
}

<CSS_C_STYLE_COMMENT> {
	[^hwf\n\*<]+			{}
	"<"					{ /* Matched alone, so the including spec can match tags that start with it */ }
	{URL}				{ int temp=zzStartRead; addToken(start,zzStartRead-1, TokenTypes.COMMENT_MULTILINE); addHyperlinkToken(temp,zzMarkedPos-1, TokenTypes.COMMENT_MULTILINE); start = zzMarkedPos; }
	[hwf]				{}
	{CSS_MlcEnd}		{ addToken(start,zzStartRead+1, TokenTypes.COMMENT_MULTILINE); yybegin(cssPrevState); }
	\*					{}
	<<EOF>>				{ addToken(start,zzStartRead-1, TokenTypes.COMMENT_MULTILINE); addEndToken(INTERNAL_CSS_MLC - cssPrevState); return firstToken; }
}
