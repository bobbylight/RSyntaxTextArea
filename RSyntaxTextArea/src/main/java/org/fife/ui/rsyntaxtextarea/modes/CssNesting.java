/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea.modes;


/**
 * Helps the token makers that highlight CSS tell what's in a block.  A block can
 * contain both properties and nested rules, and they can start the same way:
 *
 * <pre>
 * .card {
 *   color:red;
 *   a:hover { color: red; }
 * }
 * </pre>
 *
 * What tells them apart is whether a <code>{</code> or a <code>;</code> comes
 * first, so this looks ahead for one.
 * <p>
 * This also keeps track of how many blocks the current one is nested in.  Token
 * makers only get to keep an <code>int</code> between lines, the token type
 * that the previous line ended with, so the depth is stored in its high bits.
 *
 * @author Robert Futrell
 * @version 1.0
 */
final class CssNesting {

	/**
	 * Characters that can only start a selector, not a property.
	 */
	private static final String SELECTOR_START_CHARS = ".#&>+~[";

	/**
	 * Characters that can come after a name in a selector, but not after a
	 * property's name.
	 */
	private static final String SELECTOR_CHARS_AFTER_NAME = ".#&>+~[*,";

	/**
	 * The position of the depth in a line's last token type.  Token makers use
	 * the bits below this for their own state.
	 */
	private static final int DEPTH_SHIFT = 24;

	/**
	 * The deepest nesting that can be remembered between lines.
	 */
	private static final int MAX_DEPTH = 0x7f;

	/**
	 * In a block, how many blocks it's nested in.  In a selector, how many
	 * blocks the selector is in.
	 */
	private int depth;

	/**
	 * Where the statement last examined ends, or <code>-1</code> if there
	 * isn't one on this line.
	 */
	private int statementEnd;

	/**
	 * Whether the statement last examined starts with a selector.
	 */
	private boolean statementIsRule;


	CssNesting() {
		startLine(0);
	}


	/**
	 * Handles the end of a block, or of a selector that has no block.
	 *
	 * @return Whether what follows is in a block.
	 */
	boolean endNested() {
		if (depth > 0) {
			depth--;
			return true;
		}
		return false;
	}


	/**
	 * Returns the token type to end a line with, so the next line knows the
	 * current depth.
	 *
	 * @param tokenType The token type the line would otherwise end with.
	 * @return The token type to end the line with.
	 * @see #startLine(int)
	 */
	int getEndTokenType(int tokenType) {
		return tokenType - (Math.min(depth, MAX_DEPTH) << DEPTH_SHIFT);
	}


	/**
	 * Returns whether a character can be in a CSS name.
	 *
	 * @param ch The character.
	 * @return Whether it can be in a name.
	 */
	private static boolean isNameChar(char ch) {
		return Character.isLetterOrDigit(ch) || ch == '-' || ch == '_';
	}


	/**
	 * Returns whether a statement in a block is a nested rule (a selector or
	 * at-rule, then a block of its own) rather than a property.
	 * <p>
	 * Only the first call for each statement examines it.  Calls for text later
	 * in the same statement return the same value, so a long line is only
	 * scanned once.
	 *
	 * @param text The array containing the line.
	 * @param start The offset of the statement, or of text later in it.
	 * @param end The offset just past the end of the line.
	 * @param startsWithPseudoClass Whether the statement starts with a name and
	 *        a known pseudo-class, such as <code>a:hover</code>.  If the line
	 *        ends before the statement does, this makes it a nested rule.
	 * @return Whether the statement is a nested rule.
	 */
	boolean isNestedRule(char[] text, int start, int end, boolean startsWithPseudoClass) {
		if (start >= statementEnd) {
			statementIsRule = examineStatement(text, start, end, startsWithPseudoClass);
		}
		return statementIsRule;
	}


	/**
	 * Examines a statement, setting {@link #statementEnd}.
	 *
	 * @param text The array containing the line.
	 * @param start The offset of the statement.
	 * @param end The offset just past the end of the line.
	 * @param startsWithPseudoClass Whether the statement starts with a name and
	 *        a known pseudo-class.
	 * @return Whether the statement is a nested rule.
	 */
	private boolean examineStatement(char[] text, int start, int end, boolean startsWithPseudoClass) {

		int parens = 0;
		int i = start;

		while (i < end) {
			char next = i + 1 < end ? text[i + 1] : 0;
			switch (text[i]) {
				case '"':
				case '\'':
					i = skipString(text, i, end);
					break;
				case '/':
					i = next == '*' ? skipPast(text, i + 2, end, '*', '/') : i + 1;
					break;
				case '(':
					parens++;
					i++;
					break;
				case ')':
					parens = Math.max(0, parens - 1);
					i++;
					break;
				case ';':
					if (parens == 0) { // If not, e.g. "url(data:image/png;base64,...)"
						statementEnd = i;
						return false;
					}
					i++;
					break;
				case '}':
					statementEnd = i;
					return false;
				case '{':
					if (next == '{') { // A Handlebars expression
						boolean triple = i + 2 < end && text[i + 2] == '{';
						i = skipPast(text, i + 2, end, '}', '}');
						if (triple && i < end && text[i] == '}') {
							i++;
						}
					}
					else if (i > start && text[i - 1] == '@') { // Less interpolation, "@{name}"
						i = skipPast(text, i + 1, end, '}');
					}
					else {
						statementEnd = i;
						return canStartNestedRule(text, start, end);
					}
					break;
				case '<':
					if (next == '/') { // "</style>"
						statementEnd = i;
						return isProbablyNestedRule(text, start, i, startsWithPseudoClass);
					}
					i = next == '?' || next == '%' ? skipPast(text, i + 2, end, next, '>') : i + 1;
					break;
				default:
					i++;
					break;
			}
		}

		statementEnd = end;
		return isProbablyNestedRule(text, start, end, startsWithPseudoClass);
	}


	/**
	 * Returns whether a statement followed by a block could be a nested rule.
	 * A property's value can be a block too, if it's a custom property or a
	 * Less detached ruleset: <code>--name: { ... }</code>.
	 *
	 * @param text The array containing the line.
	 * @param start The offset of the statement.
	 * @param end The offset just past the end of the line.
	 * @return Whether it could be a nested rule.
	 */
	private static boolean canStartNestedRule(char[] text, int start, int end) {
		char next = start + 1 < end ? text[start + 1] : 0;
		if (text[start] == '-') {
			return next != '-';
		}
		return text[start] != ':' || next == ':' || isNameChar(next);
	}


	/**
	 * Guesses whether a statement is a nested rule, when the line ends before
	 * the statement does.  If it's unclear, this returns <code>false</code>,
	 * since the statement is probably a property that's still being typed.
	 *
	 * @param text The array containing the line.
	 * @param start The offset of the statement.
	 * @param end The offset just past the end of the line.
	 * @param startsWithPseudoClass Whether the statement starts with a name and
	 *        a known pseudo-class.
	 * @return Whether the statement is probably a nested rule.
	 */
	private static boolean isProbablyNestedRule(char[] text, int start, int end, boolean startsWithPseudoClass) {

		if (startsWithPseudoClass) {
			return true;
		}
		if (start >= end) {
			return false;
		}

		char first = text[start];
		char next = start + 1 < end ? text[start + 1] : 0;
		if (SELECTOR_START_CHARS.indexOf(first) > -1 || Character.isDigit(first)) { // Digits are for "50% {"
			return true;
		}
		if (first == ':') {
			return next == ':';
		}

		// Old versions of IE have properties starting with '*'
		int i = first == '*' || first == '@' ? start + 1 : start;
		int nameStart = i;
		while (i < end && isNameChar(text[i])) {
			i++;
		}
		if (i == nameStart) {
			return first == '*' || first == '@';
		}
		while (i < end && Character.isWhitespace(text[i])) {
			i++;
		}
		if (first == '@') { // "@media ...", but not a Less variable, "@name: ..."
			return i == end || text[i] != ':';
		}
		if (i < end && SELECTOR_CHARS_AFTER_NAME.indexOf(text[i]) > -1) {
			return true;
		}

		// "ul li," is a selector, but "margin 5px" is probably a typo
		int last = end - 1;
		while (Character.isWhitespace(text[last])) {
			last--;
		}
		return text[last] == ',' && (i == end || text[i] != ':');
	}


	/**
	 * Returns the offset just past the next occurrence of some characters, or
	 * the end of the line if there isn't one.
	 *
	 * @param text The array containing the line.
	 * @param start The offset to start at.
	 * @param end The offset just past the end of the line.
	 * @param chars The characters to look for.
	 * @return The offset.
	 */
	private static int skipPast(char[] text, int start, int end, char... chars) {
		for (int i = start; i <= end - chars.length; i++) {
			if (text[i] == chars[0] && (chars.length == 1 || text[i + 1] == chars[1])) {
				return i + chars.length;
			}
		}
		return end;
	}


	/**
	 * Returns the offset just past a string.
	 *
	 * @param text The array containing the line.
	 * @param start The offset of the opening quote.
	 * @param end The offset just past the end of the line.
	 * @return The offset.
	 */
	private static int skipString(char[] text, int start, int end) {
		int i = start + 1;
		while (i < end && text[i] != text[start]) {
			i += text[i] == '\\' ? 2 : 1;
		}
		return Math.min(i + 1, end);
	}


	/**
	 * Handles the start of a nested block, or of the selector before one.
	 */
	void startNested() {
		depth++;
	}


	/**
	 * This must be called before highlighting each line.
	 *
	 * @param initialTokenType The token type the previous line ended with.
	 * @return That token type, without the depth.
	 * @see #getEndTokenType(int)
	 */
	int startLine(int initialTokenType) {
		statementEnd = -1;
		if (initialTokenType >= 0) {
			depth = 0;
			return initialTokenType;
		}
		depth = -initialTokenType >>> DEPTH_SHIFT;
		return -(-initialTokenType & ((1 << DEPTH_SHIFT) - 1));
	}


	/**
	 * Handles the end of the CSS, such as <code>&lt;/style&gt;</code>.
	 */
	void stop() {
		depth = 0;
	}
}
