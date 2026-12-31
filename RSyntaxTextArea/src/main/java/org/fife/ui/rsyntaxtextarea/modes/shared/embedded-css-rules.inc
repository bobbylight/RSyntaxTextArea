/*
 * Rules for CSS embedded in another language, in HTML's <style> tags.  Included
 * by the HTML, JSP, PHP and Handlebars specs.
 *
 * As well as what css-rules.inc needs, the including spec must define
 * LANG_INDEX_DEFAULT and include html-definitions.inc.
 */
// Browsers look for this tag before they parse the CSS, so it ends the CSS even
// in a comment or string
<CSS, CSS_PROPERTY, CSS_VALUE, CSS_STRING, CSS_CHAR_LITERAL, CSS_C_STYLE_COMMENT> {
	{EndStyleTag}		{
						  int temp = zzStartRead;
						  if (start < temp) {
							  switch (zzLexicalState) {
								  case CSS_STRING:
									  addToken(start,temp-1, TokenTypes.ERROR_STRING_DOUBLE);
									  break;
								  case CSS_CHAR_LITERAL:
									  addToken(start,temp-1, TokenTypes.ERROR_CHAR);
									  break;
								  case CSS_C_STYLE_COMMENT:
									  addToken(start,temp-1, TokenTypes.COMMENT_MULTILINE);
									  break;
							  }
						  }
						  cssNesting.stop();
						  yybegin(YYINITIAL, LANG_INDEX_DEFAULT);
						  addToken(temp,temp+1, TokenTypes.MARKUP_TAG_DELIMITER);
						  addToken(zzMarkedPos-6,zzMarkedPos-2, TokenTypes.MARKUP_TAG_NAME);
						  addToken(zzMarkedPos-1,zzMarkedPos-1, TokenTypes.MARKUP_TAG_DELIMITER);
						}
}

<CSS_STRING, CSS_CHAR_LITERAL> {
	"\\"{EndStyleTag}	{ /* Only skip the '\', since it doesn't escape the tag */ yypushback(yylength()-1); }
}

<CSS> {
%include css-selector-rules.inc
}

%include css-rules.inc
