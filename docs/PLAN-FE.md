# PLAN-FE – EventHub – Frontend React + Ant Design

Phiên bản: 1.0 · Stack: **React 18 + TypeScript + Vite + Ant Design 5** · API: [PLAN-BE.md](./PLAN-BE.md) · Phạm vi: **Full P1 + P2**  
Wireframe tham chiếu: 24 màn hình (SC-01…SC-24) trong `Wireframe_EventHub.html`.

---

## 1. Mục tiêu

- SPA tiếng Việt, responsive; màn check-in ưu tiên mobile (NFR-06).
- Route FE giữ path tiếng Việt theo SRS mục 10; gọi API tiếng Anh `/api/v1`.
- UI nghiệp vụ (thu ngân, admin, bảng biểu) dùng Ant Design; trang public dùng Ant Design + theme tùy biến nhẹ — **không** dựng design system riêng.
- Full P1+P2 trong một đợt, sprint song song BE.

---

## 2. Chỉnh sửa so với SRS/BRD / wireframe (FE)

| # | Tài liệu | Đề xuất |
| --- | --- | --- |
| 1 | Wireframe HTML tĩnh 20 board | Implement SPA routes thật; layout bám wireframe về cấu trúc vùng nội dung, không pixel-perfect |
| 2 | SC-24 gộp 2 URL danh mục + người dùng | 2 route riêng + menu Admin 2 mục (đúng SRS) |
| 3 | “Khung quét QR camera” | Thư viện `html5-qrcode` (hoặc `@zxing/browser`); luôn có ô nhập tay mã/token |
| 4 | Tiền 150.000đ | Helper `formatVnd`; Ant Design `InputNumber` lưu số nguyên |
| 5 | Bộ lọc giữ URL (UC-06) | `useSearchParams` — chia sẻ link được |
| 6 | Redirect sau login theo role (UC-02) | ATTENDEE → `/`; CASHIER → `/thu-ngan`; CHECKIN → `/check-in`; ADMIN → `/quan-tri` |
| 7 | Admin không thu/chi | Không hiện menu thu tiền; route cashier chỉ role CASHIER |
| 8 | BRD Django | FE độc lập, proxy Vite → Spring |

---

## 3. Stack cố định

| Thành phần | Lựa chọn |
| --- | --- |
| Build | Vite |
| UI | Ant Design 5 + `@ant-design/icons` |
| Routing | React Router v6 |
| HTTP | Axios (interceptor JWT + MSG code) |
| Server state | TanStack Query (React Query) — list/detail/cache invalidation |
| Client state | React Context: `AuthContext` (user, token, role) |
| Form | Ant Design `Form` + rules map validation SRS §13 |
| QR hiển thị | `qrcode.react` trên vé Confirmed |
| QR quét | `html5-qrcode` |
| Excel | Không parse phía FE — tải file từ BE (`blob`) |
| i18n | Hard-code tiếng Việt (không react-i18n trừ khi sau này cần) |
| Lint | ESLint + TypeScript strict |

Cấu trúc:

```text
event-hub/frontend/
  src/
    api/           # axios client + modules
    auth/          # AuthProvider, RequireAuth, RequireRole
    components/    # shared: PageHeader, MoneyText, StatusTag, EmptyState
    layouts/       # PublicLayout, AppLayout (role menus)
    pages/         # theo SC-xx
    hooks/
    utils/         # formatVnd, datetime (Asia/Ho_Chi_Minh)
    types/         # DTOs
    theme/         # ConfigProvider token
  index.html
```

---

## 4. Theme & UX

- `ConfigProvider` locale `vi_VN`.
- Token màu: chọn 1 hướng rõ (tránh purple-default AI); primary đồng bộ logo EventHub khi có.
- Tiền: luôn `formatVnd(n)` → `150.000đ`.
- Thông báo: `message` / `notification` Ant Design theo loại MSG (success/warning/error/info) — màu SRS §13.
- Lỗi field: hiện dưới Form.Item, không chỉ toast đầu trang.
- Loading: `Spin` / Table loading / Button `loading`.
- 403 page: MSG-01; 404 page chung.

---

## 5. Auth & bảo vệ route

```text
token + user snapshot → localStorage
Axios: Authorization: Bearer <token>
401 → clear auth → /dang-nhap?redirect=...
```

Components:

- `RequireAuth` — bắt đăng nhập.
- `RequireRole(roles[])` — sai role → trang 403 (không redirect về home để lộ menu).
- Guest-only (`/dang-ky`, `/dang-nhap`): đã login → redirect theo role.

---

## 6. Map màn hình SC → route → page

| SC | Màn hình | Route FE | Page (đề xuất) | Role |
| --- | --- | --- | --- | --- |
| SC-01 | Trang chủ | `/` | `HomePage` | Tất cả |
| SC-02 | Danh sách sự kiện | `/su-kien` | `EventListPage` | Tất cả |
| SC-03 | Chi tiết sự kiện | `/su-kien/:id` | `EventDetailPage` | Tất cả |
| SC-04 | Đăng ký TK | `/dang-ky` | `RegisterPage` | Guest |
| SC-05 | Đăng nhập | `/dang-nhap` | `LoginPage` | Guest |
| SC-06 | Quên MK | `/quen-mat-khau` | `ForgotPasswordPage` | Guest |
| SC-07 | Đặt lại MK | `/dat-lai-mat-khau/:token` | `ResetPasswordPage` | Guest |
| SC-08 | Hồ sơ | `/ho-so` | `ProfilePage` | Auth |
| SC-09 | Vé của tôi | `/ve-cua-toi` | `MyTicketsPage` | ATTENDEE |
| SC-10 | Chi tiết vé | `/ve-cua-toi/:code` | `TicketDetailPage` | ATTENDEE |
| SC-11 | Đánh giá | `/ve-cua-toi/:code/danh-gia` | `FeedbackPage` | ATTENDEE |
| SC-12 | Tra cứu ĐK | `/thu-ngan` | `CashierLookupPage` | CASHIER |
| SC-13 | Xác nhận thu | `/thu-ngan/thu/:code` | `ConfirmPaymentPage` | CASHIER |
| SC-14 | Chờ hoàn tiền | `/thu-ngan/hoan-tien` | `RefundListPage` | CASHIER |
| SC-15 | Xử lý hoàn | `/thu-ngan/hoan-tien/:code` | `ConfirmRefundPage` | CASHIER |
| SC-16 | Sổ thu chi | `/so-thu-chi` | `LedgerPage` | CASHIER, ADMIN |
| SC-17 | Chi tiết phiếu | `/so-thu-chi/:voucherCode` | `VoucherDetailPage` | CASHIER, ADMIN |
| SC-18 | Chọn SK check-in | `/check-in` | `CheckinSelectPage` | CHECKIN, ADMIN |
| SC-19 | Quét QR | `/check-in/:eventId` | `CheckinScanPage` | CHECKIN, ADMIN |
| SC-20 | Dashboard | `/quan-tri` | `AdminDashboardPage` | ADMIN |
| SC-21 | QL sự kiện | `/quan-tri/su-kien` | `AdminEventListPage` | ADMIN |
| SC-22 | Form sự kiện | `/quan-tri/su-kien/:id` | `AdminEventFormPage` (`new` = tạo) | ADMIN |
| SC-23 | Người ĐK (+ báo cáo) | `/quan-tri/su-kien/:id/dang-ky` | `AdminEventRegistrationsPage` | ADMIN |
| SC-24a | Danh mục | `/quan-tri/danh-muc` | `AdminCategoriesPage` | ADMIN |
| SC-24b | Người dùng | `/quan-tri/nguoi-dung` | `AdminUsersPage` | ADMIN |

Tạo mới sự kiện: `/quan-tri/su-kien/new` (id literal `new`) hoặc query — **chọn `/quan-tri/su-kien/new`**.

---

## 7. Layout & menu theo role

**PublicLayout** (header: logo EventHub, ô tìm → `/su-kien?q=`, Đăng nhập / Đăng ký hoặc avatar): dùng cho SC-01…03 và guest auth pages.

**AppLayout** (header + optional Sider):

| Role | Menu chính |
| --- | --- |
| ATTENDEE | Trang chủ, Sự kiện, Vé của tôi, Hồ sơ |
| CASHIER | Tra cứu / chờ thu, Hoàn tiền, Sổ thu chi, Hồ sơ |
| CHECKIN | Check-in, Hồ sơ |
| ADMIN | Dashboard, Sự kiện, Danh mục, Người dùng, Sổ thu chi, Check-in, Hồ sơ |

Footer: tên đơn vị tổ chức (đọc từ settings hoặc hard-code tạm).

---

## 8. Chi tiết UI theo nhóm màn

### 8.1 Khám phá (SC-01…03)

- Home: 2 section “Sắp diễn ra”, “Còn ít chỗ” — card ảnh bìa, category, thời gian, chỗ, giá/Miễn phí.
- List: Form filter (category, khoảng ngày, format, free/paid, còn chỗ) đồng bộ URL; Grid 12/page; Empty MSG-06 + nút xóa filter.
- Detail: mô tả, chính sách (hold, self-cancel, waitlist); CTA theo bảng SRS UC-07; feedback list nếu đã kết thúc.

### 8.2 Vé (SC-09…11)

- Tabs: Đang hiệu lực / Lịch sử.
- Detail: StatusTag; PendingPayment hiện hạn giữ chỗ + hướng dẫn CK từ `/settings/payment-info`; Confirmed hiện QR lớn + mã chữ; ẩn QR ngay khi không còn Confirmed.
- Hủy: Modal lý do + cảnh báo phạt do BTC quyết định.
- Feedback: Rate + TextArea ≤500.

### 8.3 Thu ngân (SC-12…17)

- Lookup mặc định filter `PENDING_PAYMENT`; highlight hàng `hold_expires_at` < 6h.
- Confirm payment: amount disabled; method CASH/TRANSFER; transaction_ref; in phiếu sau success (window.print CSS).
- Refund: InputNumber penalty 0…amount; live `refund = received - penalty`; khóa penalty=0 nếu hủy bởi admin event.
- Ledger: filter event/ngày/loại; footer tổng thu / hoàn / phạt / số dư.

### 8.4 Check-in (SC-18…19)

- SC-19 full-bleed mobile: camera scanner + input thủ công; kết quả màu lớn (xanh/vàng/đỏ) theo MSG-30…37; auto reset sau 3s; counter checked/total bên cạnh.

### 8.5 Admin (SC-20…24)

- Dashboard: Statistic cards + 5 event sắp tới + badge việc chờ (pending payment, refund).
- Event form 4 nhóm Collapse/Tabs: Thông tin | Thời gian | Vé & chỗ | Chính sách — default values theo BRD §6; disable field khi đã có đăng ký (giá, format).
- Actions: Publish / Hide / Cancel (Modal lý do + preview hoàn tiền) / Clone / Delete draft.
- Registrations: bộ đếm theo status + Table + Export Excel.
- Categories / Users: Table CRUD; create CASHIER/CHECKIN; lock/unlock; gỡ blocked_until.

---

## 9. API client

```text
src/api/http.ts          # axios instance
src/api/auth.ts
src/api/events.ts
src/api/registrations.ts
src/api/cashier.ts
src/api/checkin.ts
src/api/admin.ts
src/api/reports.ts
```

Interceptor response: nếu `success===false`, reject với `{ code, message }` để page `message.error(message)`.

Vite proxy:

```ts
// vite.config.ts
server: { proxy: { '/api': 'http://localhost:8080', '/files': 'http://localhost:8080' } }
```

---

## 10. State & data fetching

- TanStack Query keys: `['events', filters]`, `['event', id]`, `['my-registrations', tab]`, …
- Sau register / pay / cancel / check-in: `invalidateQueries` liên quan.
- Không thêm `useMemo`/`useCallback` trừ khi cần ổn định dependency — ưu tiên rõ ràng, đơn giản.

---

## 11. Validation FE (mirror SRS §13)

Ant Design rules cho: họ tên, email, SĐT `0xxxxxxxxx`, mật khẩu ≥8 có chữ và số, khớp nhập lại, tiêu đề event, end > start, close ≤ start, giá ≥0, capacity >0, hold 1–168, ảnh JPG/PNG ≤2MB (beforeUpload), penalty bounds, lý do hủy ≥5 ký tự.

**Server vẫn là nguồn đúng** — FE chỉ UX sớm.

---

## 12. Lộ trình FE (song song BE)

| Sprint | Nội dung | Phụ thuộc BE | SC |
| --- | --- | --- | --- |
| F0 | Vite+TS+Ant+Router+Auth shell+layouts+theme | B0 JWT stub | — |
| F1 | Login/Register/Profile/Forgot-Reset | B1 | SC-04…08 |
| F2 | Home, list+URL filters, detail CTA | B2 | SC-01…03 |
| F3 | My tickets, QR, cancel, waitlist leave | B3 | SC-09…10 |
| F4 | Cashier lookup, pay, refund, ledger | B4 | SC-12…17 |
| F5 | Check-in select + scan mobile | B5 | SC-18…19 |
| F6 | Admin events form + lifecycle actions | B2/B8 | SC-21…22 |
| F7 | Admin registrations export, categories, users | B8 | SC-23…24 |
| F8 | Dashboard + event report; Feedback page | B7/B8 | SC-11, 20, 23 report |
| F9 | Polish responsive, MSG mapping, demo walkthrough | B9 | tất cả |

Ưu tiên gọi API thật theo sprint; **không** duy trì mock song song lâu — nếu BE chậm, MSW tạm cho đúng contract OpenAPI rồi gỡ.

---

## 13. Tiêu chí UX / nghiệm thu FE

- [ ] Mỗi role login vào đúng landing + menu đúng.
- [ ] Gõ URL sai role → 403 MSG-01.
- [ ] Filter `/su-kien` share được qua URL.
- [ ] Vé Confirmed hiện QR; sau hủy/refund không còn QR.
- [ ] Thu ngân: hàng sắp hết hạn nổi bật; lập PT/PC hiển thị mã.
- [ ] Check-in trên điện thoại: quét hoặc nhập tay; feedback 3s.
- [ ] Form sự kiện 4 nhóm; field khóa đúng khi đã có ĐK.
- [ ] Export Excel tải file được.
- [ ] Bộ MSG toast/inline khớp mã BE.
- [ ] Chạy được trên desktop và mobile (check-in mobile-first).

---

## 14. Liên kết tài liệu

- DB: [PLAN-DB.md](./PLAN-DB.md)
- BE: [PLAN-BE.md](./PLAN-BE.md)
- Wireframe: `Wireframe_EventHub.html` (SC-01…SC-24)
- Nghiệm thu nghiệp vụ: BRD mục 13
