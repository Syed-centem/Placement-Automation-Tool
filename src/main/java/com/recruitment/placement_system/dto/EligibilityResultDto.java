package com.recruitment.placement_system.dto;

import java.util.List;

public class EligibilityResultDto {
    private boolean eligible;
    private String summaryReason;
    private List<String> failedReasons;
    private String offerTier;
    private boolean autoFrozen;

    public EligibilityResultDto(boolean eligible, String summaryReason, List<String> failedReasons, String offerTier, boolean autoFrozen) {
        this.eligible = eligible;
        this.summaryReason = summaryReason;
        this.failedReasons = failedReasons;
        this.offerTier = offerTier;
        this.autoFrozen = autoFrozen;
    }

    public boolean isEligible() { return eligible; }
    public String getSummaryReason() { return summaryReason; }
    public List<String> getFailedReasons() { return failedReasons; }
    public String getOfferTier() { return offerTier; }
    public boolean isAutoFrozen() { return autoFrozen; }
}
