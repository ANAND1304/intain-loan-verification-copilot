package com.intain.loanverify.service.validation;

import java.util.Set;

public final class ValidationConstants {

    private ValidationConstants() {}

    public static final Set<String> VALID_PAYMENT_STATUSES = Set.of(
            "CURRENT", "DELINQUENT", "DEFAULT", "PAID_OFF", "CLOSED", "LATE",
            "IN_GRACE_PERIOD", "CHARGED_OFF"
    );

    public static final Set<String> CLOSED_STATUSES = Set.of("PAID_OFF", "CLOSED");

    public static final Set<String> VALID_STATE_CODES = Set.of(
            "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "FL", "GA", "HI", "ID", "IL", "IN",
            "IA", "KS", "KY", "LA", "ME", "MD", "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV",
            "NH", "NJ", "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI", "SC", "SD", "TN",
            "TX", "UT", "VT", "VA", "WA", "WV", "WI", "WY", "DC", "AS", "GU", "MP", "PR", "VI"
    );

    public static final int STALE_RECORD_THRESHOLD_DAYS = 180;
    public static final double MIN_SANE_INTEREST_RATE = 0.0;
    public static final double MAX_SANE_INTEREST_RATE = 36.0;
}
