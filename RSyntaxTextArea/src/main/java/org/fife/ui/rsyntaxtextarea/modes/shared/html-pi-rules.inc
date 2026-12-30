/*
 * Rules for processing instructions in HTML.  These aren't in html-rules.inc
 * because PHP doesn't have them, since "<?" starts PHP code there.
 *
 * The including spec must define the state PI.
 */
<YYINITIAL> {
	"<?"						{ start = zzMarkedPos-2; yybegin(PI); }
}

<PI> {
	[^\n\?]+					{}
	"?>"						{ yybegin(YYINITIAL); addToken(start,zzStartRead+1, TokenTypes.MARKUP_PROCESSING_INSTRUCTION); }
	"?"						{}
	<<EOF>>					{ addToken(start,zzStartRead-1, TokenTypes.MARKUP_PROCESSING_INSTRUCTION); return firstToken; }
}
