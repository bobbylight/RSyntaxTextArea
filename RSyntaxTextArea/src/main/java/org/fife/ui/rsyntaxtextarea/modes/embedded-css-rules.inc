/*
 * Rules for CSS embedded in another language, in HTML's <style> tags.  Included
 * by the HTML, JSP, PHP and Handlebars specs.
 *
 * As well as what css-rules.inc needs, the including spec must define the state
 * CSS, the macro EndStyleTag and LANG_INDEX_DEFAULT.
 */
<CSS, CSS_PROPERTY, CSS_VALUE> {
	{EndStyleTag}		{
						  cssNesting.stop();
						  yybegin(YYINITIAL, LANG_INDEX_DEFAULT);
						  addToken(zzStartRead,zzStartRead+1, TokenTypes.MARKUP_TAG_DELIMITER);
						  addToken(zzMarkedPos-6,zzMarkedPos-2, TokenTypes.MARKUP_TAG_NAME);
						  addToken(zzMarkedPos-1,zzMarkedPos-1, TokenTypes.MARKUP_TAG_DELIMITER);
						}
}

<CSS> {
%include css-selector-rules.inc
}

%include css-rules.inc
