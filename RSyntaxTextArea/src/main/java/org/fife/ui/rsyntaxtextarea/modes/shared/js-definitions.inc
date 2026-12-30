/*
 * Macros and states for JavaScript, shared by the JavaScript and TypeScript
 * specs and the specs for languages that it can be embedded in: HTML, JSP, PHP
 * and Handlebars.  The rules that use them are in js-main-rules.inc and
 * js-string-and-comment-rules.inc.
 *
 * The including spec must define the macros Letter, Digit, NonzeroDigit,
 * OctalDigit and HexDigit.
 */
EscapedSourceCharacter		= ("u"{HexDigit}{HexDigit}{HexDigit}{HexDigit})
NonSeparator				= ([^\t\f\r\n\ \(\)\{\}\[\]\;\,\.\=\>\<\!\~\?\:\+\-\*\/\&\|\^\%\"\'\`]|"#"|"\\")
IdentifierStart				= ({Letter}|"_"|"$")
IdentifierPart				= ({IdentifierStart}|{Digit}|("\\"{EscapedSourceCharacter}))
JS_MLCBegin				= "/*"
JS_DocCommentBegin			= "/**"
JS_MLCEnd					= "*/"
JS_LineCommentBegin			= "//"
// Digits can have single underscores between them
JS_Digits					= ({Digit}("_"?{Digit})*)
JS_IntegerPart				= ({NonzeroDigit}("_"?{Digit})*|"0")
JS_IntegerLiteral			= ({JS_IntegerPart}[lLn]?)
JS_BinaryLiteral			= ("0"[bB][01]("_"?[01])*[n]?)
JS_HexNumber				= ("0"[xX]{HexDigit}("_"?{HexDigit})*[lLn]?)
JS_OctalNumber				= ("0"[oO]{OctalDigit}("_"?{OctalDigit})*[n]?)
JS_LegacyOctalNumber		= ("0"{OctalDigit}*[lL]?)
JS_HexLiteral				= ({JS_HexNumber}|{JS_OctalNumber}|{JS_LegacyOctalNumber})
JS_FloatIntegerPart			= ({JS_IntegerPart}|{Digit}+)
JS_FloatSuffix				= ([fFdD]?)
JS_FloatExponent			= ([eE][+-]?{JS_Digits})
JS_FloatLiteral1			= ({JS_FloatIntegerPart}"."{JS_Digits}?{JS_FloatExponent}?{JS_FloatSuffix})
JS_FloatLiteral2			= ("."{JS_Digits}{JS_FloatExponent}?{JS_FloatSuffix})
JS_FloatLiteral3			= ({JS_FloatIntegerPart}{JS_FloatExponent}{JS_FloatSuffix})
JS_FloatLiteral				= ({JS_FloatLiteral1}|{JS_FloatLiteral2}|{JS_FloatLiteral3}|({JS_FloatIntegerPart}[fFdD]))
JS_ErrorNumberFormat		= (({JS_IntegerLiteral}|{JS_BinaryLiteral}|{JS_HexLiteral}|{JS_FloatLiteral}){NonSeparator}+)
JS_Separator				= ([\(\)\{\}\[\]\]])
JS_Separator2				= ([\;,.])
JS_NonAssignmentOperator		= ("+"|"-"|"<="|"^"|"++"|"<"|"*"|">="|"%"|"--"|">"|"/"|"!="|"?"|"<<"|"!"|"&"|"|"|"=="|":"|">>"|"~"|"||"|"&&"|">>>")
JS_AssignmentOperator		= ("="|"-="|"*="|"/="|"|="|"&="|"^="|"+="|"%="|"<<="|">>="|">>>=")
JS_Operator				= ({JS_NonAssignmentOperator}|{JS_AssignmentOperator})
JS_Identifier				= ({IdentifierStart}{IdentifierPart}*)
JS_PrivateIdentifier		= ("#"{JS_Identifier})
JS_ErrorIdentifier			= ({NonSeparator}+)
JS_Regex					= ("/"([^\*\\/]|\\.)([^/\\]|\\.)*"/"[dgimsuvy]*)
JS_BooleanLiteral			= ("true"|"false")

JS_BlockTag					= ("abstract"|"access"|"alias"|"augments"|"author"|"borrows"|
								"callback"|"classdesc"|"constant"|"constructor"|"constructs"|
								"copyright"|"default"|"deprecated"|"desc"|"enum"|"event"|
								"example"|"exports"|"external"|"file"|"fires"|"global"|
								"ignore"|"inner"|"instance"|"kind"|"lends"|"license"|
								"link"|"member"|"memberof"|"method"|"mixes"|"mixin"|"module"|
								"name"|"namespace"|"param"|"private"|"property"|"protected"|
								"public"|"readonly"|"requires"|"return"|"returns"|"see"|"since"|
								"static"|"summary"|"this"|"throws"|"todo"|
								"type"|"typedef"|"variation"|"version")
JS_InlineTag				= ("link"|"linkplain"|"linkcode"|"tutorial")
JS_TemplateLiteralExprStart	= ("${")

%state JS_STRING
%state JS_CHAR
%state JS_MLC
%state JS_DOCCOMMENT
%state JS_EOL_COMMENT
%state JS_TEMPLATE_LITERAL
%state JS_TEMPLATE_LITERAL_EXPR
