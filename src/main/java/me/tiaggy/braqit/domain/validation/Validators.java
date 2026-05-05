package me.tiaggy.braqit.domain.validation;

import java.util.regex.Pattern;

public final class Validators {

    public static final Pattern FIDE_ID = Pattern.compile("^\\d{5,9}$");
    public static final Pattern COUNTRY = Pattern.compile("^[A-Za-z]{2}$");
    public static final Pattern PHONE   = Pattern.compile("^\\+?[\\d\\s\\-()]{7,20}$");
    public static final Pattern IBAN    = Pattern.compile("^[A-Z]{2}\\d{2}[A-Z0-9]{4,30}$");
    public static final Pattern SCORE_GENERIC = Pattern.compile(
            "^(?:1-0|0-1|1/2-1/2|\\u00BD-\\u00BD|0\\.5-0\\.5|\\d{1,3}[:\\-]\\d{1,3})$",
            Pattern.CASE_INSENSITIVE);

    private Validators() {}

    public static boolean isFideId(String s)   { return s == null || s.isBlank() || FIDE_ID.matcher(s.trim()).matches(); }
    public static boolean isCountry(String s)  { return s == null || s.isBlank() || COUNTRY.matcher(s.trim()).matches(); }
    public static boolean isPhone(String s)    { return s == null || s.isBlank() || PHONE.matcher(s.trim()).matches(); }
    public static boolean isIban(String s)     { return s == null || s.isBlank() || IBAN.matcher(s.trim().replace(" ", "").toUpperCase()).matches(); }
    public static boolean isScore(String s)    { return s != null && SCORE_GENERIC.matcher(s.trim()).matches(); }

    public static boolean containsCaseInsensitive(String haystack, String needle) {
        if (haystack == null || needle == null || needle.isBlank()) return true;
        return Pattern.compile(Pattern.quote(needle), Pattern.CASE_INSENSITIVE)
                .matcher(haystack).find();
    }
}
