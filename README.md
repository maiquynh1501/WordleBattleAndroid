# Wordle Battle — Android & Kotlin/JVM TCP Server

Dự án đồ án game **Wordle Battle**: Trò chơi đoán từ thời gian thực trên Android kết nối với máy chủ TCP Socket độc lập, hỗ trợ 3 chế độ chơi: **PvP (Đấu đối kháng online)**, **PvE (Đấu với Bot AI 3 cấp độ)**, và **Practice (Luyện tập tự do)**.

---

## 1. Kiến trúc & Công nghệ

### Android Client (`:app`)
- **Ngôn ngữ**: Kotlin (Java 17 target).
- **Mô hình**: Android Native MVVM (Single Activity with Jetpack Navigation Component).
- **Lưu trữ nội bộ**: Android Jetpack Room Database v3 (`wordle_battle_db`) với hỗ trợ offline sync.
- **Giao tiếp mạng**: `TcpSocketClient` kết nối TCP Socket thuần với định dạng gói tin JSON (`type` + `payload`).
- **Giao diện**: ViewBinding, Custom KeyboardView, Custom BoardView 6x5 ô màu, dark theme trực quan.

### Game Server (`:server`)
- **Ngôn ngữ**: Kotlin/JVM Console Application độc lập.
- **Cơ sở dữ liệu**: H2 Database nhúng (v2.2.224), tương thích chuẩn bị nâng cấp PostgreSQL thông qua JetBrains Exposed ORM (v0.50.1).
- **Giao thức mạng**: TCP ServerSocket lắng nghe trên cổng `9090` (mặc định bind `0.0.0.0`).
- **Quản lý đồng thời**: Kotlin Coroutines (`Dispatchers.IO`), `ConcurrentHashMap` điều phối phiên đấu, trạng thái người chơi và lời mời.
- **Bảo mật**: Mật khẩu mã hóa băm SHA-256; Server là nguồn chân lý duy nhất (Single Source of Truth) tính điểm và lưu lịch sử.

---

## 2. Yêu cầu môi trường

Để build và chạy toàn bộ dự án, máy tính cần đáp ứng:

| Thành phần | Yêu cầu tối thiểu | Khuyến nghị |
|---|---|---|
| **Hệ điều hành** | Windows 10/11, macOS, hoặc Linux | Windows 11 / macOS |
| **JDK** | JDK 17 (bắt buộc cho AGP 8.9.0) | Eclipse Adoptium Temurin OpenJDK 17 |
| **Android Studio** | Android Studio Ladybug (2024.2+) hoặc mới hơn | Bản mới nhất có Android SDK 36 |
| **Android SDK** | compileSdk = 36, minSdk = 24 | Hỗ trợ 95%+ thiết bị Android thực tế |
| **Gradle** | 8.14 (đã tích hợp sẵn qua Gradle Wrapper) | Sử dụng `./gradlew` hoặc `.\gradlew.bat` |

> ⚠️ **Lưu ý quan trọng về JDK trong `gradle.properties`**:
> File `gradle.properties` trong project có thể chứa cấu hình `org.gradle.java.home`. Nếu đường dẫn JDK trên máy bạn khác với đường dẫn này, hãy mở `gradle.properties` và sửa lại đường dẫn trỏ đúng thư mục cài đặt JDK 17 trên máy bạn (hoặc xóa/comment dòng đó nếu biến môi trường `JAVA_HOME` đã trỏ đúng JDK 17).

---

## 3. Hướng dẫn Clone và Mở Project

### Bước 1: Clone Repository
```bash
git clone https://github.com/maiquynh1501/WordleBattleAndroid.git
cd WordleBattleAndroid
```
*(Nếu bạn clone thư mục cha chứa cả mockup, thư mục Android nằm tại `android/`)*.

### Bước 2: Mở bằng Android Studio
1. Mở Android Studio -> Chọn **Open**.
2. Trỏ đến thư mục `android/` của dự án (nơi chứa file `settings.gradle.kts` và `gradlew.bat`).
3. Chờ Android Studio đồng bộ Gradle (Sync Project with Gradle Files).

---

## 4. Hướng dẫn Chạy Server

Server là module độc lập `:server`. Server **phải được khởi động trước** khi client đăng nhập hoặc chơi chế độ PvP.

### Cách 1: Chạy bằng dòng lệnh (Khuyến nghị)
Mở Terminal tại thư mục `android/`:
- **Windows (PowerShell/CMD)**:
  ```powershell
  .\gradlew.bat :server:run
  ```
- **macOS / Linux**:
  ```bash
  ./gradlew :server:run
  ```

### Cách 2: Chạy trực tiếp từ Android Studio
1. Mở file `server/src/main/kotlin/com/example/wordlebattle/server/ServerApp.kt`.
2. Nhấn biểu tượng **Play (Run)** màu xanh bên cạnh hàm `fun main()`.

Khi server khởi động thành công, màn hình sẽ hiển thị:
```text
==================================================
  Wordle Battle Kotlin/JVM TCP Server (PvP Match Active)
  Port: 9090
==================================================
[Database] Connected to jdbc:h2:file:./server_data/wordle_server_db;DB_CLOSE_DELAY=-1;AUTO_SERVER=TRUE (org.h2.Driver)
[Server] Listening for TCP connections on port 9090...
```

---

## 5. Khởi tạo Cơ sở dữ liệu H2

- **Hoàn toàn tự động**: Bạn **không cần** cài đặt phần mềm H2 hay chạy bất kỳ script SQL nào.
- Khi server khởi động lần đầu, `DatabaseFactory.kt` sẽ tự động tạo thư mục `server/server_data/` và tự sinh các bảng `players`, `match_history`, `score_audit_log`.
- **Tài khoản**: Đăng ký trực tiếp trên màn hình ứng dụng Android Client. Server sẽ tự động lưu và mã hóa mật khẩu bằng SHA-256.

> 🔒 **Quy tắc chia sẻ Database**:
> File database `wordle_server_db.mv.db` chứa dữ liệu cục bộ và được đặt trong `.gitignore` để tránh xung đột mã nguồn. Nếu hai thành viên trong nhóm muốn chơi đối kháng với nhau, **một máy tính chạy server** và các máy client kết nối vào IP của máy chủ đó (xem Mục 6).

---

## 6. Cấu hình Địa chỉ IP kết nối Server

Địa chỉ kết nối được cấu hình tập trung tại file:
`app/src/main/java/com/example/wordlebattle/data/network/NetworkConfig.kt`:

```kotlin
object NetworkConfig {
    @Volatile
    var serverHost: String = "10.0.2.2" // Địa chỉ mặc định

    @Volatile
    var serverPort: Int = 9090

    const val TIMEOUT_MS: Int = 5000
}
```

### Các trường hợp kết nối cụ thể:

#### Trường hợp A: Sử dụng Android Emulator (Chạy trên cùng máy với Server)
- Giữ nguyên mặc định: `serverHost = "10.0.2.2"` (IP ảo của máy host trong Android Emulator).

#### Trường hợp B: Sử dụng Thiết bị thật cắm cáp USB (ADB Port Forwarding)
- Cắm điện thoại vào máy tính, bật chế độ USB Debugging.
- Chạy lệnh forward cổng:
  ```bash
  adb reverse tcp:9090 tcp:9090
  ```
- Đặt `serverHost = "127.0.0.1"`.

#### Trường hợp C: Hai thiết bị kết nối qua mạng Wi-Fi LAN
1. Tìm địa chỉ IP nội bộ của máy chạy Server (Ví dụ: `192.168.1.15`).
   - Windows: chạy `ipconfig` trong CMD.
   - macOS/Linux: chạy `ifconfig` hoặc `ip a`.
2. Sửa trong `NetworkConfig.kt`:
   ```kotlin
   var serverHost: String = "192.168.1.15" // IP máy chạy Server
   ```
3. Đảm bảo Windows Defender Firewall cho phép cổng TCP `9090`.

#### Trường hợp D: Hai thành viên ở xa qua Internet / VPN
- Sử dụng mạng ảo riêng như **Tailscale** hoặc **Radmin LAN**.
- Đặt `serverHost` bằng IP Tailscale/VPN của máy chủ (ví dụ `100.x.y.z`).

---

## 7. Build và Cài đặt Android Client

### Chạy từ Android Studio:
1. Chọn configuration **`app`** trên thanh toolbar.
2. Chọn thiết bị chạy (Emulator hoặc Thiết bị thật).
3. Bấm **Run (Shift + F10)**.

### Build APK Debug từ dòng lệnh:
- **Windows**:
  ```powershell
  .\gradlew.bat :app:assembleDebug
  ```
- **macOS / Linux**:
  ```bash
  ./gradlew :app:assembleDebug
  ```
File APK xuất ra tại: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 8. Chạy Kiểm thử (Unit Tests)

Dự án có sẵn hệ thống unit test toàn diện cho cả Client và Server:

### Kiểm thử Server (120 tests):
```powershell
.\gradlew.bat :server:test
```
*Bao gồm: Xác thực tài khoản, kiểm tra đồng thời, xử lý thách đấu, chấm điểm PvP, logic timeout, và tính toàn vẹn dữ liệu.*

### Kiểm thử Android Client (69 tests):
```powershell
.\gradlew.bat :app:testDebugUnitTest
```
*Bao gồm: Thuật toán so khớp từ Wordle 2-pass, thuật toán Bot AI 3 cấp độ, kiểm tra ma trận BoardView, và Room local cache.*

---

## 9. Quy trình Kiểm thử Đối kháng 2 Thiết bị

Để kiểm thử tính năng PvP, Presence và Rematch:
1. Khởi động Server (`.\gradlew.bat :server:run`).
2. Mở 2 thiết bị (ví dụ: Emulator A và Emulator B, hoặc 2 máy tính kết nối cùng Server IP).
3. **Thiết bị A**: Đăng ký tài khoản `player1` -> Đăng nhập -> Vào màn hình **PvP Lobby**.
4. **Thiết bị B**: Đăng ký tài khoản `player2` -> Đăng nhập.
5. Danh sách người chơi online trên cả 2 máy sẽ cập nhật trạng thái `Online` (chấm xanh).
6. **Kiểm tra trạng thái Bận (Busy)**:
   - Cho `player2` bắt đầu chơi một ván PvE hoặc Practice.
   - Trên máy A, `player2` sẽ chuyển sang trạng thái `Bận` (chấm vàng/đỏ). Nếu A bấm "Mời", hệ thống sẽ từ chối ngay.
7. **Kiểm tra Trận đấu PvP**:
   - `player2` quay về Menu/Lobby.
   - `player1` bấm nút **Mời** `player2`.
   - `player2` nhận hộp thoại đếm ngược 15s -> Bấm **Chấp nhận**.
   - Cả hai cùng vào bàn cờ 6x5, nhận cùng từ khóa và đồng hồ 30s/lượt.
   - Khi hoàn thành ván, màn hình Kết quả hiện ra và cho phép bấm **Chơi lại (Rematch)**.

---

## 10. Những file KHÔNG ĐƯỢC COMMIT vào Git

File `.gitignore` của dự án đã được thiết lập để tự động bỏ qua:
- `local.properties`: Chứa đường dẫn SDK cục bộ của từng máy.
- `server/server_data/`, `*.mv.db`, `*.trace.db`: File cơ sở dữ liệu nhúng H2.
- `**/build/`, `bin/`, `.gradle/`: File biên dịch và bộ nhớ đệm Gradle.
- `.idea/caches/`, `.idea/shelf/`, `.idea/deploymentTargetSelector.xml`: Cấu hình cá nhân của Android Studio.
- `*.apk`, `*.aab`: Gói cài đặt nhị phân.

---

## 11. Quy tắc Phối hợp Nhóm (Git Workflow)

1. **Pull code mới nhất trước khi làm việc**:
   ```bash
   git pull origin master
   ```
2. **Tạo nhánh tính năng riêng**:
   ```bash
   git checkout -b feature/ten-tinh-nang
   ```
3. **Kiểm tra trạng thái file trước khi commit**:
   ```bash
   git status
   ```
   *Tuyệt đối không commit các file nhị phân, database hoặc secret.*
4. **Chạy test trước khi commit**:
   ```bash
   .\gradlew.bat :server:test
   .\gradlew.bat :app:testDebugUnitTest
   ```
5. **Push nhánh và tạo Pull Request**:
   ```bash
   git push origin feature/ten-tinh-nang
   ```
