-- =============================================================================
-- EventHub – seed.sql (dummy / demo data)
-- Phiên bản: 1.2 · Tham chiếu: docs/PLAN-DB.md §9 (NFR-10)
-- Chạy SAU schema.sql: mysql -u root -p eventhub < seed.sql
-- Mật khẩu demo (plain): Admin@12345 / Cashier@12345 / Checkin@12345 / Attendee@12345
-- password_hash = BCrypt (cost 10); Spring Security BCryptPasswordEncoder chấp nhận $2b$
-- Mọi mốc thời gian ghi theo UTC, đúng cách ứng dụng lưu (giờ Việt Nam = UTC + 7).
-- Không seed registration — tạo qua luồng test nghiệm thu.
-- =============================================================================

USE eventhub;

SET NAMES utf8mb4;

-- An toàn khi chạy lại trên DB đã seed (dev)
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE daily_counters;
TRUNCATE TABLE system_settings;
TRUNCATE TABLE password_reset_tokens;
TRUNCATE TABLE audit_logs;
TRUNCATE TABLE email_logs;
TRUNCATE TABLE reputation_logs;
TRUNCATE TABLE feedbacks;
TRUNCATE TABLE payouts;
TRUNCATE TABLE receipts;
TRUNCATE TABLE registrations;
TRUNCATE TABLE events;
TRUNCATE TABLE categories;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- Users (role demo)
-- -----------------------------------------------------------------------------
INSERT INTO users (
  id, full_name, email, phone, password_hash, role,
  reputation_point, blocked_until, is_active,
  created_at, updated_at, created_by, updated_by
) VALUES
  (1, 'Admin EventHub', 'admin@eventhub.local', '0901000001',
   '$2b$10$mwsXnTRxulAD0q0d1UbyHO3cH7BGBOdORmK/Y3Dsg4nJkgYnRquXi',
   'ADMIN', 0, NULL, TRUE,
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', NULL, NULL),
  (2, 'Thu ngân Demo', 'cashier@eventhub.local', '0901000002',
   '$2b$10$uYYfCDc89yeaAou1oq4snut6LCiNs/NRqXfLK.re.umgKeLzgfJDS',
   'CASHIER', 0, NULL, TRUE,
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', NULL, NULL),
  (3, 'Check-in Demo', 'checkin@eventhub.local', '0901000003',
   '$2b$10$I9Riq/HNpjtNOLuhx3NwNOqTaDVhQkWdiUiQb9KuduK8YEZ4xMaeq',
   'CHECKIN', 0, NULL, TRUE,
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', NULL, NULL),
  (4, 'Người tham dự Demo', 'attendee@eventhub.local', '0901000004',
   '$2b$10$MVc169sgRakmkQKTscA7ROaHs3/NPR/wasnVNUE2RhrgeaNK0l2JO',
   'ATTENDEE', 0, NULL, TRUE,
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', NULL, NULL);

-- Self-audit: created_by / updated_by = chính user (đăng ký tài khoản)
UPDATE users SET created_by = id, updated_by = id WHERE id IN (1, 2, 3, 4);

-- -----------------------------------------------------------------------------
-- Categories (5 danh mục)
-- -----------------------------------------------------------------------------
INSERT INTO categories (
  id, name, description, is_visible, created_at, updated_at, created_by, updated_by
) VALUES
  (1, 'Công nghệ', 'Hội thảo, meetup, workshop công nghệ', TRUE,
   '2026-11-30 18:00:00.000', '2026-11-30 18:00:00.000', 1, 1),
  (2, 'Văn hóa', 'Sự kiện văn hóa — nghệ thuật — cộng đồng', TRUE,
   '2026-11-30 18:00:00.000', '2026-11-30 18:00:00.000', 1, 1),
  (3, 'Thể thao', 'Giải đấu, chạy bộ, hoạt động thể chất', TRUE,
   '2026-11-30 18:00:00.000', '2026-11-30 18:00:00.000', 1, 1),
  (4, 'Giáo dục', 'Khóa học ngắn, talkshow học thuật', TRUE,
   '2026-11-30 18:00:00.000', '2026-11-30 18:00:00.000', 1, 1),
  (5, 'Kinh doanh', 'Networking, pitch, hội thảo startup', TRUE,
   '2026-11-30 18:00:00.000', '2026-11-30 18:00:00.000', 1, 1);

-- -----------------------------------------------------------------------------
-- Event A — miễn phí, waitlist + noshow penalty, PUBLISHED
-- -----------------------------------------------------------------------------
INSERT INTO events (
  id, title, description, cover_image, category_id, format, location, online_link,
  start_at, end_at, register_open_at, register_close_at,
  ticket_price, capacity, hold_hours,
  waitlist_enabled, reminder_enabled, reminder_hours_1, reminder_hours_2,
  self_cancel_enabled, self_cancel_before_hours, checkin_open_minutes,
  feedback_enabled, noshow_penalty_enabled, status, cancel_reason,
  created_at, updated_at, created_by, updated_by
) VALUES (
  1,
  'EventHub Meetup — Miễn phí (Event A)',
  'Sự kiện demo miễn phí: waitlist bật, phạt NoShow bật. Dùng cho UC đăng ký / check-in / uy tín.',
  NULL,
  1,
  'OFFLINE',
  'Tầng 2, Nhà văn hóa Thanh niên, Quận 1, TP.HCM',
  NULL,
  '2026-12-28 02:00:00.000',
  '2026-12-28 05:00:00.000',
  '2026-12-09 17:00:00.000',
  '2026-12-28 02:00:00.000',
  0,
  50,
  48,
  TRUE,
  TRUE,
  24,
  2,
  TRUE,
  6,
  60,
  TRUE,
  TRUE,
  'PUBLISHED',
  NULL,
  '2026-12-10 01:00:00.000',
  '2026-12-10 01:00:00.000',
  1,
  1
);

-- -----------------------------------------------------------------------------
-- Event B — có phí 150.000đ, hold 48h, reminder bật, PUBLISHED
-- -----------------------------------------------------------------------------
INSERT INTO events (
  id, title, description, cover_image, category_id, format, location, online_link,
  start_at, end_at, register_open_at, register_close_at,
  ticket_price, capacity, hold_hours,
  waitlist_enabled, reminder_enabled, reminder_hours_1, reminder_hours_2,
  self_cancel_enabled, self_cancel_before_hours, checkin_open_minutes,
  feedback_enabled, noshow_penalty_enabled, status, cancel_reason,
  created_at, updated_at, created_by, updated_by
) VALUES (
  2,
  'Workshop Spring Boot Ticketed (Event B)',
  'Sự kiện demo có phí 150.000 VNĐ: giữ chỗ 48h, nhắc email, thu ngân lập PT/PC.',
  NULL,
  1,
  'OFFLINE',
  'Phòng Workshop A, Tòa Bitexco Financial Tower, Quận 1, TP.HCM',
  NULL,
  '2027-01-15 06:30:00.000',
  '2027-01-15 10:00:00.000',
  '2026-12-14 17:00:00.000',
  '2027-01-15 06:30:00.000',
  150000,
  30,
  48,
  TRUE,
  TRUE,
  24,
  6,
  TRUE,
  24,
  60,
  TRUE,
  FALSE,
  'PUBLISHED',
  NULL,
  '2026-12-15 02:00:00.000',
  '2026-12-15 02:00:00.000',
  1,
  1
);

-- -----------------------------------------------------------------------------
-- system_settings — thông tin CK demo (vé PendingPayment)
-- -----------------------------------------------------------------------------
INSERT INTO system_settings (
  setting_key, setting_value, description, created_at, updated_at, created_by, updated_by
) VALUES
  ('org.name', 'EventHub Demo Org', 'Tên tổ chức in trên vé / phiếu',
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', 1, 1),
  ('org.address', '12 Nguyễn Huệ, Quận 1, TP.HCM', 'Địa chỉ tổ chức',
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', 1, 1),
  ('payment.bank_name', 'Vietcombank', 'Ngân hàng nhận CK',
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', 1, 1),
  ('payment.account_no', '0123456789', 'Số tài khoản demo',
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', 1, 1),
  ('payment.account_name', 'EVENTHUB DEMO', 'Chủ tài khoản demo',
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', 1, 1),
  ('payment.transfer_note_template', 'Nội dung CK: {code}', 'Template nội dung chuyển khoản; {code} = registration.code',
   '2026-11-30 17:00:00.000', '2026-11-30 17:00:00.000', 1, 1);

-- Giữ AUTO_INCREMENT tiếp theo đúng sau seed
ALTER TABLE users AUTO_INCREMENT = 100;
ALTER TABLE categories AUTO_INCREMENT = 100;
ALTER TABLE events AUTO_INCREMENT = 100;

-- -----------------------------------------------------------------------------
-- Kiểm tra nhanh sau seed
-- SELECT role, email FROM users ORDER BY id;
-- SELECT id, name FROM categories;
-- SELECT id, title, ticket_price, status FROM events;
-- SELECT setting_key, setting_value FROM system_settings;
