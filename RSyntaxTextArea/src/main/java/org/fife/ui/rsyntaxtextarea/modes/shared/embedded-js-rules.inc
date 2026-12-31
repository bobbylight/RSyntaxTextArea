/*
 * Rules for JavaScript embedded in another language, in HTML's <script> tags.
 * Included by the HTML, JSP, PHP and Handlebars specs.
 *
 * As well as what js-string-and-comment-rules.inc needs, the including spec must
 * define LANG_INDEX_DEFAULT and include html-definitions.inc.
 */
// Browsers look for this tag before they parse the JavaScript, so it ends the
// script even in a comment or string
<JAVASCRIPT, JS_STRING, JS_CHAR, JS_TEMPLATE_LITERAL, JS_TEMPLATE_LITERAL_EXPR, JS_MLC, JS_DOCCOMMENT, JS_EOL_COMMENT> {
	{EndScriptTag}		{
						  int temp = zzStartRead;
						  if (zzLexicalState != JAVASCRIPT && start < temp) {
							  int type;
							  switch (zzLexicalState) {
								  case JS_CHAR:
									  type = TokenTypes.ERROR_CHAR;
									  break;
								  case JS_TEMPLATE_LITERAL_EXPR:
									  type = TokenTypes.VARIABLE;
									  break;
								  case JS_MLC:
									  type = TokenTypes.COMMENT_MULTILINE;
									  break;
								  case JS_DOCCOMMENT:
									  type = TokenTypes.COMMENT_DOCUMENTATION;
									  break;
								  case JS_EOL_COMMENT:
									  type = TokenTypes.COMMENT_EOL;
									  break;
								  default: // JS_STRING, JS_TEMPLATE_LITERAL
									  type = TokenTypes.ERROR_STRING_DOUBLE;
									  break;
							  }
							  addToken(start,temp-1, type);
						  }
						  yybegin(YYINITIAL, LANG_INDEX_DEFAULT);
						  addToken(temp,temp+1, TokenTypes.MARKUP_TAG_DELIMITER);
						  addToken(zzMarkedPos-7,zzMarkedPos-2, TokenTypes.MARKUP_TAG_NAME);
						  addToken(zzMarkedPos-1,zzMarkedPos-1, TokenTypes.MARKUP_TAG_DELIMITER);
						}
}

<JS_STRING, JS_CHAR, JS_TEMPLATE_LITERAL> {
	"\\"{EndScriptTag}	{ /* Only skip the '\', since it doesn't escape the tag */ yypushback(yylength()-1); }
}

<JAVASCRIPT> {
	//JavaScript 1.6
	"each" 						{if(JavaScriptTokenMaker.isJavaScriptCompatible("1.6")){ addToken(TokenTypes.RESERVED_WORD);} else {addToken(TokenTypes.IDENTIFIER);} }

%include js-keyword-rules.inc

%include js-main-rules.inc
}

%include js-string-and-comment-rules.inc
