# PLAN-BE – EventHub – Backend Spring Boot

Phiên bản: 1.2 · Stack: **Java 17+ / Spring Boot 3.x** · DB: xem [PLAN-DB.md](./PLAN-DB.md) · Phạm vi: **Full P1 + P2**

Tham chiếu cấu trúc code: [Coding convension-v3-20251106_171957.pdf](./Coding%20convension-v3-20251106_171957.pdf) (tài liệu dự án khác — **chỉ học quy ước tổ chức**; đặt tên và package theo EventHub: `com.eventhub.*`).

---

## 1. Mục tiêu

- REST API `/api/v1/**` phục vụ React FE; JWT + phân quyền 4 role cố định.
- Toàn bộ UC-01…UC-26 / FR-01…FR-30 trong một đợt triển khai (thứ tự sprint để test dần).
- Nghiệp vụ tiền / chỗ / check-in chạy trong `@Transactional` + khóa hàng (NFR-04).
- Email bất đồng bộ; scheduler 5 phút idempotent (NFR-09).
- Envelope API thống nhất (`ApiResponse`), tách DTO/VO, entity audit + `AuditService` (NFR-05).

---

## 2. Chỉnh sửa so với SRS/BRD (BE)

| # | SRS/BRD | Đề xuất |
| --- | --- | --- |
| 1 | Python + Django | **Spring Boot 3** + Spring Security JWT + JPA + **SQL thủ công** (không Flyway) |
| 2 | URL màn hình tiếng Việt | FE giữ URL VN; **API tiếng Anh** (`/api/v1/events`, …) |
| 3 | Kiểm tra role “trang” | `@PreAuthorize` trên API; FE chỉ ẩn UI |
| 4 | Guest | Không có token = anonymous; không role GUEST trong JWT |
| 5 | SMTP bắt buộc P2 | Full code email + `email_log`; profile `dev` log ra console nếu chưa có SMTP |
| 6 | CSRF (NFR-01) | API JWT stateless → CSRF disable; vẫn validate input chống SQLi/XSS (encoded output FE) |
| 7 | Upload ảnh | Lưu local `uploads/`; phục vụ static `/files/**` |

---

## 3. Stack cố định

| Thành phần | Lựa chọn |
| --- | --- |
| Runtime | Java 17+ |
| Framework | Spring Boot 3.3+/3.4 |
| Security | Spring Security 6 + JWT (jjwt hoặc Nimbus) |
| Persistence | Spring Data JPA + Hibernate + MySQL 8 driver |
| Schema DB | Script `sql/schema.sql` + `seed.sql` thủ công; JPA `ddl-auto=validate` |
| Validation | `jakarta.validation` |
| Mapping | **MapStruct** (DTO ↔ Entity ↔ VO) |
| Mail | Spring Mail + `@Async` / event AFTER_COMMIT |
| Schedule | `@EnableScheduling`, zone `Asia/Ho_Chi_Minh` |
| Excel | Apache POI |
| QR payload | Chỉ trả `qrToken` string; FE render QR |
| Build | Maven |
| API docs | springdoc-openapi — mô tả API **tiếng Việt** (`@Operation`) |

```text
event-hub/backend/
  src/main/java/com/eventhub/
  src/main/resources/sql/schema.sql
  src/main/resources/sql/seed.sql
  src/main/resources/application.yml
```

---

## 4. Kiến trúc package (hybrid)

### 4.1 Quyết định

| Cách | Kết luận |
| --- | --- |
| Flat MVC (`controller/`, `service/` chung toàn app) | **Không** — monolith nhiều domain sẽ phình, khó tìm UC |
| DDD đầy đủ (`domain/application/infrastructure`, Aggregate…) | **Không** — quá nặng cho phạm vi hiện tại |
| **Package theo nghiệp vụ + layer MVC trong từng module** | **Chọn** — package-by-feature, không phải DDD |

### 4.2 Cây package

```text
com.eventhub
├── EventHubApplication
├── config                 # Security, CORS, Async, Schedule, OpenAPI, JPA Auditing, Timezone
├── common
│   ├── api                # ApiResponse, PageResponse, FieldErrorItem
│   ├── exception          # BusinessException, NotFoundException, GlobalExceptionHandler
│   ├── msg                # MsgCode (MSG-01…MSG-42)
│   ├── persistence        # AbstractAuditEntity
│   ├── audit              # AuditService, AuditAction → bảng audit_logs
│   ├── code               # AbstractCodeGenerator + Receipt/Payout/Registration generators
│   ├── security           # SecurityUtils (currentUserId) — hoặc đặt dưới security/
│   └── util               # TimeUtils, MoneyUtils
├── security               # JwtFilter, UserDetailsService, SecurityConfig
├── auth                   # register, login, forgot/reset
├── user                   # profile, admin user mgmt
├── category               # module mẫu chuẩn folder (sprint B0)
├── event
├── registration           # + WaitlistPromotionService, RegistrationStateMachine
├── cashier
├── checkin                # + rule/ (CheckInRule, CheckInRuleEngine)
├── report
├── notification           # EmailService, templates EM-01…EM-12
├── scheduler              # UC-25 jobs
└── storage                # cover image upload
```

### 4.3 Layer bắt buộc trong mỗi feature module

```text
{feature}/
├── controller/            # REST; trả ApiResponse<VO>; không try/catch nghiệp vụ
├── service/               # interface (SOLID)
│   └── impl/              # *ServiceImpl
├── repo/                  # JpaRepository (+ custom khi cần)
├── entity/                # extends AbstractAuditEntity
├── dto/                   # input + query — KHÔNG field audit
├── vo/                    # *ListVO (tóm tắt) + *DetailVO (đầy đủ)
└── mapper/                # MapStruct: DTO→Entity, update non-null, Entity→VO, List→List
```

Ví dụ module `event`:

```text
event/controller/EventController.java
event/service/EventService.java
event/service/impl/EventServiceImpl.java
event/repo/EventRepository.java
event/entity/Event.java
event/dto/EventCreateDTO.java
event/dto/EventQueryDTO.java
event/vo/EventListVO.java
event/vo/EventDetailVO.java
event/mapper/EventMapper.java
```

Luồng: **Controller → Service → Mapper / Repository**. Không để business rule trong controller. Không trả Entity ra API.

```mermaid
flowchart TB
  subgraph feature [Feature module e.g. registration]
    C[controller]
    S[service / impl]
    M[mapper MapStruct]
    R[repo]
    E[entity extends AbstractAuditEntity]
    D[dto input no audit]
    V[vo list or detail]
    C --> S
    S --> M
    S --> R
    R --> E
    M --> D
    M --> V
    M --> E
  end
  C --> ApiResponse
  S --> AuditService
  E --> AbstractAuditEntity
```

---

## 5. Design pattern (chọn lọc)

Chỉ dùng khi giảm nhánh / trùng lặp / rủi ro race. Tên class gắn tên pattern khi áp dụng.

| Pattern | Chỗ dùng | Class |
| --- | --- | --- |
| Layered MVC trong feature | Mọi module | controller → service → repo |
| Strategy | Chuỗi check-in MSG-30…37 | `CheckInRule`, `CheckInRuleEngine` |
| State (explicit transitions) | Đổi trạng thái Registration / Event | `RegistrationStateMachine`, `EventStateMachine` |
| Template Method | Sinh mã `PT-` / `PC-` / `EH…` + `daily_counters` | `AbstractCodeGenerator` + impl |
| Facade mỏng | Đôn waitlist (cancel, expire, scheduler) | `WaitlistPromotionService` |
| Application Event AFTER_COMMIT | Email / side-effect sau commit | `*Event` + `@TransactionalEventListener(AFTER_COMMIT)` |
| MapStruct Mapper | Entity ↔ DTO/VO | `*Mapper` |

**Không dùng v1:** DDD Aggregate, CQRS, Event Sourcing, Abstract Factory chồng chéo.

---

## 6. Common API envelope & exception

### 6.1 Class bắt buộc (sprint B0)

```text
common/api/ApiResponse<T>       # success, code, message, data
common/api/PageResponse<T>      # items, page, size, totalElements, totalPages
common/api/FieldErrorItem       # field, message
common/exception/BusinessException
common/exception/NotFoundException
common/exception/GlobalExceptionHandler
common/msg/MsgCode
```

Factory gợi ý: `ApiResponse.ok(data)`, `ApiResponse.fail(MsgCode)`, `ApiResponse.failValidation(errors)`.

### 6.2 Envelope thành công

```json
{
  "success": true,
  "code": null,
  "message": null,
  "data": {}
}
```

### 6.3 Envelope lỗi nghiệp vụ

```json
{
  "success": false,
  "code": "MSG-08",
  "message": "Bạn đã đăng ký sự kiện này rồi",
  "data": null
}
```

### 6.4 Validation

```json
{
  "success": false,
  "code": "VALIDATION",
  "message": "Dữ liệu không hợp lệ",
  "data": {
    "errors": [{ "field": "email", "message": "Email không đúng định dạng" }]
  }
}
```

### 6.5 Phân trang

Query: `page` (0-based), `size` (mặc định 12 public events, 20 admin).  
`data` = `PageResponse<T>` hoặc tương đương bọc trong `ApiResponse`.

### 6.6 Quy tắc controller

- Luôn `return ApiResponse.ok(vo)` / `ok(page)`.
- Không try/catch nghiệp vụ — `GlobalExceptionHandler` xử lý `BusinessException`, validation, 401/403/404.
- OpenAPI: `@Operation(summary = "...")` tiếng Việt.

### 6.7 Tiền & thời gian

- JSON tiền: số nguyên VNĐ.
- Thời gian ISO-8601; timezone `Asia/Ho_Chi_Minh` (xem PLAN-DB).

---

## 7. DTO / VO / Entity audit

Ánh xạ ý từ coding convention tham khảo → tên EventHub:

| Ý quy ước | Cách làm EventHub |
| --- | --- |
| Envelope bọc response | `ApiResponse<T>` |
| Mã lỗi + exception | `MsgCode` + `BusinessException` |
| Entity audit đầy đủ | `AbstractAuditEntity` (`createdAt/updatedAt/createdBy/updatedBy`) |
| Input không mang audit | **DTO** sạch |
| Output list vs detail | **VO** `*ListVO` / `*DetailVO` |
| MapStruct | Bắt buộc |
| Service + Impl | `XxxService` / `XxxServiceImpl` |

### 7.1 `AbstractAuditEntity` (common.persistence)

Mọi entity map bảng PLAN-DB §4.0 kế thừa **đủ 4 field**:

| Java | Cột DB | Ghi chú |
| --- | --- | --- |
| `createdAt` | `created_at` | `@CreatedDate` |
| `updatedAt` | `updated_at` | `@LastModifiedDate` |
| `createdBy` | `created_by` | `@CreatedBy` — `Long`, **nullable** |
| `updatedBy` | `updated_by` | `@LastModifiedBy` — `Long`, **nullable** |

- Bật `@EnableJpaAuditing` + `AuditorAware<Long>` đọc `SecurityUtils.currentUserId()`; không có user → `Optional.empty()` (NULL trong DB).
- **Không** nhận 4 field này từ request DTO.
- Cột nghiệp vụ riêng (`checkedInBy`, `cancelledBy`, `adjustedBy`) vẫn là field entity riêng, không thay audit chung.
- `AuditLog` entity: `createdBy` = actor; không còn field `actorId`.

### 7.2 DTO (request / query)

- Không chứa: `createdAt`, `updatedAt`, `createdBy`, `updatedBy`, soft-delete flags.
- `id` trên DTO update: dùng path variable hoặc `@JsonIgnore` tùy API — không tin client tự gán actor.
- Ví dụ: `EventCreateDTO`, `ConfirmPaymentDTO`, `EventQueryDTO`.

### 7.3 VO (response)

- `*ListVO`: field tối thiểu cho bảng/card.
- `*DetailVO`: đủ thông tin màn chi tiết; **được phép** có:

```text
AuditableTimestamps { Instant createdAt; Instant updatedAt; }
ActorRef { Long id; String fullName; }   // createdBy, updatedBy, checkedInBy, …
```

Chỉ expose audit trên VO khi UI cần (vé chi tiết, phiếu thu/chi, event admin) — không bắt mọi list VO phải đủ field.

### 7.4 `AuditService` (nhật ký thao tác NFR-05)

Tách khỏi 4 cột audit trên mọi bảng — ghi thêm dòng `audit_logs` cho thao tác nhạy cảm:

```text
AuditService.record(AuditAction action, String objectType, Long objectId,
                    Object beforeSnapshot, Object afterSnapshot)
```

- `created_by` trên dòng `audit_logs` = actor hiện tại (hoặc NULL nếu job).
- `AuditAction` enum: `CONFIRM_PAYMENT`, `CREATE_PAYOUT`, `CANCEL_EVENT`, `CHECK_IN`, `CANCEL_REGISTRATION`, `UNBLOCK_REGISTRATION`, …
- Snapshot: JSON từ VO/Map (Jackson) — **không** serialize Hibernate proxy.
- Gọi trong service sau đổi trạng thái nhạy cảm; không ghi audit log cho mọi GET.

```mermaid
flowchart LR
  Controller --> Service
  Service --> StateMachine
  Service --> AuditService
  Service -->|AFTER_COMMIT| DomainEvents
  DomainEvents --> EmailService
  Service --> Repository
  Controller --> ApiResponse
```

---

## 8. Security & phân quyền

### 8.1 Auth

- Đăng ký → role `ATTENDEE`, BCrypt, trả JWT (login ngay sau register — UC-01).
- Login: email + password; `is_active=false` → MSG-04.
- JWT claims: `sub` (userId), `email`, `role`, `exp` (8–24h). Không bắt buộc refresh token v1; FE re-login khi 401.
- Logout: client xóa token (stateless).

### 8.2 Role matrix (API)

| Module / thao tác | ATTENDEE | CASHIER | CHECKIN | ADMIN |
| --- | --- | --- | --- | --- |
| Public events | ✓ | ✓ | ✓ | ✓ |
| Đăng ký / vé / hủy / đánh giá | ✓ | | | |
| Thu / hoàn tiền | | ✓ | | |
| Sổ thu chi | | ✓ | | ✓ |
| Check-in | | | ✓ | ✓ |
| Quản trị sự kiện / danh mục / user / dashboard / báo cáo | | | | ✓ |

Admin **không** gọi API confirm payment / payout.

### 8.3 Quy tắc 403 / 404

- Sai role → **403** + MSG-01.
- Attendee xem vé người khác → **404**.
- Event DRAFT/HIDDEN: chỉ ADMIN; người khác **404**.

CORS: FE `localhost:5173` + domain deploy.

---

## 9. Catalog REST (map UC)

Base: `/api/v1`

### Auth & user

| Method | Path | Role | UC |
| --- | --- | --- | --- |
| POST | `/auth/register` | Public | UC-01 |
| POST | `/auth/login` | Public | UC-02 |
| POST | `/auth/forgot-password` | Public | UC-03 |
| POST | `/auth/reset-password` | Public | UC-03 |
| GET | `/me` | Auth | UC-04 |
| PUT | `/me` | Auth | UC-04 |
| PUT | `/me/password` | Auth | UC-04 |

### Public / discovery

| Method | Path | Role | UC |
| --- | --- | --- | --- |
| GET | `/home` | Public | UC-05 |
| GET | `/events` | Public | UC-06 |
| GET | `/events/{id}` | Public* | UC-07 |
| GET | `/categories` | Public | filter UI |

\*Ẩn DRAFT/HIDDEN với non-admin.

### Registration (attendee)

| Method | Path | Role | UC |
| --- | --- | --- | --- |
| POST | `/events/{id}/registrations` | ATTENDEE | UC-08 |
| GET | `/my/registrations` | ATTENDEE | UC-09 |
| GET | `/my/registrations/{code}` | ATTENDEE | UC-09 |
| POST | `/my/registrations/{code}/cancel` | ATTENDEE | UC-10 |
| POST | `/my/registrations/{code}/leave-waitlist` | ATTENDEE | UC-09 |
| POST | `/my/registrations/{code}/feedback` | ATTENDEE | UC-11 |

### Cashier

| Method | Path | Role | UC |
| --- | --- | --- | --- |
| GET | `/cashier/registrations` | CASHIER | UC-12 |
| POST | `/cashier/registrations/{code}/confirm-payment` | CASHIER | UC-13 |
| GET | `/cashier/refunds` | CASHIER | UC-14 |
| POST | `/cashier/registrations/{code}/confirm-refund` | CASHIER | UC-14 |
| GET | `/ledger` | CASHIER, ADMIN | UC-15 |
| GET | `/ledger/{voucherCode}` | CASHIER, ADMIN | UC-15 |
| PATCH | `/ledger/{voucherCode}/adjustment-note` | ADMIN | BR-19 |

### Check-in

| Method | Path | Role | UC |
| --- | --- | --- | --- |
| GET | `/checkin/events` | CHECKIN, ADMIN | UC-16 |
| POST | `/checkin/events/{eventId}/scan` | CHECKIN, ADMIN | UC-16 |
| GET | `/checkin/events/{eventId}/stats` | CHECKIN, ADMIN | bộ đếm |

### Admin – events & catalog

| Method | Path | Role | UC |
| --- | --- | --- | --- |
| GET/POST | `/admin/events` | ADMIN | UC-17 |
| GET/PUT | `/admin/events/{id}` | ADMIN | UC-17 |
| POST | `/admin/events/{id}/publish` | ADMIN | UC-18 |
| POST | `/admin/events/{id}/hide` | ADMIN | UC-18 |
| POST | `/admin/events/{id}/cancel` | ADMIN | UC-18 |
| POST | `/admin/events/{id}/clone` | ADMIN | UC-18 |
| DELETE | `/admin/events/{id}` | ADMIN | UC-18 DRAFT |
| GET | `/admin/events/{id}/registrations` | ADMIN | UC-19 |
| GET | `/admin/events/{id}/registrations/export` | ADMIN | UC-19 xlsx |
| CRUD | `/admin/categories` | ADMIN | UC-20 |
| GET/POST | `/admin/users` | ADMIN | UC-21 |
| PATCH | `/admin/users/{id}/active` | ADMIN | UC-21 |
| PATCH | `/admin/users/{id}/unblock-registration` | ADMIN | UC-21 |
| POST | `/admin/events/{id}/cover` | ADMIN | upload |

### Report & system

| Method | Path | Role | UC |
| --- | --- | --- | --- |
| GET | `/admin/dashboard` | ADMIN | UC-22 |
| GET | `/admin/events/{id}/report` | ADMIN | UC-23 |
| GET | `/admin/events/{id}/report/export` | ADMIN | UC-23 |
| GET | `/health` | Public | — |
| GET | `/settings/payment-info` | Auth | UI vé |
| POST | `/admin/jobs/run` | ADMIN (dev/demo) | UC-25 thủ công |

---

## 10. Luồng nghiệp vụ cốt lõi (service)

### 10.1 Đăng ký (UC-08)

1. Verify ATTENDEE, `is_active`, `blocked_until` nếu event miễn phí (BR-16).
2. `@Transactional`: lock `Event`; PUBLISHED + cửa sổ đăng ký (BR-01).
3. Không có registration `active_slot=1` (BR-02).
4. Đếm chỗ (BR-03) → CONFIRMED / PENDING_PAYMENT / WAITLISTED / MSG-10.
5. `amount_due`, `code`, `qr_token` (sinh token sớm; chỉ expose QR khi Confirmed).
6. `hold_expires_at = min(now + hold_hours, start_at)` nếu có phí.
7. Commit → event AFTER_COMMIT → email EM-01/02/04.

### 10.2 Hủy vé (UC-10)

- self_cancel + trước hạn (BR-09); nhánh BR-10 / BR-11.
- `REFUND_PENDING`: giữ `active_slot=1` đến `REFUNDED`.
- Promote waitlist qua `WaitlistPromotionService` (BR-08).

### 10.3 Confirm payment (UC-13)

- Lock registration; `PENDING_PAYMENT`; chưa có receipt.
- Insert receipt (`ReceiptCodeGenerator`); CONFIRMED; `AuditService`; email EM-03.
- Race → MSG-21 / MSG-20.

### 10.4 Confirm refund (UC-14)

- Penalty validation MSG-22; hủy sự kiện → penalty khóa 0 (BR-13).
- Payout; REFUNDED; `active_slot=NULL`; audit; email EM-10.

### 10.5 Check-in (UC-16)

`CheckInRuleEngine` chạy rule theo thứ tự FR-17 / MSG-30…37.  
Cửa sổ: `[start_at - checkin_open_minutes, end_at]`.

### 10.6 Cancel event (UC-18 + BR-13)

- Confirmed có receipt → REFUND_PENDING (phạt 0).
- Còn lại phù hợp → CANCELLED; email EM-08 async.

### 10.7 Scheduler UC-25 (mỗi 5 phút)

1. Expire hold + promote.  
2. Promote waitlist còn chỗ.  
3. PUBLISHED→ONGOING, ONGOING→COMPLETED.  
4. Completed → NO_SHOW → UC-26 nếu cần.  
5. Reminder + `email_log` chống trùng.

### 10.8 Uy tín UC-26 (P2)

Free + `noshow_penalty_enabled`: −1 điểm; ≥3 NoShow/90 ngày → `blocked_until = today+30`; EM-11.

---

## 11. Email (UC-24)

| Mã | Trigger |
| --- | --- |
| EM-01…EM-12 | Đúng bảng SRS mục 9 |

- Gửi sau commit (application event); lỗi SMTP → `email_log` FAILED; **không** rollback nghiệp vụ.
- Template classpath; profile `dev` có thể log body.

---

## 12. MSG codes

`MsgCode` map MSG-01…MSG-42 (SRS mục 13).  
`BusinessException(MsgCode)` → `GlobalExceptionHandler`:

| Nhóm | HTTP |
| --- | --- |
| Auth sai / khóa | 401 / 403 |
| MSG-01 | 403 |
| Không tìm thấy / ẩn | 404 |
| Nghiệp vụ MSG-08… | 409 hoặc 400 |
| VALIDATION | 400 |

---

## 13. Báo cáo & Excel

- Dashboard: aggregate theo khoảng ngày.
- Tỷ lệ check-in = CheckedIn / (CheckedIn + NoShow) trên event COMPLETED.
- Doanh thu ròng = Σ receipt − Σ payout.refund_amount; tiền phạt = Σ penalty.
- POI stream `.xlsx`.

---

## 14. Cấu hình môi trường (NFR-03)

```yaml
spring.datasource.url/username/password
app.jwt.secret
app.jwt.expiration-ms
spring.mail.*
app.upload.dir
app.cors.origins
app.timezone: Asia/Ho_Chi_Minh
```

Không commit secret. `application-example.yml` / `.env.example`.

---

## 15. Testing BE

| Loại | Phạm vi tối thiểu |
| --- | --- |
| Unit | StateMachine, CheckInRuleEngine, CodeGenerator, Penalty |
| Integration | Register race, double payment, check-in double |
| Manual | BRD mục 13 |

---

## 16. Lộ trình triển khai BE

| Sprint | Nội dung | UC / FR |
| --- | --- | --- |
| **B0** | Skeleton Boot, chạy `schema.sql`+`seed.sql`, JWT stub, **common** (`ApiResponse`, `MsgCode`, `AbstractAuditEntity`, `AuditService` skeleton), OpenAPI VI, **module mẫu `category`** đúng folder dto/vo/mapper/service/impl | — |
| B1 | Auth + profile + forgot/reset | UC-01…04 |
| B2 | Category hoàn thiện + Event admin + public home/list/detail + upload | UC-05…07, 17…18, 20 |
| B3 | Registration + my tickets + cancel + waitlist + StateMachine | UC-08…10 |
| B4 | Cashier payment + refund + ledger + CodeGenerator PT/PC | UC-12…15 |
| B5 | Check-in + `CheckInRuleEngine` | UC-16 |
| B6 | Scheduler 5 bước + Email AFTER_COMMIT đủ EM-* | UC-24…25 |
| B7 | Feedback + reputation | UC-11, 26 |
| B8 | Dashboard + event report + Excel + admin users | UC-19, 21…23 |
| B9 | Hardening: lock race tests, seed demo, deploy profile | NFR |

P2 nằm trong B1 (forgot), B6–B8 — **không cắt khỏi đợt**.

---

## 17. Dependency

- Schema: [PLAN-DB.md](./PLAN-DB.md) khóa trước B0.
- FE: [PLAN-FE.md](./PLAN-FE.md) — expect envelope `ApiResponse`.
- Coding convention PDF: tham khảo cấu trúc layer; **không** mang tên org/package/lib của dự án nguồn vào code.

---

## 18. Checklist nghiệm thu BE (map BRD §13)

- [ ] Free register → Confirmed + qrToken.
- [ ] Paid → PendingPayment → confirm → Receipt + Confirmed.
- [ ] Hold hết hạn → Expired + promote waitlist.
- [ ] Capacity không vượt khi song song.
- [ ] Cancel paid → RefundPending → payout penalty 0 / partial / full.
- [ ] Admin cancel event → penalty lock 0.
- [ ] Check-in success / duplicate / wrong event / unpaid.
- [ ] Completed → NoShow + (free) reputation.
- [ ] Reminder không gửi trùng.
- [ ] Role isolation 403/404.
- [ ] Dashboard khớp tổng phiếu.
- [ ] Mọi API bọc `ApiResponse`; DTO không lộ/ghi audit từ client; thao tác thu/chi/hủy/check-in có `audit_logs`.
