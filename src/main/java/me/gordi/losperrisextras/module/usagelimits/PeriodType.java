package me.gordi.losperrisextras.module.usagelimits;

import java.util.Locale;

enum PeriodType {
    SECONDLY, MINUTELY, HOURLY, DAILY, WEEKLY, MONTHLY;

    static PeriodType parse(String raw, PeriodType def) {
        if (raw == null || raw.isBlank()) return def;
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return def;
        }
    }
}
