package com.budgetpools.app;

/** Design tokens in one place so every surface uses the same values. */
public class Tokens {

    // Dark surfaces
    public static final int D_BG = 0xFF0C0E11;
    public static final int D_CARD = 0xFF161A20;
    public static final int D_RAISED = 0xFF1D222A;
    public static final int D_LINE = 0xFF242A33;
    public static final int D_TEXT = 0xFFF3F5F8;
    public static final int D_MUTED = 0xFF9AA3AF;
    public static final int D_FAINT = 0xFF6C7480;

    // Light surfaces
    public static final int L_BG = 0xFFF4F6F9;
    public static final int L_CARD = 0xFFFFFFFF;
    public static final int L_RAISED = 0xFFECF0F5;
    public static final int L_LINE = 0xFFDFE4EA;
    public static final int L_TEXT = 0xFF12161C;
    public static final int L_MUTED = 0xFF5F6875;
    public static final int L_FAINT = 0xFF8A93A0;

    // Status colours, traffic light only
    public static final int GOOD = 0xFF2ECC71;
    public static final int WARN = 0xFFF5A524;
    public static final int EXACT = 0xFF38BDF8;
    public static final int DANGER = 0xFFEF4444;

    public static final int GOOD_LIGHT = 0xFF1E9E57;
    public static final int WARN_LIGHT = 0xFFB45309;
    public static final int EXACT_LIGHT = 0xFF0284C7;
    public static final int DANGER_LIGHT = 0xFFDC2626;

    /** Four calm accents; never a rainbow. */
    public static final int[] ACCENTS_DARK = {
            0xFF5B8CFF, 0xFF2FB5A0, 0xFF8A94A6, 0xFFC05C86
    };
    public static final int[] ACCENTS_LIGHT = {
            0xFF3F6FE0, 0xFF16897A, 0xFF5B6675, 0xFFA84670
    };
    public static final String[] ACCENT_KEYS = {"blue", "teal", "graphite", "berry"};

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
