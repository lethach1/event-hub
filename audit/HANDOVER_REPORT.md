# Bàn giao

## Trạng thái

- Nhánh tạo từ `main` (`d62f41e`), gửi review bằng PR vào `main`. Tóm tắt: [GHI-CHU-THAY-DOI](../docs/GHI-CHU-THAY-DOI.md).
- Chạy cục bộ: xem [README](../README.md). Tài khoản demo giữ nguyên.

## Cần làm khi nhận bàn giao

1. Đặt `APP_JWT_SECRET` (tối thiểu 32 byte) ở mọi môi trường. Để trống thì khởi động lại là mọi người phải đăng nhập lại.
2. Database đã có dữ liệu: sao lưu, rồi chạy **một lần** `docs/sql/migrations/2026-12-audit-review.sql`, rồi `2026-12-hidden-event-completion.sql` trước khi khởi động bản mới. Database mới thì dùng `schema.sql`, không cần chạy. **Lưu ý:** sau nâng cấp, sự kiện đang ẩn đã qua giờ kết thúc sẽ tự đóng, vé chưa check-in thành Vắng mặt và có thể bị trừ điểm uy tín. Script thứ hai có sẵn câu SELECT để rà trước.
3. Sự kiện demo từ seed cũ hiển thị lệch +7 giờ. Script không tự sửa vì không phân biệt được với dữ liệu đã nhập lại.
4. Bản công khai phải bật profile `mail`. Ở profile mặc định, email chỉ ghi ra log, kể cả link đặt lại mật khẩu.
5. Windows báo `Unable to establish loopback connection`: xem README.

## Thay đổi API

| API | Thay đổi |
| --- | --- |
| Mã thông báo | Theo đúng SRS §13; client cũ dựa vào mã cũ phải cập nhật |
| Lỗi nhập liệu | `code = VALIDATION`, `data.errors[] = {field, message}` |
| `PUT /me/password` | Trả token mới, vì token cũ bị thu hồi |
| `POST /admin/users` | Không nhận vai trò ADMIN, ATTENDEE |
| Check-in thất bại | `data` có thêm tên khách và mã vé |
| Số thập phân ở trường số nguyên | Trả 400 thay vì tự cắt |
| Mới | `/events/{id}/reviews`, `/settings/organization`, `/admin/events/{id}/cancel-summary`, `/admin/events/{id}/registrations[/counts\|/export]`, `/cashier/registrations/{code}`, `/ledger/summary`, `/ledger/events` |

Database: `events.start_at`, `end_at` cho phép trống ở bản nháp (kèm ràng buộc CHECK); nhãn `email_logs.reminder_mark` đổi định dạng; thêm cột `events.unlisted`. API chi tiết vé có thêm `eventPageVisible`.

## Cần BA xác nhận

Hành vi hiện tại được giữ theo cách đọc sát tài liệu nhất. Không có điểm nào được coi là đã chốt.

| Mã | Vấn đề | Tài liệu | Hiện tại |
| --- | --- | --- | --- |
| Q-03 | Công nghệ | BRD §12 ghi Python + Django; repo là Spring Boot + React | Giữ theo repo |
| Q-04 | Thông báo khi quét vé Waitlisted hoặc NoShow; lượt Waitlisted khi sự kiện kết thúc | SRS không quy định | Từ chối; lượt chờ nằm ở tab "Đang hiệu lực" |
| Q-05 | Tiền phạt khi khách tự hủy trước rồi Admin mới hủy sự kiện | UC-14 và BR-13 diễn đạt khác nhau | Khóa 0đ |
| Q-06 | Link sự kiện online có công khai trước khi có vé không? | Không nêu | Công khai |
| Q-07 | Vắng thêm khi đang bị khóa có gia hạn không? | BR-16 không nêu | Có: tính lại 30 ngày từ hôm vắng gần nhất |
| Q-08 | Đăng sự kiện có giờ bắt đầu đã qua; sự kiện đã kết thúc còn hiện trong danh sách | Không nêu | Cho phép; xếp cuối danh sách |
| Q-09 | Rời danh sách chờ có bị hạn tự hủy không? | UC-10.2 và UC-09 khác nhau | Không bị |
| Q-10 | Mã giao dịch chuyển khoản có bắt buộc không? | UC-14.6 và §12 khác nhau | Không bắt buộc |
| Q-11 | Định dạng mã đăng ký và tài khoản demo | AGENTS.md khác repo | Giữ theo repo |

### Đã quyết định

| Ngày | Nội dung | Người quyết định |
| --- | --- | --- |
| 29/12/2026 | Q-01: Admin hủy sự kiện thì vé có phí đã check-in được hoàn đủ, vé miễn phí đã check-in chuyển Đã hủy; cả hai nhận EM-08 | Người yêu cầu audit. BA cần cập nhật BR-13 (nêu rõ lượt CheckedIn có phí) và BRD §8: thêm CheckedIn → RefundPending, CheckedIn → Cancelled |
| 29/12/2026 | Q-02: sự kiện ẩn tự kết thúc đúng giờ, vé chưa check-in thành Vắng mặt, sự kiện vẫn không hiện công khai | Người yêu cầu audit giao chọn phương án; đã làm theo đề xuất. BA cần thêm Hidden → Completed vào BRD §8 |
| 30/12/2026 | Đường dẫn các trang đổi sang tiếng Anh, không giữ chuyển hướng từ đường dẫn cũ | Người yêu cầu audit. BA cần cập nhật SRS mục 10 và AGENTS.md |

## Việc tiếp theo

| Việc | Người phụ trách |
| --- | --- |
| Cập nhật BR-13 và BRD §8 theo các quyết định trên; trả lời Q-03 đến Q-11 | BA |
| Review nhánh, so với `deploy`, quyết định push và merge | Dev lead |
| Chạy Docker, SMTP, HTTPS trên staging | DevOps |
| UAT, camera trên iOS và Android | QA |
