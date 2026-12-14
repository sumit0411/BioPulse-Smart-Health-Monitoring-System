package ui;

import controller.BioPulseController;
import event.VitalsListener;
import exception.BioPulseException;
import model.*;
import service.AnalyzerType;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * MVC - VIEW (Swing). Subscribes to the controller as a VitalsListener.
 * Every callback is marshalled to the Event Dispatch Thread with invokeLater,
 * so the socket thread never touches Swing components directly.
 */
public class DashboardFrame extends JFrame implements VitalsListener {
    private final BioPulseController controller;
    private final VitalCard hrCard = new VitalCard("HEART RATE", "BPM");
    private final VitalCard spo2Card = new VitalCard("BLOOD OXYGEN", "% SpO2");
    private final VitalCard statusCard = new VitalCard("CONDITION", "triage status");
    private final TrendChartPanel chart = new TrendChartPanel();
    private final VitalTableModel tableModel = new VitalTableModel();
    private final JTextArea logArea = new JTextArea();
    private final JLabel patientLabel = new JLabel();
    private final JLabel linkLabel = new JLabel();
    private final JLabel analyzerLabel = new JLabel();
    private final JPanel alertBanner = new JPanel(new BorderLayout());
    private final JLabel alertText = new JLabel("", SwingConstants.CENTER);
    private final Timer flashTimer;
    private boolean flashOn;

    public DashboardFrame(BioPulseController controller) {
        super("BioPulse - Smart Health Monitoring Dashboard");
        this.controller = controller;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1060, 760);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.BG);
        setLayout(new BorderLayout(0, 8));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildToolbar(), BorderLayout.SOUTH);

        flashTimer = new Timer(450, e -> {
            flashOn = !flashOn;
            alertBanner.setBackground(flashOn ? UiTheme.RED : new Color(0x8E, 0x1B, 0x1B));
        });

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exitApp(); }
        });

        refreshPatientLabel();
        updateLink(controller.getConnectedDevices());
        tableModel.setAll(controller.getPatient().getHistory());
        chart.setAll(tail(controller.getPatient().getHistory(), 60));
        VitalRecord last = controller.getPatient().getLatestRecord();
        if (last != null) showCards(last);
        for (String line : controller.getStorage().readRecentEvents(8)) logArea.append(line + "\n");
        controller.addListener(this);
    }

    private static java.util.List<VitalRecord> tail(java.util.List<VitalRecord> l, int n) {
        return l.subList(Math.max(0, l.size() - n), l.size());
    }

    // ---------- layout ----------
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.NAVY);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel("BioPulse  |  Dual-Sensor Smart Health Monitor");
        title.setFont(UiTheme.TITLE);
        title.setForeground(Color.WHITE);
        patientLabel.setForeground(new Color(0xC9, 0xD6, 0xE3));
        linkLabel.setFont(linkLabel.getFont().deriveFont(Font.BOLD, 13f));
        analyzerLabel.setForeground(new Color(0xC9, 0xD6, 0xE3));
        JPanel left = new JPanel(new GridLayout(2, 1));
        left.setOpaque(false);
        left.add(title);
        left.add(patientLabel);
        JPanel right = new JPanel(new GridLayout(2, 1));
        right.setOpaque(false);
        linkLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        analyzerLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        right.add(linkLabel);
        right.add(analyzerLabel);
        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JComponent buildCenter() {
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

        // alert banner (hidden until an emergency)
        alertBanner.setVisible(false);
        alertBanner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        alertText.setForeground(Color.WHITE);
        alertText.setFont(alertText.getFont().deriveFont(Font.BOLD, 16f));
        JButton ack = new JButton("Acknowledge");
        ack.addActionListener(e -> clearAlert());
        alertBanner.add(alertText, BorderLayout.CENTER);
        alertBanner.add(ack, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(1, 3, 10, 0));
        cards.setOpaque(false);
        statusCard.setValueFont(new Font("SansSerif", Font.BOLD, 20));
        cards.add(hrCard);
        cards.add(spo2Card);
        cards.add(statusCard);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(alertBanner, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);

        JTable table = new JTable(tableModel);
        table.setRowHeight(22);
        table.setAutoCreateRowSorter(false);
        int[] widths = {150, 55, 65, 170, 110};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                if (!sel) {
                    TriageStatus s = tableModel.get(row).getStatus();
                    c.setForeground(s == TriageStatus.NORMAL ? Color.DARK_GRAY : UiTheme.forStatus(s));
                }
                return c;
            }
        });
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Reading history (newest first)"));

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Event log"));

        JSplitPane bottom = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, logScroll);
        bottom.setResizeWeight(0.62);
        bottom.setBorder(null);

        JSplitPane mid = new JSplitPane(JSplitPane.VERTICAL_SPLIT, chart, bottom);
        mid.setResizeWeight(0.45);
        mid.setBorder(null);

        center.add(top, BorderLayout.NORTH);
        center.add(mid, BorderLayout.CENTER);
        return center;
    }

    private JComponent buildToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        bar.setBackground(UiTheme.BG);
        JButton sim = new JButton("Simulate Reading...");
        JButton edit = new JButton("Edit Patient...");
        JButton stats = new JButton("Statistics");
        JButton export = new JButton("Export CSV...");
        JButton backup = new JButton("Backup Now");
        JButton test = new JButton("Test Device Alarm");
        JComboBox<AnalyzerType> algo = new JComboBox<>(AnalyzerType.values());
        algo.setSelectedItem(controller.getAnalyzerType());

        sim.addActionListener(e -> simulateDialog());
        edit.addActionListener(e -> editPatientDialog());
        stats.addActionListener(e -> JOptionPane.showMessageDialog(this,
                controller.getStatistics().toReportString().replace("  ", "\n"),
                "Statistics", JOptionPane.INFORMATION_MESSAGE));
        export.addActionListener(e -> exportDialog());
        backup.addActionListener(e -> {
            try { log("Backup created: " + controller.backupNow()); }
            catch (BioPulseException ex) { error(ex.getMessage()); }
        });
        test.addActionListener(e -> {
            int n = controller.sendAlertToDevices();
            log(n == 0 ? "No device connected - alarm not sent." : "ALERT_ON sent to " + n + " device(s).");
        });
        algo.addActionListener(e -> {
            controller.setAnalyzerType((AnalyzerType) algo.getSelectedItem());
            analyzerLabel.setText("Analyzer: " + controller.getAnalyzer().getName());
        });
        bar.add(sim); bar.add(edit); bar.add(stats); bar.add(export); bar.add(backup); bar.add(test);
        bar.add(new JLabel("  Algorithm:"));
        bar.add(algo);
        analyzerLabel.setText("Analyzer: " + controller.getAnalyzer().getName());
        return bar;
    }

    // ---------- dialogs ----------
    private void simulateDialog() {
        JSpinner bpm = new JSpinner(new SpinnerNumberModel(76, 0, 300, 1));
        JSpinner spo2 = new JSpinner(new SpinnerNumberModel(98, 0, 100, 1));
        JPanel p = new JPanel(new GridLayout(2, 2, 6, 6));
        p.add(new JLabel("Heart rate (BPM):")); p.add(bpm);
        p.add(new JLabel("SpO2 (%):")); p.add(spo2);
        if (JOptionPane.showConfirmDialog(this, p, "Simulate sensor reading",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                controller.recordReading((Integer) bpm.getValue(), (Integer) spo2.getValue(), VitalRecord.Source.SIMULATED);
            } catch (BioPulseException ex) { error(ex.getMessage()); }
        }
    }

    private void editPatientDialog() {
        PatientUser pt = controller.getPatient();
        Guardian g = pt.getGuardian();
        JTextField name = new JTextField(pt.getName());
        JTextField age = new JTextField(String.valueOf(pt.getAge()));
        JTextField gName = new JTextField(g.getName());
        JTextField gAge = new JTextField(String.valueOf(g.getAge()));
        JTextField gPhone = new JTextField(g.getPhone());
        JTextField rel = new JTextField(g.getRelation());
        JPanel p = new JPanel(new GridLayout(6, 2, 6, 6));
        p.add(new JLabel("Patient name:")); p.add(name);
        p.add(new JLabel("Patient age:")); p.add(age);
        p.add(new JLabel("Guardian name:")); p.add(gName);
        p.add(new JLabel("Guardian age:")); p.add(gAge);
        p.add(new JLabel("Guardian phone:")); p.add(gPhone);
        p.add(new JLabel("Relation:")); p.add(rel);
        if (JOptionPane.showConfirmDialog(this, p, "Edit patient profile",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                controller.updatePatientProfile(name.getText(), Integer.parseInt(age.getText().trim()),
                        gName.getText(), Integer.parseInt(gAge.getText().trim()), gPhone.getText(), rel.getText());
                refreshPatientLabel();
                analyzerLabel.setText("Analyzer: " + controller.getAnalyzer().getName());
            } catch (NumberFormatException ex) {
                error("Age must be a whole number.");
            } catch (BioPulseException ex) { error(ex.getMessage()); }
        }
    }

    private void exportDialog() {
        JFileChooser fc = new JFileChooser(controller.getStorage().getDefaultReportDir().toFile());
        fc.setSelectedFile(controller.getStorage().defaultCsvPath(controller.getPatient()).toFile());
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                Path p = controller.exportCsv(Paths.get(fc.getSelectedFile().getAbsolutePath()));
                JOptionPane.showMessageDialog(this, "Report saved to:\n" + p, "Export complete",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (BioPulseException ex) { error(ex.getMessage()); }
        }
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "BioPulse - error", JOptionPane.ERROR_MESSAGE);
    }

    // ---------- helpers ----------
    private void refreshPatientLabel() { patientLabel.setText(controller.getPatient().getSummary()); }

    private void updateLink(int devices) {
        boolean on = devices > 0;
        linkLabel.setText((on ? "ESP32 ONLINE (" + devices + ")" : "WAITING FOR ESP32  |  port " + controller.getPort()));
        linkLabel.setForeground(on ? new Color(0x5C, 0xE0, 0x8A) : new Color(0xFF, 0xC8, 0x57));
    }

    private void showCards(VitalRecord r) {
        Color c = UiTheme.forStatus(r.getStatus());
        boolean none = r.getStatus() == TriageStatus.NO_SIGNAL;
        hrCard.setValue(none ? "--" : String.valueOf(r.getBpm()), c);
        spo2Card.setValue(none ? "--" : String.valueOf(r.getSpo2()), c);
        statusCard.setValue(r.getStatus().getLabel(), c);
        statusCard.setUnit(r.getTimestampText() + "  |  " + r.getSource());
    }

    private void log(String msg) {
        logArea.append(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + " | " + msg + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void clearAlert() {
        flashTimer.stop();
        alertBanner.setVisible(false);
    }

    private void exitApp() {
        controller.removeListener(this);
        controller.shutdown();
        dispose();
        System.exit(0);
    }

    // ---------- VitalsListener (called from background threads) ----------
    @Override
    public void onReading(VitalRecord r) {
        SwingUtilities.invokeLater(() -> {
            showCards(r);
            chart.add(r, true);
            tableModel.addNewest(r);
        });
    }

    @Override
    public void onEmergency(VitalRecord r, PatientUser p) {
        SwingUtilities.invokeLater(() -> {
            Toolkit.getDefaultToolkit().beep();
            alertText.setText("EMERGENCY: " + r.getBpm() + " BPM / " + r.getSpo2() + "% SpO2  -  notifying "
                    + p.getGuardian().getName() + " (" + p.getGuardian().getPhone() + ")");
            alertBanner.setVisible(true);
            flashTimer.start();
            log("!!! CRITICAL: " + r);
        });
    }

    @Override
    public void onConnectionChanged(int devices) {
        SwingUtilities.invokeLater(() -> updateLink(devices));
    }

    @Override
    public void onMessage(String message) {
        SwingUtilities.invokeLater(() -> log(message));
    }
}
