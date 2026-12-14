package service;

import model.TriageStatus;
import model.VitalRecord;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Immutable summary computed from a list of readings (used by GUI, console and CSV report). */
public final class VitalStatistics {
    private final int count;
    private final double avgBpm, avgSpo2;
    private final int minBpm, maxBpm, minSpo2;
    private final Map<TriageStatus, Integer> byStatus = new EnumMap<>(TriageStatus.class);

    public VitalStatistics(List<VitalRecord> records) {
        int n = 0, sumB = 0, sumS = 0, minB = Integer.MAX_VALUE, maxB = 0, minS = Integer.MAX_VALUE;
        for (TriageStatus s : TriageStatus.values()) byStatus.put(s, 0);
        for (VitalRecord r : records) {
            byStatus.merge(r.getStatus(), 1, Integer::sum);
            if (r.getStatus() == TriageStatus.NO_SIGNAL) continue;
            n++;
            sumB += r.getBpm(); sumS += r.getSpo2();
            minB = Math.min(minB, r.getBpm()); maxB = Math.max(maxB, r.getBpm());
            minS = Math.min(minS, r.getSpo2());
        }
        count = n;
        avgBpm = n == 0 ? 0 : (double) sumB / n;
        avgSpo2 = n == 0 ? 0 : (double) sumS / n;
        minBpm = n == 0 ? 0 : minB;
        maxBpm = maxB;
        minSpo2 = n == 0 ? 0 : minS;
    }

    public int getCount() { return count; }
    public double getAvgBpm() { return avgBpm; }
    public double getAvgSpo2() { return avgSpo2; }
    public int getMinBpm() { return minBpm; }
    public int getMaxBpm() { return maxBpm; }
    public int getMinSpo2() { return minSpo2; }
    public int getCountFor(TriageStatus s) { return byStatus.get(s); }

    public String toReportString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Valid readings : %d%n", count));
        sb.append(String.format("Heart rate     : avg %.1f | min %d | max %d BPM%n", avgBpm, minBpm, maxBpm));
        sb.append(String.format("SpO2           : avg %.1f | min %d %%%n", avgSpo2, minSpo2));
        sb.append(String.format("Status counts  : "));
        for (TriageStatus s : TriageStatus.values()) sb.append(s.name()).append('=').append(byStatus.get(s)).append("  ");
        return sb.toString();
    }
}
