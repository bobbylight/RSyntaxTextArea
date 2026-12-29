/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;

import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenTypes;


/**
 * Helps {@link LessTokenMaker} tell colors from ID selectors outside of a
 * property's value.  Both can be there in Less, and look the same if an ID only
 * contains hex digits:
 *
 * <pre>
 * &#64;color: #add;
 * .mixin(#add);
 * #add { color: red; }
 * </pre>
 *
 * This decides based on the tokens before the text in question, since those
 * already account for strings and comments.
 *
 * @author Robert Futrell
 * @version 1.0
 */
final class LessColorDetector {

	/**
	 * The last token examined on this line, or <code>null</code> if none were.
	 */
	private Token last;

	/**
	 * The last two tokens examined that aren't whitespace, in the current
	 * statement.
	 */
	private Token previous;
	private Token beforePrevious;

	/**
	 * Whether the current statement sets a variable.
	 */
	private boolean inVariable;

	/**
	 * How many parentheses we're in.
	 */
	private int parens;

	/**
	 * The value of <code>parens</code> in the outermost selector function we're
	 * in, such as <code>:not(...)</code>, or <code>0</code> if we aren't in one.
	 */
	private int selectorParens;

	/**
	 * The end of the text last checked by {@link #isEndOfValue}, and the result.
	 */
	private int checkedEnd;
	private boolean checkedResult;


	/**
	 * Updates our state for a token.
	 *
	 * @param t The token.
	 */
	private void examine(Token t) {

		if (t.isWhitespace() || t.isComment()) {
			return;
		}

		if (t.length() == 1 && (t.getType() == TokenTypes.SEPARATOR || t.getType() == TokenTypes.OPERATOR)) {
			switch (t.charAt(0)) {
				case '{':
				case '}':
				case ';':
					startStatement();
					return;
				case '(':
					parens++;
					if (selectorParens == 0 && !inVariable && isSelectorFunctionName()) {
						selectorParens = parens;
					}
					break;
				case ')':
					if (parens == selectorParens) {
						selectorParens = 0;
					}
					parens = Math.max(0, parens - 1);
					break;
			}
		}
		else if (t.charAt(0) == ':' && beforePrevious == null && isVariable(previous)) {
			inVariable = true;
		}

		beforePrevious = previous;
		previous = t;
	}


	/**
	 * Returns whether text such as <code>#add</code> is a color.
	 *
	 * @param firstToken The line's first token, or <code>null</code> if there
	 *        are none before the text.
	 * @param text The array containing the line.
	 * @param start The offset of the text's <code>#</code>.
	 * @param textEnd The offset just past the end of the text.
	 * @param lineEnd The offset just past the end of the line.
	 * @return Whether it's a color, as opposed to an ID.
	 */
	boolean isColor(Token firstToken, char[] text, int start, int textEnd, int lineEnd) {

		Token t = last == null ? firstToken : last.getNextToken();
		while (t != null) {
			examine(t);
			last = t;
			t = t.getNextToken();
		}

		if (Character.isDigit(text[start + 1])) { // Not possible in an ID
			return true;
		}
		if (selectorParens > 0) {
			return false;
		}
		return inVariable || parens > 0 || isEndOfValue(text, textEnd, lineEnd);
	}


	/**
	 * Returns whether the rest of a statement looks like the end of a value that
	 * started on a previous line, as opposed to a selector or a mixin call.
	 *
	 * @param text The array containing the line.
	 * @param start The offset to start at.
	 * @param end The offset just past the end of the line.
	 * @return Whether it's probably the end of a value.
	 */
	private boolean isEndOfValue(char[] text, int start, int end) {
		if (start > checkedEnd) {
			int i = start;
			while (i < end && "{}(.>;)".indexOf(text[i]) == -1) {
				i++;
			}
			checkedEnd = i;
			checkedResult = i < end && (text[i] == ';' || text[i] == ')');
		}
		return checkedResult;
	}


	/**
	 * Returns whether the last tokens examined are the name of a pseudo-class or
	 * pseudo-element, such as <code>:not</code>.  Ones that the token maker
	 * doesn't know are two tokens.
	 *
	 * @return Whether they are.
	 */
	private boolean isSelectorFunctionName() {
		return previous != null && (previous.charAt(0) == ':' ||
			beforePrevious != null && beforePrevious.isSingleChar(TokenTypes.DATA_TYPE, ':'));
	}


	/**
	 * Returns whether a token is a variable's name, and not interpolation, i.e.
	 * <code>&#64;{name}</code>.
	 *
	 * @param t The token, which may be <code>null</code>.
	 * @return Whether it's a variable's name.
	 */
	private static boolean isVariable(Token t) {
		return t != null && t.getType() == TokenTypes.VARIABLE && t.length() > 1 &&
			t.charAt(0) == '@' && t.charAt(1) != '{';
	}


	/**
	 * This must be called before highlighting each line.
	 */
	void startLine() {
		last = null;
		checkedEnd = -1;
		startStatement();
	}


	private void startStatement() {
		previous = null;
		beforePrevious = null;
		inVariable = false;
		parens = 0;
		selectorParens = 0;
	}
}
