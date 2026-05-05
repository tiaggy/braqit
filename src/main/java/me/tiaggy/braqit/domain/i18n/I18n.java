package me.tiaggy.braqit.domain.i18n;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

public final class I18n {
    private static final Logger log = LoggerFactory.getLogger(I18n.class);
    private static final String BUNDLE = "i18n.messages";
    private static volatile Locale current = new Locale("en");
    private static volatile ResourceBundle bundle;

    private I18n() {}

    public static void init() {
        setLocale(current);
    }

    public static synchronized void setLocale(Locale locale) {
        current = locale;
        bundle = ResourceBundle.getBundle(BUNDLE, locale);
        Locale.setDefault(locale);
    }

    public static Locale getLocale() {
        return current;
    }

    public static String t(String key) {
        if (bundle == null) init();
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            log.warn("Missing i18n key: {}", key);
            return key;
        }
    }

    public static String t(String key, Object... args) {
        return String.format(t(key), args);
    }
}
