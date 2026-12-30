/*
 * Macros and states for CSS, shared by the CSS and Less specs and the specs for languages
 * that CSS can be embedded in: HTML, JSP, PHP and Handlebars.  The rules that
 * use them are in css-selector-rules.inc and css-rules.inc.
 *
 * The including spec must define the macros Letter and Digit.
 */
LetterOrUnderscoreOrDash	= ({Letter}|[_\-])
CSS_SelectorPiece			= (("*"|"."|{LetterOrUnderscoreOrDash})({LetterOrUnderscoreOrDash}|"."|{Digit})*)
CSS_PseudoClass				= (":"("root"|"nth-child"|"nth-last-child"|"nth-of-type"|"nth-last-of-type"|"first-child"|"last-child"|"first-of-type"|"last-of-type"|"only-child"|"only-of-type"|"empty"|"link"|"visited"|"active"|"hover"|"focus"|"target"|"lang"|"enabled"|"disabled"|"checked"|":first-line"|":first-letter"|":before"|":after"|"not"))
CSS_AtKeyword				= ("@"{LetterOrUnderscoreOrDash}({LetterOrUnderscoreOrDash}|"."|{Digit})*)
CSS_Id						= ("#"{CSS_SelectorPiece})
CSS_Separator				= ([\(\)\[\]])
// A template expression, such as {{ color }}, which isn't a nested block
CSS_Template				= ("{{"[^{}\n]*"}}"|"{{{"[^{}\n]*"}}}")
CSS_MlcStart				= "/*"
CSS_MlcEnd					= "*/"
CSS_Property				= ([\*]?{LetterOrUnderscoreOrDash}({LetterOrUnderscoreOrDash}|{Digit})*)
CSS_ValueChar				= ({LetterOrUnderscoreOrDash}|[\\/])
CSS_Value					= ({CSS_ValueChar}*)
CSS_Function				= ({CSS_Value}\()
CSS_Digits					= ([\-]?{Digit}+([0-9\.]+)?(pt|pc|in|mm|cm|em|ex|px|ms|s|%)?)
CSS_Hex						= ("#"[0-9a-fA-F]+)
CSS_Number					= ({CSS_Digits}|{CSS_Hex})

%state CSS_PROPERTY
%state CSS_VALUE
%state CSS_STRING
%state CSS_CHAR_LITERAL
%state CSS_C_STYLE_COMMENT
