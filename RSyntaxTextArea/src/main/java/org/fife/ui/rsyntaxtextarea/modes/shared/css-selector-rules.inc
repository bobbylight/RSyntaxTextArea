/*
 * Rules for selectors and at-rules, both nested and outside of any block.
 * These go inside a state's braces in the including spec.  See css-rules.inc
 * for what that spec must define.
 */
	{CSS_Digits}		{ /* In a media query or @keyframes */ addToken(TokenTypes.LITERAL_NUMBER_DECIMAL_INT); }
	"&" |
	{CSS_SelectorPiece}	{ addToken(TokenTypes.DATA_TYPE); }
	{CSS_PseudoClass}	{ addToken(TokenTypes.RESERVED_WORD); }
	":"					{ /* Unknown pseudo class */ addToken(TokenTypes.DATA_TYPE); }
	{CSS_AtKeyword}		{ addToken(TokenTypes.REGEX); }
	{CSS_Id}			{ addToken(TokenTypes.VARIABLE); }
	"{"					{ addToken(TokenTypes.SEPARATOR); yybegin(CSS_PROPERTY); }
	"}"					{ addToken(TokenTypes.SEPARATOR); if (cssNesting.endNested()) { endCssBlock(); } }
	";"					{ addToken(TokenTypes.SEPARATOR); if (cssNesting.endNested()) { yybegin(CSS_PROPERTY); } }
	{CSS_Template}		{ addToken(TokenTypes.IDENTIFIER); }
	[,]					{ addToken(TokenTypes.IDENTIFIER); }
	\"					{ start = zzMarkedPos-1; cssPrevState = zzLexicalState; yybegin(CSS_STRING); }
	\'					{ start = zzMarkedPos-1; cssPrevState = zzLexicalState; yybegin(CSS_CHAR_LITERAL); }
	[+>~\^$\|=]			{ addToken(TokenTypes.OPERATOR); }
	{CSS_Separator}		{ addToken(TokenTypes.SEPARATOR); }
	{Whitespace}		{ addToken(TokenTypes.WHITESPACE); }
	{CSS_MlcStart}		{ start = zzMarkedPos-2; cssPrevState = zzLexicalState; yybegin(CSS_C_STYLE_COMMENT); }
	.					{ /*System.out.println("CSS: " + yytext());*/ addToken(TokenTypes.IDENTIFIER); }
	<<EOF>>				{ addEndToken(INTERNAL_CSS); return firstToken; }
