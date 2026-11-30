package com.budgetpools.app;

/** Four calm accent colours; one is active at a time. */
public class Tokens {

    public static final String[] ACCENT_KEYS = {"blue", "teal", "graphite", "berry"};

    public static final int[] ACCENTS_DARK = {
            0xFF3F6FE0, 0xFF0E7568, 0xFF5B6675, 0xFFA84670
    };
    public static final int[] ACCENTS_LIGHT = {
            0xFF3358C4, 0xFF0B6357, 0xFF46505E, 0xFF8C3559
    };

    public static int accent(int index, boolean dark) {
        int i = Math.max(0, Math.min(ACCENT_KEYS.length - 1, index));
        return dark ? ACCENTS_DARK[i] : ACCENTS_LIGHT[i];
    }

    public static int accentIndex(String key) {
        for (int i = 0; i < ACCENT_KEYS.length; i++) {
            if (ACCENT_KEYS[i].equals(key)) {
                return i;
            }
        }
        return 0;
    }
}
