-- =============================================================================
-- Dữ liệu cho bản demo. Chạy SAU schema.sql và seed.sql, chỉ trên DB demo.
-- Mọi mốc thời gian tính theo lúc chạy (UTC) nên không bị quá hạn như ngày cố định trong seed.sql.
-- =============================================================================
USE eventhub;
SET NAMES utf8mb4;
SET @today = TIMESTAMP(UTC_DATE());

-- Hai sự kiện của seed: dời sang tương lai
UPDATE events SET start_at = @today + INTERVAL 122 HOUR, end_at = @today + INTERVAL 125 HOUR,
                  register_open_at = @today - INTERVAL 5 DAY, register_close_at = @today + INTERVAL 122 HOUR
WHERE id = 1;
UPDATE events SET start_at = @today + INTERVAL 246 HOUR, end_at = @today + INTERVAL 250 HOUR,
                  register_open_at = @today - INTERVAL 5 DAY, register_close_at = @today + INTERVAL 246 HOUR
WHERE id = 2;

INSERT INTO events (
  title, description, category_id, format, location, online_link,
  start_at, end_at, register_open_at, register_close_at,
  ticket_price, capacity, checkin_open_minutes, noshow_penalty_enabled, status,
  created_at, updated_at, created_by, updated_by
) VALUES
  ('Demo check-in: đang mở cửa đón khách', 'Bắt đầu sau 3 giờ và mở check-in ngay, dùng để demo quét vé.',
   1, 'OFFLINE', 'Hội trường A1', NULL,
   UTC_TIMESTAMP(3) + INTERVAL 3 HOUR, UTC_TIMESTAMP(3) + INTERVAL 6 HOUR, UTC_TIMESTAMP(3) - INTERVAL 1 DAY,
   UTC_TIMESTAMP(3) + INTERVAL 3 HOUR, 50000, 40, 720, TRUE, 'PUBLISHED',
   UTC_TIMESTAMP(3), UTC_TIMESTAMP(3), 1, 1),
  ('Demo danh sách chờ: chỉ có 1 chỗ', 'Người thứ hai đăng ký sẽ vào danh sách chờ.',
   4, 'OFFLINE', 'Phòng học B2', NULL,
   @today + INTERVAL 74 HOUR, @today + INTERVAL 76 HOUR, @today - INTERVAL 1 DAY, @today + INTERVAL 74 HOUR,
   0, 1, 60, TRUE, 'PUBLISHED', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3), 1, 1),
  ('Talkshow online: Khởi nghiệp từ số 0', 'Sự kiện trực tuyến miễn phí.',
   5, 'ONLINE', NULL, 'https://example.com/talkshow',
   @today + INTERVAL 181 HOUR, @today + INTERVAL 183 HOUR, @today - INTERVAL 1 DAY, @today + INTERVAL 181 HOUR,
   0, 200, 60, TRUE, 'PUBLISHED', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3), 1, 1),
  ('Chạy bộ cộng đồng 5 km', 'Vé gồm áo và nước uống.',
   3, 'OFFLINE', 'Công viên Tao Đàn, Quận 1, TP.HCM', NULL,
   @today + INTERVAL 335 HOUR, @today + INTERVAL 338 HOUR, @today - INTERVAL 1 DAY, @today + INTERVAL 335 HOUR,
   120000, 100, 60, FALSE, 'PUBLISHED', UTC_TIMESTAMP(3), UTC_TIMESTAMP(3), 1, 1);
