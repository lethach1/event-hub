# EventHub – Userflow & luồng hệ thống

Tài liệu mô tả **thao tác theo từng vai trò** và **luồng nghiệp vụ toàn hệ thống**, bám code hiện tại (FE routes + BE state machine / scheduler).

Tham chiếu: [PLAN-FE.md](./PLAN-FE.md) · [PLAN-BE.md](./PLAN-BE.md) · [PLAN-DB.md](./PLAN-DB.md)

---

## 1. Tổng quan hệ thống

```mermaid
flowchart LR
  subgraph Actors
    G[Guest]
    A[ATTENDEE]
    C[CASHIER]
    K[CHECKIN]
    AD[ADMIN]
    S[Scheduler]
  end

  subgraph App
    FE[Frontend React]
    BE[Backend Spring Boot]
    DB[(MySQL)]
  end

  G --> FE
  A --> FE
  C --> FE
  K --> FE
  AD --> FE
  FE -->|"JWT /api/v1"| BE
  BE --> DB
  S -->|mỗi 5 phút| BE
```

| Role | Landing sau login | Mục tiêu chính |
| --- | --- | --- |
| Guest | `/` | Xem sự kiện; đăng ký / đăng nhập |
| ATTENDEE | `/` | Khám phá → đăng ký → thanh toán (nếu có) → dùng vé / check-in → đánh giá |
| CASHIER | `/cashier` | Thu tiền giữ chỗ; hoàn tiền; xem sổ thu chi |
| CHECKIN | `/check-in` | Chọn sự kiện → quét QR / nhập mã |
| ADMIN | `/admin` | Quản lý sự kiện, danh mục, user, báo cáo; có thể check-in & xem sổ |

---

## 2. Luồng xác thực (chung)

```mermaid
flowchart TD
  Start([Vào app]) --> Public["Trang chủ / Danh sách / Chi tiết SK"]
  Public --> NeedAuth{"Cần đăng nhập?"}
  NeedAuth -->|Không| Browse[Xem công khai]
  NeedAuth -->|Có| Login["/login"]
  Login --> AuthOK{"JWT hợp lệ?"}
  AuthOK -->|Không| Login
  AuthOK -->|Có| RoleRedirect{"Role?"}
  RoleRedirect -->|ATTENDEE| Home["/"]
  RoleRedirect -->|CASHIER| Cashier["/cashier"]
  RoleRedirect -->|CHECKIN| Checkin["/check-in"]
  RoleRedirect -->|ADMIN| Admin["/admin"]

  Reg["/register"] --> Login
  Forgot["/forgot-password"] --> Reset["/reset-password/:token"]
  Reset --> Login
  AnyAuth[User đã login] --> Profile["/profile"]
  Profile --> Logout["Đăng xuất → /login"]
```

**Bảo vệ route FE**

- `GuestOnly`: đã login thì redirect theo role.
- `RequireAuth`: chưa login → `/login`.
- `RequireRole`: sai role → `/403`.

---

## 3. Userflow theo vai trò

### 3.1 Guest (chưa đăng nhập)

```mermaid
flowchart TD
  G1["Trang chủ /"] --> G2["Danh sách /events"]
  G2 --> G3["Chi tiết /events/:id"]
  G3 --> G4{"Muốn đăng ký SK?"}
  G4 -->|Có| G5[Bắt đăng nhập]
  G5 --> G6["/login hoặc /register"]
  G4 -->|Không| G2
  G6 --> AttendeeFlow["→ ATTENDEE"]
```

| Thao tác | Route | Ghi chú |
| --- | --- | --- |
| Xem trang chủ | `/` | Public |
| Lọc / tìm sự kiện | `/events` | Query trên URL |
| Xem chi tiết | `/events/:id` | Nút đăng ký cần ATTENDEE |
| Đăng ký tài khoản | `/register` | Role mặc định ATTENDEE |
| Đăng nhập | `/login` | |
| Quên / đặt lại MK | `/forgot-password`, `/reset-password/:token` | |

---

### 3.2 ATTENDEE – Người tham dự

```mermaid
flowchart TD
  A0["Login → /"] --> A1[Khám phá sự kiện]
  A1 --> A2["/events/:id"]
  A2 --> A3{"Đăng ký?"}
  A3 -->|Có| A4[POST đăng ký]
  A4 --> Branch{"Kết quả chỗ / phí"}

  Branch -->|Còn chỗ + miễn phí| Confirmed[CONFIRMED + QR]
  Branch -->|Còn chỗ + có phí| Hold[PENDING_PAYMENT + hạn giữ chỗ]
  Branch -->|Hết chỗ + waitlist bật| Wait[WAITLISTED]
  Branch -->|Hết chỗ + không waitlist| Fail[MSG-10 từ chối]

  Hold --> Pay["Đến quầy / chờ CASHIER thu"]
  Pay --> Confirmed
  Wait --> Promote[Được đôn khi có chỗ]
  Promote --> Hold
  Promote --> Confirmed

  Confirmed --> Tickets["/my-tickets"]
  Tickets --> Detail["/my-tickets/:code"]
  Detail --> QR[Hiện QR tại cổng]
  Detail --> Cancel{"Hủy vé?"}
  Cancel -->|Chưa trả / miễn phí| Cancelled[CANCELLED]
  Cancel -->|Đã trả phí| RefundPend[REFUND_PENDING]
  RefundPend --> CashierRefund[Chờ CASHIER hoàn]
  CashierRefund --> Refunded[REFUNDED]

  Detail --> AfterEvent{"SK hoàn thành + đã check-in?"}
  AfterEvent -->|Có| Feedback["/my-tickets/:code/feedback"]
  Feedback --> Done([Kết thúc])
```

| Thao tác | Route / API | Trạng thái liên quan |
| --- | --- | --- |
| Đăng ký sự kiện | Chi tiết SK → đăng ký | `PENDING_PAYMENT` / `CONFIRMED` / `WAITLISTED` |
| Xem vé của tôi | `/my-tickets` | Lọc theo status |
| Chi tiết vé + QR | `/my-tickets/:code` | QR chỉ hữu dụng khi `CONFIRMED` |
| Hủy / rời waitlist | Chi tiết vé | → `CANCELLED` hoặc `REFUND_PENDING` |
| Đánh giá | `/my-tickets/:code/feedback` | Sau sự kiện |
| Hồ sơ | `/profile` | Cập nhật TT / đổi MK |

**Nhánh hủy (tóm tắt)**

- `WAITLISTED` / `PENDING_PAYMENT` → `CANCELLED` (giải phóng chỗ / hết hold).
- `CONFIRMED` + `amount_due > 0` → `REFUND_PENDING` (giữ slot đến khi hoàn).
- `CONFIRMED` miễn phí → `CANCELLED`.

---

### 3.3 CASHIER – Thu ngân

```mermaid
flowchart TD
  C0["Login → /cashier"] --> C1[Tra cứu đăng ký chờ thu]
  C1 --> C2["/cashier/payments/:code"]
  C2 --> C3["Xác nhận thu CASH / TRANSFER"]
  C3 --> C4["PENDING_PAYMENT → CONFIRMED"]
  C4 --> Receipt["Tạo phiếu thu PT-"]

  C0 --> R1["/cashier/refunds"]
  R1 --> R2["/cashier/refunds/:code"]
  R2 --> R3[Xác nhận hoàn + penalty nếu có]
  R3 --> R4["REFUND_PENDING → REFUNDED"]
  R4 --> Payout["Tạo phiếu chi PC-"]

  C0 --> L1["/ledger"]
  L1 --> L2["/ledger/:voucherCode"]
```

| Thao tác | Route | Trạng thái |
| --- | --- | --- |
| Tra cứu chờ thu | `/cashier` | `PENDING_PAYMENT` |
| Xác nhận thanh toán | `/cashier/payments/:code` | → `CONFIRMED` + receipt |
| Danh sách chờ hoàn | `/cashier/refunds` | `REFUND_PENDING` |
| Xác nhận hoàn | `/cashier/refunds/:code` | → `REFUNDED` + payout |
| Sổ thu chi | `/ledger`, chi tiết phiếu | Chỉ xem / đối soát |

Admin **không** có menu thu/hoàn; chỉ CASHIER thao tác thu–chi.

---

### 3.4 CHECKIN – Nhân viên check-in

```mermaid
flowchart TD
  K0["Login → /check-in"] --> K1["Chọn sự kiện đang diễn ra / cửa sổ check-in"]
  K1 --> K2["/check-in/:eventId"]
  K2 --> K3{"Quét QR hoặc nhập mã/token"}
  K3 --> Rules[CheckInRuleEngine]
  Rules -->|Hợp lệ| OK["CONFIRMED → CHECKED_IN"]
  Rules -->|Vi phạm| MSG["MSG-30..37 từ chối"]
```

| Thao tác | Route | Ghi chú |
| --- | --- | --- |
| Chọn sự kiện | `/check-in` | Role CHECKIN hoặc ADMIN |
| Quét / nhập tay | `/check-in/:eventId` | Ưu tiên mobile; luôn có ô nhập tay |
| Kết quả | Toast / thông báo | Thành công hoặc mã lỗi nghiệp vụ |

Cửa sổ check-in: `[start_at - checkin_open_minutes, end_at]`.

---

### 3.5 ADMIN – Quản trị

```mermaid
flowchart TD
  AD0["Login → /admin"] --> Dash[Dashboard]
  AD0 --> Ev["/admin/events"]
  Ev --> Form["/admin/events/:id hoặc new"]
  Form --> Actions{"Thao tác SK"}
  Actions --> Pub[Publish]
  Actions --> Hide[Hide]
  Actions --> Can[Cancel]
  Actions --> Clone[Clone]
  Actions --> Del[Xóa DRAFT]

  Ev --> Regs["/admin/events/:id/registrations"]
  Regs --> Export["Export Excel / báo cáo"]

  AD0 --> Cat["/admin/categories"]
  AD0 --> Users["/admin/users"]
  Users --> Active["Bật/tắt tài khoản"]
  Users --> Unblock[Gỡ chặn đăng ký uy tín]

  AD0 --> Ledger["/ledger"]
  AD0 --> Checkin["/check-in"]
```

| Thao tác | Route | Ghi chú |
| --- | --- | --- |
| Dashboard | `/admin` | Tổng quan |
| CRUD sự kiện | `/admin/events`, form | Publish / ẩn / hủy / clone |
| Người đăng ký + báo cáo | `/admin/events/:id/registrations` | Export xlsx |
| Danh mục | `/admin/categories` | |
| Người dùng | `/admin/users` | Tạo staff, active, unblock |
| Sổ thu chi (xem) | `/ledger` | Không thu/hoàn |
| Check-in hỗ trợ | `/check-in` | Giống CHECKIN |

**Hủy sự kiện (ADMIN)** ảnh hưởng đăng ký:

- `CONFIRMED` đã thu → `REFUND_PENDING` (phạt 0).
- Các trạng thái phù hợp khác → `CANCELLED`.

---

## 4. Luồng toàn hệ thống (end-to-end)

Luồng “happy path” sự kiện **có phí**:

```mermaid
sequenceDiagram
  actor Att as ATTENDEE
  actor Cas as CASHIER
  actor Chk as CHECKIN
  actor Adm as ADMIN
  participant Sys as Scheduler
  participant BE as Backend

  Adm->>BE: Tạo SK DRAFT → Publish
  Att->>BE: Đăng ký (còn chỗ)
  BE-->>Att: PENDING_PAYMENT + hold
  Att->>Cas: Đến quầy / cung cấp mã ĐK
  Cas->>BE: Confirm payment
  BE-->>Att: CONFIRMED + email + QR
  Sys->>BE: PUBLISHED → ONGOING khi tới giờ
  Att->>Chk: Đưa QR
  Chk->>BE: Scan
  BE-->>Att: CHECKED_IN
  Sys->>BE: ONGOING → COMPLETED
  Att->>BE: Gửi feedback
```

Luồng **miễn phí** bỏ bước thu tiền: đăng ký → thẳng `CONFIRMED`.

Luồng **hết chỗ + waitlist**:

```mermaid
sequenceDiagram
  actor Att as ATTENDEE
  participant BE as Backend
  participant Sys as Scheduler

  Att->>BE: Đăng ký khi hết chỗ
  BE-->>Att: WAITLISTED
  Note over BE: Có chỗ trống - hủy, hết hạn hold, hoặc hoàn
  Sys->>BE: Promote waitlist
  alt SK có phí
    BE-->>Att: PENDING_PAYMENT
  else miễn phí
    BE-->>Att: CONFIRMED
  end
```

---

## 5. Máy trạng thái

### 5.1 Registration

```mermaid
stateDiagram-v2
  [*] --> WAITLISTED: hết chỗ + waitlist
  [*] --> PENDING_PAYMENT: còn chỗ + có phí
  [*] --> CONFIRMED: còn chỗ + miễn phí

  WAITLISTED --> PENDING_PAYMENT: promote + có phí
  WAITLISTED --> CONFIRMED: promote + miễn phí
  WAITLISTED --> CANCELLED: rời hoặc hủy

  PENDING_PAYMENT --> CONFIRMED: CASHIER thu
  PENDING_PAYMENT --> EXPIRED: hết hạn hold (scheduler)
  PENDING_PAYMENT --> CANCELLED: tự hủy

  CONFIRMED --> CHECKED_IN: quét QR hợp lệ
  CONFIRMED --> NO_SHOW: SK xong, chưa check-in (scheduler)
  CONFIRMED --> REFUND_PENDING: tự hủy đã trả hoặc hủy SK
  CONFIRMED --> CANCELLED: hủy miễn phí hoặc hủy SK

  REFUND_PENDING --> REFUNDED: CASHIER hoàn

  CHECKED_IN --> [*]
  NO_SHOW --> [*]
  CANCELLED --> [*]
  EXPIRED --> [*]
  REFUNDED --> [*]
```

### 5.2 Event

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> PUBLISHED: Admin publish
  DRAFT --> CANCELLED: Admin cancel hoặc xóa nghiệp vụ

  PUBLISHED --> HIDDEN: Admin hide
  HIDDEN --> PUBLISHED: Publish lại
  PUBLISHED --> ONGOING: Scheduler (tới start_at)
  PUBLISHED --> CANCELLED: Admin cancel
  HIDDEN --> CANCELLED: Admin cancel

  ONGOING --> COMPLETED: Scheduler (qua end_at)

  COMPLETED --> [*]
  CANCELLED --> [*]
```

---

## 6. Tự động hóa hệ thống (Scheduler)

Chạy định kỳ (~5 phút), idempotent:

```mermaid
flowchart TD
  Job[runAll] --> J1["Expire hold PENDING_PAYMENT → EXPIRED"]
  J1 --> Promote1[Promote waitlist nếu có chỗ]
  Job --> J2[Promote waitlist còn chỗ]
  Job --> J3["PUBLISHED → ONGOING"]
  Job --> J4["ONGOING → COMPLETED"]
  Job --> J5["CONFIRMED còn lại → NO_SHOW"]
  J5 --> Rep["Uy tín: free + no-show penalty"]
  Job --> J6[Gửi reminder + chống trùng email_log]
```

| Job | Hiệu ứng |
| --- | --- |
| Expire holds | Giải phóng chỗ → có thể đôn waitlist |
| Promote waitlist | `WAITLISTED` → `PENDING_PAYMENT` / `CONFIRMED` |
| Start / complete events | Đổi trạng thái sự kiện theo thời gian |
| Mark no-show | `CONFIRMED` → `NO_SHOW`; có thể trừ điểm / chặn đăng ký |
| Reminders | Email nhắc trước sự kiện |

---

## 7. Ma trận quyền × màn hình

| Màn hình | Guest | ATTENDEE | CASHIER | CHECKIN | ADMIN |
| --- | :---: | :---: | :---: | :---: | :---: |
| Trang chủ / danh sách / chi tiết SK | ✓ | ✓ | —* | —* | —* |
| Đăng ký / đăng nhập / quên MK | ✓ | | | | |
| Hồ sơ | | ✓ | ✓ | ✓ | ✓ |
| Vé của tôi / đánh giá | | ✓ | | | |
| Tra cứu thu / xác nhận thu | | | ✓ | | |
| Hoàn tiền | | | ✓ | | |
| Sổ thu chi | | | ✓ | | ✓ |
| Check-in | | | | ✓ | ✓ |
| Dashboard / QL SK / danh mục / user | | | | | ✓ |

\* Staff sau login thường vào landing theo role; vẫn có thể mở URL public nếu cần.

---

## 8. Bản đồ nhanh route FE

| Nhóm | Paths |
| --- | --- |
| Public | `/`, `/events`, `/events/:id`, `/login`, `/register`, `/forgot-password`, `/reset-password/:token` |
| ATTENDEE | `/my-tickets`, `/my-tickets/:code`, `/my-tickets/:code/feedback` |
| CASHIER | `/cashier`, `/cashier/payments/:code`, `/cashier/refunds`, `/cashier/refunds/:code` |
| CASHIER + ADMIN | `/ledger`, `/ledger/:voucherCode` |
| CHECKIN + ADMIN | `/check-in`, `/check-in/:eventId` |
| ADMIN | `/admin`, `/admin/events`, `/admin/events/:id`, `/admin/events/:id/registrations`, `/admin/categories`, `/admin/users` |
| Auth chung | `/profile` |
| Lỗi | `/403`, `*` → 404 |

---

## 9. Điểm giao nhau giữa các role (tóm tắt)

```mermaid
flowchart LR
  Admin[ADMIN tạo và publish SK]
  Att[ATTENDEE đăng ký]
  Cash["CASHIER thu / hoàn"]
  Check[CHECKIN quét QR]
  Sched[Scheduler thời gian và hold]

  Admin --> Att
  Att -->|PENDING_PAYMENT| Cash
  Cash -->|CONFIRMED| Check
  Att -->|REFUND_PENDING| Cash
  Sched -->|"expire / promote / no-show / lifecycle SK"| Att
  Sched --> Admin
```

1. **ADMIN** mở bán (publish) → **ATTENDEE** đăng ký.
2. Có phí → **CASHIER** xác nhận thu → vé `CONFIRMED`.
3. Tới giờ → **CHECKIN** quét → `CHECKED_IN`.
4. Hủy có phí / hủy SK → **CASHIER** hoàn → `REFUNDED`.
5. **Scheduler** nối các khoảng trống: hết hold, đôn waitlist, đổi trạng thái SK, no-show, email.
