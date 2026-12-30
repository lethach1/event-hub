-- =============================================================================
-- Q-02: sự kiện bị ẩn tự kết thúc đúng giờ nhưng vẫn không hiện công khai.
-- Chạy MỘT LẦN, sau 2026-12-audit-review.sql. DB tạo mới bằng schema.sql thì KHÔNG cần chạy.
--
-- LƯU Ý: ngay lần chạy tác vụ đầu tiên, mọi sự kiện đang ẩn đã qua giờ kết thúc sẽ chuyển COMPLETED,
-- vé chưa check-in thành NO_SHOW và có thể trừ điểm uy tín. Xem trước danh sách bị ảnh hưởng:
--   SELECT e.id, e.title, e.end_at, COUNT(r.id) AS ve_se_thanh_vang_mat
--   FROM events e LEFT JOIN registrations r ON r.event_id = e.id AND r.status = 'CONFIRMED'
--   WHERE e.status = 'HIDDEN' AND e.end_at <= UTC_TIMESTAMP() GROUP BY e.id;
-- =============================================================================
USE eventhub;

ALTER TABLE events
  ADD COLUMN unlisted BOOLEAN NOT NULL DEFAULT FALSE
    COMMENT 'Kết thúc khi đang ẩn: không hiện công khai' AFTER status;
