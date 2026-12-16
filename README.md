# EventHub

Hệ thống quản lý sự kiện: đăng ký / giữ chỗ / thu–hoàn tiền / check-in QR / quản trị.

## Kiến trúc

```text
┌─────────────┐     /api/v1, /files      ┌──────────────────┐      JDBC      ┌─────────┐
│  Frontend   │ ───────────────────────► │  Backend (API)   │ ────────────► │  MySQL  │
│ React+Vite  │                          │ Spring Boot 3.4  │               │    8    │
│ Ant Design  │ ◄── JWT Bearer ────────── │ Java 21          │               └─────────┘
└─────────────┘                          └──────────────────┘
```

| Thành phần | Thư mục | Stack |
| --- | --- | --- |
| Frontend | `frontend/` | React 18+, TypeScript, Vite, Ant Design 5, TanStack Query, Axios |
| Backend | `backend/` | Spring Boot 3.4, JPA, Security JWT, MapStruct, springdoc |
| Database | `docs/sql/` | MySQL 8 (`schema.sql`, `seed.sql`) |
| Docs / plan | `docs/` | PLAN-DB, PLAN-BE, PLAN-FE, wireframe UX |

### Backend

- Base path: `/api/v1`
- Auth: JWT (`Authorization: Bearer …`), 4 role: `ATTENDEE`, `CASHIER`, `CHECKIN`, `ADMIN`
- Envelope: `{ success, code, message, data }` — list dùng `PageResponse` (`items`, `page`, `size`, …)
- Upload tĩnh: `/files/**`
- Swagger: `http://localhost:8080/swagger-ui.html`

Module chính: auth, events, registrations, cashier/ledger, check-in, admin (events/categories/users/dashboard/report), settings, feedback.

### Frontend

- Route tiếng Việt (SRS); gọi API tiếng Anh `/api/v1`
- Dev: Vite proxy `/api`, `/files` → `http://localhost:8080`
- Docker: nginx phục vụ SPA + proxy `/api`, `/files` → service `backend`

### Docker Compose

```text
frontend (:5173→80) ──proxy──► backend (:8080) ──► mysql (:3306)
                                      ▲
                         init: docs/sql/schema.sql + seed.sql
```

## Yêu cầu

**Chạy local**

- JDK 21, Maven 3.9+
- Node.js 20+ (khuyến nghị 22)
- MySQL 8

**Chạy Docker**

- Docker + Docker Compose

## Chạy bằng Docker (khuyến nghị demo)

```bash
docker compose up --build
```

| Service | URL |
| --- | --- |
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080/api/v1/health |
| Swagger | http://localhost:8080/swagger-ui.html |
| MySQL | `localhost:3306` · DB `eventhub` · user/pass `eventhub` / `eventhub` (root/`root`) |

Lần đầu volume MySQL trống mới chạy init SQL. Muốn seed lại: `docker compose down -v` rồi `up --build`.

## Chạy local (dev)

### 1. Database

Tạo DB và nạp schema/seed:

```bash
mysql -u root -p < docs/sql/schema.sql
mysql -u root -p eventhub < docs/sql/seed.sql
```

Cấu hình mặc định BE (`backend/src/main/resources/application.yml`):

- URL: `jdbc:mysql://localhost:3306/eventhub?...`
- User: `root`, password: *(trống)* — chỉnh cho khớp máy bạn.

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

API: http://localhost:8080

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

App: http://localhost:5173 (proxy tự chuyển `/api` và `/files` sang BE).

## Tài khoản demo (seed)

| Role | Email | Mật khẩu |
| --- | --- | --- |
| ADMIN | `admin@eventhub.local` | `Admin@12345` |
| CASHIER | `cashier@eventhub.local` | `Cashier@12345` |
| CHECKIN | `checkin@eventhub.local` | `Checkin@12345` |
| ATTENDEE | `attendee@eventhub.local` | `Attendee@12345` |

Sau login FE redirect theo role: ATTENDEE `/` · CASHIER `/thu-ngan` · CHECKIN `/check-in` · ADMIN `/quan-tri`.

## Cấu trúc thư mục (rút gọn)

```text
event-hub/
├── backend/           # Spring Boot API + Dockerfile
├── frontend/          # React SPA + Dockerfile + nginx.conf
├── docs/              # SQL, plan, wireframe
├── docker-compose.yml # mysql + backend + frontend
└── README.md
```

## Tài liệu thêm

- [docs/USERFLOW.md](docs/USERFLOW.md) — userflow theo role & luồng hệ thống  
- [docs/PLAN-DB.md](docs/PLAN-DB.md) — mô hình dữ liệu  
- [docs/PLAN-BE.md](docs/PLAN-BE.md) — API & sprint BE  
- [docs/PLAN-FE.md](docs/PLAN-FE.md) — màn hình & sprint FE  
- [docs/Wireframe_EventHub.html](docs/Wireframe_EventHub.html) — wireframe UX (tham khảo luồng)
