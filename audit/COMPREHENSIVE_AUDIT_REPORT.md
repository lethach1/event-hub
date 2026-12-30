# Báo cáo audit tổng hợp EventHub

**Kết luận:** các lỗi nghiêm trọng tìm thấy đã được sửa và kiểm chứng trên máy cục bộ. Hệ thống sẵn sàng cho UAT, **chưa sẵn sàng cho production**: chưa chạy Docker, chưa gửi thử qua nhà cung cấp email cụ thể, chưa có sao lưu và chưa thử camera trên điện thoại thật.

## Phạm vi

Toàn bộ backend (Spring Boot, 206 file Java), frontend (React), SQL, Docker Compose trên nhánh `main` (`d62f41e`), đối chiếu BRD và SRS. Không xem nhánh `deploy` (`a02ebee`).

## Mức đáp ứng yêu cầu

| Nhóm | Tổng | PASS | PARTIAL | FAIL | NOT IMPLEMENTED | NOT TESTED | BLOCKED |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Chức năng (FR) | 30 | 29 | 1 | 0 | 0 | 0 | 0 |
| Quy tắc nghiệp vụ (BR) | 20 | 20 | 0 | 0 | 0 | 0 | 0 |
| Phi chức năng (NFR) | 10 | 7 | 3 | 0 | 0 | 0 | 0 |
| Công nghệ (BRD §12) | 1 | 0 | 0 | 0 | 0 | 0 | 1 |
| **Tổng** | **61** | **56** | **4** | **0** | **0** | **0** | **1** |

Chi tiết: [REQUIREMENT_TRACEABILITY_MATRIX.md](REQUIREMENT_TRACEABILITY_MATRIX.md).

## Tổng hợp lỗi

| Mức | Đã sửa | Còn lại |
| --- | --- | --- |
| Critical | 2 | 0 |
| High | 10 | 0 |
| Medium | 23 | 0 |
| Low | 7 | 0 |

Đếm theo dòng trong [BUG_FIX_LOG.md](BUG_FIX_LOG.md); một dòng có thể gộp vài lỗi cùng loại. "Còn lại" không gồm các điểm chờ BA quyết định và rủi ro dưới đây.

## Đánh giá theo mảng

| Mảng | Bản gốc | Hiện tại |
| --- | --- | --- |
| Nghiệp vụ | Đủ khung, sai ở nhiều nhánh phụ | Đúng SRS ở các luồng đã test |
| Đồng thời | Bán vượt chỗ | Có test cho đăng ký, thu tiền, check-in, mã phiếu |
| Bảo mật | Khóa JWT trong mã nguồn; token của tài khoản khóa vẫn dùng được | Đã sửa; chưa giới hạn đăng nhập sai |
| Dữ liệu | Seed ghi giờ Việt Nam vào cột hiểu là UTC | Seed đã sửa; dữ liệu cũ không tự sửa |
| Kiểm thử | 6 unit test | 124 test tự động |

## Rủi ro còn lại

| Rủi ro | Mức | Xử lý | Người phụ trách |
| --- | --- | --- | --- |
| Khóa JWT cũ còn trong lịch sử Git | Cao nếu đã deploy bản cũ | Đặt `APP_JWT_SECRET` mới ở mọi môi trường | DevOps |
| Dò mật khẩu không giới hạn | Trung bình | E-01 | Chủ dự án |
| Nâng cấp DB cũ: sự kiện ẩn đã qua giờ sẽ kết thúc hàng loạt, khách vắng có thể bị trừ điểm | Trung bình | Chạy câu SELECT trong script migration để rà trước | Admin, Dev lead |
| Nhánh `deploy` có thể xung đột khi gộp | Trung bình | Dev so sánh trước khi merge | Dev lead |
| Thay đổi lớn (275 file), khó review một lần | Trung bình | Review theo từng commit | Dev lead |
