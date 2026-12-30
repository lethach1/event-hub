# Nhật ký sửa lỗi

So với `main` (`d62f41e`). "Trước" là hành vi quan sát được khi chạy bản gốc, hoặc đọc trực tiếp từ code gốc (ghi rõ "đọc code"). Đường dẫn backend tính từ `backend/src/main/java/com/eventhub/`, frontend từ `frontend/src/`.

## Critical

| Mã | Lỗi | Yêu cầu | Trước | Sửa | Kiểm chứng |
| --- | --- | --- | --- | --- | --- |
| B-01 | Bán vượt sức chứa | BR-03, NFR-04 | Sức chứa 3, 20 người đăng ký cùng lúc: 11, 12, 12 vé được xác nhận. Nguyên nhân: MySQL mặc định `REPEATABLE READ`, sau khi chờ khóa vẫn đếm trên dữ liệu cũ | `application.yml` đặt `READ_COMMITTED`; thống nhất thứ tự khóa sự kiện → lượt | Probe 3 lần: đúng 3 vé. IT `neverOversellsUnderConcurrency` |
| B-02 | Khóa ký JWT nằm trong mã nguồn | NFR-03 | `application.yml:42` và giá trị mặc định của profile `docker` (đọc code). Ai đọc được repo đều tự tạo được token Admin | Đọc từ `APP_JWT_SECRET`; để trống thì sinh ngẫu nhiên và ghi cảnh báo; ngắn hơn 32 byte thì không khởi động | Đã chạy thử: khóa ngắn thì dừng kèm thông báo, khóa đủ dài và để trống thì khởi động được |

## High

| Mã | Lỗi | Yêu cầu | Trước | Sửa | Kiểm chứng |
| --- | --- | --- | --- | --- | --- |
| B-03 | Tài khoản bị khóa vẫn dùng được token cũ | UC-21 | 200 | Kiểm tra tài khoản ở mỗi yêu cầu | 401; IT `lockedAccountLosesAccessImmediately` |
| B-04 | API cho tạo tài khoản ADMIN | UC-21 | 200 | Chỉ nhận CASHIER, CHECKIN | 400; IT `adminCreatesOnlyStaffAccounts` |
| B-05 | Phiếu đầu tiên trong ngày lập đồng thời bị lỗi 500 | BR-20 | 2/8 yêu cầu lỗi | Tăng bộ đếm trong một câu lệnh | 8/8 thành công; IT `firstVouchersOfTheDay…` |
| B-06 | Nhập mã vé bằng tay không check-in được | UC-16 | MSG-36 "QR không hợp lệ" | Thử nội dung QR rồi thử mã vé | MSG-37; IT, E2E |
| B-07 | Hủy vé đã thu tiền không nhả chỗ ngay cho danh sách chờ | UC-10, BR-08 | Người chờ vẫn Waitlisted | Đôn ngay trong giao dịch hủy | IT `cancellingPaidTicketFreesSeatImmediately`, E2E |
| B-08 | Mật khẩu yếu được chấp nhận | UC-01, SRS §13 | `aaaaaaaa` → 200 | Bắt buộc có chữ và số | IT `registerRules…` |
| B-09 | Hủy sự kiện hoặc đổi lịch không gửi email; hầu hết email không ghi `email_logs` | UC-24 | Chỉ có dòng EM-05 (và EM-05 bị dùng sai cho email nhắc lịch) | Viết lại module thông báo EM-01…EM-12, gửi sau khi giao dịch hoàn tất | IT `cancelEvent…`, `changingTimeNotifies…` |
| B-10 | Vé của sự kiện bị ẩn không check-in được | UC-18.2 | 400 | Chấp nhận sự kiện Hidden | IT `ticketOfHiddenEventStaysValid` |

## Medium

| Mã | Lỗi | Yêu cầu | Trước → sau |
| --- | --- | --- | --- |
| B-11 | Tìm theo từ giữa tiêu đề và thu ngân tìm theo tên đều ra 0 kết quả | UC-06, UC-12 | 0 → tìm thấy |
| B-12 | Nhận hạn đăng ký sau giờ bắt đầu | SRS §13 | 200 → lỗi ngay tại ô nhập |
| B-13 | QR vẫn hiện sau khi đã check-in | UC-09 | Có → không |
| B-14 | Open redirect qua `?redirect=` | NFR-01 | Chuyển tới địa chỉ bất kỳ (đọc code) → chỉ nhận đường dẫn nội bộ |
| B-15 | Đánh giá được khi sự kiện chưa kết thúc | BR-17 | 200 → 400 |
| B-16 | JSON sai, URL lạ, id không phải số đều trả 500 | — | 500 → 400/404 |
| B-17 | Thu tiền lần hai báo sai thông báo; tài khoản khóa báo sai mật khẩu | UC-13, UC-02 | MSG-19 → MSG-21; "sai mật khẩu" → MSG-04 |
| B-18 | Ảnh bìa chỉ kiểm tra `Content-Type` do trình duyệt khai, giữ nguyên đuôi file người dùng đặt | SRS §13 | Tải được file giả ảnh (đọc code) → kiểm tra nội dung thật; IT `coverIsCheckedByContent` |
| B-19 | Cả tác vụ định kỳ chạy trong một giao dịch: một bản ghi lỗi làm mất kết quả cả lượt chạy | NFR-09 | Đọc code → mỗi bản ghi một giao dịch |
| B-20 | AuditLog thiếu đăng ký, đôn, hết hạn, NoShow, chuyển trạng thái, sửa sự kiện | NFR-05 | Đọc code → đã bổ sung |
| B-21 | Phiếu hoặc số tiền 0đ hiện "Miễn phí" | NFR-06 | Đọc code → chỉ giá vé mới hiện "Miễn phí" |
| B-22 | Form sự kiện dạng tab: trường ở tab chưa mở không được kiểm tra | UC-17 | Đọc code → một trang bốn nhóm |
| B-23 | Danh sách người dùng chỉ lọc theo vai trò; danh sách người đăng ký không tìm được theo từ khóa | UC-19, UC-21 | Đọc code → đã có; IT `registrationListAndExport…` |

## Phát hiện ở lượt review độc lập, đã sửa

Do hai lượt review riêng trên bản đã sửa. Một số là lỗi có sẵn, một số do chính bản sửa đầu tiên gây ra.

| Mã | Mức | Lỗi | Kiểm chứng |
| --- | --- | --- | --- |
| B-24 | High | Đăng nhập xong mất trang đích; đăng xuất từ trang quản trị về trang đăng nhập | E2E mới |
| B-25 | Medium | Mất mạng khi check-in/thu tiền: màn hình treo rồi tự gửi lại khi có mạng | E2E mới |
| B-26 | Medium | Vé vừa check-in bị camera đọc lại, báo "đã check-in" | Unit `repeatFilter`; chưa thử camera thật |
| B-27 | Medium | Dời giờ bắt đầu nhưng hạn đăng ký giữ giờ cũ | Phần server có IT; form chỉ đọc code |
| B-28 | Medium | Form sự kiện mở từ dữ liệu cũ, lưu đè thay đổi của Admin khác | Đọc code |
| B-29 | Medium | Nginx chặn ảnh 1–2 MB | Cấu hình; chưa chạy Docker |
| B-30 | Medium | Vị trí danh sách chờ có thể hiện 0 do MySQL làm tròn mili giây | Unit `TimezoneConfigTest` |
| B-31 | Medium | Dời lịch sau khi đã nhắc thì không nhắc lại | IT `rescheduledEventIsRemindedAgain` |
| B-32 | Medium | Docker không nhận cấu hình SMTP; email không gửi vẫn ghi SENT | `docker compose config`; nay ghi SKIPPED |
| B-33 | Low | Tiền phạt `50000.9` bị cắt thành 50.000 | IT `refundValidatesPenalty` |
| B-34 | Low | Đăng ký sát giờ nhận 2 email nhắc giống nhau | IT `lateRegistrationGetsSingleReminder` |
| B-35 | Low | Job chuyển trạng thái không kiểm tra lại giờ sau khi khóa | Đọc code |
| B-36 | Low | Bấm đúp đăng ký tài khoản báo lỗi chung thay vì MSG-02 | IT `doubleSubmit…` |
| B-37 | Low | Giao diện: trang cuối rỗng, hai tab hai tài khoản, ngày sai trên URL làm trắng trang, báo khóa đã hết hạn, kết quả quét lỗi thiếu tên khách, link tới sự kiện ẩn, lọc ngày lệch 00:00 | E2E cho URL sai; IT cho tên khách; còn lại đọc code |
| B-38 | Low | Nhãn trạng thái khó đọc, số tiền thống kê bị thu nhỏ, icon sao chép phóng to theo QR | E2E phát hiện lỗi icon; còn lại soát ảnh chụp |

## Sau quyết định ngày 29/12/2026

| Mã | Mức | Lỗi | Sửa | Kiểm chứng |
| --- | --- | --- | --- | --- |
| B-39 | High | Admin hủy sự kiện thì vé có phí đã check-in không được hoàn, khách không nhận email | Vé chuyển sang chờ hoàn, khóa tiền phạt 0đ, gửi EM-08, tính vào bảng tóm tắt trước khi hủy. Khách vẫn không tự hủy được sau check-in | IT `cancelEventRefundsPaidTicketsAlreadyCheckedIn` |
| B-40 | Medium | Admin hủy sự kiện thì vé miễn phí đã check-in giữ nguyên trạng thái, khách không nhận email | Vé chuyển sang Đã hủy, gửi EM-08, tính vào bảng tóm tắt trước khi hủy | IT `cancelEventCancelsAndEmailsFreeTicketsAlreadyCheckedIn` |
| B-41 | Medium | Sự kiện bị ẩn không bao giờ kết thúc, khách vắng không bị ghi nhận, dashboard bỏ sót | Hết giờ thì chuyển thẳng sang Đã kết thúc, ghi Vắng mặt; cột `unlisted` giữ sự kiện khỏi danh sách và trang công khai | IT `hiddenEventCompletesWithoutBecomingPublic`, `publicEventStaysListedAfterCompletion` |
| B-42 | Low | Hộp thông báo loại thông tin (quên mật khẩu, danh sách chờ, vé đã hủy) nền xám đậm, chữ khó đọc | Khai báo màu nền và viền trong theme | Ảnh chụp trước và sau khi sửa |

## Kiểm thử lại từ bản clone sạch, ngày 30/12/2026

| Mã | Mức | Lỗi | Sửa | Kiểm chứng |
| --- | --- | --- | --- | --- |
| B-43 | High | Admin hủy hoặc sửa sự kiện đúng lúc đang quét vé hay thu tiền thì gần như luôn báo lỗi 409 (4 thao tác cùng lúc: hủy hỏng 11/12 lần khi quét, 12/12 lần khi thu; sửa hỏng 6/6). Nguyên nhân: quét vé và thu tiền khóa vé trước, sự kiện sau; Admin khóa ngược lại nên MySQL báo deadlock. Không ghi sai dữ liệu | Quét vé và thu tiền khóa chia sẻ sự kiện trước rồi mới khóa vé | IT `adminCanEditAndCancelEventWhileTicketsAreBeingScanned`, `adminCanCancelEventWhilePaymentsAreBeingConfirmed` (hỏng trên code cũ, đạt trên code mới); đo lại không còn deadlock |
| B-44 | Medium | Màn hình hẹp (dưới 992px): nút mở menu che chữ đầu của tiêu đề mọi trang nội bộ | Đưa nút vào thanh đầu trang | Đo 6 trang ở 5 bề rộng; thêm kiểm tra vào `e2e/access.spec.ts` |
| B-45 | Low | Tên sự kiện dài viết liền làm trang tràn ngang trên điện thoại, cột "Sự kiện" của Admin đẩy các cột khác ra ngoài | Cho xuống dòng ở tiêu đề, đường dẫn, thẻ và bảng | Tên 200 ký tự, 18 trang ở 390px |
| B-46 | Low | Nhãn trạng thái ở trang chọn sự kiện check-in bị kéo giãn hết chiều ngang; tiền phạt dính liền lý do | Sửa CSS và cách bọc nội dung | Nhãn: đo ở 390px. Tiền phạt: E2E kiểm nội dung "30.000đ (Hủy sát giờ)" |
| B-47 | Low | Bản chạy qua tunnel chỉ chấp nhận địa chỉ `.trycloudflare.com`, dùng tên miền riêng sẽ bị chặn | Thêm `VITE_ALLOWED_HOST`, script đặt theo `-Hostname` | Gọi giao diện với tên miền lạ và tên miền đã khai báo |
