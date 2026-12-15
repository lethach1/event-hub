package com.eventhub.common.util;

public final class MoneyUtils {

    private MoneyUtils() {
    }

    public static boolean isNonNegative(long amountVnd) {
        return amountVnd >= 0;
    }

    public static long refundAmount(long amountReceived, long penaltyAmount) {
        return amountReceived - penaltyAmount;
    }
}
