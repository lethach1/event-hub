# Báo cáo cải tiến

## Đã thực hiện

| Nhóm | Thay đổi | Lợi ích |
| --- | --- | --- |
| Kiến trúc | Tách quy tắc thành lớp nhỏ: `HoldPolicy`, `SelfCancelPolicy`, `FeedbackPolicy`, `RegistrationWindow`, `EventValidator`, các rule check-in | Mỗi quy tắc BRD nằm ở một chỗ, test được riêng |
| Kiến trúc | Module thông báo có cổng gửi (`EmailGateway`), gửi nền sau khi giao dịch hoàn tất | Email lỗi không làm hỏng nghiệp vụ |
| Bảo mật | Đổi mật khẩu thu hồi phiên khác; lỗi hệ thống không lộ chi tiết | |
| Hiệu năng | Mỗi trang tải mã riêng: gói chính 1.889 kB → 883 kB | Mở trang nhanh hơn. Trang quét QR vẫn nặng 373 kB vì thư viện camera |
| Giao diện | Theo DESIGN.md: màu, phông chữ Việt tự lưu trữ, trạng thái tải/lỗi/rỗng, bộ lọc giữ trên URL | |
| Kiểm thử | Integration test trên MySQL thật chạy song song hai database; vitest; Playwright | Bản gốc chỉ có 6 unit test backend |
| Vận hành | `.env.example`, cấu hình SMTP cho Docker, README có mục kiểm thử và biến môi trường | |

## Đề xuất, chưa làm

Không tự triển khai vì đổi nghiệp vụ, kiến trúc hoặc phạm vi.

| Mã | Đề xuất | Lý do | Ưu tiên | Người quyết định |
| --- | --- | --- | --- | --- |
| E-01 | Giới hạn số lần đăng nhập sai và số lần yêu cầu đặt lại mật khẩu | Hiện có thể dò mật khẩu không giới hạn | Cao, trước khi công khai | Chủ dự án |
| E-02 | Chuyển token sang cookie HttpOnly | Token ở localStorage bị lộ nếu có XSS | Trung bình | Kiến trúc |
| E-03 | Khóa lạc quan (version) khi sửa sự kiện | Hai Admin sửa cùng lúc, người sau ghi đè | Trung bình | Kiến trúc |
| E-04 | CI chạy lint, unit, integration trên mỗi MR | Repo chưa có CI | Cao | Dev lead |
| E-05 | Công cụ quản lý migration (Flyway) | Hiện chạy script tay | Trung bình | Dev lead |
| E-06 | Sao lưu database hằng ngày | NFR-10 | Cao, trước khi vận hành | Vận hành |
