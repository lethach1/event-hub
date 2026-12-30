package com.eventhub.common.validation;

/** Quy tắc và câu báo lỗi dùng chung, theo bảng kiểm tra dữ liệu SRS mục 13. */
public final class ValidationRules {

    public static final String NAME_MESSAGE = "Họ tên từ 2 đến 100 ký tự";
    public static final String EMAIL_MESSAGE = "Email không đúng định dạng";
    /** Yêu cầu có tên miền đầy đủ (a@b.c), chặt hơn mặc định của {@code @Email}. */
    public static final String EMAIL_REGEX = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
    public static final String PHONE_REGEX = "^0\\d{9}$";
    public static final String PHONE_MESSAGE = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0";
    public static final String PASSWORD_REGEX = "^(?=.*\\p{L})(?=.*\\d).{8,}$";
    public static final String PASSWORD_MESSAGE = "Mật khẩu từ 8 ký tự, có cả chữ và số";
    public static final int PASSWORD_MAX = 72;
    /** BCrypt chỉ dùng 72 byte đầu; dài hơn sẽ bị cắt âm thầm nên chặn từ đầu. */
    public static final String PASSWORD_MAX_MESSAGE = "Mật khẩu tối đa 72 ký tự";
    public static final String PASSWORD_CONFIRM_MESSAGE = "Hai mật khẩu chưa khớp";
    public static final String URL_REGEX = "^https?://[^\\s/$.?#][^\\s]*$";
    public static final String HOURS_HOLD_MESSAGE = "Thời gian giữ chỗ từ 1 đến 168 giờ";
    public static final String HOURS_REMIND_MESSAGE = "Mốc nhắc từ 1 đến 168 giờ";
    public static final String TITLE_MESSAGE = "Tiêu đề từ 5 đến 200 ký tự";
    public static final String CANCEL_REASON_MESSAGE = "Nhập lý do hủy sự kiện";
    public static final String COVER_MESSAGE = "Ảnh bìa là JPG hoặc PNG, dưới 2 MB";

    private ValidationRules() {
    }

    public static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
