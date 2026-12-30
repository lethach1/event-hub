package com.eventhub.common.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public final class MoneyUtils {

    private MoneyUtils() {
    }

    /** 150000 → "150.000đ" (NFR-06). */
    public static String format(long amountVnd) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", symbols).format(amountVnd) + "đ";
    }
}
