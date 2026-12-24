package edu.sit.tutoring.ui.theme;

import java.net.URL;

import javafx.scene.Scene;
import javafx.scene.text.Font;

/**
 * Applies the application theme. Colours live only in {@code css/main.css}; nothing here
 * holds a value, so the D18 brand correction stays a one-file edit.
 */
public final class ThemeManager {

    /** Provisional until the institutional palette is approved (docs/asset-inventory.md A6). */
    public static final String THEME_NAME = "provisional";

    private static final String STYLESHEET = "/css/main.css";

    /**
     * Poppins is not committed yet, so these may all be absent. The stylesheet ends its
     * font stack with {@code sans-serif}, which keeps the screens presentable meanwhile.
     */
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

    /** Registers Poppins with the toolkit if the files are present. Missing files are expected today. */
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
