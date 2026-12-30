	/*
	 * Java code for the shared JavaScript rules.  This is included inside of the
	 * including spec's %{ %}.  The spec must define addEndToken() and the
	 * INTERNAL_IN_JS* end token types, and its getTokenList() must set
	 * validJSString and call setTemplateLiteralExprDepth() for the types that
	 * need them.
	 */

	/**
	 * Whether the current JavaScript string, char or template literal is valid
	 * so far.
	 */
	private boolean validJSString;

	/**
	 * Has an element for each <code>${</code> we're in, when in a template
	 * literal's <code>${...}</code> expression.
	 */
	private Stack<Boolean> varDepths;


	/**
	 * Ends the current line in a template literal's <code>${...}</code> expression,
	 * embedding the number of nested <code>${</code> in the end token type so the
	 * next line continues the expression.
	 */
	private void addTemplateLiteralExprEndToken() {
		int depth = Math.min(varDepths.size(), 0xff);
		addEndToken((validJSString ? INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_VALID :
			INTERNAL_IN_JS_TEMPLATE_LITERAL_EXPR_INVALID) - depth);
	}


	/**
	 * Restores the number of nested <code>${</code> when a line starts in a
	 * template literal's <code>${...}</code> expression.
	 *
	 * @param depth The depth embedded in the previous line's end token type.
	 */
	private void setTemplateLiteralExprDepth(int depth) {
		if (varDepths==null) {
			varDepths = new Stack<>();
		}
		else {
			varDepths.clear();
		}
		for (int i=0; i<Math.max(depth, 1); i++) {
			varDepths.push(Boolean.TRUE);
		}
	}
