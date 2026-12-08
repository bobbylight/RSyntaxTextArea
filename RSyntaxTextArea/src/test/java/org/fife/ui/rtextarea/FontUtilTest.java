/*
 * This library is distributed under a modified BSD license.  See the included
 * LICENSE file for details.
 */
package org.fife.ui.rtextarea;

import java.awt.*;
import javax.swing.*;

import org.fife.ui.SwingRunnerExtension;
import org.fife.ui.rsyntaxtextarea.OS;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.Mockito;


/**
 * Unit tests for the {@code FontUtil} class.
 *
 * @author Robert Futrell
 * @version 1.0
 */
@ExtendWith(SwingRunnerExtension.class)
class FontUtilTest {


	@Test
	void testCreateFont() {
		String family = Font.MONOSPACED;
		int style = Font.PLAIN;
		int size = 10;
		Font font = FontUtil.createFont(family, style, size);
		Assertions.assertEquals(family, font.getFamily());
		Assertions.assertEquals(style, font.getStyle());
		Assertions.assertEquals(size, font.getSize());
	}


	@Test
	void testDeriveFont_2Arg_newFamily() {
		Font baseFont = FontUtil.createFont(Font.SERIF, Font.ITALIC, 10);
		String newFamily = Font.MONOSPACED;
		Font newFont = FontUtil.deriveFont(baseFont, newFamily);
		Assertions.assertEquals(newFamily, newFont.getFamily());
		Assertions.assertEquals(baseFont.getStyle(), newFont.getStyle());
		Assertions.assertEquals(baseFont.getSize(), newFont.getSize());
	}


	@Test
	void testDeriveFont_2Arg_noNewFamily() {
		Font baseFont = FontUtil.createFont(Font.SERIF, Font.ITALIC, 10);
		Font newFont = FontUtil.deriveFont(baseFont, null);
		Assertions.assertEquals(baseFont.getFamily(), newFont.getFamily());
		Assertions.assertEquals(baseFont.getStyle(), newFont.getStyle());
		Assertions.assertEquals(baseFont.getSize(), newFont.getSize());
	}


	@Test
	void testDeriveFont_4Arg_allNew() {
		Font baseFont = FontUtil.createFont(Font.SERIF, Font.ITALIC, 10);
		String newFamily = Font.MONOSPACED;
		int newStyle = Font.BOLD;
		float newSize = 14f;
		Font newFont = FontUtil.deriveFont(baseFont, newFamily, newStyle, newSize);
		Assertions.assertEquals(newFamily, newFont.getFamily());
		Assertions.assertEquals(newStyle, newFont.getStyle());
		Assertions.assertEquals(newSize, newFont.getSize());
	}


	@Test
	void testDeriveFont_4Arg_noChange() {
		Font baseFont = FontUtil.createFont(Font.SERIF, Font.ITALIC, 10);
		Font newFont = FontUtil.deriveFont(baseFont, null, null, null);
		Assertions.assertEquals(baseFont.getFamily(), newFont.getFamily());
		Assertions.assertEquals(baseFont.getStyle(), newFont.getStyle());
		Assertions.assertEquals(baseFont.getSize(), newFont.getSize());
	}


	@Test
	void testGetDefaultMonospacedFont_linux() {
		try (MockedStatic<OS> utils = Mockito.mockStatic(OS.class)) {
			utils.when(OS::get).thenReturn(OS.LINUX);
			// Can't verify too precisely since the test can run on any OS
			Assertions.assertNotNull(FontUtil.getDefaultMonospacedFont());
		}
	}


	@Test
	void testGetDefaultMonospacedFont_macOS() {
		try (MockedStatic<OS> utils = Mockito.mockStatic(OS.class)) {
			utils.when(OS::get).thenReturn(OS.MAC_OS_X);
			// Can't verify too precisely since the test can run on any OS
			Assertions.assertNotNull(FontUtil.getDefaultMonospacedFont());
		}
	}


	@Test
	void testGetDefaultMonospacedFont_other() {
		try (MockedStatic<OS> utils = Mockito.mockStatic(OS.class)) {
			utils.when(OS::get).thenReturn(OS.OTHER);
			// Can't verify too precisely since the test can run on any OS
			Assertions.assertNotNull(FontUtil.getDefaultMonospacedFont());
		}
	}


	@Test
	void testGetDefaultMonospacedFont_overriddenDefault() {
		Font font = new Font(Font.SERIF, Font.ITALIC, 5);
		Object previous = UIManager.put(FontUtil.DEFAULT_FONT_KEY, font);
		try {
			Assertions.assertEquals(font, FontUtil.getDefaultMonospacedFont());
		} finally {
			UIManager.put(FontUtil.DEFAULT_FONT_KEY, previous);
		}
	}


	@Test
	void testGetDefaultMonospacedFont_windows() {
		try (MockedStatic<OS> utils = Mockito.mockStatic(OS.class)) {
			utils.when(OS::get).thenReturn(OS.WINDOWS);
			// Can't verify too precisely since the test can run on any OS
			Assertions.assertNotNull(FontUtil.getDefaultMonospacedFont());
		}
	}
}
