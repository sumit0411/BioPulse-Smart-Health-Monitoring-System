package ui;

import model.TriageStatus;
import java.awt.Color;
import java.awt.Font;

/** Central place for colours/fonts so the look can change in one file. */
final class UiTheme {
    private UiTheme() {}
    static final Color NAVY = new Color(0x12, 0x2B, 0x45);
    static final Color BG = new Color(0xF2, 0xF5, 0xF8);
    static final Color CARD = Color.WHITE;
    static final Color GREEN = new Color(0x2E, 0x9E, 0x5B);
    static final Color AMBER = new Color(0xE0, 0x9A, 0x10);
    static final Color RED = new Color(0xD6, 0x2D, 0x2D);
    static final Color GREY = new Color(0x80, 0x8A, 0x94);
    static final Color BLUE = new Color(0x1F, 0x6F, 0xD0);
    static final Font TITLE = new Font("SansSerif", Font.BOLD, 22);
    static final Font BIG = new Font("SansSerif", Font.BOLD, 40);
    static final Font LABEL = new Font("SansSerif", Font.PLAIN, 12);

    static Color forStatus(TriageStatus s) {
        if (s == null) return GREY;
        switch (s) {
            case NORMAL: return GREEN;
            case WARNING:
            case WARNING_ANOMALY: return AMBER;
            case CRITICAL_EMERGENCY: return RED;
            default: return GREY;
        }
    }
}
