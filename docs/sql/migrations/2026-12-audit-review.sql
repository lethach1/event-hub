-- =============================================================================
-- Nâng cấp DB đang có dữ liệu từ schema 1.2. DB tạo mới bằng schema.sql thì KHÔNG cần chạy.
-- Sao lưu trước khi chạy: mysqldump eventhub > backup.sql
-- Không xóa dữ liệu. Chỉ đổi nhãn mốc nhắc lịch trong email_logs để email đã nhắc không bị gửi lại.
-- =============================================================================
USE eventhub;

-- UC-18: bản sao của sự kiện để trống thời gian, chỉ khi còn là nháp.
ALTER TABLE events
  MODIFY start_at DATETIME(3) NULL COMMENT 'Thời điểm bắt đầu (chỉ được trống ở bản nháp nhân bản)',
  MODIFY end_at   DATETIME(3) NULL COMMENT 'Thời điểm kết thúc (app: end_at > start_at)',
  ADD CONSTRAINT ck_events_schedule CHECK (
    status IN ('DRAFT','CANCELLED') OR (start_at IS NOT NULL AND end_at IS NOT NULL));

ALTER TABLE email_logs
  MODIFY reminder_mark VARCHAR(20) NOT NULL COMMENT 'Mốc chống trùng: ONCE / R@<phút epoch của mốc nhắc>';

UPDATE email_logs el
  JOIN registrations r ON r.id = el.registration_id
  JOIN events e ON e.id = r.event_id
SET el.reminder_mark = CONCAT('R@', TIMESTAMPDIFF(MINUTE, '1970-01-01 00:00:00', e.start_at)
      - 60 * IF(el.reminder_mark = 'R1', e.reminder_hours_1, e.reminder_hours_2))
WHERE el.email_type = 'EM-07'
  AND (el.reminder_mark = 'R1'
    OR (el.reminder_mark = 'R2' AND e.reminder_hours_2 IS NOT NULL AND e.reminder_hours_2 <> e.reminder_hours_1));

-- Lưu ý: seed.sql cũ ghi giờ Việt Nam vào cột đang được hiểu là UTC nên sự kiện demo hiển thị lệch +7 giờ.
-- Script này không tự sửa các dòng đó vì không phân biệt được với dữ liệu Admin đã nhập lại.
