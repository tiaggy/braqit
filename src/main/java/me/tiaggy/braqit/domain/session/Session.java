package me.tiaggy.braqit.domain.session;

import me.tiaggy.braqit.domain.model.User;

public final class Session {
    private static volatile User current;

    private Session() {}

    public static void set(User u) { current = u; }
    public static User get()       { return current; }
    public static void clear()     { current = null; }
    public static boolean isLoggedIn() { return current != null; }
}
