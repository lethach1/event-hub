package com.eventhub.common.msg;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum MsgCode {

    MSG_01("MSG-01", "Bạn không có quyền thực hiện thao tác này", HttpStatus.FORBIDDEN),
    MSG_02("MSG-02", "Email hoặc mật khẩu không đúng", HttpStatus.UNAUTHORIZED),
    MSG_03("MSG-03", "Email đã được sử dụng", HttpStatus.CONFLICT),
    MSG_04("MSG-04", "Tài khoản đã bị vô hiệu hóa", HttpStatus.FORBIDDEN),
    MSG_05("MSG-05", "Token không hợp lệ hoặc đã hết hạn", HttpStatus.BAD_REQUEST),
    MSG_06("MSG-06", "Không tìm thấy dữ liệu phù hợp", HttpStatus.NOT_FOUND),
    MSG_07("MSG-07", "Sự kiện không tồn tại hoặc không khả dụng", HttpStatus.NOT_FOUND),
    MSG_08("MSG-08", "Bạn đã đăng ký sự kiện này rồi", HttpStatus.CONFLICT),
    MSG_09("MSG-09", "Cửa sổ đăng ký đã đóng hoặc chưa mở", HttpStatus.BAD_REQUEST),
    MSG_10("MSG-10", "Sự kiện đã hết chỗ và không bật danh sách chờ", HttpStatus.CONFLICT),
    MSG_11("MSG-11", "Bạn đang bị khóa đăng ký sự kiện miễn phí", HttpStatus.FORBIDDEN),
    MSG_12("MSG-12", "Không thể hủy đăng ký ở trạng thái hiện tại", HttpStatus.CONFLICT),
    MSG_13("MSG-13", "Đã quá thời hạn tự hủy đăng ký", HttpStatus.BAD_REQUEST),
    MSG_14("MSG-14", "Sự kiện không cho phép tự hủy", HttpStatus.BAD_REQUEST),
    MSG_15("MSG-15", "Đăng ký không tồn tại", HttpStatus.NOT_FOUND),
    MSG_16("MSG-16", "Chỉ đánh giá được khi đã check-in và sự kiện cho phép", HttpStatus.BAD_REQUEST),
    MSG_17("MSG-17", "Bạn đã gửi đánh giá cho lượt đăng ký này", HttpStatus.CONFLICT),
    MSG_18("MSG-18", "Mã đăng ký không hợp lệ", HttpStatus.NOT_FOUND),
    MSG_19("MSG-19", "Đăng ký không ở trạng thái chờ thanh toán", HttpStatus.CONFLICT),
    MSG_20("MSG-20", "Đăng ký đã có phiếu thu", HttpStatus.CONFLICT),
    MSG_21("MSG-21", "Đăng ký đã hết hạn giữ chỗ", HttpStatus.CONFLICT),
    MSG_22("MSG-22", "Số tiền phạt không hợp lệ", HttpStatus.BAD_REQUEST),
    MSG_23("MSG-23", "Đăng ký không ở trạng thái chờ hoàn tiền", HttpStatus.CONFLICT),
    MSG_24("MSG-24", "Phiếu thu/chi không tồn tại", HttpStatus.NOT_FOUND),
    MSG_25("MSG-25", "Không thể sửa số tiền phiếu đã lập", HttpStatus.BAD_REQUEST),
    MSG_26("MSG-26", "Trạng thái sự kiện không cho phép thao tác này", HttpStatus.CONFLICT),
    MSG_27("MSG-27", "Không thể xóa sự kiện đã có đăng ký", HttpStatus.CONFLICT),
    MSG_28("MSG-28", "Thiếu thông tin bắt buộc để đăng sự kiện", HttpStatus.BAD_REQUEST),
    MSG_29("MSG-29", "Không thể giảm sức chứa dưới số chỗ đang dùng", HttpStatus.BAD_REQUEST),
    MSG_30("MSG-30", "Check-in thành công", HttpStatus.OK),
    MSG_31("MSG-31", "Vé đã được check-in trước đó", HttpStatus.CONFLICT),
    MSG_32("MSG-32", "Vé không thuộc sự kiện này", HttpStatus.BAD_REQUEST),
    MSG_33("MSG-33", "Vé chưa thanh toán / chưa xác nhận", HttpStatus.BAD_REQUEST),
    MSG_34("MSG-34", "Ngoài cửa sổ check-in", HttpStatus.BAD_REQUEST),
    MSG_35("MSG-35", "Vé đã hủy hoặc hết hạn", HttpStatus.BAD_REQUEST),
    MSG_36("MSG-36", "QR không hợp lệ", HttpStatus.BAD_REQUEST),
    MSG_37("MSG-37", "Sự kiện không ở trạng thái cho phép check-in", HttpStatus.BAD_REQUEST),
    MSG_38("MSG-38", "Mật khẩu hiện tại không đúng", HttpStatus.BAD_REQUEST),
    MSG_39("MSG-39", "Link đặt lại mật khẩu đã được sử dụng", HttpStatus.BAD_REQUEST),
    MSG_40("MSG-40", "Người dùng không tồn tại", HttpStatus.NOT_FOUND),
    MSG_41("MSG-41", "Danh mục không tồn tại", HttpStatus.NOT_FOUND),
    MSG_42("MSG-42", "Không thể xóa danh mục đang được sự kiện sử dụng — hãy ẩn thay vì xóa", HttpStatus.CONFLICT);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;
}
