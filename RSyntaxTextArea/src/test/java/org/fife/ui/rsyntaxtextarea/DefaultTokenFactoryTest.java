/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rsyntaxtextarea;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


/**
 * Unit tests for the {@link DefaultTokenFactory} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
class DefaultTokenFactoryTest {


	@Test
	void testCreateToken_newFactory_matchesNewToken() {
		assertLikeNewToken(new DefaultTokenFactory().createToken());
	}


	@Test
	void testCreateToken_reusedToken_nothingLeftOver() {

		DefaultTokenFactory factory = new DefaultTokenFactory();
		char[] text = "publicStaticVoid".toCharArray();
		TokenImpl token = factory.createToken(text, 0, text.length - 1, 10, TokenTypes.IDENTIFIER);
		token.setHyperlink(true);
		token.setNextToken(factory.createToken());

		factory.resetAllTokens();
		TokenImpl reused = factory.createToken();
		Assertions.assertSame(token, reused, "Expected the factory to reuse its first token");
		assertLikeNewToken(reused);
	}


	@Test
	void testCreateToken_beyondInitialSize() {
		DefaultTokenFactory factory = new DefaultTokenFactory(2, 1);
		for (int i = 0; i < 5; i++) {
			assertLikeNewToken(factory.createToken());
		}
	}


	private static void assertLikeNewToken(TokenImpl token) {
		TokenImpl expected = new TokenImpl();
		Assertions.assertNull(token.text);
		Assertions.assertEquals(expected.textOffset, token.textOffset);
		Assertions.assertEquals(expected.length(), token.length());
		Assertions.assertEquals(expected.getType(), token.getType());
		Assertions.assertEquals(expected.getOffset(), token.getOffset());
		Assertions.assertEquals(expected.getEndOffset(), token.getEndOffset());
		Assertions.assertEquals(expected.isHyperlink(), token.isHyperlink());
		Assertions.assertNull(token.getNextToken());
	}
}
