/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import java.util.Set;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenImpl;
import org.fife.ui.rsyntaxtextarea.TokenMap;
import org.fife.ui.rsyntaxtextarea.TokenTypes;


/**
 * Classifies contextual Java keywords using the significant tokens on the same line.
 */
final class JavaContextualKeywords {

	private static final Set<String> MODULE_DIRECTIVES = Set.of("exports", "opens", "provides", "requires", "uses");
	private static final Set<String> MODIFIERS = Set.of("abstract", "final", "non-sealed",
		"private", "protected", "public", "sealed", "static", "strictfp");
	private static final TokenMap CONTEXTUAL_WORDS = new TokenMap();

	static {
		for (String word : new String[] { "module", "non-sealed", "open", "permits",
				"record", "sealed", "to", "transitive", "var", "with", "yield" }) {
			CONTEXTUAL_WORDS.put(word, TokenTypes.RESERVED_WORD);
		}
		for (String word : MODULE_DIRECTIVES) {
			CONTEXTUAL_WORDS.put(word, TokenTypes.RESERVED_WORD);
		}
	}


	private JavaContextualKeywords() {
	}


	static void classify(Token first) {
		Token previous = null;
		Token moduleDirective = null;
		Token annotationNameEnd = null;
		boolean typeHeader = false;
		for (Token token = first; token != null && token.isPaintable(); token = token.getNextToken()) {
			if (token.isCommentOrWhitespace()) {
				continue;
			}

			int type = token.getType();
			int start = token.getTextOffset();
			if ((type == TokenTypes.RESERVED_WORD || type == TokenTypes.RESERVED_WORD_2 ||
					type == TokenTypes.DATA_TYPE) &&
					isContextualWord(token.getTextArray(), start, start + token.length() - 1)) {
				String word = token.getLexeme();
				Token next = nextCodeToken(token);
				if (!isKeyword(word, previous, next, moduleDirective, typeHeader,
						previous != null && previous == annotationNameEnd)) {
					if ("non-sealed".equals(word)) {
						splitNonSealed((TokenImpl)token);
					}
					else {
						((TokenImpl)token).setType(TokenTypes.IDENTIFIER);
					}
				}
				else if (MODULE_DIRECTIVES.contains(word)) {
					moduleDirective = token;
				}
			}
			else if (token.getType() == TokenTypes.ANNOTATION) {
				annotationNameEnd = annotationNameEnd(token);
			}
			else if (token.is(TokenTypes.RESERVED_WORD, "class") || token.is(TokenTypes.RESERVED_WORD, "interface")) {
				typeHeader = true;
			}
			else if (startsStatementAfter(token)) {
				moduleDirective = null;
				typeHeader = false;
			}
			previous = token;
		}
	}


	static boolean isContextualWord(char[] text, int start, int end) {
		return CONTEXTUAL_WORDS.get(text, start, end) != -1;
	}


	private static boolean isKeyword(String word, Token previous, Token next,
			Token moduleDirective, boolean typeHeader, boolean afterAnnotation) {
		boolean startsStatement = previous == null || startsStatementAfter(previous);
		boolean nameFollows = next == null || Character.isJavaIdentifierStart(Character.codePointAt(
			next.getTextArray(), next.getTextOffset(), next.getTextOffset() + next.length()));
		boolean qualified = is(previous, ".");
		boolean declarationStart = afterAnnotation || canStartDeclaration(previous);

		switch (word) {
			case "open":
				return !qualified && (is(next, "module") || next == null && declarationStart);
			case "module":
				return !qualified && nameFollows &&
					(declarationStart || is(previous, "open") || is(previous, "import"));
			case "exports":
			case "opens":
			case "provides":
			case "requires":
			case "uses":
				return startsStatement && nameFollows;
			case "to":
				return nameFollows && !qualified && (startsStatement || previous != moduleDirective &&
					(is(moduleDirective, "exports") || is(moduleDirective, "opens")));
			case "with":
				return nameFollows && !qualified && (startsStatement ||
					previous != moduleDirective && is(moduleDirective, "provides"));
			case "transitive":
				return nameFollows && (startsStatement ||
					is(moduleDirective, "requires") && (previous == moduleDirective || is(previous, "static")));
			case "permits":
				return !qualified && nameFollows && (typeHeader || startsStatement);
			case "record":
				return !qualified && nameFollows && declarationStart;
			case "sealed":
			case "non-sealed":
				return !qualified && declarationStart && classOrInterfaceFollows(next);
			case "var":
				return !qualified && (next == null ? startsStatement : nameFollows);
			case "yield":
				return (startsStatement || is(previous, ":") || is(previous, ")") ||
					is(previous, "else") || is(previous, "do")) &&
					(nameFollows || startsExpression(next));
			default:
				return false;
		}
	}


	private static boolean startsExpression(Token token) {
		if (is(token, "++") || is(token, "--")) {
			// A following operand distinguishes a yield statement from yield++ or yield--.
			Token operand = nextCodeToken(token);
			return operand != null && (is(operand, "(") || Character.isJavaIdentifierStart(Character.codePointAt(
				operand.getTextArray(), operand.getTextOffset(), operand.getTextOffset() + operand.length())));
		}
		switch (token.getType()) {
			case TokenTypes.LITERAL_CHAR:
			case TokenTypes.LITERAL_STRING_DOUBLE_QUOTE:
			case TokenTypes.LITERAL_NUMBER_DECIMAL_INT:
			case TokenTypes.LITERAL_NUMBER_FLOAT:
			case TokenTypes.LITERAL_NUMBER_HEXADECIMAL:
				return true;
			default:
				return token.length() == 1 && "(+-!~".indexOf(token.charAt(0)) >= 0;
		}
	}


	private static boolean canStartDeclaration(Token previous) {
		return previous == null || startsStatementAfter(previous) || is(previous, ")") ||
			previous.getType() == TokenTypes.ANNOTATION || MODIFIERS.contains(previous.getLexeme());
	}


	private static boolean classOrInterfaceFollows(Token token) {
		while (token != null) {
			if (is(token, "class") || is(token, "interface")) {
				return true;
			}
			if (token.getType() == TokenTypes.ANNOTATION) {
				if (token.length() == 1) {
					return false;
				}
				token = nextCodeToken(annotationNameEnd(token));
				if (is(token, "(")) {
					int depth = 1;
					while ((token = nextCodeToken(token)) != null && depth > 0) {
						if (token.isSingleChar('(')) {
							depth++;
						}
						else if (token.isSingleChar(')')) {
							depth--;
						}
					}
				}
			}
			else if (MODIFIERS.contains(token.getLexeme())) {
				token = nextCodeToken(token);
			}
			else {
				return false;
			}
		}
		return true; // The declaration may continue on the next line.
	}


	private static Token annotationNameEnd(Token annotation) {
		Token end = annotation;
		Token dot = nextCodeToken(end);
		while (is(dot, ".")) {
			Token name = nextCodeToken(dot);
			if (name == null || !Character.isJavaIdentifierStart(Character.codePointAt(
					name.getTextArray(), name.getTextOffset(), name.getTextOffset() + name.length()))) {
				break;
			}
			end = name;
			dot = nextCodeToken(end);
		}
		return end;
	}


	private static Token nextCodeToken(Token token) {
		for (token = token.getNextToken(); token != null && token.isPaintable(); token = token.getNextToken()) {
			if (!token.isCommentOrWhitespace()) {
				return token;
			}
		}
		return null;
	}


	private static boolean startsStatementAfter(Token token) {
		return token.isSingleChar('{') || token.isSingleChar('}') || token.isSingleChar(';');
	}


	private static boolean is(Token token, String word) {
		return token != null && token.length() == word.length() &&
			token.getLexeme().equals(word);
	}


	private static void splitNonSealed(TokenImpl token) {
		char[] text = token.getTextArray();
		int start = token.getTextOffset();
		int offset = token.getOffset();
		int language = token.getLanguageIndex();
		TokenImpl minus = new TokenImpl(text, start + 3, start + 3, offset + 3, TokenTypes.OPERATOR, language);
		TokenImpl sealed = new TokenImpl(text, start + 4, start + 9, offset + 4, TokenTypes.IDENTIFIER, language);
		sealed.setNextToken(token.getNextToken());
		minus.setNextToken(sealed);
		token.set(text, start, start + 2, offset, TokenTypes.IDENTIFIER);
		token.setNextToken(minus);
	}
}
