# PLAN-DB – EventHub – Thiết kế cơ sở dữ liệu MySQL

Phiên bản: 1.2 · Stack: **MySQL 8** · Phạm vi: **Full P1 + P2**  
Tham chiếu: BRD/SRS EventHub · Chỉnh sửa kỹ thuật so với SRS mục 11–12 ghi ở mục 2.  
Quy ước SQL/index tham khảo: [Coding convension-v3-20251106_171957.pdf](./Coding%20convension-v3-20251106_171957.pdf) (dự án khác — chỉ học quy tắc; **không** mang tên org/package nguồn vào schema).

---

## 1. Mục tiêu

- Một schema v1 đủ cho toàn bộ UC-01…UC-26 / FR-01…FR-30 (không tách migration theo P1/P2).
- `registration` là bảng trung tâm: tối đa 1 receipt, 1 payout, 1 feedback mỗi lượt.
- Toàn vẹn chỗ ngồi, phiếu thu/chi, check-in dưới tải đồng thời (NFR-04).
- Tiền: `BIGINT` đơn vị VNĐ. Thời gian: lưu `DATETIME(3)` theo UTC hoặc local tường minh; ứng dụng luôn xử lý múi giờ `Asia/Ho_Chi_Minh` (NFR-08).

---

## 2. Chỉnh sửa so với SRS/BRD (DB)

| # | SRS/BRD | Đề xuất | Lý do |
| --- | --- | --- | --- |
| 1 | Stack Django + MySQL | MySQL 8 + Spring JPA + **script SQL thủ công** (không Flyway) | Theo quyết định kỹ thuật dự án |
| 2 | 10 bảng | **12 bảng** (+ `password_reset_token`, `system_setting`) | UC-03 quên MK; hướng dẫn CK trên vé PendingPayment |
| 3 | Unique “1 đăng ký hiệu lực / user+event” không mô tả cơ chế | Cột `active_slot TINYINT NULL` + `UNIQUE(user_id, event_id, active_slot)` | MySQL không có partial unique index chuẩn |
| 4 | BR-19 ghi chú điều chỉnh phiếu (không có cột) | `adjustment_note`, `adjusted_by`, `adjusted_at` trên `receipt` / `payout` | Không sửa số tiền đã lập |
| 5 | `qr_token` VARCHAR(64) | Giữ; sinh 64 hex / UUID không dùng `id` | NFR-02 |
| 6 | Guest là role | Không lưu GUEST | Đúng BRD: khách = chưa đăng nhập |
| 7 | Thiết lập sự kiện gộp trong `event` | Giữ gộp (không tách `event_setting`) | Đủ cho v1, giảm join |
| 8 | Đếm chỗ = PendingPayment + Confirmed + CheckedIn | Giữ; enforce trong transaction + khóa hàng `event` | NFR-04; Waitlisted không chiếm chỗ |

### 2.1 Áp dụng coding convention (SQL) có chọn lọc

**Có cập nhật PLAN-DB theo convention** — nhưng không copy nguyên si (một số rule phục vụ hệ thống lớn / MyBatis, không khớp Spring JPA + EventHub).

| Quy tắc convention | EventHub |
| --- | --- |
| Tên bảng/cột `snake_case` chữ thường | **Áp dụng** |
| Boolean cột `is_xxx` | **Áp dụng** (`is_active`, `is_visible`, …); MySQL `BOOLEAN` = `TINYINT(1)` |
| Không dùng `FLOAT`/`DOUBLE` cho tiền | **Áp dụng** — tiền `BIGINT` VNĐ (không dùng `DECIMAL` vì chỉ số nguyên đồng) |
| `varchar` ≤ 5000; mô tả dài dùng `TEXT` | **Áp dụng** (`events.description` = TEXT) |
| Đặt tên index: `pk_` / `uk_` / `idx_` | **Áp dụng** — catalog mục 5 |
| Unique khi nghiệp vụ cho phép | **Áp dụng** (email, code, qr, PT/PC, active_slot…) |
| Index phục vụ WHERE / ORDER BY / JOIN | **Áp dụng** — catalog mục 5 |
| Composite: cột phân biệt cao / equality bên trái | **Áp dụng** (vd. `(event_id, status, registered_at)`) |
| Tránh hàm trên cột index trong WHERE | Ghi chú cho BE/JPQL |
| JOIN ≤ 3 bảng khi có thể; cột JOIN cùng kiểu + có index | Mục tiêu thiết kế truy vấn |
| Khuyến nghị ≤ ~5 index phụ / bảng | Áp dụng; bảng nóng `registrations` được **nới** có kiểm soát (mục 5) |
| Tên bảng số ít | **Không theo** — giữ số nhiều (`users`, `events`) khớp Spring/PLAN-BE |
| Cột bắt buộc `gmt_create` / `gmt_modified` | **Không theo tên** — dùng `created_at` / `updated_at` / `created_by` / `updated_by` (khớp `AbstractAuditEntity` đầy đủ) |
| Mọi số không âm = `UNSIGNED` | **Không bắt buộc** — tránh lệch kiểu với Java `Long`/`Integer` |
| Prefix tên bảng theo app (`eventhub_*`) | **Không** — schema riêng DB `eventhub` là đủ |

ORM MyBatis/`${}` trong PDF **không áp** — EventHub dùng JPA + parameterized queries.

---

## 3. ERD

```mermaid
erDiagram
  users ||--o{ events : creates
  users ||--o{ registrations : owns
  users ||--o{ receipts : creates
  users ||--o{ payouts : creates
  users ||--o{ reputation_logs : has
  users ||--o{ password_reset_tokens : has
  users ||--o{ audit_logs : acts
  categories ||--o{ events : classifies
  events ||--o{ registrations : has
  events ||--o{ email_logs : relates
  registrations ||--o| receipts : has
  registrations ||--o| payouts : has
  registrations ||--o| feedbacks : has
  registrations ||--o{ email_logs : relates
  registrations ||--o{ reputation_logs : relates
  receipts ||--o| payouts : refunds_from

  users {
    BIGINT id PK
    VARCHAR email UK
    VARCHAR role
    INT reputation_point
    DATE blocked_until
    BOOLEAN is_active
  }

  categories {
    BIGINT id PK
    VARCHAR name UK
    BOOLEAN is_visible
  }

  events {
    BIGINT id PK
    BIGINT category_id FK
    BIGINT created_by FK
    VARCHAR status
    BIGINT ticket_price
    INT capacity
  }

  registrations {
    BIGINT id PK
    VARCHAR code UK
    VARCHAR qr_token UK
    BIGINT user_id FK
    BIGINT event_id FK
    VARCHAR status
    TINYINT active_slot
  }

  receipts {
    BIGINT id PK
    VARCHAR code UK
    BIGINT registration_id UK
    BIGINT amount
  }

  payouts {
    BIGINT id PK
    VARCHAR code UK
    BIGINT registration_id UK
    BIGINT receipt_id FK
  }

  feedbacks {
    BIGINT id PK
    BIGINT registration_id UK
    TINYINT rating
  }

  reputation_logs {
    BIGINT id PK
    BIGINT user_id FK
    BIGINT registration_id FK
    INT point_change
  }

  email_logs {
    BIGINT id PK
    VARCHAR email_type
    VARCHAR send_status
  }

  audit_logs {
    BIGINT id PK
    BIGINT created_by FK
    VARCHAR action
  }

  password_reset_tokens {
    BIGINT id PK
    BIGINT user_id FK
    VARCHAR token_hash UK
    DATETIME expires_at
  }

  system_settings {
    VARCHAR setting_key PK
    TEXT setting_value
  }
```

**Quy ước tên bảng:** số nhiều tiếng Anh (`users`, `events`, …) để khớp Spring Data JPA. SRS dùng số ít — map 1-1 về nghĩa.

---

## 4. Chi tiết bảng

### 4.0 Cột audit chung (`AbstractAuditEntity`)

**Mọi bảng** (kể cả log / settings / counters) đều có đủ:

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| `created_at` | DATETIME(3) | NOT NULL |
| `updated_at` | DATETIME(3) | NOT NULL — insert = `created_at`; mỗi UPDATE ghi đè |
| `created_by` | BIGINT FK → `users.id` | **NULL** được phép — hệ thống/scheduler/seed chưa có actor |
| `updated_by` | BIGINT FK → `users.id` | **NULL** được phép — tương tự |

Kèm `id BIGINT AUTO_INCREMENT PK` trừ `system_settings` (PK = `setting_key`) và `daily_counters` (PK ghép `(kind, day)`).

**Quy tắc gán (BE):**

- Có JWT → `created_by` / `updated_by` = `SecurityUtils.currentUserId()`.
- Scheduler / job / mail nền → để `NULL` (không bịa user).
- Đăng ký tài khoản mới: sau insert, set `created_by` = `id` của chính user đó (self).
- DTO **không** nhận các cột này từ client.
- Cột nghiệp vụ riêng (`checked_in_by`, `cancelled_by`, `adjusted_by`) **giữ thêm** — không thay `created_by`/`updated_by`.

Mỗi bảng thêm index FK: `idx_<table>_created_by`, `idx_<table>_updated_by` (trừ khi đã liệt kê tương đương ở mục 5).

### 4.1 `users`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| full_name | VARCHAR(100) | NOT NULL |
| email | VARCHAR(150) | NOT NULL, UNIQUE |
| phone | VARCHAR(15) | NOT NULL |
| password_hash | VARCHAR(255) | NOT NULL (BCrypt) |
| role | ENUM('ATTENDEE','CASHIER','CHECKIN','ADMIN') | NOT NULL, DEFAULT 'ATTENDEE' |
| reputation_point | INT | NOT NULL, DEFAULT 0 (có thể âm) |
| blocked_until | DATE | NULL — hết khóa đăng ký sự kiện miễn phí |
| is_active | BOOLEAN | NOT NULL, DEFAULT TRUE |
| + audit §4.0 | | `created_by`/`updated_by` NULL hoặc self |

Index: xem mục 5 (catalog).

### 4.2 `categories`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| name | VARCHAR(100) | NOT NULL, UNIQUE |
| description | VARCHAR(255) | NULL |
| is_visible | BOOLEAN | NOT NULL, DEFAULT TRUE |
| + audit §4.0 | | |

Ẩn thay vì xóa khi đang được `events` tham chiếu (MSG-42).

### 4.3 `events`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| title | VARCHAR(200) | NOT NULL |
| description | TEXT | NULL |
| cover_image | VARCHAR(255) | NULL — path tương đối |
| category_id | BIGINT FK → categories | NOT NULL |
| format | ENUM('OFFLINE','ONLINE') | NOT NULL, DEFAULT 'OFFLINE' |
| location | VARCHAR(255) | NULL — bắt buộc nếu OFFLINE (app) |
| online_link | VARCHAR(255) | NULL — bắt buộc nếu ONLINE (app) |
| start_at | DATETIME(3) | NOT NULL |
| end_at | DATETIME(3) | NOT NULL — app: end_at > start_at |
| register_open_at | DATETIME(3) | NULL — mặc định lúc Publish |
| register_close_at | DATETIME(3) | NULL — mặc định = start_at |
| ticket_price | BIGINT | NOT NULL, DEFAULT 0, ≥ 0 |
| capacity | INT | NOT NULL, > 0 |
| hold_hours | INT | NOT NULL, DEFAULT 48 — 1…168 |
| waitlist_enabled | BOOLEAN | NOT NULL, DEFAULT TRUE |
| reminder_enabled | BOOLEAN | NOT NULL, DEFAULT TRUE |
| reminder_hours_1 | INT | NOT NULL, DEFAULT 24 — 1…168 |
| reminder_hours_2 | INT | NULL — mốc 2 |
| self_cancel_enabled | BOOLEAN | NOT NULL, DEFAULT TRUE |
| self_cancel_before_hours | INT | NOT NULL, DEFAULT 0 — ≥ 0 |
| checkin_open_minutes | INT | NOT NULL, DEFAULT 60 — ≥ 0 |
| feedback_enabled | BOOLEAN | NOT NULL, DEFAULT TRUE |
| noshow_penalty_enabled | BOOLEAN | NOT NULL, DEFAULT TRUE — chỉ meaningful khi price = 0 |
| status | ENUM('DRAFT','PUBLISHED','HIDDEN','ONGOING','COMPLETED','CANCELLED') | NOT NULL, DEFAULT 'DRAFT' |
| cancel_reason | VARCHAR(255) | NULL — bắt buộc khi CANCELLED |
| + audit §4.0 | | `created_by` = Admin tạo sự kiện (NOT NULL khi tạo từ API) |

Index: xem mục 5. Tìm theo tiêu đề v1 dùng `LIKE` / prefix; FULLTEXT `title` chỉ thêm nếu đo được chậm.

**Khóa sau khi có registration (app):** `ticket_price`, `format` không sửa; `capacity` ≥ số chỗ đang dùng.

### 4.4 `registrations`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| code | VARCHAR(20) | NOT NULL, UNIQUE — mã CK / tra cứu |
| qr_token | VARCHAR(64) | NOT NULL, UNIQUE — payload QR |
| user_id | BIGINT FK → users | NOT NULL |
| event_id | BIGINT FK → events | NOT NULL |
| status | ENUM(…) | NOT NULL — xem §5.2 |
| amount_due | BIGINT | NOT NULL — chốt = ticket_price lúc đăng ký |
| hold_expires_at | DATETIME(3) | NULL — chỉ PENDING_PAYMENT |
| registered_at | DATETIME(3) | NOT NULL — thứ tự waitlist |
| checked_in_at | DATETIME(3) | NULL |
| checked_in_by | BIGINT FK → users | NULL |
| cancel_reason | VARCHAR(255) | NULL |
| cancelled_by | BIGINT FK → users | NULL |
| active_slot | TINYINT | NULL hoặc `1` — xem dưới |
| + audit §4.0 | | `created_by` thường = `user_id` (tự ĐK) hoặc NULL khi đôn bởi job |

**ENUM status:**  
`WAITLISTED`, `PENDING_PAYMENT`, `CONFIRMED`, `CHECKED_IN`, `NO_SHOW`, `CANCELLED`, `EXPIRED`, `REFUND_PENDING`, `REFUNDED`.

**`active_slot` (BR-02):**

- Trạng thái còn hiệu lực: `WAITLISTED`, `PENDING_PAYMENT`, `CONFIRMED`, `CHECKED_IN`, `REFUND_PENDING` → set `active_slot = 1`.
- Trạng thái kết thúc: `CANCELLED`, `EXPIRED`, `REFUNDED`, `NO_SHOW` → set `active_slot = NULL`.
- `uk_reg_user_event_active (user_id, event_id, active_slot)` — nhiều NULL được phép trong MySQL InnoDB → cho phép đăng ký lại sau khi kết thúc. Chi tiết index khác: mục 5.

**Chỗ đã dùng (BR-03):**  
`COUNT(*) WHERE event_id = ? AND status IN ('PENDING_PAYMENT','CONFIRMED','CHECKED_IN')`.

### 4.5 `receipts` (phiếu thu)

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| code | VARCHAR(25) | NOT NULL, UNIQUE — `PT-YYYYMMDD-xxxx` |
| registration_id | BIGINT FK | NOT NULL, UNIQUE (BR-07) |
| amount | BIGINT | NOT NULL = registration.amount_due |
| method | ENUM('CASH','TRANSFER') | NOT NULL |
| transaction_ref | VARCHAR(100) | NULL |
| note | VARCHAR(255) | NULL |
| adjustment_note | VARCHAR(500) | NULL — BR-19 |
| adjusted_by | BIGINT FK → users | NULL |
| adjusted_at | DATETIME(3) | NULL |
| + audit §4.0 | | `created_by` = thu ngân lập phiếu (NOT NULL khi lập từ API) |

Không UPDATE/DELETE số tiền / method sau khi lập. Chỉ bổ sung ghi chú điều chỉnh (`updated_by` = người sửa note). Index: mục 5.

### 4.6 `payouts` (phiếu chi)

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| code | VARCHAR(25) | NOT NULL, UNIQUE — `PC-YYYYMMDD-xxxx` |
| registration_id | BIGINT FK | NOT NULL, UNIQUE |
| receipt_id | BIGINT FK → receipts | NOT NULL |
| amount_received | BIGINT | NOT NULL |
| penalty_amount | BIGINT | NOT NULL — 0 ≤ penalty ≤ amount_received |
| refund_amount | BIGINT | NOT NULL = amount_received − penalty |
| penalty_reason | VARCHAR(255) | NULL — bắt buộc nếu penalty > 0 |
| method | ENUM('CASH','TRANSFER') | NOT NULL |
| transaction_ref | VARCHAR(100) | NULL |
| adjustment_note | VARCHAR(500) | NULL |
| adjusted_by | BIGINT FK → users | NULL |
| adjusted_at | DATETIME(3) | NULL |
| + audit §4.0 | | `created_by` = thu ngân lập PC |

Index: mục 5.

### 4.7 `feedbacks`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| registration_id | BIGINT FK | NOT NULL, UNIQUE (BR-17) |
| rating | TINYINT | NOT NULL — 1…5 |
| comment | VARCHAR(500) | NULL |
| + audit §4.0 | | |

Điểm TB sự kiện = `AVG(rating)` join registration → event (tính lúc đọc hoặc cache cột `events.avg_rating` tùy chọn sau).

### 4.8 `reputation_logs`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| user_id | BIGINT FK | NOT NULL |
| registration_id | BIGINT FK | NULL |
| point_change | INT | NOT NULL — thường −1 |
| reason | VARCHAR(255) | NOT NULL |
| + audit §4.0 | | Job NoShow → `created_by` NULL |

Index: mục 5 — đếm NoShow 90 ngày (BR-16).

### 4.9 `email_logs`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| email_type | VARCHAR(20) | NOT NULL — EM-01…EM-12 |
| recipient | VARCHAR(150) | NOT NULL |
| registration_id | BIGINT FK | NULL |
| event_id | BIGINT FK | NULL |
| reminder_mark | VARCHAR(20) | NOT NULL — `'ONCE'` / `'R1'` / `'R2'` |
| send_status | ENUM('SENT','FAILED','SKIPPED') | NOT NULL |
| error_message | VARCHAR(500) | NULL — bổ sung so với SRS để debug |
| + audit §4.0 | | Thường `created_by` NULL (gửi nền) |

**Unique chống trùng nhắc (NFR-09):** `uk_email_type_reg_mark` — xem mục 5.

### 4.10 `audit_logs`

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| action | VARCHAR(50) | NOT NULL |
| object_type | VARCHAR(30) | NOT NULL |
| object_id | BIGINT | NOT NULL |
| before_data | JSON | NULL |
| after_data | JSON | NULL |
| + audit §4.0 | | **`created_by` = người/ hệ thống thực hiện** (thay `actor_id` cũ); append-only → không UPDATE, `updated_by` luôn NULL |

Index: mục 5. Đã **bỏ cột `actor_id`** — dùng `created_by` thống nhất với `AbstractAuditEntity`.

### 4.11 `password_reset_tokens` (bổ sung)

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| user_id | BIGINT FK → users | NOT NULL |
| token_hash | VARCHAR(64) | NOT NULL, UNIQUE — hash SHA-256 của token gửi email |
| expires_at | DATETIME(3) | NOT NULL — +60 phút |
| used_at | DATETIME(3) | NULL — one-time |
| + audit §4.0 | | Tạo token: `created_by` NULL hoặc = `user_id`; dùng token: set `updated_by` |

Index: mục 5.

### 4.12 `system_settings` (bổ sung)

| Cột | Kiểu | Ràng buộc |
| --- | --- | --- |
| setting_key | VARCHAR(100) | PK |
| setting_value | TEXT | NOT NULL |
| description | VARCHAR(255) | NULL |
| + audit §4.0 | | Seed: `created_by`/`updated_by` NULL hoặc admin |

Seed keys ví dụ:

- `org.name`, `org.address`, `payment.bank_name`, `payment.account_no`, `payment.account_name`, `payment.transfer_note_template` (`Nội dung CK: {code}`).

Có thể thay bằng env Spring — bảng này giúp Admin sửa mà không redeploy (tùy chọn v1.1). **v1 mặc định: seed + đọc từ DB; Admin chưa cần UI sửa.**

---

## 5. Catalog Index (bắt buộc trong `schema.sql`)

### 5.1 Quy ước đặt tên

| Loại | Tiền tố | Ví dụ |
| --- | --- | --- |
| Primary key | `pk_` (hoặc implicit `PRIMARY`) | `pk_users` / `PRIMARY KEY (id)` |
| Unique | `uk_` | `uk_users_email` |
| Secondary | `idx_` | `idx_events_status_start` |

- Mọi FK: cột phía con **phải có index** (InnoDB yêu cầu; khai báo rõ trong V1, không dựa ngầm).
- Không bọc cột index bằng hàm trong WHERE (`DATE(created_at)` …) — so sánh range trên cột gốc.
- Tránh `LIKE '%…%'` trên cột có index; tìm title dùng `LIKE 'prefix%'` hoặc FULLTEXT sau khi đo.
- Mục tiêu ≤ ~5 index phụ/bảng; `registrations` được nới vì là bảng nóng (lookup + scheduler + waitlist).

### 5.2 Bảng kê index theo bảng

**`users`**

| Tên | Cột | Loại | Phục vụ truy vấn / UC |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_users_email` | `email` | UK | Login, đăng ký (UC-01/02) |
| `idx_users_role_active` | `(role, is_active)` | IDX | Admin lọc user (UC-21) |
| `idx_users_phone` | `phone` | IDX | Thu ngân tra cứu theo SĐT (UC-12) |

**`categories`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_categories_name` | `name` | UK | Không trùng tên (UC-20) |
| `idx_categories_visible` | `is_visible` | IDX | Dropdown danh mục công khai |

**`events`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `idx_events_category_id` | `category_id` | IDX/FK | Lọc theo danh mục (UC-06) |
| `idx_events_created_by` | `created_by` | IDX/FK | Audit + Admin tạo |
| `idx_events_updated_by` | `updated_by` | IDX/FK | Audit |
| `idx_events_status_start` | `(status, start_at)` | IDX | Home upcoming, check-in list, scheduler chuyển trạng thái (UC-05/16/25) |
| `idx_events_status_register` | `(status, register_open_at, register_close_at)` | IDX | Lọc “đang mở ĐK” / home |

Ghi chú: 2 index status-* phục vụ pattern khác nhau; nếu sau EXPLAIN thấy thừa, gộp/bỏ một cái trong bản sửa `schema.sql` tiếp theo.

**`registrations`** (bảng nóng — vượt nhẹ ngưỡng 5 index phụ)

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_registrations_code` | `code` | UK | CK / thu ngân / chi tiết vé |
| `uk_registrations_qr_token` | `qr_token` | UK | Check-in quét QR (UC-16) |
| `uk_reg_user_event_active` | `(user_id, event_id, active_slot)` | UK | BR-02 một lượt hiệu lực |
| `idx_reg_event_status_registered` | `(event_id, status, registered_at)` | IDX | Đếm chỗ, waitlist FIFO, admin list theo event (BR-03/08, UC-19) |
| `idx_reg_user_status` | `(user_id, status)` | IDX | Vé của tôi (UC-09) |
| `idx_reg_status_hold` | `(status, hold_expires_at)` | IDX | Scheduler hết hạn giữ chỗ (UC-25); cashier filter PendingPayment |
| `idx_reg_checked_in_by` | `checked_in_by` | IDX/FK | FK |

**`receipts`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_receipts_code` | `code` | UK | Tra cứu / in phiếu PT |
| `uk_receipts_registration_id` | `registration_id` | UK | BR-07 một phiếu thu / lượt |
| `idx_receipts_created_at` | `created_at` | IDX | Sổ thu chi lọc ngày (UC-15) |
| `idx_receipts_created_by` | `created_by` | IDX/FK | Audit / thu ngân |
| `idx_receipts_updated_by` | `updated_by` | IDX/FK | Audit |

**`payouts`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_payouts_code` | `code` | UK | Tra cứu PC |
| `uk_payouts_registration_id` | `registration_id` | UK | Một phiếu chi / lượt |
| `idx_payouts_receipt_id` | `receipt_id` | IDX/FK | Tham chiếu PT gốc |
| `idx_payouts_created_at` | `created_at` | IDX | Sổ thu chi lọc ngày |
| `idx_payouts_created_by` | `created_by` | IDX/FK | Audit |
| `idx_payouts_updated_by` | `updated_by` | IDX/FK | Audit |

**`feedbacks`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_feedbacks_registration_id` | `registration_id` | UK | BR-17 một đánh giá / lượt |

**`reputation_logs`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `idx_rep_user_created` | `(user_id, created_at)` | IDX | Đếm NoShow 90 ngày (UC-26) |
| `idx_rep_registration_id` | `registration_id` | IDX/FK | — |

**`email_logs`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_email_type_reg_mark` | `(email_type, registration_id, reminder_mark)` | UK | Chống gửi trùng (NFR-09) |
| `idx_email_event_id` | `event_id` | IDX/FK | — |
| `idx_email_recipient` | `recipient` | IDX | Debug / hỗ trợ |

**`audit_logs`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `idx_audit_object` | `(object_type, object_id)` | IDX | Tra cứu theo đối tượng |
| `idx_audit_created` | `created_at` | IDX | Lọc thời gian |
| `idx_audit_created_by` | `created_by` | IDX/FK | Actor (= AbstractAuditEntity) |
| `idx_audit_updated_by` | `updated_by` | IDX/FK | — |

**`password_reset_tokens`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `id` | PK | — |
| `uk_prt_token_hash` | `token_hash` | UK | Đổi MK theo link (UC-03) |
| `idx_prt_user_id` | `user_id` | IDX/FK | — |

**`system_settings`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `setting_key` | PK | Đọc key nhanh |

**`daily_counters`**

| Tên | Cột | Loại | Phục vụ |
| --- | --- | --- | --- |
| PRIMARY | `(kind, day)` | PK | Sinh số PT/PC theo ngày |

### 5.3 Checklist khi viết `schema.sql`

- [ ] Mọi `uk_*` / `idx_*` trong bảng trên được tạo (tên khớp).
- [ ] EXPLAIN các câu: login by email; list events by status+start; count seats by event+status; expire hold; scan by qr_token; ledger by created_at.
- [ ] Không tạo index trùng hoàn toàn với tiền tố trái của index khác (trừ khi đo được lợi ích).

---

## 6. Vòng đời trạng thái

### 6.1 Event

| Từ | Sang | Ai |
| --- | --- | --- |
| (mới) | DRAFT | Admin tạo |
| DRAFT | PUBLISHED | Admin đăng (đủ field bắt buộc) |
| PUBLISHED | HIDDEN | Admin ẩn |
| HIDDEN | PUBLISHED | Admin hiện lại |
| PUBLISHED | ONGOING | Scheduler — đến `start_at` |
| ONGOING | COMPLETED | Scheduler — đến `end_at` |
| DRAFT / PUBLISHED / HIDDEN | CANCELLED | Admin hủy + lý do |
| DRAFT (chưa có reg) | (xóa cứng) | Admin xóa |

Không chuyển từ ONGOING/COMPLETED về PUBLISHED. Vé cũ vẫn hiệu lực khi HIDDEN.

### 6.2 Registration

```mermaid
stateDiagram-v2
  [*] --> CONFIRMED: free_and_seat
  [*] --> PENDING_PAYMENT: paid_and_seat
  [*] --> WAITLISTED: full_waitlist_on

  WAITLISTED --> CONFIRMED: promote_free
  WAITLISTED --> PENDING_PAYMENT: promote_paid
  WAITLISTED --> CANCELLED: cancel_or_event_cancel

  PENDING_PAYMENT --> CONFIRMED: cashier_receipt
  PENDING_PAYMENT --> EXPIRED: hold_timeout
  PENDING_PAYMENT --> CANCELLED: cancel_or_event_cancel

  CONFIRMED --> CANCELLED: cancel_free
  CONFIRMED --> REFUND_PENDING: cancel_paid_or_event_cancel
  CONFIRMED --> CHECKED_IN: checkin
  CONFIRMED --> NO_SHOW: event_completed

  REFUND_PENDING --> REFUNDED: cashier_payout

  CHECKED_IN --> [*]
  NO_SHOW --> [*]
  CANCELLED --> [*]
  EXPIRED --> [*]
  REFUNDED --> [*]
```

Trạng thái kết thúc: `EXPIRED`, `CANCELLED`, `REFUNDED`, `CHECKED_IN`, `NO_SHOW`.

---

## 7. Quy tắc sinh mã

| Loại | Format | Ghi chú |
| --- | --- | --- |
| Registration `code` | `EH` + `yyMMdd` + 6 hex ngẫu nhiên (vd `EH251215A1B2C3`) | UNIQUE; nội dung CK |
| `qr_token` | 64 hex (SecureRandom) | Không đoán được từ id |
| Receipt | `PT-YYYYMMDD-xxxx` | xxxx = sequence ngày (pad 4) |
| Payout | `PC-YYYYMMDD-xxxx` | Tương tự |

Sequence ngày: bảng phụ `daily_counters(kind, day, last_value)` hoặc `SELECT MAX` trong transaction + khóa — khuyến nghị **`daily_counters`** để tránh race.

```text
daily_counters(
  kind ENUM('PT','PC'),
  day DATE,
  last_value INT,
  -- + audit §4.0 (created_by/updated_by thường NULL — hệ thống)
  PRIMARY KEY (kind, day)
)
```

**Chọn `daily_counters` trong MySQL** (không Redis).

---

## 8. Toàn vẹn & concurrency

| Thao tác | Cách khóa |
| --- | --- |
| Đăng ký / đôn waitlist | `SELECT … FOR UPDATE` trên `events` WHERE id = ?; đếm chỗ; insert registration |
| Xác nhận thu | Lock registration; check `PENDING_PAYMENT` + chưa có receipt; insert receipt; update CONFIRMED |
| Check-in | Lock registration; check Confirmed + cửa sổ giờ + đúng event |
| Hết hạn giữ chỗ | Batch chọn `PENDING_PAYMENT` + `hold_expires_at < now`; update từng bản ghi trong transaction ngắn |
| Hủy sự kiện | Lock event; bulk cập nhật registrations theo BR-13 |

Isolation mặc định: `READ_COMMITTED` + explicit row lock đủ cho môn học / demo ~50 user đồng thời (NFR-07).

---

## 9. Seed dữ liệu demo (NFR-10)

| Role | Email (ví dụ) | Mật khẩu demo |
| --- | --- | --- |
| ADMIN | admin@eventhub.local | Admin@12345 |
| CASHIER | cashier@eventhub.local | Cashier@12345 |
| CHECKIN | checkin@eventhub.local | Checkin@12345 |
| ATTENDEE | attendee@eventhub.local | Attendee@12345 |

- 3–5 `categories` (Công nghệ, Văn hóa, Thể thao, …).
- Event A: miễn phí, waitlist bật, noshow penalty bật, PUBLISHED.
- Event B: có phí (vd 150.000đ), hold 48h, reminder bật, PUBLISHED.
- `system_settings`: thông tin CK demo.
- Không seed registration bắt buộc — tạo qua luồng test nghiệm thu.

---

## 10. Quản lý schema (không dùng Flyway)

**Cách làm đã chốt:** script SQL thủ công, chạy bằng MySQL client / Workbench / `mysql` CLI. Spring **không** dùng Flyway/Liquibase.

| File (dự kiến) | Vị trí | Nội dung |
| --- | --- | --- |
| `schema.sql` | `backend/src/main/resources/sql/schema.sql` (và/hoặc `docs/sql/`) | `CREATE DATABASE` + toàn bộ bảng + FK + **index mục 5** + `daily_counters` |
| `seed.sql` | cùng thư mục | Admin/Cashier/Checkin/Attendee demo, categories, 2 events, `system_settings` |

**JPA:** `spring.jpa.hibernate.ddl-auto=validate` (hoặc `none`) — Hibernate **không** tự tạo/sửa bảng; entity phải khớp `schema.sql`.

**Dev tùy chọn:** `spring.sql.init.mode=always` + `schema-locations` / `data-locations` chỉ trên profile `local` khi DB trống; môi trường demo/deploy vẫn ưu tiên chạy SQL tay một lần cho rõ ràng.

Charset: `utf8mb4` / `utf8mb4_unicode_ci`. Engine: InnoDB.

Khi đổi schema: sửa `schema.sql`, ghi chú thay đổi ngắn trong comment đầu file hoặc `docs/sql/CHANGELOG.md` đơn giản — **không** chuỗi V1/V2 Flyway.

---

## 11. Lộ trình DB (trong đợt full P1+P2)

1. Chốt ERD + ENUM + **catalog index mục 5**.
2. Viết `schema.sql` (+ `daily_counters` + tên `uk_*`/`idx_*`).
3. Viết `seed.sql`.
4. Gắn entity JPA khớp tên cột; `ddl-auto=validate`.
5. Kiểm thử ràng buộc + EXPLAIN các truy vấn nóng (mục 5.3).

**Không tách schema P1/P2** — cột feedback, reputation, email_log, password_reset có ngay từ đầu trong `schema.sql`.

---

## 12. Checklist nghiệm thu DB

- [ ] Unique email; unique registration code / qr_token / PT / PC.
- [ ] Không thể có 2 registration `active_slot=1` cùng user+event.
- [ ] Có thể đăng ký lại sau CANCELLED/EXPIRED.
- [ ] Receipt.registration_id unique; Payout tham chiếu đúng Receipt.
- [ ] Tiền BIGINT; không dùng FLOAT/DOUBLE cho VNĐ nguyên.
- [ ] Mọi index trong mục 5 có trong `schema.sql`; EXPLAIN login / list events / hold expiry / QR scan dùng được index.
- [ ] Mọi bảng có đủ `created_at`, `updated_at`, `created_by`, `updated_by` (mục 4.0); `audit_logs` dùng `created_by` (không còn `actor_id`).
- [ ] Chạy `schema.sql` + `seed.sql` trên MySQL 8 sạch thành công (không cần Flyway).
