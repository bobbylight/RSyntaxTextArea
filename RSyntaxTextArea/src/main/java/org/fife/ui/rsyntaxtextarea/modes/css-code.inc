	/*
	 * Java code for the shared CSS rules.  This is included inside of the
	 * including spec's %{ %}, whose getTokenList() must call
	 * startCssLine().
	 */

	/**
	 * The state previous CSS-related state we were in before going into a CSS
	 * string, multi-line comment, etc.
	 */
	private int cssPrevState;

	/**
	 * Tells nested rules from properties.
	 */
	private final CssNesting cssNesting = new CssNesting();


	/**
	 * Ends the current line in a CSS lexical state, so the next line starts
	 * in that state.
	 *
	 * @param state The lexical state, such as <code>CSS_VALUE</code>.
	 */
	private void addEndTokenForCssState(int state) {
		switch (state) {
			case CSS_PROPERTY:
				addEndToken(INTERNAL_CSS_PROPERTY);
				break;
			case CSS_VALUE:
				addEndToken(INTERNAL_CSS_VALUE);
				break;
			default: // Should be CSS
				addEndToken(INTERNAL_CSS);
				break;
		}
	}


	/**
	 * If the current match, in a block, is the start of a nested rule, switches
	 * to the state for selectors and scans it again there.
	 *
	 * @param pseudoClass Whether the match is a name and a known pseudo-class.
	 * @return Whether it's the start of a nested rule.
	 */
	private boolean startNestedCssRule(boolean pseudoClass) {
		if (cssNesting.isNestedRule(zzBuffer, zzStartRead, zzEndRead, pseudoClass)) {
			yypushback(yylength());
			yybegin(CSS);
			return true;
		}
		return false;
	}


	/**
	 * Prepares to scan a new line.
	 */
	private void startCssLine() {
		cssPrevState = CSS; // Shouldn't be necessary
		cssNesting.startLine();
	}
