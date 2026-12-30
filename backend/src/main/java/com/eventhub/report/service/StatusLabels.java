package com.eventhub.report.service;

import com.eventhub.registration.entity.RegistrationStatus;

/** Nhãn tiếng Việt của trạng thái, dùng trong file Excel. */
public final class StatusLabels {

    private StatusLabels() {
    }

    public static String of(RegistrationStatus status) {
        return switch (status) {
            case WAITLISTED -> "Danh sách chờ";
            case PENDING_PAYMENT -> "Chờ thanh toán";
            case CONFIRMED -> "Hợp lệ";
            case CHECKED_IN -> "Đã check-in";
            case NO_SHOW -> "Vắng mặt";
            case CANCELLED -> "Đã hủy";
            case EXPIRED -> "Hết hạn";
            case REFUND_PENDING -> "Chờ hoàn tiền";
            case REFUNDED -> "Đã hoàn tiền";
        };
    }
}
