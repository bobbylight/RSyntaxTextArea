/*
 * Macros and states for HTML, shared by the HTML, JSP, PHP and Handlebars specs.
 * The rules that use them are in html-rules.inc, embedded-js-rules.inc and
 * embedded-css-rules.inc.
 *
 * These don't depend on any macros in the including spec.
 */
EntityReference				= ([&][^; \t]*[;]?)
EndScriptTag				= ("</" [sS][cC][rR][iI][pP][tT] ">")
EndStyleTag					= ("</" [sS][tT][yY][lL][eE] ">")

%state COMMENT
%state DTD
%state INTAG
%state INTAG_CHECK_TAG_NAME
%state INATTR_DOUBLE
%state INATTR_SINGLE
%state INTAG_SCRIPT
%state INATTR_DOUBLE_SCRIPT
%state INATTR_SINGLE_SCRIPT
%state INTAG_STYLE
%state INATTR_DOUBLE_STYLE
%state INATTR_SINGLE_STYLE

// JavaScript in <script> tags and CSS in <style> tags, outside of any string,
// comment or block.  js-definitions.inc and css-definitions.inc have the others.
%state JAVASCRIPT
%state CSS
