package com.eventhub.notification;

/**
 * Email đã dựng xong nội dung, sẵn sàng gửi. Không giữ entity để gửi được ngoài transaction.
 *
 * @param type      mã EM-01…EM-12 (SRS UC-24)
 * @param mark      khóa chống trùng trong email_logs cho cùng loại và lượt đăng ký: ONCE, R1, R2…
 * @param qrPayload nội dung mã QR cần đính kèm, null nếu email không có QR
 */
public record EmailMessage(
        String type,
        String recipient,
        Long registrationId,
        Long eventId,
        String mark,
        String subject,
        String text,
        String html,
        String qrPayload
) {
    public static final String ONCE = "ONCE";
}
