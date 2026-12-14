package ui;

import javax.swing.*;
import java.awt.*;

/** Reusable Swing component: a titled card with a big coloured value. */
class VitalCard extends JPanel {
    private final JLabel valueLabel = new JLabel("--", SwingConstants.CENTER);
    private final JLabel unitLabel;

    VitalCard(String title, String unit) {
        super(new BorderLayout(0, 4));
        setBackground(UiTheme.CARD);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD5, 0xDC, 0xE3)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(UiTheme.LABEL);
        t.setForeground(UiTheme.GREY);
        valueLabel.setFont(UiTheme.BIG);
        unitLabel = new JLabel(unit, SwingConstants.CENTER);
        unitLabel.setFont(UiTheme.LABEL);
        unitLabel.setForeground(UiTheme.GREY);
        add(t, BorderLayout.NORTH);
        add(valueLabel, BorderLayout.CENTER);
        add(unitLabel, BorderLayout.SOUTH);
    }

    void setValue(String text, Color color) {
        valueLabel.setText(text);
        valueLabel.setForeground(color);
    }

    void setUnit(String text) { unitLabel.setText(text); }

    void setValueFont(Font f) { valueLabel.setFont(f); }
}
