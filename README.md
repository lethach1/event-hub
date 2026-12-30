# EventHub

Hệ thống quản lý sự kiện: khách đăng ký và giữ chỗ, thu ngân thu và hoàn tiền, nhân viên quét QR check-in, quản trị theo dõi báo cáo.

Tài liệu này đi từ máy trống đến hệ thống chạy được. Làm lần lượt từ trên xuống.

| Bạn muốn | Làm các phần |
| --- | --- |
| Chạy trên máy để dùng thử hoặc phát triển | [1](#1-cài-phần-mềm) → [2](#2-lấy-mã-nguồn) → [3](#3-tạo-database) → [4](#4-chạy-trên-máy) → [5](#5-sử-dụng) |
| Đưa lên web cho người khác dùng thử | [1](#1-cài-phần-mềm) → [2](#2-lấy-mã-nguồn) → [6](#6-đưa-lên-web-bằng-cloudflare) |
| Dùng tên miền riêng | Như trên, thêm [7](#7-tên-miền-riêng) |
| Chạy bằng Docker | [2](#2-lấy-mã-nguồn) → [8](#8-chạy-bằng-docker) |
| Gặp lỗi | [11](#11-xử-lý-sự-cố) |

## 1. Cài phần mềm

| Phần mềm | Phiên bản | Dùng để |
| --- | --- | --- |
| Git | bất kỳ | Lấy mã nguồn |
| JDK | 21 | Chạy backend |
| Node.js | 22 trở lên | Chạy giao diện |
| MySQL Server | 8 | Lưu dữ liệu |
| cloudflared | mới nhất | Chỉ cần khi đưa lên web |

Không cần cài Maven: `mvnw` có sẵn trong repo tự tải Maven ở lần chạy đầu.

### Windows

Mở PowerShell và chạy:

```powershell
winget install --id Git.Git -e
winget install --id EclipseAdoptium.Temurin.21.JDK -e
winget install --id OpenJS.NodeJS.LTS -e
winget install --id Oracle.MySQL -e
winget install --id Cloudflare.cloudflared -e
```

Cài xong MySQL, mở **MySQL Configurator** từ Start Menu, giữ các lựa chọn mặc định, đặt mật khẩu cho `root` và **ghi lại mật khẩu này**.

### macOS

```bash
brew install git openjdk@21 node mysql@8.4 cloudflared
brew services start mysql@8.4
```

Làm theo ghi chú `brew` in ra để đưa `openjdk@21` và `mysql@8.4` vào `PATH`. MySQL cài bằng `brew` chưa có mật khẩu `root`.

### Linux

Cài Git, JDK 21, Node.js 22 và MySQL 8 bằng trình quản lý gói của hệ điều hành; cloudflared theo [hướng dẫn của Cloudflare](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/downloads/).

### Kiểm tra

Đóng cửa sổ dòng lệnh, mở lại rồi chạy:

```text
git --version
java -version
node -v
```

**Đúng khi:** cả ba lệnh in ra phiên bản, `java` là 21, `node` từ 22 trở lên.

## 2. Lấy mã nguồn

```text
git clone https://github.com/lethach1/event-hub.git
cd event-hub
```

Các lệnh ở những phần sau chạy từ thư mục `event-hub` này, trừ khi có ghi khác.

## 3. Tạo database

> **Cảnh báo:** bước này xóa database `eventhub` cũ nếu có. Đang có dữ liệu cần giữ thì xem [Cập nhật phiên bản mới](#10-cập-nhật-phiên-bản-mới).

Thay `mat-khau-root` bằng mật khẩu đã đặt ở phần 1.

**Windows (PowerShell)**

```powershell
$env:MYSQL_PWD = 'mat-khau-root'
$env:Path += ';C:\Program Files\MySQL\MySQL Server 8.4\bin'
foreach ($f in 'schema', 'seed', 'demo') { mysql -uroot --default-character-set=utf8mb4 -e "source docs/sql/$f.sql" }
mysql -uroot -e "select count(*) as so_su_kien from eventhub.events"
```

**macOS, Linux**

```bash
export MYSQL_PWD='mat-khau-root'
for f in schema seed demo; do mysql -uroot --default-character-set=utf8mb4 < docs/sql/$f.sql; done
mysql -uroot -e "select count(*) as so_su_kien from eventhub.events"
```

**Đúng khi:** kết quả `so_su_kien` là `6`.

Ba file lần lượt tạo bảng, tạo [tài khoản mẫu](#tài-khoản-mẫu) và tạo sự kiện mẫu. Ngày của sự kiện mẫu tính theo lúc chạy; muốn làm mới thì chạy lại cả ba.

## 4. Chạy trên máy

Cần **hai cửa sổ** dòng lệnh, cùng để mở trong lúc dùng.

### Cửa sổ 1: backend

**Windows (PowerShell)**

```powershell
cd backend
$env:SPRING_DATASOURCE_PASSWORD = 'mat-khau-root'
.\mvnw.cmd spring-boot:run
```

**macOS, Linux**

```bash
cd backend
export SPRING_DATASOURCE_PASSWORD='mat-khau-root'
./mvnw spring-boot:run
```

**Đúng khi:** có dòng `Started EventHubApplication`, và http://localhost:8080/api/v1/health trả về `"success":true`. Lần đầu mất vài phút để tải thư viện.

### Cửa sổ 2: giao diện

**Windows (PowerShell)**

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

**macOS, Linux**

```bash
cd frontend
npm ci
npm run dev
```

**Đúng khi:** http://localhost:5173 hiện trang chủ có danh sách sự kiện, và đăng nhập được bằng một [tài khoản mẫu](#tài-khoản-mẫu).

Nhấn Ctrl+C ở mỗi cửa sổ để dừng. Các lần sau chỉ cần chạy lại phần 4, bỏ `npm ci`.

## 5. Sử dụng

### Tài khoản mẫu

| Vai trò | Email | Mật khẩu | Vào trang |
| --- | --- | --- | --- |
| Quản trị | `admin@eventhub.local` | `Admin@12345` | `/admin` |
| Thu ngân | `cashier@eventhub.local` | `Cashier@12345` | `/cashier` |
| Check-in | `checkin@eventhub.local` | `Checkin@12345` | `/check-in` |
| Người tham gia | `attendee@eventhub.local` | `Attendee@12345` | `/` |

Mỗi trình duyệt chỉ giữ một tài khoản. Muốn mở nhiều vai trò cùng lúc thì dùng thêm cửa sổ ẩn danh hoặc trình duyệt khác.

### Đi hết một vòng

Dùng sự kiện mẫu "Demo check-in: đang mở cửa đón khách" (có phí, đang trong giờ check-in).

| Bước | Vai trò | Thao tác | Kết quả |
| --- | --- | --- | --- |
| 1 | Người tham gia | Mở sự kiện, bấm nút đăng ký | Vé **Chờ thanh toán**, có mã `EH…` và hạn thanh toán |
| 2 | Thu ngân | Tìm mã vé ở **Tra cứu và thu tiền**, bấm **Thu tiền**, rồi **Xác nhận đã thu** | Có phiếu thu `PT-…` |
| 3 | Người tham gia | Tải lại trang vé | Vé **Hợp lệ**, hiện mã QR |
| 4 | Check-in | Chọn sự kiện, quét QR bằng camera hoặc gõ mã vé rồi bấm **Check-in** | Khung xanh "Check-in thành công" |
| 5 | Check-in | Quét lại vé đó | Khung vàng báo vé đã check-in |
| 6 | Quản trị | Mở **Sự kiện** → số người đăng ký của sự kiện | Thấy khách và số tiền đã thu; **Xuất Excel** được |

### Việc thường làm

| Việc | Vai trò | Cách làm |
| --- | --- | --- |
| Tạo sự kiện | Quản trị | **Sự kiện** → **Tạo sự kiện** → điền thông tin → **Lưu và đăng**. **Lưu nháp** thì khách chưa thấy |
| Hủy sự kiện | Quản trị | Mở sự kiện → **Hủy sự kiện** → nhập lý do. Vé đã thu tiền chuyển sang chờ hoàn đủ |
| Tạo tài khoản thu ngân, check-in | Quản trị | **Người dùng** → **Tạo tài khoản nội bộ** |
| Khóa tài khoản | Quản trị | **Người dùng** → **Khóa**. Có hiệu lực ngay |
| Hủy vé | Người tham gia | Mở vé → **Hủy vé** → nhập lý do. Vé đã check-in thì không hủy được |
| Hoàn tiền | Thu ngân | **Hoàn tiền** → **Xử lý** → nhập tiền phạt nếu có → **Xác nhận đã trả** |
| Đối soát | Thu ngân, Quản trị | **Sổ thu chi**, lọc theo ngày hoặc sự kiện |

### Đường dẫn các trang

| Khu vực | Đường dẫn |
| --- | --- |
| Công khai | `/`, `/events`, `/events/:id`, `/login`, `/register`, `/forgot-password`, `/reset-password/:token` |
| Mọi tài khoản | `/profile` |
| Người tham gia | `/my-tickets`, `/my-tickets/:code`, `/my-tickets/:code/feedback` |
| Thu ngân | `/cashier`, `/cashier/payments/:code`, `/cashier/refunds`, `/cashier/refunds/:code` |
| Thu ngân, Quản trị | `/ledger`, `/ledger/:voucherCode` |
| Check-in, Quản trị | `/check-in`, `/check-in/:eventId` |
| Quản trị | `/admin`, `/admin/events`, `/admin/events/:id`, `/admin/events/:id/registrations`, `/admin/categories`, `/admin/users` |

## 6. Đưa lên web bằng Cloudflare

Hệ thống vẫn chạy trên máy của bạn; Cloudflare cấp một địa chỉ HTTPS và chuyển tiếp vào. Miễn phí, không cần tài khoản hay tên miền.

> Chỉ dùng để demo. Ai có link đều đăng nhập được bằng tài khoản mẫu, kể cả quản trị. Không nhập thông tin thật.

Vercel và Cloudflare Pages chỉ chạy được phần giao diện, không chạy được backend Java và MySQL.

### Windows: một lệnh

1. Mở PowerShell ở thư mục `event-hub` và đặt mật khẩu MySQL:

   ```powershell
   $env:MYSQL_PWD = 'mat-khau-root'
   ```

2. Chạy lần đầu. **`-ResetData` xóa toàn bộ database `eventhub`** rồi nạp dữ liệu mẫu, nên không cần làm phần 3 trước:

   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\demo-tunnel.ps1 -ResetData
   ```

3. Chờ dòng `Địa chỉ demo: https://….trycloudflare.com`. Lần đầu mất vài phút để build.

**Đúng khi:** mở địa chỉ đó trên điện thoại dùng 4G thấy trang chủ và đăng nhập được.

Giữ cửa sổ mở và không để máy ngủ. Nhấn Ctrl+C để dừng.

| Lần sau | Lệnh |
| --- | --- |
| Chạy lại, giữ dữ liệu | `powershell -ExecutionPolicy Bypass -File scripts\demo-tunnel.ps1` |
| Vừa kéo code mới | thêm `-Rebuild` |
| Cổng 8090 hoặc 5174 đang bận | thêm `-ApiPort 8091 -WebPort 5175` |
| Xem mọi tùy chọn | `Get-Help .\scripts\demo-tunnel.ps1 -Full` |

### macOS, Linux

1. Làm [phần 3](#3-tạo-database), rồi build:

   ```bash
   (cd backend && ./mvnw -DskipTests package)
   (cd frontend && npm ci && npm run build)
   ```

2. Cửa sổ 1, lấy địa chỉ `https://….trycloudflare.com`:

   ```bash
   cloudflared tunnel --url http://127.0.0.1:5173
   ```

3. Cửa sổ 2, chạy backend với địa chỉ vừa nhận:

   ```bash
   export APP_FRONTEND_URL=https://dia-chi-vua-nhan.trycloudflare.com
   export APP_CORS_ORIGINS=$APP_FRONTEND_URL
   export APP_JWT_SECRET=$(openssl rand -base64 48)
   export SPRING_DATASOURCE_PASSWORD='mat-khau-root'
   java -jar backend/target/event-hub-backend-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1
   ```

4. Cửa sổ 3, chạy giao diện:

   ```bash
   cd frontend && npm run preview -- --host 127.0.0.1
   ```

### Cần biết

- Địa chỉ `trycloudflare.com` đổi mỗi lần chạy. Muốn cố định thì xem [phần 7](#7-tên-miền-riêng).
- Email không gửi đi mà ghi vào `backend/target/demo-logs/backend.out.log`, kể cả link đặt lại mật khẩu. Muốn gửi thật, xem [phần 9](#9-cấu-hình).
- Quét QR bằng camera cần HTTPS: mở bằng địa chỉ công khai, không dùng `http://<địa-chỉ-IP>`.

## 7. Tên miền riêng

Cho địa chỉ cố định, ví dụ `https://eventhub.example.com`. Cần:

- Một tên miền **đã mua** và bạn quản lý được. Cloudflare không cấp tên miền miễn phí.
- Một tài khoản Cloudflare (gói Free là đủ).

> **Chọn tên một cấp.** Chứng chỉ HTTPS miễn phí của Cloudflare chỉ bao `example.com` và `*.example.com`. Dùng được `eventhub.example.com` hay
> `eventhub-ptit.example.com`; còn `eventhub.ptit.example.com` (hai cấp) phải mua thêm Advanced Certificate Manager, nếu không trình duyệt báo lỗi chứng chỉ
> ([tài liệu Cloudflare](https://developers.cloudflare.com/ssl/edge-certificates/universal-ssl/limitations/)).

**Làm một lần**

1. Vào [dash.cloudflare.com](https://dash.cloudflare.com), thêm tên miền, chọn gói Free. Cloudflare cho hai nameserver.
2. Ở trang quản lý của nơi bán tên miền, đổi nameserver sang hai địa chỉ đó. Chờ Cloudflare báo **Active**.
3. Trên máy chạy hệ thống, đăng nhập và tạo tunnel (thay bằng tên miền của bạn):

   ```text
   cloudflared tunnel login
   cloudflared tunnel create eventhub
   cloudflared tunnel route dns eventhub eventhub.example.com
   ```

**Mỗi lần chạy, Windows**

```powershell
$env:MYSQL_PWD = 'mat-khau-root'
powershell -ExecutionPolicy Bypass -File scripts\demo-tunnel.ps1 -Hostname eventhub.example.com
```

Chạy lần đầu thì thêm `-ResetData`. Tunnel đặt tên khác `eventhub` thì thêm `-TunnelName ten-tunnel`.

**Mỗi lần chạy, macOS và Linux:** làm như [phần 6](#macos-linux), với ba thay đổi:

- Bước 2 chạy `cloudflared tunnel run --url http://127.0.0.1:5173 eventhub`.
- Bước 3 đặt `APP_FRONTEND_URL=https://eventhub.example.com`.
- Bước 4 chạy `VITE_ALLOWED_HOST=eventhub.example.com npm run preview -- --host 127.0.0.1`.

**Đúng khi:** `https://eventhub.example.com` mở được trang chủ, không có cảnh báo chứng chỉ, và đăng nhập được.

Thư mục `.cloudflared` trong thư mục người dùng chứa khóa của tunnel: không gửi cho ai và không đưa lên Git.

## 8. Chạy bằng Docker

Cần [Docker Desktop](https://www.docker.com/products/docker-desktop/) hoặc Docker Engine có Compose. Tắt MySQL cài trên máy trước, vì cùng dùng cổng 3306.

1. Chép `.env.example` thành `.env`, điền `MYSQL_ROOT_PASSWORD`, `MYSQL_PASSWORD` và `APP_JWT_SECRET` (tối thiểu 32 ký tự).
2. Chạy:

   ```text
   docker compose up --build
   ```

3. Nạp sự kiện mẫu (không bắt buộc), ở cửa sổ khác, nhập mật khẩu root khi được hỏi:

   ```text
   docker compose cp docs/sql/demo.sql mysql:/tmp/demo.sql
   docker compose exec mysql mysql -uroot -p --default-character-set=utf8mb4 -e "source /tmp/demo.sql"
   ```

| Dịch vụ | Địa chỉ |
| --- | --- |
| Giao diện | http://localhost:5173 |
| API | http://localhost:8080/api/v1/health |
| Swagger | http://localhost:8080/swagger-ui.html |

`docker compose down` để dừng và giữ dữ liệu; `docker compose down -v` **xóa toàn bộ dữ liệu**.

## 9. Cấu hình

Backend đọc biến môi trường. Chạy trên máy thì đặt trong cùng cửa sổ trước khi chạy; chạy Docker thì ghi vào `.env`.

| Biến | Ý nghĩa |
| --- | --- |
| `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | Kết nối MySQL. Mặc định `localhost:3306/eventhub`, `root`, không mật khẩu |
| `APP_JWT_SECRET` | Khóa ký đăng nhập, tối thiểu 32 byte. Để trống: khóa ngẫu nhiên, khởi động lại là mọi người phải đăng nhập lại |
| `APP_FRONTEND_URL` | Địa chỉ đưa vào link trong email |
| `APP_CORS_ORIGINS` | Các địa chỉ web được gọi API, cách nhau bằng dấu phẩy. Mặc định `http://localhost:5173` |
| `VITE_PROXY_TARGET` | Địa chỉ backend mà giao diện gọi tới, đặt trong `frontend/.env.local`. Mặc định `http://localhost:8080` |

**Gửi email thật** cần một tài khoản SMTP:

| Biến | Giá trị |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `mail` (Docker: `docker,mail`) |
| `SMTP_HOST`, `SMTP_PORT` | Theo nhà cung cấp, thường cổng 587 |
| `SMTP_USERNAME`, `SMTP_PASSWORD` | Tài khoản SMTP |
| `SMTP_AUTH`, `SMTP_STARTTLS` | `true` với máy chủ cần đăng nhập và TLS |
| `APP_MAIL_FROM` | Địa chỉ người gửi mà máy chủ SMTP cho phép |

#### Ví dụ với Gmail

1. Bật xác minh 2 bước cho tài khoản Google, rồi tạo **mật khẩu ứng dụng** tại https://myaccount.google.com/apppasswords. Không dùng mật khẩu đăng nhập Gmail.
2. Đặt cấu hình, bỏ khoảng trắng trong mật khẩu ứng dụng.

   **Windows (PowerShell):** chạy trong cùng cửa sổ, trước khi chạy backend ([phần 4](#4-chạy-trên-máy)) hoặc script ([phần 6](#6-đưa-lên-web-bằng-cloudflare)):

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = 'mail'
   $env:SMTP_HOST = 'smtp.gmail.com'
   $env:SMTP_PORT = '587'
   $env:SMTP_AUTH = 'true'
   $env:SMTP_STARTTLS = 'true'
   $env:SMTP_USERNAME = 'dia-chi-cua-ban@gmail.com'
   $env:APP_MAIL_FROM = 'dia-chi-cua-ban@gmail.com'
   $env:SMTP_PASSWORD = 'mat-khau-ung-dung'
   ```

   **macOS, Linux:** đặt các biến như trên bằng `export TEN=gia-tri`. **Docker:** ghi vào `.env`, riêng `SPRING_PROFILES_ACTIVE=docker,mail`.

3. Đăng ký một tài khoản trên hệ thống bằng email thật của bạn, rồi đăng ký một sự kiện. Tài khoản mẫu `@eventhub.local` không nhận được thư.

**Đúng khi:** email đó nhận được thư về vé vừa đăng ký. Không thấy thì xem mục thư rác, rồi xem lỗi trong log backend.

Không đưa mật khẩu hay file `.env` lên Git, không gửi mật khẩu qua chat. Lỡ lộ thì xóa mật khẩu ứng dụng đó và tạo cái mới.

## 10. Cập nhật phiên bản mới

1. Dừng hệ thống và sao lưu:

   ```text
   mysqldump -uroot --default-character-set=utf8mb4 --result-file=sao-luu.sql eventhub
   ```

2. `git pull`
3. Database tạo từ **trước tháng 12/2026**: chạy một lần, đúng thứ tự, hai file trong `docs/sql/migrations/`: `2026-12-audit-review.sql`, rồi `2026-12-hidden-event-completion.sql`. Database tạo bằng phần 3 của tài liệu này thì bỏ qua.
4. Chạy lại [phần 4](#4-chạy-trên-máy), hoặc phần 6 kèm `-Rebuild`.

## 11. Xử lý sự cố

| Hiện tượng | Cách xử lý |
| --- | --- |
| `mysql` hoặc `java` không được nhận diện | Mở lại cửa sổ dòng lệnh. Với `mysql`, chạy lại dòng `$env:Path += …` ở phần 3 |
| `Access denied for user 'root'` | Sai mật khẩu MySQL. Đặt lại `MYSQL_PWD` (nạp dữ liệu, script) hoặc `SPRING_DATASOURCE_PASSWORD` (chạy backend) |
| `Communications link failure` | MySQL chưa chạy. Windows: mở **Services**, khởi động `MySQL84` |
| `Port 8080 was already in use` | Đặt `$env:SERVER_PORT = '8090'` trước khi chạy backend; tạo `frontend/.env.local` có dòng `VITE_PROXY_TARGET=http://localhost:8090` |
| `Port 5173 is already in use` | Đóng chương trình đang dùng cổng đó (thường là cửa sổ giao diện cũ) rồi chạy lại |
| `Unable to establish loopback connection` (Windows) | Tạo thư mục `C:\Temp`, đặt `$env:JAVA_TOOL_OPTIONS = '-Djdk.net.unixdomain.tmpdir=C:/Temp'` rồi chạy lại |
| `running scripts is disabled on this system` | Dùng `npm.cmd` thay `npm`, và chạy script kèm `-ExecutionPolicy Bypass` như hướng dẫn |
| Đăng nhập báo `Invalid CORS request` | Địa chỉ đang mở chưa có trong `APP_CORS_ORIGINS`. Đặt lại rồi khởi động backend |
| Trang chủ hiện nhưng không có sự kiện | Chưa nạp `demo.sql` (phần 3) |
| Link `trycloudflare.com` báo không tìm thấy máy chủ | Chờ vài phút cho DNS cập nhật. Vẫn không được thì Ctrl+C và chạy lại để lấy địa chỉ khác |
| Tên miền riêng báo lỗi chứng chỉ | Tên có hai cấp trở lên, xem lưu ý ở [phần 7](#7-tên-miền-riêng) |
| Tên miền riêng báo `Blocked request` | Chạy script thiếu `-Hostname`, hoặc chưa đặt `VITE_ALLOWED_HOST` |
| Log báo `Authentication failed` khi gửi email | Sai mật khẩu ứng dụng, hoặc đang dùng mật khẩu đăng nhập Gmail. Tạo mật khẩu ứng dụng mới rồi khởi động lại backend |
| Không mở được camera khi check-in | Mở bằng HTTPS hoặc `localhost`, cho phép camera, đóng ứng dụng khác đang dùng camera. Luôn có thể gõ mã vé |

## 12. Dành cho lập trình viên

### Kiến trúc

```text
Trình duyệt ──► Frontend (React, Vite) ──/api, /files──► Backend (Spring Boot) ──► MySQL
```

| Thư mục | Nội dung |
| --- | --- |
| `frontend/` | React 19, TypeScript, Vite, Ant Design 6, TanStack Query |
| `backend/` | Java 21, Spring Boot 3.4, JPA, Security JWT. API ở `/api/v1`, Swagger ở http://localhost:8080/swagger-ui.html |
| `docs/` | Kế hoạch, luồng sử dụng, `sql/` (tạo bảng, dữ liệu mẫu, migration) |
| `scripts/` | `demo-tunnel.ps1`: đưa bản demo lên web |
| `audit/` | Truy vết yêu cầu, nhật ký sửa lỗi, kết quả kiểm thử, bàn giao |

### Kiểm thử

Windows dùng `.\mvnw.cmd` và `npm.cmd` thay cho `./mvnw` và `npm`.

```bash
cd backend
./mvnw test      # unit test
./mvnw verify    # thêm integration test trên MySQL thật
```

Integration test cần MySQL ở `localhost:3306`; đặt mật khẩu bằng `EVENTHUB_TEST_DB_PASSWORD` (đổi máy, tài khoản bằng `EVENTHUB_TEST_DB_HOST`, `EVENTHUB_TEST_DB_USERNAME`).
Test tự tạo và **xóa trắng** các database `eventhub_it*_test`, không đụng tới `eventhub`.

```bash
cd frontend
npm run lint
npm test                             # unit test
npx playwright install chromium      # một lần
npm run e2e                          # cần hệ thống đang chạy và có dữ liệu mẫu
```

E2E tạo sự kiện và tài khoản thật trong database đang nối tới, chỉ chạy với database thử nghiệm. `E2E_BASE_URL` đổi địa chỉ, `E2E_CHANNEL=msedge` dùng trình duyệt có sẵn.

### Tài liệu

- [Ghi chú thay đổi so với `main` cũ](docs/GHI-CHU-THAY-DOI.md)
- [Luồng sử dụng](docs/USERFLOW.md)
- [Database](docs/PLAN-DB.md) · [Backend](docs/PLAN-BE.md) · [Frontend](docs/PLAN-FE.md) · [Wireframe](docs/Wireframe_EventHub.html)
- [Bàn giao và câu hỏi chờ BA](audit/HANDOVER_REPORT.md)
