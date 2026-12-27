package edu.sit.tutoring.ui.theme;

import java.net.URL;

import javafx.scene.Scene;
import javafx.scene.text.Font;

/**
 * Adds the CSS stylesheet and fonts to a scene.
 */
public final class ThemeManager {

    public static final String THEME_NAME = "provisional";

    private static final String STYLESHEET = "/css/main.css";
    private static final String[] FONT_FILES = {
        "/fonts/Poppins-Regular.ttf",
        "/fonts/Poppins-Medium.ttf",
        "/fonts/Poppins-SemiBold.ttf",
        "/fonts/Poppins-Italic.ttf"
    };

    private static boolean fontsRegistered;

    private ThemeManager() {
    }

    public static void applyTo(Scene scene) {
        registerFonts();

        URL stylesheet = ThemeManager.class.getResource(STYLESHEET);
        if (stylesheet == null) {
            throw new IllegalStateException("Stylesheet not found on the classpath: " + STYLESHEET);
        }
        scene.getStylesheets().setAll(stylesheet.toExternalForm());
    }

    private static void registerFonts() {
        if (fontsRegistered) {
            return;
        }
        for (String file : FONT_FILES) {
            URL font = ThemeManager.class.getResource(file);
            if (font != null) {
                Font.loadFont(font.toExternalForm(), 14);
            }
        }
        fontsRegistered = true;
    }
}
