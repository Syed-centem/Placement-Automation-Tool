package com.recruitment.placement_system.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public class ConversionMetrics {

    private int totalApplicants;
    private int totalShortlisted;
    private int totalTechnical;
    private int totalHr;
    private int totalSelected;
    private int totalRejected;
    private int totalPending;
    private double overallConversionRate;
    private Map<String, RoundStats> roundWiseStats = new LinkedHashMap<>();

    public ConversionMetrics() {}

    public ConversionMetrics(long totalApplicants, long totalShortlisted, long totalTechnical,
                             long totalHr, long totalSelected, long totalRejected, double overallConversionRate) {
        this.totalApplicants = (int) totalApplicants;
        this.totalShortlisted = (int) totalShortlisted;
        this.totalTechnical = (int) totalTechnical;
        this.totalHr = (int) totalHr;
        this.totalSelected = (int) totalSelected;
        this.totalRejected = (int) totalRejected;
        this.totalPending = Math.max(0, (int) (totalApplicants - totalSelected - totalRejected));
        this.overallConversionRate = overallConversionRate;
    }

    public int getTotalApplicants() { return totalApplicants; }
    public void setTotalApplicants(int totalApplicants) { this.totalApplicants = totalApplicants; }
    public int getTotalShortlisted() { return totalShortlisted; }
    public void setTotalShortlisted(int totalShortlisted) { this.totalShortlisted = totalShortlisted; }
    public int getTotalTechnical() { return totalTechnical; }
    public void setTotalTechnical(int totalTechnical) { this.totalTechnical = totalTechnical; }
    public int getTotalHr() { return totalHr; }
    public void setTotalHr(int totalHr) { this.totalHr = totalHr; }
    public int getTotalSelected() { return totalSelected; }
    public void setTotalSelected(int totalSelected) { this.totalSelected = totalSelected; }
    public int getTotalRejected() { return totalRejected; }
    public void setTotalRejected(int totalRejected) { this.totalRejected = totalRejected; }
    public int getTotalPending() { return totalPending; }
    public void setTotalPending(int totalPending) { this.totalPending = totalPending; }
    public double getOverallConversionRate() { return overallConversionRate; }
    public void setOverallConversionRate(double overallConversionRate) { this.overallConversionRate = overallConversionRate; }
    public Map<String, RoundStats> getRoundWiseStats() { return roundWiseStats; }
    public void setRoundWiseStats(Map<String, RoundStats> roundWiseStats) { this.roundWiseStats = roundWiseStats; }

    public static class RoundStats {
        private int total;
        private int selected;
        private int rejected;
        private int pending;
        private double conversionRate;

        public RoundStats() {}
        public int getTotal() { return total; }
        public void setTotal(int total) { this.total = total; }
        public int getSelected() { return selected; }
        public void setSelected(int selected) { this.selected = selected; }
        public int getRejected() { return rejected; }
        public void setRejected(int rejected) { this.rejected = rejected; }
        public int getPending() { return pending; }
        public void setPending(int pending) { this.pending = pending; }
        public double getConversionRate() { return conversionRate; }
        public void setConversionRate(double conversionRate) { this.conversionRate = conversionRate; }
    }
}
