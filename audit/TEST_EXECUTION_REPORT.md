# Báo cáo thực thi kiểm thử

Ngày 23/12/2026, chạy lại unit, integration, E2E ngày 29/12/2026 sau khi sửa B-39, B-40 và B-41, Windows 11, JDK 21, MySQL 8.4 (instance riêng cổng 3316, không dùng dữ liệu có sẵn), Microsoft Edge.

| Loại | Lệnh | Kết quả |
| --- | --- | --- |
| Build backend | `mvn verify` | Thành công |
| Build frontend | `npm run build` | Thành công |
| Lint | `npm run lint` | 0 lỗi, 1 cảnh báo có từ bản gốc (fast refresh ở `AuthContext`) |
| Unit backend | `mvn verify` | 16/16 |
| Unit frontend | `npm test` | 35/35 |
| Integration/API | `mvn verify` | 58/58 trên MySQL thật (30/12/2026) |
| E2E | `npm run e2e` | 18/18 (15 kịch bản và 3 bước đăng nhập) trên bản build |
| Bảo mật | IT phân quyền, `npm audit` | 8 IT đạt; 0 lỗ hổng thư viện frontend |
| Hiệu năng | Script tạm: 50 luồng, 20 giây, 8 API | 0 lỗi; p95 cao nhất 433 ms, chậm nhất 772 ms |
| Migration | Schema gốc + dữ liệu → chạy script → so với schema mới | Cấu trúc giống hệt, không mất dòng (cả hai script) |
| Hồi quy | Chạy lại probe của bản gốc | Các điểm sai đã đúng, xem BUG_FIX_LOG |

Bản gốc: 6 unit test backend, không có integration, frontend không có test.

## Lỗi trong quá trình chạy

| Lần chạy | Kết quả | Nguyên nhân và xử lý |
| --- | --- | --- |
| IT `SecurityIT` | 1 lỗi | Test tìm `token=` trong khi SRS SC-07 quy định `/dat-lai-mat-khau/{token}`. Sửa test theo SRS |
| IT `CashierIT` | 1 lỗi | Test chờ EM-04, SRS quy định email thu tiền là EM-03. Sửa test theo SRS |
| `CheckInRuleEngineTest` | 10 lỗi | Dữ liệu mẫu có vé không thuộc ai, điều DB không cho phép. Bổ sung người dùng, giữ nguyên kỳ vọng |
| E2E lần đầu | 1 lỗi | Lộ lỗi CSS thật ở mã QR, đã sửa code |
| E2E, 3 lần | Hết giờ | Máy quá tải do nhiều trình duyệt và đăng nhập lặp lại. Đổi sang dùng chung phiên, 2 luồng. Không nới thời gian chờ |
| E2E cổng 5175 | 8 lỗi | Backend chạy thử chưa cho phép cổng này (CORS). Lỗi cấu hình chạy thử |
| IT `EventAdminIT` (29/12) | 1 lỗi | Test mới kỳ vọng mã 400, hệ thống trả 409 `REGISTRATION_INVALID_STATE` đúng thiết kế. Sửa kỳ vọng rồi chạy lại riêng lớp này: 13/13; 41 ca còn lại đạt ở lượt chạy trước, code chính không đổi |

## BLOCKED và NOT TESTED

| Hạng mục | Trạng thái | Lý do | Cần gì |
| --- | --- | --- | --- |
| Chạy bằng Docker Compose | BLOCKED | Docker daemon không chạy. Chỉ kiểm được cú pháp bằng `docker compose config` | Bật Docker, chạy `docker compose up --build` |
| Gửi email thật | BLOCKED | Không có tài khoản SMTP | SMTP thử nghiệm |
| Quét QR bằng camera | NOT TESTED | Cần điện thoại và HTTPS | Bản staging |
| Safari, Firefox | NOT TESTED | Chỉ chạy Edge | |
| In phiếu | NOT TESTED | Không có máy in | |
| Tải trên hạ tầng thật | NOT TESTED | Mới đo cục bộ, dữ liệu nhỏ | Staging có dữ liệu lớn |
| Quét lỗ hổng thư viện Java | NOT TESTED | Repo chưa cài công cụ quét | OWASP Dependency-Check trong CI |

## Nghiệm thu ngày 29/12/2026

Chạy tự động bằng script trên hệ thống chạy thật (trình duyệt Edge, MySQL thật), không thay cho nghiệm thu của người dùng. Phần chờ thời gian được rút ngắn bằng cách lùi giờ sự kiện trong database thử nghiệm.

| Kịch bản | Kết quả |
| --- | --- |
| Sau sự kiện: ghi vắng mặt, gửi đánh giá, báo cáo, Excel, dashboard | Đạt |
| Hủy sự kiện khi đã check-in; sự kiện ẩn tự kết thúc và không lộ công khai; nhân bản, xóa nháp | Đạt |
| Danh mục, tài khoản nội bộ, khóa tài khoản | Đạt, giữ lại thành `e2e/admin.spec.ts` |
| Quên mật khẩu (link lấy từ log), ghi chú điều chỉnh, bản in phiếu | Đạt |
| Bản demo công khai qua Cloudflare Tunnel | E2E 17/17; đăng nhập từ origin lạ bị chặn 403; API quản trị không có token trả 401 |

Lượt đầu có 3 ca hỏng do dữ liệu và cách chọn nút của kịch bản, đã sửa kịch bản. Lỗi thật tìm được: B-42.

| Cài từ bản clone sạch bằng `demo-tunnel.ps1`, MySQL có mật khẩu root | Đạt: tự build, E2E 18/18 qua link công khai |
| Dừng script bằng Ctrl+C | Đạt: backend, giao diện và tunnel đều tắt |
| Các bước macOS/Linux trong README, chạy bằng bash trên Windows | Đạt; chưa chạy trên máy macOS hoặc Linux |
| Quét QR bằng camera: trình duyệt dùng video quay đúng mã trên vé (`e2e/camera.spec.ts`) | Đạt, không báo trùng khi vé còn trong khung |
| 12 loại email qua máy chủ SMTP cục bộ có STARTTLS và đăng nhập | Đạt: nội dung, link công khai, ảnh QR đính kèm |
| Máy chủ SMTP ngừng rồi chạy lại | Đăng ký không bị ảnh hưởng; email nhắc lịch gửi lại được; các email khác ghi FAILED và không gửi lại |

Lượt đầu qua link công khai có 2 ca hỏng vì kiểm thử ghi cứng `localhost`; đã đổi sang so với địa chỉ đang kiểm. Một lượt khác hỏng 1 ca do chạy hai bộ E2E cùng lúc, dùng chung file phiên đăng nhập; chạy riêng thì đạt.

## Giới hạn đã biết

Nếu giao dịch lập phiếu đầu tiên của ngày bị hủy giữa chừng đúng lúc nhiều người cùng lập phiếu, MySQL có thể báo deadlock. Khi đó thu ngân nhận thông báo "vui lòng tải lại và thử lại" (HTTP 409); không có phiếu nào bị ghi sai. Hiện tượng xuất hiện khi probe cố ý xóa bộ đếm lúc đã có phiếu.

## Kiểm thử lại từ bản clone sạch, ngày 30/12/2026

Làm theo README từ bước tải code trên Windows. Chạy tự động bằng script, không thay cho nghiệm thu của người dùng.

| Hạng mục | Kết quả |
| --- | --- |
| Các bước chạy local trong README | Đạt; 4 địa chỉ trong README đều mở được |
| Phối hợp 4 vai trò qua API, đối chiếu tiền giữa sổ thu chi, báo cáo và database | 72/72 |
| Phân quyền (290 tổ hợp), ca biên, tệp tải lên, đồng thời, tính nhất quán dữ liệu | 37/37 sau khi sửa B-43 |
| Trình diễn 4 cửa sổ trình duyệt | 19/19 |
| E2E | 18/18 trong 3 lượt liên tiếp |
| Backend, frontend | 16 unit và 58 integration; 35 unit; lint 0 lỗi |

Các lượt hỏng trước đó:

| Lượt | Nguyên nhân và xử lý |
| --- | --- |
| E2E 16/18 | Hai kịch bản tạo trùng email khách; kịch bản 390px chờ `networkidle` quá lâu khi máy tải nặng. Đã sửa kịch bản, chưa chứng minh được nguyên nhân chính xác của ca thứ hai |
| E2E 17/18 | Database có hơn 20 vé chờ hoàn nên vé mới không ở trang 1. Kịch bản đã đổi sang tìm theo mã |
| Hủy sự kiện khi đang quét vé, thu tiền | Lỗi thật của hệ thống, đã sửa: B-43 |

Docker vẫn BLOCKED: máy kiểm thử chưa cài WSL.

## Đổi đường dẫn và làm theo README, ngày 30/12/2026

Chạy trên bản clone sạch, MySQL 8.4 trống ở cổng riêng, gõ đúng lệnh Windows trong README.

| Nội dung | Kết quả |
| --- | --- |
| README phần 3, 4: tạo database, chạy backend bằng `mvnw`, chạy giao diện | Chạy được, có 6 sự kiện mẫu |
| README phần 6: `demo-tunnel.ps1 -ResetData` trên bản clone chưa build | Tự build và chạy được |
| Backend `mvnw verify` | 16 unit, 58 integration, đạt |
| Frontend lint, unit, build | Đạt (35 unit, 1 cảnh báo lint có từ trước) |
| Playwright với đường dẫn mới | 18/18 |
| Tên miền khai báo bằng `VITE_ALLOWED_HOST` | Được nhận; tên miền lạ bị chặn 403 |

Chưa kiểm: các bước cài phần mềm từ đầu, macOS/Linux, Docker, và tên miền riêng trên Cloudflare (chưa có tên miền).
