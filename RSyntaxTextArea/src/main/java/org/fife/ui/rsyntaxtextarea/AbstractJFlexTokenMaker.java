/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import java.io.IOException;
import javax.swing.text.Segment;


/**
 * Base class for JFlex-generated token makers.  This class attempts to factor
 * out all common code from these classes.  Many methods <em>almost</em> could
 * be factored out into this class, but cannot because they reference JFlex
 * variables that we cannot access from this class.
 *
 * @author Robert Futrell
 * @version 0.1
 */
public abstract class AbstractJFlexTokenMaker extends TokenMakerBase {

	protected Segment s;

	protected int start;		// Just for states.
	protected int offsetShift;	// As parser always starts at 0, but our line doesn't.


	/**
	 * Declared here so we can define overloads that refer to this method.
	 *
	 * @param newState The new JFlex state to enter.
	 */
	public abstract void yybegin(int newState);


	/**
	 * Starts a new JFlex state and changes the current language index.
	 *
	 * @param state The new JFlex state to enter.
	 * @param languageIndex The new language index.
	 */
	protected void yybegin(int state, int languageIndex) {
		yybegin(state);
		setLanguageIndex(languageIndex);
	}


	/**
	 * Closes the input stream.  This method is defined for test purposes.
	 *
	 * @throws IOException If an IO error occurs.
	 */
	public abstract void yyclose() throws IOException;


	/**
	 * Returns the character at the specified position from the beginning of
	 * the matched text.
	 *
	 * @param pos The position of the character to fetch, relative to the
	 *        start of the matched text.
	 * @return The character at the specified position.
	 */
	public abstract char yycharat(int pos);


	/**
	 * Returns the length of the matched text.
	 *
	 * @return The length of the matched text.
	 */
	public abstract int yylength();


	/**
	 * Pushes the specified number of characters back into the input stream.
	 * They will be read again by the next call of the scanning method.
	 *
	 * @param count The number of characters to push back.
	 */
	public abstract void yypushback(int count);


	/**
	 * Returns the current JFlex lexical state.
	 *
	 * @return The current lexical state.
	 */
	public abstract int yystate();


	/**
	 * Returns the text matched by the current regular expression.
	 *
	 * @return The matched text.
	 */
	public abstract String yytext();
}
