package me.gordi.losperrisextras.module.usagelimits;

/** Contador en memoria / JSON de una acción. */
final class UsageRecord {

    int used;
    String periodKey;
    long lastUseMs;

    UsageRecord() {
        this(0, "", 0L);
    }

    UsageRecord(int used, String periodKey, long lastUseMs) {
        this.used = used;
        this.periodKey = periodKey == null ? "" : periodKey;
        this.lastUseMs = lastUseMs;
    }

    UsageRecord copy() {
        return new UsageRecord(used, periodKey, lastUseMs);
    }
}
