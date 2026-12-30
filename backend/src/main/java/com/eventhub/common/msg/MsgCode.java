package com.eventhub.common.msg;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * Danh mục thông báo.
 * <p>
 * Nhóm {@code MSG-xx}: mã và nội dung lấy đúng theo SRS mục 13, không tự thêm số mới vào dải này.
 * Nhóm còn lại: lỗi kỹ thuật / nghiệp vụ mà SRS không đặt mã, dùng tên mô tả để không đụng dải MSG.
 * Nội dung có {@code %s} được điền tham số khi ném {@link com.eventhub.common.exception.BusinessException}.
 */
@Getter
@RequiredArgsConstructor
public enum MsgCode {

    MSG_01("MSG-01", "Bạn không có quyền truy cập trang này", HttpStatus.FORBIDDEN),
    MSG_02("MSG-02", "Email này đã được đăng ký", HttpStatus.CONFLICT),
    MSG_03("MSG-03", "Email hoặc mật khẩu không đúng", HttpStatus.UNAUTHORIZED),
    MSG_04("MSG-04", "Tài khoản đã bị khóa, liên hệ ban tổ chức", HttpStatus.FORBIDDEN),
    MSG_05("MSG-05", "Nếu email tồn tại, hướng dẫn đặt lại mật khẩu đã được gửi", HttpStatus.OK),
    MSG_06("MSG-06", "Không tìm thấy sự kiện nào phù hợp", HttpStatus.OK),
    MSG_07("MSG-07", "Đã lưu", HttpStatus.OK),
    MSG_08("MSG-08", "Bạn đã đăng ký sự kiện này rồi", HttpStatus.CONFLICT),
    MSG_09("MSG-09", "Sự kiện đã đóng đăng ký", HttpStatus.BAD_REQUEST),
    MSG_10("MSG-10", "Sự kiện đã đủ chỗ", HttpStatus.CONFLICT),
    MSG_11("MSG-11", "Tài khoản tạm khóa đăng ký sự kiện miễn phí đến ngày %s", HttpStatus.FORBIDDEN),
    MSG_12("MSG-12", "Đã quá hạn tự hủy, liên hệ ban tổ chức", HttpStatus.BAD_REQUEST),
    MSG_13("MSG-13", "Đăng ký thành công, vé đã gửi về email", HttpStatus.OK),
    MSG_14("MSG-14", "Đăng ký thành công, vui lòng thanh toán trước %s", HttpStatus.OK),
    MSG_15("MSG-15", "Bạn đang ở vị trí %s trong danh sách chờ", HttpStatus.OK),
    MSG_20("MSG-20", "Lượt đăng ký đã hết hạn giữ chỗ, không thể thu tiền", HttpStatus.CONFLICT),
    MSG_21("MSG-21", "Lượt đăng ký này đã có phiếu thu", HttpStatus.CONFLICT),
    MSG_22("MSG-22", "Tiền phạt phải từ 0đ đến số tiền đã thu", HttpStatus.BAD_REQUEST),
    MSG_23("MSG-23", "Đã lập phiếu thu %s", HttpStatus.OK),
    MSG_24("MSG-24", "Đã lập phiếu chi %s", HttpStatus.OK),
    MSG_30("MSG-30", "Mã vé không hợp lệ", HttpStatus.BAD_REQUEST),
    MSG_31("MSG-31", "Vé này thuộc sự kiện khác: %s", HttpStatus.BAD_REQUEST),
    MSG_32("MSG-32", "Chưa đến giờ check-in, mở lúc %s", HttpStatus.BAD_REQUEST),
    MSG_33("MSG-33", "Sự kiện đã kết thúc", HttpStatus.BAD_REQUEST),
    MSG_34("MSG-34", "Vé chưa thanh toán, mời liên hệ thu ngân", HttpStatus.BAD_REQUEST),
    MSG_35("MSG-35", "Vé đã hủy", HttpStatus.BAD_REQUEST),
    MSG_36("MSG-36", "Vé đã check-in lúc %s", HttpStatus.CONFLICT),
    MSG_37("MSG-37", "Check-in thành công", HttpStatus.OK),
    MSG_40("MSG-40", "Không xóa được sự kiện đã có người đăng ký, hãy hủy sự kiện", HttpStatus.CONFLICT),
    MSG_41("MSG-41", "Đã hủy sự kiện, %s vé chuyển sang chờ hoàn tiền", HttpStatus.OK),
    MSG_42("MSG-42", "Danh mục đang được sự kiện sử dụng, không xóa được", HttpStatus.CONFLICT),

    // ---- Ngoài danh sách SRS mục 13 ----
    UNAUTHENTICATED("UNAUTHENTICATED", "Phiên đăng nhập không hợp lệ hoặc đã hết hạn, vui lòng đăng nhập lại",
            HttpStatus.UNAUTHORIZED),
    BAD_REQUEST("BAD_REQUEST", "Yêu cầu không đúng định dạng", HttpStatus.BAD_REQUEST),
    NOT_FOUND("NOT_FOUND", "Không tìm thấy dữ liệu yêu cầu", HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED("METHOD_NOT_ALLOWED", "Phương thức không được hỗ trợ", HttpStatus.METHOD_NOT_ALLOWED),
    UNSUPPORTED_MEDIA_TYPE("UNSUPPORTED_MEDIA_TYPE", "Kiểu nội dung không được hỗ trợ",
            HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    CONFLICT("CONFLICT", "Dữ liệu vừa được thay đổi bởi thao tác khác, vui lòng tải lại và thử lại",
            HttpStatus.CONFLICT),
    INTERNAL("INTERNAL", "Lỗi hệ thống", HttpStatus.INTERNAL_SERVER_ERROR),

    RESET_TOKEN_INVALID("RESET_TOKEN_INVALID", "Link đặt lại mật khẩu không hợp lệ, đã hết hạn hoặc đã được dùng",
            HttpStatus.BAD_REQUEST),
    USER_NOT_FOUND("USER_NOT_FOUND", "Người dùng không tồn tại", HttpStatus.NOT_FOUND),
    CANNOT_LOCK_SELF("CANNOT_LOCK_SELF", "Không thể tự khóa tài khoản của chính mình", HttpStatus.CONFLICT),
    CATEGORY_NOT_FOUND("CATEGORY_NOT_FOUND", "Danh mục không tồn tại", HttpStatus.NOT_FOUND),

    EVENT_NOT_FOUND("EVENT_NOT_FOUND", "Sự kiện không tồn tại hoặc không khả dụng", HttpStatus.NOT_FOUND),
    EVENT_INVALID_STATE("EVENT_INVALID_STATE", "Trạng thái sự kiện không cho phép thao tác này", HttpStatus.CONFLICT),

    REGISTRATION_NOT_FOUND("REGISTRATION_NOT_FOUND", "Lượt đăng ký không tồn tại", HttpStatus.NOT_FOUND),
    REGISTRATION_INVALID_STATE("REGISTRATION_INVALID_STATE", "Trạng thái lượt đăng ký không cho phép thao tác này",
            HttpStatus.CONFLICT),
    NOT_PENDING_PAYMENT("NOT_PENDING_PAYMENT", "Lượt đăng ký không ở trạng thái chờ thanh toán", HttpStatus.CONFLICT),
    NOT_REFUND_PENDING("NOT_REFUND_PENDING", "Lượt đăng ký không ở trạng thái chờ hoàn tiền", HttpStatus.CONFLICT),
    PENALTY_LOCKED("PENALTY_LOCKED", "Sự kiện do ban tổ chức hủy, tiền phạt khóa ở 0đ", HttpStatus.BAD_REQUEST),
    VOUCHER_NOT_FOUND("VOUCHER_NOT_FOUND", "Phiếu không tồn tại", HttpStatus.NOT_FOUND),
    TICKET_NOT_VALID("TICKET_NOT_VALID", "Lượt đăng ký này chưa có vé hợp lệ (%s)", HttpStatus.BAD_REQUEST),

    FEEDBACK_NOT_ALLOWED("FEEDBACK_NOT_ALLOWED",
            "Chỉ đánh giá được khi đã check-in và trong 7 ngày sau khi sự kiện kết thúc", HttpStatus.BAD_REQUEST),
    FEEDBACK_EXISTS("FEEDBACK_EXISTS", "Bạn đã đánh giá lượt đăng ký này", HttpStatus.CONFLICT);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    public String format(Object... args) {
        return args == null || args.length == 0 ? message : String.format(message, args);
    }
}
