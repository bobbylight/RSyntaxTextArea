/*
 * Macros for E4X (XML in JavaScript), shared by the JavaScript and TypeScript
 * specs.  The rules that use them are in e4x-main-rules.inc and e4x-rules.inc.
 *
 * The including spec must define Letter and Digit.
 */
LetterOrDigit			= ({Letter}|{Digit})
JS_E4xAttribute				= ("@"{Letter}{LetterOrDigit}*)
e4x_NameStartChar		= ([\:A-Z_a-z])
e4x_NameChar			= ({e4x_NameStartChar}|[\-\.0-9])
e4x_TagName				= ({e4x_NameStartChar}{e4x_NameChar}*)
e4x_Identifier			= ([^ \t\n<&;]+)
e4x_EndXml				= ([;])
e4x_EntityReference			= ([&][^; \t]*[;]?)
e4x_InTagIdentifier		= ([^ \t\n\"\'=\/>]+)
e4x_CDataBegin			= ("<![CDATA[")
e4x_CDataEnd			= ("]]>")

// States for the XML itself
%state E4X
%state E4X_COMMENT
%state E4X_PI
%state E4X_DTD
%state E4X_INTAG
%state E4X_INATTR_DOUBLE
%state E4X_INATTR_SINGLE
%state E4X_CDATA
