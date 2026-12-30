-- =============================================================================
-- EventHub – schema.sql (MySQL 8)
-- Phiên bản: 1.2 · Tham chiếu: docs/PLAN-DB.md
-- Charset: utf8mb4 / utf8mb4_unicode_ci · Engine: InnoDB
-- Chạy trên MySQL 8 sạch: mysql -u root -p < schema.sql
-- =============================================================================

CREATE DATABASE IF NOT EXISTS eventhub
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE eventhub;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -----------------------------------------------------------------------------
-- Drop (idempotent khi chạy lại trên môi trường dev)
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS daily_counters;
DROP TABLE IF EXISTS system_settings;
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS email_logs;
DROP TABLE IF EXISTS reputation_logs;
DROP TABLE IF EXISTS feedbacks;
DROP TABLE IF EXISTS payouts;
DROP TABLE IF EXISTS receipts;
DROP TABLE IF EXISTS registrations;
DROP TABLE IF EXISTS events;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================================
-- 4.1 users
-- =============================================================================
CREATE TABLE users (
  id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  full_name         VARCHAR(100) NOT NULL COMMENT 'Họ và tên hiển thị',
  email             VARCHAR(150) NOT NULL COMMENT 'Email đăng nhập (duy nhất)',
  phone             VARCHAR(15)  NOT NULL COMMENT 'Số điện thoại liên hệ / tra cứu thu ngân',
  password_hash     VARCHAR(255) NOT NULL COMMENT 'Mật khẩu đã hash BCrypt',
  role              ENUM('ATTENDEE','CASHIER','CHECKIN','ADMIN') NOT NULL DEFAULT 'ATTENDEE' COMMENT 'Vai trò hệ thống (không có GUEST)',
  reputation_point  INT          NOT NULL DEFAULT 0 COMMENT 'Điểm uy tín (có thể âm)',
  blocked_until     DATE         NULL COMMENT 'Khóa đăng ký sự kiện miễn phí đến hết ngày này',
  is_active         BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Tài khoản còn hiệu lực',
  created_at        DATETIME(3)  NOT NULL COMMENT 'Thời điểm tạo (UTC/local tường minh)',
  updated_at        DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by        BIGINT       NULL COMMENT 'User tạo bản ghi (NULL = hệ thống/seed; đăng ký mới = self)',
  updated_by        BIGINT       NULL COMMENT 'User cập nhật gần nhất (NULL = hệ thống)',
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_role_active (role, is_active),
  KEY idx_users_phone (phone),
  KEY idx_users_created_by (created_by),
  KEY idx_users_updated_by (updated_by),
  CONSTRAINT fk_users_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_users_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Người dùng hệ thống (ATTENDEE/CASHIER/CHECKIN/ADMIN)';

-- =============================================================================
-- 4.2 categories
-- =============================================================================
CREATE TABLE categories (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  name        VARCHAR(100) NOT NULL COMMENT 'Tên danh mục (duy nhất)',
  description VARCHAR(255) NULL COMMENT 'Mô tả ngắn danh mục',
  is_visible  BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Hiển thị công khai (ẩn thay vì xóa khi còn event)',
  created_at  DATETIME(3)  NOT NULL COMMENT 'Thời điểm tạo',
  updated_at  DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by  BIGINT       NULL COMMENT 'User tạo (FK users)',
  updated_by  BIGINT       NULL COMMENT 'User cập nhật (FK users)',
  PRIMARY KEY (id),
  UNIQUE KEY uk_categories_name (name),
  KEY idx_categories_visible (is_visible),
  KEY idx_categories_created_by (created_by),
  KEY idx_categories_updated_by (updated_by),
  CONSTRAINT fk_categories_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_categories_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Danh mục sự kiện';

-- =============================================================================
-- 4.3 events
-- =============================================================================
CREATE TABLE events (
  id                        BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  title                     VARCHAR(200) NOT NULL COMMENT 'Tiêu đề sự kiện',
  description               TEXT         NULL COMMENT 'Mô tả dài',
  cover_image               VARCHAR(255) NULL COMMENT 'Đường dẫn ảnh cover (path tương đối)',
  category_id               BIGINT       NOT NULL COMMENT 'FK danh mục',
  format                    ENUM('OFFLINE','ONLINE') NOT NULL DEFAULT 'OFFLINE' COMMENT 'Hình thức tổ chức',
  location                  VARCHAR(255) NULL COMMENT 'Địa điểm (bắt buộc nếu OFFLINE — enforce ở app)',
  online_link               VARCHAR(255) NULL COMMENT 'Link online (bắt buộc nếu ONLINE — enforce ở app)',
  start_at                  DATETIME(3)  NULL COMMENT 'Thời điểm bắt đầu (chỉ được trống ở bản nháp nhân bản)',
  end_at                    DATETIME(3)  NULL COMMENT 'Thời điểm kết thúc (app: end_at > start_at)',
  register_open_at          DATETIME(3)  NULL COMMENT 'Mở đăng ký (mặc định lúc Publish)',
  register_close_at         DATETIME(3)  NULL COMMENT 'Đóng đăng ký (mặc định = start_at)',
  ticket_price              BIGINT       NOT NULL DEFAULT 0 COMMENT 'Giá vé VNĐ (≥ 0); khóa sau khi có registration',
  capacity                  INT          NOT NULL COMMENT 'Sức chứa (> 0); sau khi có reg: ≥ số chỗ đang dùng',
  hold_hours                INT          NOT NULL DEFAULT 48 COMMENT 'Giờ giữ chỗ PENDING_PAYMENT (1…168)',
  waitlist_enabled          BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Cho phép danh sách chờ',
  reminder_enabled          BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Bật nhắc email',
  reminder_hours_1          INT          NOT NULL DEFAULT 24 COMMENT 'Mốc nhắc 1 trước start (1…168 giờ)',
  reminder_hours_2          INT          NULL COMMENT 'Mốc nhắc 2 (tùy chọn)',
  self_cancel_enabled       BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Cho phép người dùng tự hủy',
  self_cancel_before_hours  INT          NOT NULL DEFAULT 0 COMMENT 'Tự hủy trước start ít nhất N giờ (≥ 0)',
  checkin_open_minutes      INT          NOT NULL DEFAULT 60 COMMENT 'Mở check-in trước start (phút, ≥ 0)',
  feedback_enabled          BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Cho phép đánh giá sau sự kiện',
  noshow_penalty_enabled    BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Phạt NoShow (meaningful khi price = 0)',
  status                    ENUM('DRAFT','PUBLISHED','HIDDEN','ONGOING','COMPLETED','CANCELLED')
                            NOT NULL DEFAULT 'DRAFT' COMMENT 'Trạng thái vòng đời sự kiện',
  unlisted                  BOOLEAN      NOT NULL DEFAULT FALSE COMMENT 'Kết thúc khi đang ẩn: không hiện công khai',
  cancel_reason             VARCHAR(255) NULL COMMENT 'Lý do hủy (bắt buộc khi CANCELLED)',
  created_at                DATETIME(3)  NOT NULL COMMENT 'Thời điểm tạo',
  updated_at                DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by                BIGINT       NULL COMMENT 'Admin tạo sự kiện (NOT NULL khi tạo từ API)',
  updated_by                BIGINT       NULL COMMENT 'User cập nhật gần nhất',
  PRIMARY KEY (id),
  KEY idx_events_category_id (category_id),
  KEY idx_events_created_by (created_by),
  KEY idx_events_updated_by (updated_by),
  KEY idx_events_status_start (status, start_at),
  KEY idx_events_status_register (status, register_open_at, register_close_at),
  CONSTRAINT fk_events_category FOREIGN KEY (category_id) REFERENCES categories (id),
  CONSTRAINT fk_events_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_events_updated_by FOREIGN KEY (updated_by) REFERENCES users (id),
  CONSTRAINT ck_events_schedule CHECK (
    status IN ('DRAFT','CANCELLED') OR (start_at IS NOT NULL AND end_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Sự kiện (thiết lập gộp trong bảng events)';

-- =============================================================================
-- 4.4 registrations
-- =============================================================================
CREATE TABLE registrations (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  code             VARCHAR(20)  NOT NULL COMMENT 'Mã đăng ký / nội dung CK (EH + yyMMdd + 6 hex)',
  qr_token         VARCHAR(64)  NOT NULL COMMENT 'Payload QR check-in (64 hex, không đoán từ id)',
  user_id          BIGINT       NOT NULL COMMENT 'FK người đăng ký',
  event_id         BIGINT       NOT NULL COMMENT 'FK sự kiện',
  status           ENUM(
                     'WAITLISTED','PENDING_PAYMENT','CONFIRMED','CHECKED_IN','NO_SHOW',
                     'CANCELLED','EXPIRED','REFUND_PENDING','REFUNDED'
                   ) NOT NULL COMMENT 'Trạng thái vòng đời đăng ký',
  amount_due       BIGINT       NOT NULL COMMENT 'Số tiền phải thu (chốt = ticket_price lúc đăng ký)',
  hold_expires_at  DATETIME(3)  NULL COMMENT 'Hết hạn giữ chỗ (chỉ PENDING_PAYMENT)',
  registered_at    DATETIME(3)  NOT NULL COMMENT 'Thời điểm đăng ký (thứ tự waitlist FIFO)',
  checked_in_at    DATETIME(3)  NULL COMMENT 'Thời điểm check-in',
  checked_in_by    BIGINT       NULL COMMENT 'Nhân viên check-in (FK users)',
  cancel_reason    VARCHAR(255) NULL COMMENT 'Lý do hủy',
  cancelled_by     BIGINT       NULL COMMENT 'Người/hệ thống hủy (FK users)',
  active_slot      TINYINT      NULL COMMENT '1 = còn hiệu lực; NULL = kết thúc (partial unique BR-02)',
  created_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm tạo',
  updated_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by       BIGINT       NULL COMMENT 'Thường = user_id; NULL khi đôn bởi job',
  updated_by       BIGINT       NULL COMMENT 'User cập nhật gần nhất',
  PRIMARY KEY (id),
  UNIQUE KEY uk_registrations_code (code),
  UNIQUE KEY uk_registrations_qr_token (qr_token),
  UNIQUE KEY uk_reg_user_event_active (user_id, event_id, active_slot),
  KEY idx_reg_event_status_registered (event_id, status, registered_at),
  KEY idx_reg_user_status (user_id, status),
  KEY idx_reg_status_hold (status, hold_expires_at),
  KEY idx_reg_checked_in_by (checked_in_by),
  KEY idx_reg_cancelled_by (cancelled_by),
  KEY idx_registrations_created_by (created_by),
  KEY idx_registrations_updated_by (updated_by),
  CONSTRAINT fk_reg_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_reg_event FOREIGN KEY (event_id) REFERENCES events (id),
  CONSTRAINT fk_reg_checked_in_by FOREIGN KEY (checked_in_by) REFERENCES users (id),
  CONSTRAINT fk_reg_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES users (id),
  CONSTRAINT fk_reg_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_reg_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Đăng ký vé — bảng trung tâm (tối đa 1 receipt/payout/feedback mỗi lượt)';

-- =============================================================================
-- 4.5 receipts (phiếu thu)
-- =============================================================================
CREATE TABLE receipts (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  code             VARCHAR(25)  NOT NULL COMMENT 'Mã phiếu thu PT-YYYYMMDD-xxxx',
  registration_id  BIGINT       NOT NULL COMMENT 'FK đăng ký (duy nhất — BR-07)',
  amount           BIGINT       NOT NULL COMMENT 'Số tiền thu (= registration.amount_due); không sửa sau khi lập',
  method           ENUM('CASH','TRANSFER') NOT NULL COMMENT 'Hình thức thu',
  transaction_ref  VARCHAR(100) NULL COMMENT 'Mã giao dịch / tham chiếu CK',
  note             VARCHAR(255) NULL COMMENT 'Ghi chú lúc lập phiếu',
  adjustment_note  VARCHAR(500) NULL COMMENT 'Ghi chú điều chỉnh sau lập (BR-19; không đổi số tiền)',
  adjusted_by      BIGINT       NULL COMMENT 'Người bổ sung ghi chú điều chỉnh',
  adjusted_at      DATETIME(3)  NULL COMMENT 'Thời điểm điều chỉnh ghi chú',
  created_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm lập phiếu',
  updated_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by       BIGINT       NULL COMMENT 'Thu ngân lập phiếu (NOT NULL khi lập từ API)',
  updated_by       BIGINT       NULL COMMENT 'Người cập nhật (thường khi sửa adjustment_note)',
  PRIMARY KEY (id),
  UNIQUE KEY uk_receipts_code (code),
  UNIQUE KEY uk_receipts_registration_id (registration_id),
  KEY idx_receipts_created_at (created_at),
  KEY idx_receipts_created_by (created_by),
  KEY idx_receipts_updated_by (updated_by),
  KEY idx_receipts_adjusted_by (adjusted_by),
  CONSTRAINT fk_receipts_registration FOREIGN KEY (registration_id) REFERENCES registrations (id),
  CONSTRAINT fk_receipts_adjusted_by FOREIGN KEY (adjusted_by) REFERENCES users (id),
  CONSTRAINT fk_receipts_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_receipts_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Phiếu thu (PT) — không UPDATE/DELETE số tiền/method sau khi lập';

-- =============================================================================
-- 4.6 payouts (phiếu chi)
-- =============================================================================
CREATE TABLE payouts (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  code             VARCHAR(25)  NOT NULL COMMENT 'Mã phiếu chi PC-YYYYMMDD-xxxx',
  registration_id  BIGINT       NOT NULL COMMENT 'FK đăng ký (duy nhất — một PC / lượt)',
  receipt_id       BIGINT       NOT NULL COMMENT 'FK phiếu thu gốc được hoàn',
  amount_received  BIGINT       NOT NULL COMMENT 'Số đã thu từ phiếu thu gốc',
  penalty_amount   BIGINT       NOT NULL COMMENT 'Tiền phạt (0 ≤ penalty ≤ amount_received)',
  refund_amount    BIGINT       NOT NULL COMMENT 'Số hoàn = amount_received − penalty',
  penalty_reason   VARCHAR(255) NULL COMMENT 'Lý do phạt (bắt buộc nếu penalty > 0)',
  method           ENUM('CASH','TRANSFER') NOT NULL COMMENT 'Hình thức chi',
  transaction_ref  VARCHAR(100) NULL COMMENT 'Mã giao dịch / tham chiếu',
  adjustment_note  VARCHAR(500) NULL COMMENT 'Ghi chú điều chỉnh sau lập (BR-19)',
  adjusted_by      BIGINT       NULL COMMENT 'Người bổ sung ghi chú điều chỉnh',
  adjusted_at      DATETIME(3)  NULL COMMENT 'Thời điểm điều chỉnh ghi chú',
  created_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm lập phiếu chi',
  updated_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by       BIGINT       NULL COMMENT 'Thu ngân lập PC',
  updated_by       BIGINT       NULL COMMENT 'Người cập nhật gần nhất',
  PRIMARY KEY (id),
  UNIQUE KEY uk_payouts_code (code),
  UNIQUE KEY uk_payouts_registration_id (registration_id),
  KEY idx_payouts_receipt_id (receipt_id),
  KEY idx_payouts_created_at (created_at),
  KEY idx_payouts_created_by (created_by),
  KEY idx_payouts_updated_by (updated_by),
  KEY idx_payouts_adjusted_by (adjusted_by),
  CONSTRAINT fk_payouts_registration FOREIGN KEY (registration_id) REFERENCES registrations (id),
  CONSTRAINT fk_payouts_receipt FOREIGN KEY (receipt_id) REFERENCES receipts (id),
  CONSTRAINT fk_payouts_adjusted_by FOREIGN KEY (adjusted_by) REFERENCES users (id),
  CONSTRAINT fk_payouts_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_payouts_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Phiếu chi (PC) hoàn tiền từ phiếu thu gốc';

-- =============================================================================
-- 4.7 feedbacks
-- =============================================================================
CREATE TABLE feedbacks (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  registration_id  BIGINT       NOT NULL COMMENT 'FK đăng ký (duy nhất — BR-17 một đánh giá / lượt)',
  rating           TINYINT      NOT NULL COMMENT 'Điểm 1…5',
  comment          VARCHAR(500) NULL COMMENT 'Nhận xét tùy chọn',
  created_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm tạo',
  updated_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by       BIGINT       NULL COMMENT 'User gửi feedback (thường = chủ registration)',
  updated_by       BIGINT       NULL COMMENT 'User cập nhật gần nhất',
  PRIMARY KEY (id),
  UNIQUE KEY uk_feedbacks_registration_id (registration_id),
  KEY idx_feedbacks_created_by (created_by),
  KEY idx_feedbacks_updated_by (updated_by),
  CONSTRAINT fk_feedbacks_registration FOREIGN KEY (registration_id) REFERENCES registrations (id),
  CONSTRAINT fk_feedbacks_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_feedbacks_updated_by FOREIGN KEY (updated_by) REFERENCES users (id),
  CONSTRAINT chk_feedbacks_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Đánh giá sự kiện theo từng lượt đăng ký';

-- =============================================================================
-- 4.8 reputation_logs
-- =============================================================================
CREATE TABLE reputation_logs (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  user_id          BIGINT       NOT NULL COMMENT 'FK user bị/được ghi điểm',
  registration_id  BIGINT       NULL COMMENT 'FK đăng ký liên quan (vd NoShow)',
  point_change     INT          NOT NULL COMMENT 'Biến động điểm (thường −1)',
  reason           VARCHAR(255) NOT NULL COMMENT 'Lý do ghi log uy tín',
  created_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm ghi',
  updated_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật (append-oriented)',
  created_by       BIGINT       NULL COMMENT 'NULL khi job NoShow',
  updated_by       BIGINT       NULL COMMENT 'Thường NULL',
  PRIMARY KEY (id),
  KEY idx_rep_user_created (user_id, created_at),
  KEY idx_rep_registration_id (registration_id),
  KEY idx_reputation_logs_created_by (created_by),
  KEY idx_reputation_logs_updated_by (updated_by),
  CONSTRAINT fk_rep_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_rep_registration FOREIGN KEY (registration_id) REFERENCES registrations (id),
  CONSTRAINT fk_rep_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_rep_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Nhật ký biến động điểm uy tín (đếm NoShow 90 ngày)';

-- =============================================================================
-- 4.9 email_logs
-- =============================================================================
CREATE TABLE email_logs (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  email_type       VARCHAR(20)  NOT NULL COMMENT 'Loại email EM-01…EM-12',
  recipient        VARCHAR(150) NOT NULL COMMENT 'Email người nhận',
  registration_id  BIGINT       NULL COMMENT 'FK đăng ký liên quan (nếu có)',
  event_id         BIGINT       NULL COMMENT 'FK sự kiện liên quan (nếu có)',
  reminder_mark    VARCHAR(20)  NOT NULL COMMENT 'Mốc chống trùng: ONCE / R@<phút epoch của mốc nhắc>',
  send_status      ENUM('SENT','FAILED','SKIPPED') NOT NULL COMMENT 'Kết quả gửi',
  error_message    VARCHAR(500) NULL COMMENT 'Chi tiết lỗi khi FAILED (debug)',
  created_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm ghi log',
  updated_at       DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by       BIGINT       NULL COMMENT 'Thường NULL (gửi nền)',
  updated_by       BIGINT       NULL COMMENT 'Thường NULL',
  PRIMARY KEY (id),
  UNIQUE KEY uk_email_type_reg_mark (email_type, registration_id, reminder_mark),
  KEY idx_email_event_id (event_id),
  KEY idx_email_recipient (recipient),
  KEY idx_email_logs_registration_id (registration_id),
  KEY idx_email_logs_created_by (created_by),
  KEY idx_email_logs_updated_by (updated_by),
  CONSTRAINT fk_email_registration FOREIGN KEY (registration_id) REFERENCES registrations (id),
  CONSTRAINT fk_email_event FOREIGN KEY (event_id) REFERENCES events (id),
  CONSTRAINT fk_email_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_email_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Nhật ký gửi email (chống trùng nhắc NFR-09)';

-- =============================================================================
-- 4.10 audit_logs
-- =============================================================================
CREATE TABLE audit_logs (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  action       VARCHAR(50)  NOT NULL COMMENT 'Hành động audit (vd PUBLISH_EVENT)',
  object_type  VARCHAR(30)  NOT NULL COMMENT 'Loại đối tượng (EVENT, USER, …)',
  object_id    BIGINT       NOT NULL COMMENT 'ID đối tượng bị tác động',
  before_data  JSON         NULL COMMENT 'Snapshot trước thay đổi',
  after_data   JSON         NULL COMMENT 'Snapshot sau thay đổi',
  created_at   DATETIME(3)  NOT NULL COMMENT 'Thời điểm ghi (append-only)',
  updated_at   DATETIME(3)  NOT NULL COMMENT 'Luôn = created_at (không UPDATE nghiệp vụ)',
  created_by   BIGINT       NULL COMMENT 'Actor thực hiện (= AbstractAuditEntity; thay actor_id cũ)',
  updated_by   BIGINT       NULL COMMENT 'Luôn NULL (append-only)',
  PRIMARY KEY (id),
  KEY idx_audit_object (object_type, object_id),
  KEY idx_audit_created (created_at),
  KEY idx_audit_created_by (created_by),
  KEY idx_audit_updated_by (updated_by),
  CONSTRAINT fk_audit_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_audit_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Nhật ký audit append-only (dùng created_by làm actor)';

-- =============================================================================
-- 4.11 password_reset_tokens
-- =============================================================================
CREATE TABLE password_reset_tokens (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT 'Khóa chính',
  user_id     BIGINT       NOT NULL COMMENT 'FK user yêu cầu quên mật khẩu',
  token_hash  VARCHAR(64)  NOT NULL COMMENT 'SHA-256 hex của token gửi email (không lưu plain)',
  expires_at  DATETIME(3)  NOT NULL COMMENT 'Hết hạn (+60 phút từ lúc tạo)',
  used_at     DATETIME(3)  NULL COMMENT 'Thời điểm dùng (one-time; NULL = chưa dùng)',
  created_at  DATETIME(3)  NOT NULL COMMENT 'Thời điểm tạo token',
  updated_at  DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật (khi đánh dấu used)',
  created_by  BIGINT       NULL COMMENT 'NULL hoặc = user_id',
  updated_by  BIGINT       NULL COMMENT 'User dùng token (khi đổi MK)',
  PRIMARY KEY (id),
  UNIQUE KEY uk_prt_token_hash (token_hash),
  KEY idx_prt_user_id (user_id),
  KEY idx_password_reset_tokens_created_by (created_by),
  KEY idx_password_reset_tokens_updated_by (updated_by),
  CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_prt_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_prt_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Token quên mật khẩu (UC-03); lưu hash SHA-256';

-- =============================================================================
-- 4.12 system_settings
-- =============================================================================
CREATE TABLE system_settings (
  setting_key   VARCHAR(100) NOT NULL COMMENT 'Khóa cấu hình (PK)',
  setting_value TEXT         NOT NULL COMMENT 'Giá trị cấu hình',
  description   VARCHAR(255) NULL COMMENT 'Mô tả ngắn cho Admin/dev',
  created_at    DATETIME(3)  NOT NULL COMMENT 'Thời điểm tạo',
  updated_at    DATETIME(3)  NOT NULL COMMENT 'Thời điểm cập nhật gần nhất',
  created_by    BIGINT       NULL COMMENT 'Seed: NULL hoặc admin',
  updated_by    BIGINT       NULL COMMENT 'Người sửa gần nhất',
  PRIMARY KEY (setting_key),
  KEY idx_system_settings_created_by (created_by),
  KEY idx_system_settings_updated_by (updated_by),
  CONSTRAINT fk_system_settings_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_system_settings_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Cấu hình hệ thống (org/payment) đọc từ DB';

-- =============================================================================
-- 7. daily_counters (sinh số PT/PC theo ngày)
-- =============================================================================
CREATE TABLE daily_counters (
  kind        ENUM('PT','PC') NOT NULL COMMENT 'Loại sequence: phiếu thu / phiếu chi',
  day         DATE            NOT NULL COMMENT 'Ngày (theo lịch nghiệp vụ)',
  `last_value` INT             NOT NULL DEFAULT 0 COMMENT 'Giá trị sequence gần nhất trong ngày',
  created_at  DATETIME(3)     NOT NULL COMMENT 'Thời điểm tạo dòng counter',
  updated_at  DATETIME(3)     NOT NULL COMMENT 'Thời điểm tăng sequence gần nhất',
  created_by  BIGINT          NULL COMMENT 'Thường NULL (hệ thống)',
  updated_by  BIGINT          NULL COMMENT 'Thường NULL (hệ thống)',
  PRIMARY KEY (kind, day),
  KEY idx_daily_counters_created_by (created_by),
  KEY idx_daily_counters_updated_by (updated_by),
  CONSTRAINT fk_daily_counters_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_daily_counters_updated_by FOREIGN KEY (updated_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Đếm sequence ngày cho mã PT/PC (tránh race)';
