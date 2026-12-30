# Ghi chú thay đổi so với `main`

So với `main` tại `d62f41e`. Đây là bản tóm tắt để review; chi tiết từng lỗi ở [BUG_FIX_LOG](../audit/BUG_FIX_LOG.md).

Mục tiêu: đối chiếu code với BRD/SRS, sửa chỗ sai hoặc thiếu, thêm kiểm thử. Công nghệ giữ nguyên Spring Boot + React + MySQL.

## Cần biết trước khi merge

1. **Đặt `APP_JWT_SECRET`** (tối thiểu 32 byte). Khóa cũ nằm trong code nên coi như đã lộ. Để trống thì mỗi lần khởi động lại, mọi người phải đăng nhập lại.
2. **Database đang có dữ liệu:** sao lưu, rồi chạy một lần, theo thứ tự, trước khi khởi động bản mới:
   - `docs/sql/migrations/2026-12-audit-review.sql`
   - `docs/sql/migrations/2026-12-hidden-event-completion.sql`

   Sau đó, sự kiện đang ẩn đã quá giờ sẽ tự kết thúc, vé chưa check-in thành Vắng mặt và khách có thể bị trừ điểm uy tín. Script thứ hai có sẵn câu `SELECT` để xem trước.
3. **API có thay đổi không tương thích:** mã thông báo theo SRS §13, định dạng lỗi nhập liệu, `PUT /me/password` trả token mới. Xem bảng trong [HANDOVER_REPORT](../audit/HANDOVER_REPORT.md#thay-đổi-api).
4. **Đường dẫn trang đổi sang tiếng Anh** (`/thu-ngan` thành `/cashier`, `/quan-tri` thành `/admin`…), khác SRS mục 10. Đường dẫn cũ, kể cả link trong email đã gửi, sẽ báo không tìm thấy trang. Danh sách mới ở [README](../README.md#đường-dẫn-các-trang).
5. **Nhánh `deploy` xung đột ở 5 file:** `.env.example`, `README.md`, `docs/USERFLOW.md`, `LocalStorageService.java`, `AdminEventFormPage.tsx`. PR này chưa gộp phần Backblaze B2 của nhánh đó.

## Đã sửa gì

| Mảng | Trước | Bây giờ |
| --- | --- | --- |
| Giữ chỗ | Nhiều người đăng ký cùng lúc thì bán vượt sức chứa | Không vượt sức chứa |
| Bảo mật | Khóa JWT trong code; tài khoản bị khóa vẫn dùng tiếp được; tạo được tài khoản Admin qua API | Khóa đọc từ biến môi trường; khóa tài khoản có hiệu lực ngay; chỉ tạo được Thu ngân và Check-in |
| Danh sách chờ | Khách hủy vé đã trả tiền nhưng người chờ không được lên | Người chờ được chuyển lên ngay |
| Check-in | Nhập mã vé bằng tay không được; camera đọc lại vé vừa quét và báo trùng | Cả hai cách đều dùng được, không báo trùng |
| Thu, hoàn tiền | Hai phiếu đầu ngày lập cùng lúc bị lỗi | Mã phiếu không trùng, không lỗi |
| Email | Hủy sự kiện, đổi lịch không gửi email | Đủ 12 loại theo SRS, có ghi nhật ký gửi; email nhắc lịch lỗi thì gửi lại |
| Form sự kiện | Lỗi ở tab đang đóng không được báo | Một trang, báo lỗi ngay tại ô |
| Giao diện | Đăng nhập xong mất trang đang xem, mất mạng thì màn hình treo, một số nhãn khó đọc | Đã sửa |

## Quyết định mới, cần BA cập nhật tài liệu

- **Admin hủy sự kiện khi khách đã check-in:** vé có phí được hoàn đủ, vé miễn phí chuyển sang Đã hủy, cả hai nhận email.
- **Sự kiện bị ẩn:** vẫn tự kết thúc đúng giờ nhưng không hiện công khai.
- **Đường dẫn trang dùng tiếng Anh:** cần sửa SRS mục 10 và dòng "đường dẫn tiếng Việt không dấu" trong AGENTS.md.

Các câu hỏi chưa chốt (Q-03 đến Q-11) nằm trong [HANDOVER_REPORT](../audit/HANDOVER_REPORT.md#cần-ba-xác-nhận).

## Thêm mới

- Kiểm thử tự động: backend 16 unit và 58 integration, frontend 35 unit, 15 kịch bản trên trình duyệt.
- [README](../README.md) viết lại thành hướng dẫn cài đặt, sử dụng và deploy từ đầu.
- `scripts/demo-tunnel.ps1`: đưa bản demo lên web bằng một lệnh, dùng được tên miền riêng (`-Hostname`).
- Maven Wrapper (`backend/mvnw`): không cần cài Maven.
- `docs/sql/demo.sql`: dữ liệu demo có ngày tính theo lúc chạy.
- `audit/`: báo cáo kiểm tra, truy vết 61 yêu cầu (56 đạt, 4 đạt một phần, 1 bị chặn), kết quả kiểm thử, bàn giao.

## Chưa kiểm

- Quét QR trên điện thoại thật; mới kiểm bằng camera giả lập.
- Gửi email qua nhà cung cấp cụ thể; mới kiểm với máy chủ SMTP cục bộ.
- Chạy bằng Docker; cơ chế sao lưu chưa có.

## Gợi ý thứ tự review

1. `backend/src/main/resources/application.yml`, `docs/sql/schema.sql` và hai file migration.
2. `registration/`, `scheduler/`, `event/` trong backend: giữ chỗ, danh sách chờ, hủy và hoàn tiền.
3. `security/`, `auth/`, `user/`.
4. `frontend/src/pages/`.
