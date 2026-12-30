/*
 * Rules for JavaScript embedded in another language, in HTML's <script> tags.
 * Included by the HTML, JSP, PHP and Handlebars specs.
 *
 * As well as what js-string-and-comment-rules.inc needs, the including spec must
 * define LANG_INDEX_DEFAULT and include html-definitions.inc.
 */
<JAVASCRIPT, JS_MLC, JS_DOCCOMMENT, JS_EOL_COMMENT> {
	{EndScriptTag}		{
						  // This also ends any comment we're in
						  int temp = zzStartRead;
						  switch (zzLexicalState) {
							  case JS_MLC:
								  addToken(start,zzStartRead-1, TokenTypes.COMMENT_MULTILINE);
								  break;
							  case JS_DOCCOMMENT:
								  addToken(start,zzStartRead-1, TokenTypes.COMMENT_DOCUMENTATION);
								  break;
							  case JS_EOL_COMMENT:
								  addToken(start,zzStartRead-1, TokenTypes.COMMENT_EOL);
								  break;
						  }
						  yybegin(YYINITIAL, LANG_INDEX_DEFAULT);
						  addToken(temp,temp+1, TokenTypes.MARKUP_TAG_DELIMITER);
						  addToken(zzMarkedPos-7,zzMarkedPos-2, TokenTypes.MARKUP_TAG_NAME);
						  addToken(zzMarkedPos-1,zzMarkedPos-1, TokenTypes.MARKUP_TAG_DELIMITER);
						}
}

<JAVASCRIPT> {
	//JavaScript 1.6
	"each" 						{if(JavaScriptTokenMaker.isJavaScriptCompatible("1.6")){ addToken(TokenTypes.RESERVED_WORD);} else {addToken(TokenTypes.IDENTIFIER);} }

%include js-keyword-rules.inc

%include js-main-rules.inc
}

%include js-string-and-comment-rules.inc
