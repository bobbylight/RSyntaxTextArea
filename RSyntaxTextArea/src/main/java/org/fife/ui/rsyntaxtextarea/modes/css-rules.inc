/*
 * Rules for CSS in a block, and for its strings and comments.  Shared by the
 * CSS and Less specs, and by embedded-css-rules.inc for the languages that CSS
 * can be embedded in.  The rules for selectors are in css-selector-rules.inc.
 *
 * The including spec must include css-macros.inc and define:
 *   - The macros URL and Whitespace.
 *   - The states CSS_PROPERTY, CSS_VALUE, CSS_STRING, CSS_CHAR_LITERAL and
 *     CSS_C_STYLE_COMMENT.
 *   - CSS, the state with the rules in css-selector-rules.inc.
 *   - The INTERNAL_CSS* end token types, the field start and addEndToken().
 *   - The code in css-code.inc.
 *
 * To highlight more than CSS in these states, such as PHP tags or Less
 * variables, add rules for them to the including spec.  When two rules match
 * the same text, JFlex uses the first, so rules that should replace one here go
 * before the %include.
 */
/* Properties, and the starts of nested rules, which the CSS state handles. */
<CSS_PROPERTY> {
	{CSS_Property}		{ if (!startNestedCssRule(false)) { addToken(TokenTypes.RESERVED_WORD); } }
	{CSS_Property}{CSS_PseudoClass}+	{
						  if (!startNestedCssRule(true)) { // A property and value with no space between them
							  int nameEnd = zzStartRead;
							  while (zzBuffer[nameEnd] != ':') {
								  nameEnd++;
							  }
							  yypushback(zzMarkedPos - nameEnd);
							  addToken(TokenTypes.RESERVED_WORD);
						  }
						}
	{CSS_AtKeyword}		{ if (!startNestedCssRule(false)) { addToken(TokenTypes.REGEX); } }
	{CSS_Digits} |
	{CSS_SelectorPiece}	{ if (!startNestedCssRule(false)) { addToken(TokenTypes.IDENTIFIER); } }
	{CSS_Template}		{ if (!startNestedCssRule(false)) { addToken(TokenTypes.IDENTIFIER); } }
	"{"					{ addToken(TokenTypes.SEPARATOR); startNestedCssBlock(); }
	"}"					{ addToken(TokenTypes.SEPARATOR); endCssBlock(); }
	":"					{ if (!startNestedCssRule(false)) { addToken(TokenTypes.OPERATOR); yybegin(CSS_VALUE); } }
	{Whitespace}		{ addToken(TokenTypes.WHITESPACE); }
	{CSS_MlcStart}		{ start = zzMarkedPos-2; cssPrevState = zzLexicalState; yybegin(CSS_C_STYLE_COMMENT); }
	.					{ if (!startNestedCssRule(false)) { addToken(TokenTypes.IDENTIFIER); } }
	<<EOF>>				{ addEndToken(INTERNAL_CSS_PROPERTY); return firstToken; }
}

<CSS_VALUE> {
	"{"					{ addToken(TokenTypes.SEPARATOR); startNestedCssBlock(); }
	{CSS_Template} |
	{CSS_AtKeyword} |
	{CSS_ValueChar}+	{ addToken(TokenTypes.IDENTIFIER); }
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
	"}"					{ addToken(TokenTypes.SEPARATOR); endCssBlock(); }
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
