	/*
	 * Rules for JavaScript's keywords.  This is included inside of the braces of
	 * the including spec's main JavaScript state.  "each" isn't here because
	 * JavaScript files treat it differently.
	 */
	// Keywords
	"async" |
	"await" |
	"break" |
	"case" |
	"catch"	|
	"class"	|
	"const"	|
	"continue" |
	"debugger" |
	"delete" |
	"do" |
	"else" |
	"export" |
	"extends" |
	"finally" |
	"for" |
	"function" |
	"if" |
	"import" |
	"in" |
	"instanceof" |
	"new" |
	"null" |
	"of" |
	"static" |
	"super" |
	"switch" |
	"this" |
	"throw" |
	"try" |
	"typeof" |
	"var" |
	"void" |
	"while" |
	"with" |
	"yield"						{ addToken(TokenTypes.RESERVED_WORD); }
	"return"					{ addToken(TokenTypes.RESERVED_WORD_2); }

	//JavaScript 1.7
	"let" 						{if(JavaScriptTokenMaker.isJavaScriptCompatible("1.7")){ addToken(TokenTypes.RESERVED_WORD);} else {addToken(TokenTypes.IDENTIFIER);} }

	// Reserved (but not yet used) ECMA keywords.
	"abstract"					{ addToken(TokenTypes.RESERVED_WORD); }
	"boolean"						{ addToken(TokenTypes.DATA_TYPE); }
	"byte"						{ addToken(TokenTypes.DATA_TYPE); }
	"char"						{ addToken(TokenTypes.DATA_TYPE); }
	"default"						{ addToken(TokenTypes.RESERVED_WORD); }
	"double"						{ addToken(TokenTypes.DATA_TYPE); }
	"enum"						{ addToken(TokenTypes.RESERVED_WORD); }
	"final"						{ addToken(TokenTypes.RESERVED_WORD); }
	"float"						{ addToken(TokenTypes.DATA_TYPE); }
	"goto"						{ addToken(TokenTypes.RESERVED_WORD); }
	"implements"					{ addToken(TokenTypes.RESERVED_WORD); }
	"int"						{ addToken(TokenTypes.DATA_TYPE); }
	"interface"					{ addToken(TokenTypes.RESERVED_WORD); }
	"long"						{ addToken(TokenTypes.DATA_TYPE); }
	"native"						{ addToken(TokenTypes.RESERVED_WORD); }
	"package"						{ addToken(TokenTypes.RESERVED_WORD); }
	"private"						{ addToken(TokenTypes.RESERVED_WORD); }
	"protected"					{ addToken(TokenTypes.RESERVED_WORD); }
	"public"						{ addToken(TokenTypes.RESERVED_WORD); }
	"short"						{ addToken(TokenTypes.DATA_TYPE); }
	"synchronized"					{ addToken(TokenTypes.RESERVED_WORD); }
	"throws"						{ addToken(TokenTypes.RESERVED_WORD); }
	"transient"					{ addToken(TokenTypes.RESERVED_WORD); }
	"volatile"					{ addToken(TokenTypes.RESERVED_WORD); }
