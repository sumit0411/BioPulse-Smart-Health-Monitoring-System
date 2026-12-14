package ui;

import model.VitalRecord;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** MVC model adapter for the history JTable (newest first, capped for UI speed). */
class VitalTableModel extends AbstractTableModel {
    private static final int MAX_ROWS = 500;
    private static final String[] COLS = {"Time", "BPM", "SpO2 %", "Status", "Source"};
    private final List<VitalRecord> rows = new ArrayList<>();

    void setAll(List<VitalRecord> records) {
        rows.clear();
        int from = Math.max(0, records.size() - MAX_ROWS);
        for (int i = records.size() - 1; i >= from; i--) rows.add(records.get(i));
        fireTableDataChanged();
    }

    void addNewest(VitalRecord r) {
        rows.add(0, r);
        if (rows.size() > MAX_ROWS) rows.remove(rows.size() - 1);
        fireTableRowsInserted(0, 0);
    }

    VitalRecord get(int row) { return rows.get(row); }
    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return COLS.length; }
    @Override public String getColumnName(int c) { return COLS[c]; }

    @Override
    public Object getValueAt(int row, int col) {
        VitalRecord r = rows.get(row);
        switch (col) {
            case 0: return r.getTimestampText();
            case 1: return r.getBpm();
            case 2: return r.getSpo2();
            case 3: return r.getStatus().getLabel();
            default: return r.getSource();
        }
    }
}
