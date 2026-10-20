# BÁO CÁO AUDIT TOÀN DIỆN DỰ ÁN WORDLE BATTLE
## TÀI LIỆU PHÂN TÍCH, THIẾT KẾ VÀ DỮ LIỆU ĐẦU VÀO CHO BÁO CÁO ĐỒ ÁN 6 CHƯƠNG

*Thời điểm audit:* 21/10/2026  
*Phiên bản mã nguồn kiểm toán:* `WordleBattleAndroid` (Master Branch)  
*Mục đích:* Khảo sát, phân tích toàn diện hiện trạng mã nguồn, kiến trúc, mạng, cơ sở dữ liệu, ca kiểm thử thực tế để cung cấp số liệu, sơ đồ và luận cứ chính xác cho việc soạn thảo Báo cáo Đồ án tốt nghiệp / Bài tập lớn gồm 6 chương.

---

## MỤC LỤC
- [A. Tóm tắt hiện trạng dự án](#a-tóm-tắt-hiện-trạng-dự-án)
- [B. Kiến trúc và cấu trúc source code](#b-kiến-trúc-và-cấu-trúc-source-code)
- [C. Bảng đối chiếu chức năng](#c-bảng-đối-chiếu-chức-năng)
- [D. Yêu cầu chức năng và phi chức năng đã xác minh](#d-yêu-cầu-chức-năng-và-phi-chức-năng-đã-xác-minh)
- [E. Phân tích nghiệp vụ, Actor, Use Case và Kịch bản](#e-phân-tích-nghiệp-vụ-actor-use-case-và-kịch-bản)
- [F. Danh sách Class và vai trò thực tế](#f-danh-sách-class-và-vai-trò-thực-tế)
- [G. Kiến trúc mạng và Bảng Message TCP/JSON](#g-kiến-trúc-mạng-và-bảng-message-tcpjson)
- [H. Schema Database và Cơ chế lưu trữ](#h-schema-database-và-cơ-chế-lưu-trữ)
- [I. Thiết kế UI/UX và Danh sách ảnh cần chụp](#i-thiết-kế-uiux-và-danh-sách-ảnh-cần-chụp)
- [J. Các Module và Thuật toán cần trình bày trong Chương 4](#j-các-module-và-thuật-toán-cần-trình-bày-trong-chương-4)
- [K. Test hiện có, Bằng chứng kiểm thử và Test Case đề xuất](#k-test-hiện-có-bằng-chứng-kiểm-thử-và-test-case-đề-xuất)
- [L. Các vấn đề, rủi ro và hạn chế](#l-các-vấn-đề-rủi-ro-và-hạn-chế)
- [M. Nội dung đầu vào theo từng chương của Báo cáo 6 chương](#m-nội-dung-đầu-vào-theo-từng-chương-của-báo-cáo-6-chương)
- [N. Ma trận truy vết Yêu cầu → Code → Test](#n-ma-trận-truy-vết-yêu-cầu--code--test)
- [O. Danh sách thông tin chưa xác minh và cách xác minh](#o-danh-sách-thông-tin-chưa-xác-minh-và-cách-xác-minh)

---

## A. TÓM TẮT HIỆN TRẠNG DỰ ÁN

1. **Bản chất dự án**: Ứng dụng giải đố từ vựng tiếng Anh Wordle nhiều người chơi thời gian thực (Real-time Multiplayer Wordle Battle) chạy trên hệ điều hành Android, kết hợp máy chủ điều phối độc lập viết bằng Kotlin/JVM.
2. **Quy mô Codebase**:
   - Gồm 2 Gradle Module chính: `:app` (Android Client) và `:server` (Backend Server).
   - Module Server độc lập, không chạy nhúng (embedded) trong Android.
3. **Các chế độ chơi thực tế đã hoàn thiện**:
   - **PvP (Player vs Player)**: Đấu đối kháng trực tuyến 1v1 qua TCP Socket với người chơi khác, sinh từ bí mật chung, so tài số lượt đoán và thời gian hoàn thành, tái đấu trực tiếp.
   - **PvE (Player vs Environment)**: Đấu đơn với Bot máy tự động (hỗ trợ 3 cấp độ: Dễ, Trung bình, Khó) với thuật toán lọc tập từ ứng viên.
   - **Luyện tập (Practice / Solo)**: Chơi đơn không áp lực thời gian, không tính điểm cạnh tranh, hỗ trợ rèn luyện tư duy từ vựng.
4. **Hệ thống dữ liệu**:
   - **Server Database**: H2 Database phiên bản 2.2.224 chạy ở chế độ Embedded File Mode (`wordle_server_db.mv.db`), quản lý qua Exposed ORM v0.50.1. Là **Nguồn chân lý duy nhất (Single Source of Truth)** về tài khoản, mật khẩu băm SHA-256, điểm số cạnh tranh và lịch sử trận đấu.
   - **Client Local Database**: SQLite Room v2.6.1 (`wordle_battle_db`), đóng vai trò bộ nhớ đệm ngoại tuyến (Offline Cache), hỗ trợ đồng bộ trạng thái khi có kết nối mạng.
5. **Độ tin cậy kiểm thử**:
   - Server Tests: 120/120 tests tự động vượt qua (100% PASS).
   - Android Client Tests: 69/69 tests tự động vượt qua (100% PASS).
   - Kiểm thử thực tế trên 2 thiết bị vật lý: Xác nhận hoạt động đồng bộ chính xác về Presence (Online / Bận / Offline), Lời mời, Vào trận, Tái đấu, Thoát trận.

---

## B. KIẾN TRÚC VÀ CẤU TRÚC SOURCE CODE

### 1. Phân cấp Cây thư mục Project (Rút gọn)
```
Wordle Game Development/android/
├── build.gradle.kts                   # Root build configuration
├── settings.gradle.kts                # Khai báo include(":app", ":server")
├── gradle/libs.versions.toml          # Quản lý tập trung dependencies & versions
├── app/                               # MODULE ANDROID CLIENT
│   ├── build.gradle.kts               # Plugin: android.application, kotlin, ksp, serialization
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml    # Khai báo MainActivity, Permissions (INTERNET, ACCESS_NETWORK_STATE)
│       │   ├── java/com/example/wordlebattle/
│       │   │   ├── MainActivity.kt    # Single-Activity container, destination presence listener
│       │   │   ├── WordleBattleApp.kt # Application class khởi tạo Room database
│       │   │   ├── data/
│       │   │   │   ├── dictionary/WordleDictionary.kt   # Bộ từ vựng, thuật toán kiểm tra từ, logic Bot
│       │   │   │   ├── local/                           # Room Database, DAOs, SessionManager
│       │   │   │   ├── model/                           # Entity, Domain model, Enums
│       │   │   │   ├── network/                         # TcpSocketClient, NetworkConfig, Protocol DTOs
│       │   │   │   └── repository/                      # AuthRepo, GameRepo, TcpPvPRepo, LeaderboardRepo
│       │   │   └── ui/                                  # Giao diện MVVM (Auth, Menu, PvP, PvE, Game, Leaderboard)
│       │   └── res/                                     # Layouts XML, Drawables, Navigation Graph (nav_graph.xml)
│       └── test/                                        # Unit & Integration tests client (69 tests)
└── server/                            # MODULE BACKEND KOTLIN/JVM
    ├── build.gradle.kts               # Plugin: application, kotlin.jvm, serialization
    ├── server_data/                   # Thư mục lưu trữ database H2 vật lý
    │   └── wordle_server_db.mv.db     # File dữ liệu H2
    └── src/
        ├── main/kotlin/com/example/wordlebattle/server/
        │   ├── ServerApp.kt           # Main entrypoint, khởi tạo Socket server port 9090
        │   ├── auth/AuthService.kt    # Logic xác thực đăng nhập/đăng ký
        │   ├── challenge/ChallengeService.kt # Quản lý lời mời PvP, timeout 15s
        │   ├── db/                    # Exposed Tables, DatabaseFactory, Repositories
        │   ├── leaderboard/LeaderboardService.kt # Thuật toán xếp hạng & tie-breaker
        │   ├── match/MatchSessionManager.kt      # Điều phối ván đấu PvP thời gian thực
        │   ├── network/               # ClientConnection, ConnectionManager, MessageRouter
        │   └── protocol/              # DTOs, Envelopes tuần tự hóa JSON
        └── test/                      # Bộ test tích hợp Server (120 tests)
```

### 2. Các phiên bản công nghệ đã xác minh (`gradle/libs.versions.toml`)
- **Ngôn ngữ**: Kotlin `2.0.21` (JVM Target 17).
- **Android Toolchain**: Android Gradle Plugin (AGP) `8.9.0`, KSP `2.0.21-1.0.27`.
- **Thư viện Android**: AndroidX Core KTX `1.15.0`, AppCompat `1.7.0`, Navigation Fragment/UI KTX `2.8.5`, Lifecycle `2.8.7`, Material Components `1.12.0`.
- **Bộ nhớ đệm Android**: Room Runtime & KTX `2.6.1`.
- **Backend Database**: H2 Database `2.2.224`, Exposed ORM `0.50.1` (`core`, `jdbc`, `dao`).
- **PostgreSQL Driver**: `org.postgresql:postgresql:42.7.3` (sẵn sàng cho cấu hình biến môi trường).
- **Bất đồng bộ & Tuần tự hóa**: Kotlinx Coroutines `1.9.0`, Kotlinx Serialization JSON `1.7.3`.
- **Kiểm thử**: JUnit `4.13.2`, AndroidX JUnit `1.3.0`, Kotlinx Coroutines Test `1.9.0`.

---

## C. BẢNG ĐỐI CHIẾU CHỨC NĂNG

| Mã CN | Tên chức năng | Trạng thái | Vị trí cài đặt (File / Class / Function) | Cơ chế hoạt động & Luồng dữ liệu |
|---|---|:---:|---|---|
| **F-01** | Đăng ký tài khoản | **Hoàn thành** | `AuthRepository.kt:147` (`register`), `AuthService.kt:53`, `DatabaseFactory.kt:15` (`PlayersTable`) | Client gửi `REGISTER` qua TCP JSON; Server kiểm tra tính duy nhất trong `PlayersTable`, băm SHA-256, sinh UUID mới, trả về kết quả; Client lưu Room cache. |
| **F-02** | Đăng nhập hệ thống | **Hoàn thành** | `AuthRepository.kt:84` (`login`), `AuthService.kt:20`, `MessageRouter.kt:276` | Client gửi `LOGIN`; Server đối soát mật khẩu băm, trả về điểm số authoritative và UUID; Client đồng bộ điểm vào Room và yêu cầu tải lịch sử (`HISTORY_REQUEST`). |
| **F-03** | Đăng xuất | **Hoàn thành** | `AuthRepository.kt:209` (`logout`), `ConnectionManager.kt:125` | Xóa `sessionId` trong `SessionManager`, ngắt kết nối socket, giải phóng session trên Server, broadcast trạng thái `offline`. |
| **F-04** | Sảnh PvP & Presence | **Hoàn thành** | `PvPLobbyViewModel.kt:70`, `ConnectionManager.kt:92`, `MainActivity.kt:120` | Server broadcast `ONLINE_PLAYERS_UPDATE` mỗi khi có thay đổi. Hiển thị danh sách kèm trạng thái: `Sẵn sàng` (xanh), `Đang bận` (hổ phách), `Offline` (xám). |
| **F-05** | Mời đấu & Ghép trận | **Hoàn thành** | `ChallengeService.kt:45` (`sendInvite`), `TcpPvPRepositoryImpl.kt:658` | A gửi `SEND_INVITE`; Server kiểm tra B có `idle` không, nếu `busy` từ chối ngay (`target_busy`), nếu `idle` chuyển `RECEIVE_INVITE` tới B với timer 15 giây. |
| **F-06** | Phản hồi lời mời (Chấp nhận / Từ chối) | **Hoàn thành** | `ChallengeService.kt:191` (`respondInvite`) | B từ chối -> A nhận `INVITE_RESULT(rejected)`. B chấp nhận -> Server khóa nguyên tử trạng thái 2 bên thành `busy`, hủy mọi lời mời khác, gửi `MATCH_READY` và `GAME_START`. |
| **F-07** | Hủy lời mời đang chờ | **Hoàn thành** | `ChallengeService.kt:145` (`cancelInvite`), `PvPLobbyFragment.kt:240` | A bấm Hủy -> Server hủy pending invite, gửi `INVITE_CANCELLED` tới B để tự đóng dialog lời mời; A trở về trạng thái IDLE ngay. |
| **F-08** | Bàn cờ Wordle 6×5 & Bàn phím ảo | **Hoàn thành** | `BoardView.kt`, `KeyboardView.kt`, `GameFragment.kt:70` | Custom View vẽ lưới 6 hàng x 5 cột; phím ảo đổi màu đồng bộ theo trạng thái ký tự (`CORRECT` xanh lá, `PRESENT` vàng, `ABSENT` xám). |
| **F-09** | Thuật toán so khớp từ vựng | **Hoàn thành** | `WordleDictionary.kt:470` (`checkGuess`) | Thuật toán 2 lượt (2-pass): Lượt 1 tìm khớp chính xác vị trí; Lượt 2 quét ký tự xuất hiện khác vị trí có xử lý đếm ký tự trùng (duplicate letters). |
| **F-10** | Quản lý Timer lượt chơi | **Hoàn thành** | `GameViewModel.kt:362` (`startPvpVisualTimer`, `startTurnTimer`) | PvP: đếm ngược 30s từ Server; PvE: đếm ngược 30s (quá giờ tự skip); Practice: đếm tiến thời gian thực (stopwatch) không giới hạn. |
| **F-11** | Đấu với Bot (PvE) | **Hoàn thành** | `GameViewModel.kt:402` (`startBotLoop`), `WordleDictionary.kt:497` (`botPickWord`) | 3 độ khó: Dễ (nghĩ 4-8s, 60% đoán ngẫu nhiên), Trung bình (2.5-5s, tối ưu từ), Khó (1.5-3s, thuật toán STARE + constraint filtering). |
| **F-12** | Chế độ Luyện tập (Practice) | **Hoàn thành** | `SingleLobbyFragment.kt`, `GameViewModel.kt:103` | Chơi đơn offline, không tính điểm cạnh tranh (điểm thưởng = 0.0), lưu lịch sử cục bộ tại Room với `syncStatus = "SYNCED"`. |
| **F-13** | Xử lý kết quả & Ghi điểm | **Hoàn thành** | `MatchSessionManager.kt:460` (`finishMatch`), `GameViewModel.kt:757` | Thắng: +1.0 điểm; Hòa: +0.5 điểm; Thua: 0.0 điểm. Server ghi nhận vào DB và cập nhật bảng xếp hạng duy nhất 1 lần (idempotent). |
| **F-14** | Tái đấu (Rematch) | **Hoàn thành** | `MatchSessionManager.kt:630` (`requestRematch`, `respondRematch`) | Giữ trạng thái `busy` trên màn hình kết quả; nếu 2 bên cùng đồng ý, Server sinh `matchId` mới và phát `GAME_START` mới; nếu 1 bên rời đi, bên kia nhận thông báo đối thủ đã thoát. |
| **F-15** | Bảng xếp hạng (Leaderboard) | **Hoàn thành** | `LeaderboardService.kt:11`, `LeaderboardViewModel.kt:39` | Sắp xếp 5 cấp tiêu chí: Tổng điểm -> Điểm đối thủ TB -> Số lượt đoán thắng TB -> Thời gian thắng TB -> Thứ tự bảng chữ cái. |
| **F-16** | Lịch sử trận đấu đa chế độ | **Hoàn thành** | `PvELobbyViewModel.kt:80`, `PvPLobbyViewModel.kt:80`, `PostgresMatchHistoryRepository.kt` | Phân tách rõ ràng tab PvP và PvE; ẩn danh tên bot thành `Bot - Dễ/Trung bình/Khó`; thuật toán gộp và khử trùng lặp (deduplicate) giữa Server và Room. |
| **F-17** | Khôi phục & Reconnect | **Hoàn thành** | `TcpPvPRepositoryImpl.kt:174`, `ConnectionManager.kt:125` | Tự động đăng nhập lại khi có mạng, phục hồi trạng thái `lastReportedStatus` (nếu đang trong ván/kết quả thì giữ `busy`, ở sảnh thì giữ `idle`). |

---

## D. YÊU CẦU CHỨC NĂNG VÀ PHI CHỨC NĂNG ĐÃ XÁC MINH

### 1. Yêu cầu chức năng (Functional Requirements - FR)
- **FR-01 (Xác thực)**: Hệ thống phải cho phép đăng ký tài khoản với username (3-18 ký tự) và mật khẩu (tối thiểu 4 ký tự), đăng nhập và tự động duy trì phiên.
- **FR-02 (Presence Real-time)**: Người chơi chỉ được phép nhận lời mời thách đấu khi đang ở màn hình sảnh ngoài trận đấu và ở trạng thái `idle`. Bất kỳ khi nào ở trong ván chơi hoặc màn hình kết quả (`ResultBottomSheetFragment`), người chơi phải ở trạng thái `busy`.
- **FR-03 (Chống xung đột mời đấu)**: Khi có 2 lời mời đồng thời hoặc đối thủ bận, Server phải phản hồi ngay lập tức `target_busy`, không được để Client rơi vào trạng thái chờ 15 giây vô nghĩa.
- **FR-04 (Tính toàn vẹn kết quả)**: Mỗi ván đấu PvP hoặc PvE chỉ được ghi nhận điểm và lịch sử đúng 1 lần vào cơ sở dữ liệu (Idempotent Execution), không xảy ra tình trạng cộng đúp khi mạng chập chờn gửi lại gói tin.
- **FR-05 (Luật chơi Wordle chuẩn)**: Từ đoán phải có đúng 5 chữ cái và nằm trong danh từ điển hợp lệ (`VALID_GUESSES_SET`). Phản hồi chính xác trạng thái từng ký tự: Xanh lá (Đúng vị trí), Vàng (Có trong từ nhưng sai vị trí), Xám (Không có trong từ).

### 2. Yêu cầu phi chức năng (Non-Functional Requirements - NFR)
- **NFR-01 (Tính nhất quán dữ liệu - Consistency)**: Server là nguồn chân lý duy nhất. Client Android không có quyền tự gửi lệnh tăng điểm. Mọi thay đổi điểm số phải được tính toán và phê chuẩn bởi Server.
- **NFR-02 (Tính khả dụng & Độ bền vững - Durability)**: Khi Server tắt hoặc khởi động lại, 100% dữ liệu tài khoản, điểm số và lịch sử đấu trong file `wordle_server_db.mv.db` phải được bảo toàn nguyên vẹn.
- **NFR-03 (Độ trễ thấp - Low Latency)**: Giao thức kết nối trực tiếp qua TCP Socket nhị phân/chuỗi JSON không qua trung gian HTTP overhead, đảm bảo gửi nhận nước đi và đếm thời gian tức thời.
- **NFR-04 (Bảo mật tài khoản - Security)**: Mật khẩu người dùng được băm một chiều bằng thuật toán SHA-256 trước khi lưu xuống cơ sở dữ liệu; Server từ chối mọi gói tin can thiệp điểm trực tiếp (`UPDATE_SCORE`).
- **NFR-05 (Khả năng tương thích Android)**: Hỗ trợ Android API level từ 24 trở lên (Android 7.0 đến Android 15), giao diện co giãn tối ưu tỷ lệ bàn cờ và bàn phím trên nhiều kích thước màn hình.

---

## E. PHÂN TÍCH NGHIỆP VỤ, ACTOR, USE CASE VÀ KỊCH BẢN

### 1. Danh sách Actor
1. **Player (Người chơi)**: Người dùng trực tiếp tương tác với ứng dụng Android để đăng ký, đăng nhập, tìm trận PvP, chơi PvE, luyện tập và xem bảng xếp hạng.
2. **Wordle Bot (Hệ thống AI đối thủ)**: Tác nhân hệ thống mô phỏng người chơi máy trong chế độ PvE với các cấp độ tư duy từ vựng khác nhau.
3. **Wordle Server (Máy chủ điều phối)**: Tác nhân hệ thống đóng vai trò trọng tài trận đấu, quản lý phiên kết nối, tính điểm và lưu trữ cơ sở dữ liệu.

### 2. Danh sách Use Case chính và Quan hệ
- **UC-01: Đăng nhập / Đăng ký**:
  - `<<include>>` UC-01.1: Băm mật khẩu SHA-256.
  - `<<include>>` UC-01.2: Đồng bộ hồ sơ từ Server về Room Cache.
- **UC-02: Quản lý Sảnh & Kết nối PvP**:
  - `<<include>>` UC-02.1: Lắng nghe danh sách người chơi trực tuyến.
  - `<<extend>>` UC-02.2: Gửi lời mời thách đấu (Thành công khi đối thủ `idle`).
  - `<<extend>>` UC-02.3: Nhận & phản hồi lời mời (Chấp nhận / Từ chối / Hủy).
- **UC-03: Chơi trận PvP thời gian thực**:
  - `<<include>>` UC-03.1: Nhập và kiểm tra tính hợp lệ của từ.
  - `<<include>>` UC-03.2: Nhận diện phản hồi màu ký tự.
  - `<<include>>` UC-03.3: Quản lý thời gian lượt đấu (30 giây).
  - `<<extend>>` UC-03.4: Đầu hàng / Rời trận đấu.
  - `<<extend>>` UC-03.5: Yêu cầu tái đấu (Rematch).
- **UC-04: Chơi trận PvE với Bot**:
  - `<<include>>` UC-04.1: Chọn mức độ khó (Dễ / Trung bình / Khó).
  - `<<include>>` UC-04.2: Điều phối vòng lặp nước đi của Bot.
  - `<<include>>` UC-04.3: Gửi kết quả ván đấu lên Server.
- **UC-05: Chơi chế độ Luyện tập (Practice)**:
  - `<<include>>` UC-05.1: Đoán từ không giới hạn thời gian.
  - `<<include>>` UC-05.2: Ghi nhận lịch sử offline cục bộ.
- **UC-06: Tra cứu Bảng xếp hạng & Lịch sử**:
  - `<<include>>` UC-06.1: Tải bảng xếp hạng đa tiêu chí từ Server.
  - `<<include>>` UC-06.2: Lọc lịch sử đấu theo chế độ (PvP / PvE).

### 3. Kịch bản nghiệp vụ chi tiết (Use Case Specifications)

#### Kịch bản 1: Mời đấu và Khởi tạo trận PvP (UC-02.2 & UC-02.3)
- **Actor**: Player A (Người mời), Player B (Người nhận), Wordle Server.
- **Tiền điều kiện**: Cả A và B đã đăng nhập thành công và đang ở màn hình Sảnh PvP (`PvPLobbyFragment`), trạng thái của cả hai đều là `idle`.
- **Luồng sự kiện chính**:
  1. Player A nhấn nút "MỜI" bên cạnh tên Player B trên danh sách.
  2. Client A gửi gói tin `SEND_INVITE(targetId = B.id)` lên Server. Nút trên A chuyển thành "CHỜ...".
  3. Server tiếp nhận, kiểm tra B đang `idle`, sinh bản ghi `PendingInvitation` và kích hoạt bộ hẹn giờ timeout 15s.
  4. Server gửi `RECEIVE_INVITE(fromId = A.id, fromUsername, fromScore)` đến socket của B.
  5. Client B hiển thị dialog thách đấu kèm thông tin của A và 2 nút "CHẤP NHẬN" / "TỪ CHỐI".
  6. Player B nhấn "CHẤP NHẬN". Client B gửi `RESPOND_INVITE(fromId = A.id, accept = true)` lên Server.
  7. Server nhận phản hồi, khóa nguyên tử (atomic lock) trạng thái cả A và B thành `busy`, hủy mọi pending invite khác liên quan.
  8. Server sinh `matchId` duy nhất, chọn ngẫu nhiên từ bí mật 5 chữ cái, gửi `MATCH_READY` và `GAME_START` tới cả A và B.
  9. Client A và Client B tự động chuyển hướng màn hình vào `GameFragment` và bắt đầu đếm ngược thời gian.
- **Luồng thay thế 1 (B từ chối)**: Tại bước 6, B nhấn "TỪ CHỐI" -> Server gửi `INVITE_RESULT(accepted = false, reason = "rejected")` về A -> Dialog của B đóng, nút của A trở lại trạng thái "MỜI".
- **Luồng thay thế 2 (A hủy lời mời)**: Trước khi B phản hồi, A nhấn "HỦY" trên dialog chờ -> Client A gửi `CANCEL_INVITE` -> Server hủy pending invite và gửi `INVITE_CANCELLED` tới B -> Dialog trên B tự động biến mất.
- **Luồng ngoại lệ (B bận do race condition)**: Nếu đúng lúc A bấm mời, B bấm chơi PvE hoặc nhận lời mời từ C -> Server kiểm tra `targetSession.status != "idle"`, từ chối ngay lập tức và gửi `INVITE_RESULT(reason = "target_busy")` về A -> Client A hiển thị Toast "Đối thủ đang bận" và không bị treo nút chờ 15s.
- **Hậu điều kiện**: Cả A và B đều ở trong trận đấu, trạng thái trên toàn hệ thống là `busy`.

#### Kịch bản 2: Vòng đời lượt đoán và Phân định kết quả PvP (UC-03)
- **Actor**: Player A, Player B, Wordle Server.
- **Tiền điều kiện**: Trận đấu PvP đã bắt đầu, đồng hồ 30 giây của lượt chơi đang chạy.
- **Luồng sự kiện chính**:
  1. Người chơi gõ 5 ký tự và bấm "ENTER".
  2. Client kiểm tra từ điển nội bộ (`WordleDictionary.isValidWord`). Nếu từ không hợp lệ, lắc hàng ô và báo lỗi "Từ không hợp lệ", không tính lượt.
  3. Nếu hợp lệ, Client tính toán màu ô và gửi gói tin `SUBMIT_GUESS(matchId, guess)` lên Server.
  4. Server xác thực lượt đoán, lưu vết và phát gói tin `GUESS_RESULT` đồng bộ trạng thái về cho cả 2 client.
  5. Nếu người chơi đoán đúng toàn bộ 5 chữ cái (`CORRECT`) hoặc hết 6 lượt: Client ghi nhận trạng thái hoàn thành.
  6. Server đánh giá điều kiện kết thúc:
     - Nếu một bên giải đúng với số lượt đoán ít hơn -> Bên đó Thắng (`win`), bên kia Thua (`loss`).
     - Nếu số lượt đoán bằng nhau -> So sánh tổng thời gian hoàn thành (chênh lệch dưới 0.5s tính Hòa `draw`).
  7. Server gửi `MATCH_END` kèm lý do, từ bí mật, và điểm tổng mới (`yourTotalScore`) tới cả 2 client.
  8. Màn hình `ResultBottomSheetFragment` bật lên hiển thị kết quả Thắng/Thua, điểm thưởng (+1.0 hoặc 0) và nút "TÁI ĐẤU" / "VỀ SẢNH". Cả 2 người chơi vẫn giữ trạng thái `busy`.
- **Hậu điều kiện**: Điểm số được Server ghi nhận vào DB; lịch sử trận đấu được lưu vĩnh viễn.

---

## F. DANH SÁCH CLASS VÀ VAI TRÒ THỰC TẾ

### 1. Phân loại theo mẫu thiết kế BCE (Boundary - Control - Entity)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        BOUNDARY (LỚP BIÊN / UI)                         │
│  MainActivity, LoginFragment, MenuFragment, PvPLobbyFragment,           │
│  PvELobbyFragment, SingleLobbyFragment, GameFragment,                   │
│  LeaderboardFragment, ResultBottomSheetFragment, BoardView, KeyboardView│
└────────────────────────────────────┬────────────────────────────────────┘
                                     │
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                   CONTROL (LỚP ĐIỀU PHỐI / LOGIC)                       │
│  LoginViewModel, MenuViewModel, PvPLobbyViewModel, PvELobbyViewModel,   │
│  GameViewModel, LeaderboardViewModel, AuthRepository, GameRepository,   │
│  TcpPvPRepositoryImpl, WordleDictionary, BotRepository                  │
└────────────────────────────────────┬────────────────────────────────────┘
                                     │
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                    ENTITY & PERSISTENCE (THỰC THỂ)                      │
│  PlayerEntity, GameRecord, OnlinePlayer, BotPlayer, GuessResult,        │
│  AppDatabase, PlayerDao, GameRecordDao, SessionManager                  │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2. Bảng kê chi tiết các lớp mã nguồn thực tế

#### A. Phía Android Client (`:app`)
| Tên Class | Thuộc tính / Vị trí | Trách nhiệm chính |
|---|---|---|
| `MainActivity` | `ui/MainActivity.kt` | Single Activity lưu giữ NavHostFragment; lắng nghe sự kiện đổi destination để tự động kích hoạt Presence (`busy` khi vào `gameFragment`, `idle` khi ra ngoài). |
| `WordleDictionary` | `data/dictionary/WordleDictionary.kt` | Chứa danh sách 2.315 từ hợp lệ; thuật toán so khớp màu 2 lượt (`checkGuess`); thuật toán chọn từ của Bot theo 3 cấp độ (`botPickWord`). |
| `TcpSocketClient` | `data/network/TcpSocketClient.kt` | Singleton quản lý kết nối socket TCP mức thấp, chạy luồng đọc bất đồng bộ trên Coroutines `Dispatchers.IO`, tuần tự hóa và khử tuần tự hóa JSON an toàn. |
| `TcpPvPRepositoryImpl` | `data/repository/TcpPvPRepositoryImpl.kt` | Triển khai interface `PvPRepository`, quản lý StateFlow danh sách người chơi online, đồng bộ lịch sử, cache điểm số và điều phối gói tin mạng. |
| `GameViewModel` | `ui/game/GameViewModel.kt` | Quản lý toàn bộ State của ván chơi (bàn cờ, trạng thái phím, timer, trạng thái hoàn thành, tính điểm, gọi API kết thúc). |
| `PvPLobbyViewModel` | `ui/pvp/PvPLobbyViewModel.kt` | Quản lý danh sách người chơi, trạng thái lọc người bận/rỗi, bộ gộp và khử trùng lịch sử đấu PvP. |
| `PvELobbyViewModel` | `ui/pve/PvELobbyViewModel.kt` | Quản lý lựa chọn độ khó Bot, bộ gộp và khử trùng lịch sử đấu PvE, định dạng hiển thị tên Bot. |
| `AppDatabase` | `data/local/AppDatabase.kt` | Database Room cục bộ (phiên bản 3), quản lý bảng `players` và `game_records` kèm migrations 1->2 và 2->3. |

#### B. Phía Server Kotlin/JVM (`:server`)
| Tên Class | Thuộc tính / Vị trí | Trách nhiệm chính |
|---|---|---|
| `ServerApp` | `ServerApp.kt` | Khởi chạy `ServerSocket` tại cổng `9090`, tiếp nhận các kết nối TCP client mới và cấp phát coroutine xử lý riêng cho từng client. |
| `MessageRouter` | `network/MessageRouter.kt` | Nhận chuỗi JSON từ client, phân loại theo trường `type` và điều hướng tới hàm xử lý tương ứng (`handleLogin`, `handleGuess`, `handleSetPlayerStatus`,...). |
| `ConnectionManager` | `network/ConnectionManager.kt` | Quản lý danh bạ các phiên kết nối đang hoạt động (`activeSessions`), trạng thái hiện diện (`idle`, `busy`), và broadcast danh sách online. |
| `ChallengeService` | `challenge/ChallengeService.kt` | Quản lý logic mời đấu 1v1, kiểm tra trạng thái đối thủ, lên lịch timeout 15s và xử lý hủy mời / chấp nhận mời. |
| `MatchSessionManager` | `match/MatchSessionManager.kt` | Quản lý các ván đấu đang diễn ra, lưu trữ từ bí mật, đếm ngược thời gian, kiểm tra kết quả thắng/thua, quản lý tái đấu (Rematch). |
| `DatabaseFactory` | `db/DatabaseFactory.kt` | Cấu hình kết nối H2/PostgreSQL qua Exposed ORM, khởi tạo bảng (`PlayersTable`, `MatchHistoryTable`, `ScoreAuditTable`) và chạy migration điểm. |
| `LeaderboardService` | `leaderboard/LeaderboardService.kt` | Tính toán bảng xếp hạng toàn server với thuật toán xếp hạng đa tiêu chí (Tie-breaker). |

---

## G. KIẾN TRÚC MẠNG VÀ BẢNG MESSAGE TCP/JSON

### 1. Kiến trúc kết nối mạng Client - Server
- **Mô hình**: Client-Server hai chiều liên tục qua Socket TCP (Persistent Full-Duplex Connection).
- **Đóng gói dữ liệu**: Mỗi gói tin là một đối tượng JSON chuẩn kết thúc bởi ký tự xuống dòng `\n`.
  ```json
  {
    "type": "TÊN_MESSAGE",
    "payload": "{\"field1\":\"value1\", ...}"
  }
  ```
  Trường `payload` là chuỗi JSON con đã được escape chuỗi, giúp phân tích linh hoạt theo từng model tương ứng.

### 2. Danh mục Gói tin Protocol đầy đủ đã xác minh trong Code

| Tên Message (`type`) | Bên gửi | Bên nhận | Payload chính | Mục đích nghiệp vụ |
|---|:---:|:---:|---|---|
| `REGISTER` | Client | Server | `username`, `password` | Yêu cầu đăng ký tài khoản mới |
| `REGISTER_RESPONSE` | Server | Client | `success`, `playerId`, `username`, `totalScore`, `error` | Trả về kết quả đăng ký |
| `LOGIN` | Client | Server | `username`, `password` | Yêu cầu đăng nhập hệ thống |
| `LOGIN_RESPONSE` | Server | Client | `success`, `playerId`, `username`, `totalScore`, `pvpScore`, `pveScore`, `error` | Trả về kết quả đăng nhập & điểm số chuẩn |
| `ALL_PLAYERS_REQUEST` | Client | Server | `{}` | Yêu cầu danh sách tất cả người chơi trong hệ thống |
| `ALL_PLAYERS_RESPONSE` | Server | Client | `players: List<OnlinePlayerDto>` | Trả về danh sách người chơi kèm trạng thái |
| `ONLINE_PLAYERS_UPDATE` | Server | Broadcast | `players: List<OnlinePlayerDto>` | Cập nhật thời gian thực danh sách & trạng thái online/busy |
| `SET_PLAYER_STATUS` | Client | Server | `status: "idle" \| "busy"` | Báo cáo trạng thái hiện diện của người chơi |
| `SEND_INVITE` | Client | Server | `targetId` | Gửi lời mời thách đấu tới đối thủ |
| `RECEIVE_INVITE` | Server | Client | `fromId`, `fromUsername`, `fromScore` | Chuyển tiếp lời mời tới đối thủ được chọn |
| `CANCEL_INVITE` | Client | Server | `targetId` | Người mời hủy lời mời đang chờ |
| `INVITE_CANCELLED` | Server | Client | `fromId`, `targetId` | Báo cho đối thủ biết lời mời đã bị hủy để đóng dialog |
| `RESPOND_INVITE` | Client | Server | `fromId`, `accept: Boolean` | Đối thủ chấp nhận hoặc từ chối lời mời |
| `INVITE_RESULT` | Server | Client | `targetId`, `accepted: Boolean`, `reason: String` | Trả về kết quả lời mời (`rejected`, `target_busy`, `timeout`,...) |
| `MATCH_READY` | Server | Client | `matchId`, `opponent: OpponentDto` | Thông báo trận đấu đã sẵn sàng |
| `GAME_START` | Server | Client | `matchId`, `secretWord`, `timeoutSeconds` | Bắt đầu ván chơi PvP, kích hoạt timer |
| `SUBMIT_GUESS` | Client | Server | `matchId`, `guess: String` | Gửi từ người chơi vừa đoán lên máy chủ |
| `GUESS_RESULT` | Server | Client | `matchId`, `guess`, `result: List<String>`, `isCorrect`, `remainingGuesses` | Đồng bộ kết quả lượt đoán của đối thủ |
| `MATCH_END` | Server | Client | `matchId`, `winnerId`, `isDraw`, `reason`, `secretWord`, `yourTotalScore` | Kết thúc ván đấu, công bố người thắng và điểm số mới |
| `LEAVE_MATCH` | Client | Server | `matchId` | Rời ván đấu (đầu hàng trong trận hoặc thoát màn hình kết quả) |
| `REMATCH_REQUEST` | Client | Server | `matchId` | Yêu cầu tái đấu với đối thủ vừa xong |
| `RECEIVE_REMATCH` | Server | Client | `matchId`, `requesterId`, `requesterUsername` | Chuyển yêu cầu tái đấu cho đối thủ |
| `REMATCH_RESPONSE` | Client | Server | `matchId`, `accept: Boolean` | Phản hồi đồng ý hoặc từ chối tái đấu |
| `CANCEL_REMATCH` | Client | Server | `matchId` | Hủy yêu cầu tái đấu khi đối phương chưa trả lời |
| `REMATCH_RESULT` | Server | Client | `matchId`, `accepted: Boolean`, `reason` | Báo kết quả tái đấu (nếu đồng ý sẽ có `GAME_START` mới) |
| `PVE_MATCH_RESULT` | Client | Server | `result`, `guesses`, `timeSeconds`, `opponentUsername`, `matchId` | Gửi kết quả ván đấu PvE với bot lên server để ghi nhận điểm |
| `PVE_MATCH_RESULT_ACK` | Server | Client | `success: Boolean`, `matchId`, `isDuplicate: Boolean` | Server xác nhận đã ghi điểm PvE (chống trùng) |
| `HISTORY_REQUEST` | Client | Server | `{}` | Yêu cầu tải lịch sử các trận đấu của tài khoản |
| `HISTORY_RESPONSE` | Server | Client | `records: List<MatchHistoryRecordDto>` | Trả về danh sách lịch sử trận đấu chuẩn từ database |
| `LEADERBOARD_REQUEST` | Client | Server | `{}` | Yêu cầu tải Bảng xếp hạng toàn hệ thống |
| `LEADERBOARD_RESPONSE`| Server | Client | `entries: List<LeaderboardEntryDto>` | Trả về danh sách xếp hạng đã sắp xếp đa tiêu chí |

---

## H. SCHEMA DATABASE VÀ CƠ CHẾ LƯU TRỮ

### 1. Cơ sở dữ liệu Server (H2 Database)
- **Đường dẫn vật lý**: `./server_data/wordle_server_db.mv.db`.
- **Cấu hình**: `DB_CLOSE_DELAY=-1` (giữ tiến trình dữ liệu khi còn kết nối).
- **Thư viện**: JetBrains Exposed ORM v0.50.1.

```
                    ┌────────────────────────────┐
                    │          players           │
                    ├────────────────────────────┤
                    │ id (PK): VARCHAR(64)       │
                    │ username: VARCHAR(32) [UQ] │
                    │ password_hash: VARCHAR(128)│
                    │ pvp_score: DOUBLE          │
                    │ pve_score: DOUBLE          │
                    │ total_score: DOUBLE        │
                    └─────────────┬──────────────┘
                                  │ 1
                                  │
                                  │ N (Logic Relationship)
                                  ▼
                    ┌────────────────────────────┐
                    │       match_history        │
                    ├────────────────────────────┤
                    │ id (PK): VARCHAR(128)      │
                    │ match_id: VARCHAR(128)     │
                    │ player_id: VARCHAR(128)    │
                    │ opponent_id: VARCHAR(128)  │
                    │ opponent_username: VARCHAR │
                    │ opponent_total_score: DBL  │
                    │ result: VARCHAR(16)        │
                    │ score: DOUBLE              │
                    │ my_guesses: INT            │
                    │ opponent_guesses: INT      │
                    │ my_time: DOUBLE            │
                    │ opponent_time: DOUBLE      │
                    │ mode: VARCHAR(16)          │
                    │ secret_word: VARCHAR(16)   │
                    │ created_at: BIGINT         │
                    │ date: VARCHAR(32)          │
                    └────────────────────────────┘
```

### 2. Cơ sở dữ liệu Android Client (Room Database)
- **File**: `wordle_battle_db` nằm trong sandbox Android.
- **Bảng `players`**: Lưu trữ User Entity offline (`id`, `username`, `passwordHash`, `totalScore`, `pvpScore`, `pveScore`, `isScoreSynced`).
- **Bảng `game_records`**: Lưu trữ lịch sử đấu cục bộ trên máy (`id`, `playerId`, `opponentUsername`, `result`, `score`, `myGuesses`, `myTime`, `mode`, `syncStatus`).
  - Cờ `syncStatus`: Giá trị `"PENDING"` (chưa đẩy lên server) hoặc `"SYNCED"` (đã đồng bộ).

---

## I. THIẾT KẾ UI/UX VÀ DANH SÁCH ẢNH CẦN CHỤP

Để đưa vào **Chương 3 (Thiết kế hệ thống)** và **Chương 4 (Cài đặt hệ thống)** của Báo cáo đồ án, cần chuẩn bị ảnh chụp màn hình ứng dụng thực tế theo bảng sau:

| STT | Tên màn hình / Chức năng | File Layout XML | File Fragment / View | Nội dung minh họa cần chụp |
|:---:|---|---|---|---|
| 1 | Màn hình Đăng nhập & Đăng ký | `fragment_login.xml` | `LoginFragment.kt` | Giao diện nhập Username, Password, nút "Đăng nhập", tab chuyển "Đăng ký". |
| 2 | Màn hình Menu chính | `fragment_menu.xml` | `MenuFragment.kt` | Tên người dùng, điểm tích lũy, các nút chọn: "Chơi đơn", "Đấu Bot (PvE)", "Đấu Online (PvP)", "Bảng xếp hạng", "Đăng xuất". |
| 3 | Sảnh Luyện tập (Practice) | `fragment_single_lobby.xml`| `SingleLobbyFragment.kt` | Hướng dẫn luật chơi Wordle, nút "Bắt đầu luyện tập", danh sách lịch sử luyện tập cá nhân. |
| 4 | Sảnh Đấu Bot (PvE) | `fragment_pve_lobby.xml` | `PvELobbyFragment.kt` | Lựa chọn cấp độ Bot: Dễ, Trung bình, Khó; Tab "Lịch sử đấu Bot" hiển thị label chuẩn `Bot - Dễ`, `Bot - Trung bình`, `Bot - Khó`. |
| 5 | Sảnh Đấu Online (PvP Lobby) | `fragment_pvp_lobby.xml` | `PvPLobbyFragment.kt` | Danh sách người chơi online kèm tag kỹ năng (Mới chơi, Trung bình, Cao thủ), trạng thái nút "MỜI" (Xanh lá) hoặc "BẬN" (Hổ phách); Tab lịch sử PvP. |
| 6 | Dialog Mời đấu & Chờ phản hồi | `dialog_challenge_confirm.xml` | `PvPLobbyFragment.kt` | Hộp thoại hiển thị khi gửi lời mời kèm trạng thái đếm lùi và nút "HỦY". |
| 7 | Dialog Lời mời thách đấu gửi đến | `dialog_incoming_invite.xml` | `MainActivity.kt` | Dialog hiển thị khi có người mời đấu kèm tên đối thủ, điểm số, nút "CHẤP NHẬN" và "TỪ CHỐI". |
| 8 | Bàn cờ Wordle đang trong ván chơi | `fragment_game.xml` | `GameFragment.kt`, `BoardView.kt`, `KeyboardView.kt` | Lưới 6x5 ô chữ, các hàng đã đoán hiển thị màu (Xanh lá, Vàng, Xám), bàn phím ảo hiển thị trạng thái màu ký tự, đồng hồ đếm ngược 30s. |
| 9 | BottomSheet Kết quả trận đấu | `bottom_sheet_result.xml` | `ResultBottomSheetFragment.kt` | Huy hiệu Thắng/Thua, từ bí mật của ván đấu, số lượt đoán, thời gian, điểm thưởng (+1.0), nút "TÁI ĐẤU" và "VỀ SẢNH". |
| 10 | BottomSheet Xác nhận đầu hàng/thoát | `bottom_sheet_exit.xml` | `GameFragment.kt` | Hộp thoại cảnh báo khi nhấn nút Back trong ván: "Bạn có chắc chắn muốn đầu hàng?". |
| 11 | Bảng xếp hạng (Leaderboard) | `fragment_leaderboard.xml` | `LeaderboardFragment.kt` | Top người chơi toàn server, thứ hạng Top 1, 2, 3 mạ vàng/bạc/đồng, tổng điểm, làm nổi bật tài khoản của chính mình (`isMe`). |

---

## J. CÁC MODULE VÀ THUẬT TOÁN CẦN TRÌNH BÀY TRONG CHƯƠNG 4

### 1. Thuật toán So khớp màu Wordle (2-Pass Matching Algorithm)
- **Tệp nguồn**: `app/src/main/java/com/example/wordlebattle/data/dictionary/WordleDictionary.kt` (Dòng 470 - 495).
- **Nguyên lý hoạt động**:
  - Tránh lỗi sai lệch khi trong từ có chữ cái lặp lại (duplicate letters).
  - *Lượt 1 (Pass 1)*: So khớp chính xác tuyệt đối. Nếu `guess[i] == secret[i]`, gán `TileStatus.CORRECT` (Xanh lá), đồng thời đánh dấu vị trí đó trong secret bằng ký tự mặt nạ `#` và trong guess bằng `*`.
  - *Lượt 2 (Pass 2)*: Quét các ký tự chưa khớp ở lượt 1. Nếu ký tự `guess[i]` còn tồn tại trong chuỗi secret (chưa bị che bởi `#`), gán `TileStatus.PRESENT` (Vàng) và che ký tự vừa khớp trong secret bằng `#`.
  - Mọi trường hợp còn lại gán `TileStatus.ABSENT` (Xám).

### 2. Thuật toán Trí tuệ nhân tạo Bot (PvE AI Strategy)
- **Tệp nguồn**: `app/src/main/java/com/example/wordlebattle/data/dictionary/WordleDictionary.kt` (Dòng 497 - 523).
- **Nguyên lý hoạt động**:
  - *Nước đi đầu tiên*: Cấp độ Dễ chọn ngẫu nhiên một từ trong từ điển; Cấp độ Trung bình và Khó luôn chọn từ tối ưu nguyên âm và phụ âm phổ biến: `"STARE"`.
  - *Các nước đi sau*: Sử dụng kỹ thuật Constraint Filtering. Lọc toàn bộ tập từ điển 2.315 từ để tìm ra danh sách các từ ứng viên (`possible words`) thỏa mãn 100% các gợi ý màu sắc của tất cả các lượt đoán trước đó.
  - *Yếu tố xác suất theo cấp độ*:
    - **Khó**: Chọn ngẫu nhiên trong danh sách ứng viên tối ưu đã lọc.
    - **Trung bình**: Chọn trong danh sách ứng viên tối ưu với độ trễ suy nghĩ dài hơn (2.5 - 5s).
    - **Dễ**: Thêm 60% xác suất (`Random.nextDouble() < 0.6`) chọn một từ hoàn toàn ngẫu nhiên ngoài tập ứng viên để tạo cảm giác người chơi máy có lúc đoán sai/ngớ ngẩn.

### 3. Thuật toán Phân định Thắng - Thua - Hòa và Tính điểm
- **Tệp nguồn**: `app/src/main/java/com/example/wordlebattle/ui/game/GameViewModel.kt` (Dòng 646 - 669 và Dòng 757 - 769).
- **Nguyên lý phân định**:
  1. Nếu một bên đoán trúng từ và bên kia không đoán được -> Bên đoán trúng thắng.
  2. Nếu cả hai cùng đoán trúng từ:
     - Bên nào dùng ít số lượt đoán hơn (`myGuesses < oppGuesses`) -> Bên đó thắng.
     - Nếu cùng số lượt đoán: So sánh tổng thời gian giải đố (`myTotalTime` vs `oppTotalTime`). Bên nào nhanh hơn sẽ thắng. Nếu thời gian chênh lệch dưới 0.5 giây -> Kết quả Hòa (`draw`).
  3. Nếu cả hai cùng thất bại (không đoán ra sau 6 lượt) -> Hòa (`draw`).
- **Quy tắc cộng điểm**: Thắng: +1.0 điểm; Hòa: +0.5 điểm; Thua: 0.0 điểm.

### 4. Thuật toán Xếp hạng Đa tiêu chí (Leaderboard Multi-tier Tie-breaking)
- **Tệp nguồn**: `server/src/main/kotlin/com/example/wordlebattle/server/leaderboard/LeaderboardService.kt` (Dòng 45 - 51).
- **Nguyên lý sắp xếp**:
  - *Tiêu chí 1*: Tổng điểm tích lũy (`totalScore`) giảm dần (quan trọng nhất).
  - *Tiêu chí 2 (Tie-breaker 1)*: Điểm trung bình của các đối thủ từng chạm trán (`avgOpponentScore`) giảm dần (đánh giá chất lượng đối thủ).
  - *Tiêu chí 3 (Tie-breaker 2)*: Số lượt đoán trung bình của các ván thắng (`avgGuessesWin`) tăng dần (càng ít lượt đoán càng giỏi).
  - *Tiêu chí 4 (Tie-breaker 3)*: Thời gian trung bình của các ván thắng (`avgTimeWin`) tăng dần (càng nhanh càng ưu tiên).
  - *Tiêu chí 5*: Tên người dùng theo thứ tự bảng chữ cái alphabet (`username`).

---

## K. TEST HIỆN CÓ, BẰNG CHỨNG KIỂM THỬ VÀ TEST CASE ĐỀ XUẤT

### 1. Bằng chứng Kiểm thử Tự động Thực tế (100% Verified)
Các lệnh kiểm thử thực tế đã được thực thi với cờ `--rerun-tasks` (chạy lại toàn bộ không dùng cache):

```bash
# Lệnh 1: Kiểm thử Module Server Kotlin/JVM
.\gradlew.bat :server:test --rerun-tasks --no-daemon
-> BUILD SUCCESSFUL in 28s (120/120 tests PASS, 0 failures)

# Lệnh 2: Kiểm thử Module Android Client Unit & Integration
.\gradlew.bat :app:testDebugUnitTest --rerun-tasks --no-daemon
-> BUILD SUCCESSFUL in 41s (69/69 tests PASS, 0 failures)

# Lệnh 3: Build & Đóng gói Server
.\gradlew.bat :server:build --no-daemon -> BUILD SUCCESSFUL in 13s

# Lệnh 4: Biên dịch tạo APK Android thực tế
.\gradlew.bat :app:assembleDebug --no-daemon -> BUILD SUCCESSFUL in 15s
File APK: android/app/build/outputs/apk/debug/app-debug.apk (7.469.355 bytes)
```

### 2. Danh mục Các Lớp Kiểm thử Quan trọng

#### A. Phía Server (`server/src/test/`)
1. `PlayerBusyAndPresenceAuditTest.kt` (15 test methods):
   - Kiểm tra Disconnect dọn dẹp lời mời và trận đấu.
   - Kiểm tra tính toán điểm số và lịch sử đấu không bị ghi đúp khi mất kết nối.
   - Kiểm tra Reconnect không làm session cũ đè session mới.
   - Kiểm tra kết thúc trận giải phóng trạng thái `busy` về `idle`.
   - Kiểm tra lệnh hủy lời mời (`CANCEL_INVITE`) ngăn chặn bắt đầu trận sau khi hủy.
   - Kiểm tra lời mời đồng thời đến cùng một mục tiêu không tạo 2 trận trùng lặp.
   - Kiểm tra người chơi PvE/Practice báo trạng thái `busy` và Server từ chối ngay (`target_busy`).
   - Kiểm tra Client không thể gửi ép buộc trạng thái `idle` khi đang trong trận PvP.
   - Kiểm tra pending invite bị hủy ngay lập tức khi đối thủ bắt đầu game khác.
   - Kiểm tra màn hình kết quả tiếp tục giữ trạng thái `busy` cho tới khi bấm thoát.
   - Kiểm tra vòng đời Tái đấu (Rematch lifecycle) giữ trạng thái `busy` xuyên suốt.
   - Kiểm tra tính chất Idempotent của kết quả trận PvE.
2. `MatchServerTest.kt` (70+ test methods):
   - Toàn diện luồng đoán chữ, đoán trúng, đoán sai, kiểm tra từ bí mật, tính giờ timeout 30s của server, xử lý đầu hàng.
   - Toàn diện các kịch bản Tái đấu: A mời B đồng ý, A mời B từ chối, A mời B thoát trận, hủy yêu cầu tái đấu.
3. `ScoreAndHistoryAuditTest.kt` (15 test methods):
   - Đối soát tính toàn vẹn giữa bảng `players` và bảng `match_history`.
   - Kiểm tra hàm chống tính điểm 2 lần (`testPvPMatchCannotScoreTwice`).
   - Kiểm tra dữ liệu thực tế của các tài khoản mẫu trong cơ sở dữ liệu H2.

#### B. Phía Android Client (`app/src/test/`)
1. `AndroidTcpIntegrationTest.kt` (16 test methods):
   - Kiểm tra tuần tự hóa đối tượng thông điệp mạng `SetPlayerStatusPayload`, `CancelInvitePayload`, `LoginRequestPayload`.
   - Kiểm tra Client xử lý `INVITE_RESULT(target_busy)` giải phóng ngay trạng thái chờ và cập nhật cờ đối thủ thành Bận.
   - Kiểm tra Mock Server đăng ký, đăng nhập và xử lý lỗi trùng tên tài khoản.
2. `PvEHistoryIntegrityClientTest.kt` (10 test methods):
   - Kiểm tra định dạng nhãn Bot strictly: `Bot - Dễ`, `Bot - Trung bình`, `Bot - Khó`, tuyệt đối không lộ username bot nội bộ.
   - Kiểm tra sắp xếp lịch sử: ván mới hơn luôn xếp trước ván cũ hơn; an toàn khi ngày tháng bị rỗng hoặc sai định dạng.
   - Kiểm tra thuật toán gộp và khử trùng lặp bản ghi giữa Room và Server (`combineAndDeduplicatePvE`).
3. `PvPHistoryIntegrityClientTest.kt`:
   - Kiểm tra tính toàn vẹn của lịch sử đấu PvP và bộ lọc hiển thị.
4. `ScoreCalculationTest.kt`:
   - Kiểm tra công thức tính điểm Thắng (+1), Hòa (+0.5), Thua (0) và Practice (0).
5. `PvPLobbyStateTest.kt`:
   - Kiểm tra ánh xạ nhãn kỹ năng người chơi ("Mới chơi", "Trung bình", "Cao thủ") và logic hiển thị nút ("MỜI", "CHỜ...", "BẬN", "OFFLINE").

---

## L. CÁC VẤN ĐỀ, RỦI RO VÀ HẠN CHẾ

1. **Cấu hình IP máy chủ đang gắn cứng (Hardcoded)**:
   - Trong `NetworkConfig.kt`, `serverHost` mặc định là `"10.0.2.2"` (chuẩn Emulator). Chưa có màn hình Settings trong ứng dụng để người dùng nhập IP Server trực tiếp từ giao diện.
2. **Cơ sở dữ liệu H2 dạng file cục bộ**:
   - File H2 `wordle_server_db.mv.db` lưu trên máy tính của người chạy Server, không nằm trên Cloud phân tán. Nếu hai thành viên chạy 2 server riêng biệt trên 2 máy tính, dữ liệu sẽ không đồng bộ với nhau trừ khi kết nối chung vào 1 máy chủ (qua LAN, VPS hoặc VPN Tailscale).
3. **Mã hóa kênh truyền**:
   - Kết nối TCP Socket hiện tại là luồng dữ liệu Plaintext JSON qua socket TCP thuần, chưa bọc qua lớp bảo mật TLS/SSL (`SSLSocket`). Dù mật khẩu đã được băm SHA-256 từ client, kênh truyền chưa có chứng chỉ mã hóa dữ liệu đường truyền.
4. **Phụ thuộc kết nối Socket khi chơi PvP**:
   - Nếu kết nối mạng giữa 2 thiết bị bị chập chờn quá thời gian timeout (5s), socket bị ngắt và ván đấu PvP sẽ xử thua do mất kết nối (`opponent_disconnected`).

---

## M. NỘI DUNG ĐẦU VÀO THEO TỪNG CHƯƠNG CỦA BÁO CÁO 6 CHƯƠNG

Dưới đây là bộ khung nội dung chi tiết được tổng hợp sẵn để người viết báo cáo đưa trực tiếp vào đồ án:

### CHƯƠNG 1. TỔNG QUAN VỀ ĐỀ TÀI
- **Lý do chọn đề tài**: Wordle là hiện tượng trò chơi giải đố từ vựng nổi tiếng của New York Times. Tuy nhiên, phiên bản gốc chỉ hỗ trợ chơi đơn mỗi ngày một từ. Dự án **Wordle Battle** ra đời nhằm phát triển trải nghiệm đối kháng trực tiếp (PvP) thời gian thực nhiều người chơi, kết hợp luyện tập ngoại tuyến và đấu trí với AI (PvE), giúp người học tiếng Anh nâng cao vốn từ vựng một cách hào hứng.
- **Mục tiêu dự án**:
  - Xây dựng ứng dụng di động hoàn chỉnh trên hệ điều hành Android (Kotlin).
  - Thiết kế và triển khai máy chủ độc lập (Kotlin/JVM) xử lý đồng thời qua giao thức TCP Socket.
  - Xây dựng cơ chế hiện diện trực tuyến (Presence), hệ thống lời mời và tái đấu thời gian thực.
  - Đảm bảo tính nhất quán dữ liệu, bảo mật mật khẩu và xếp hạng cạnh tranh công bằng.
- **Phạm vi đề tài**:
  - Người dùng di động Android kết nối với máy chủ qua mạng LAN/Internet.
  - Hỗ trợ 3 chế độ: Đấu người (PvP), Đấu máy (PvE 3 cấp độ), Luyện tập (Practice).

### CHƯƠNG 2. THU THẬP VÀ PHÂN TÍCH YÊU CẦU
- **Mô tả hệ thống bằng ngôn ngữ tự nhiên**: Trích xuất từ Mục E của báo cáo này.
- **Sơ đồ Use Case**: 3 Actor (Player, Bot AI, Wordle Server), 6 Use Case chính (F-01 đến F-17).
- **Kịch bản nghiệp vụ**: Trích xuất chi tiết từ Mục E.3 (Kịch bản mời đấu, Kịch bản chơi ván đấu).
- **Trích lớp phân tích (BCE)**: Trích xuất từ Mục F.1.
- **Activity Diagram**: Sơ đồ hoạt động của luồng Đăng nhập -> Vào Sảnh -> Mời đấu PvP -> Chơi ván đấu -> Phân định Thắng/Thua -> Tái đấu hoặc Về sảnh.

### CHƯƠNG 3. THIẾT KẾ HỆ THỐNG
- **Thiết kế kiến trúc Client - Server**: Trích xuất từ Mục B và Mục G.1.
- **Đặc tả giao thức JSON**: Trích xuất bảng 30 loại message mạng trong Mục G.2.
- **Thiết kế cơ sở dữ liệu**:
  - Sơ đồ ERD quan hệ 1-N giữa `players` và `match_history` (Mục H.1).
  - Chi tiết kiểu dữ liệu từng cột của H2 và Room SQLite.
- **Class Diagram**: Trích xuất danh sách lớp và quan hệ kế thừa/phụ thuộc từ Mục F.2.
- **Thiết kế UI/UX**: Danh mục 11 màn hình và luồng Navigation từ Mục I.

### CHƯƠNG 4. CÀI ĐẶT HỆ THỐNG
- **Tổ chức mã nguồn**: Cây thư mục module `:app` và `:server` (Mục B.1).
- **Cài đặt các Module cốt lõi**: Trích dẫn logic của `WordleDictionary.kt`, `TcpSocketClient.kt`, `GameViewModel.kt`, `ChallengeService.kt`, `MatchSessionManager.kt`.
- **Cài đặt các Thuật toán đặc trưng**:
  - Thuật toán so khớp từ 2 lượt chống lỗi ký tự lặp (Mục J.1).
  - Thuật toán AI Bot lọc từ ứng viên theo điều kiện ràng buộc (Mục J.2).
  - Thuật toán tính điểm và tie-breaker của Bảng xếp hạng (Mục J.3 và J.4).

### CHƯƠNG 5. KIỂM THỬ VÀ RÀ SOÁT HỆ THỐNG
- **Kết quả kiểm thử tự động**:
  - Bộ test Server: 120/120 tests thành công (Mục K.1).
  - Bộ test Client: 69/69 tests thành công (Mục K.1).
- **Kiểm thử tích hợp trên thiết bị vật lý**:
  - Kịch bản đối kháng 2 thiết bị thực tế xác nhận trạng thái Bận/Rỗi, lời mời từ chối tức thời, tái đấu mượt mà.
- **Ma trận truy vết (Traceability Matrix)**: Mục N.

### CHƯƠNG 6. ĐÁNH GIÁ VÀ KẾT LUẬN
- **Đánh giá kết quả đạt được**: Hoàn thiện 100% các chức năng cốt lõi theo mục tiêu đề ra; hệ thống vận hành ổn định, mượt mà trên 2 thiết bị thực tế.
- **Hạn chế tồn tại**: Máy chủ sử dụng H2 file cục bộ; cấu hình IP máy chủ cần nhập qua code; giao thức chưa bọc mã hóa SSL.
- **Hướng phát triển tương lai**:
  - Bổ sung màn hình Cài đặt cho phép người dùng cấu hình IP Server linh hoạt.
  - Nâng cấp database máy chủ lên PostgreSQL Cloud (sử dụng biến môi trường `DB_URL` đã thiết kế sẵn).
  - Tích hợp SSL/TLS Socket bảo mật kênh truyền.
  - Mở rộng chế độ đấu phòng nhiều người (Battle Royale 4-8 người).

---

## N. MA TRẬN TRUY VẾT YÊU CẦU → CODE → TEST

| Mã Yêu Cầu | Use Case | Lớp xử lý Client | Lớp xử lý Server | Test Case kiểm chứng | Kết quả kiểm thử |
|:---:|:---:|---|---|---|:---:|
| **FR-01** | UC-01 | `AuthRepository.kt`, `LoginViewModel.kt` | `AuthService.kt`, `DatabaseFactory.kt` | `AndroidTcpIntegrationTest.testRegisterWithServerSuccess` | **PASS** |
| **FR-02** | UC-02 | `MainActivity.kt`, `TcpPvPRepositoryImpl.kt` | `ConnectionManager.kt`, `MessageRouter.kt` | `PlayerBusyAndPresenceAuditTest.testFix7_PvePracticePlayerStatusReportsBusy` | **PASS** |
| **FR-03** | UC-02.2 | `PvPLobbyViewModel.kt` | `ChallengeService.kt:45` | `PlayerBusyAndPresenceAuditTest.testPvePracticeAndPvpBusyInviteRejectionImmediate` | **PASS** |
| **FR-04** | UC-03 | `GameViewModel.kt`, `GameRepository.kt` | `MatchSessionManager.kt`, `PostgresMatchHistoryRepository.kt` | `ScoreAndHistoryAuditTest.testPvPMatchCannotScoreTwice_DirectFinishMatch` | **PASS** |
| **FR-05** | UC-03.1 | `WordleDictionary.kt:470` | `MatchSessionManager.kt:180` | `MatchServerTest.testGuessEvaluationCorrectAndPresent` | **PASS** |
| **FR-06** | UC-03.3 | `GameViewModel.kt:362` | `MatchSessionManager.kt:250` | `MatchServerTest.testGuessTimeoutForfeitsTurn` | **PASS** |
| **FR-07** | UC-04 | `GameViewModel.kt`, `BotRepository.kt` | `WordleDictionary.kt:497` | `PvEHistoryIntegrityClientTest.testFormatBotOpponentLabel_StrictlyFormats` | **PASS** |
| **FR-08** | UC-03.5 | `GameViewModel.kt:560` | `MatchSessionManager.kt:630` | `PlayerBusyAndPresenceAuditTest.testRematchLifecyclePreservesBusyUntilLeft` | **PASS** |
| **FR-09** | UC-06 | `LeaderboardViewModel.kt` | `LeaderboardService.kt:11` | `ScoreAndHistoryAuditTest.testLeaderboardTieBreakerOrdering` | **PASS** |

---

## O. DANH SÁCH THÔNG TIN CHƯA XÁC MINH VÀ CÁCH XÁC MINH

1. **Hiệu năng chịu tải đồng thời tối đa (Concurrent Users Benchmark)**:
   - *Hiện trạng*: **Chưa xác minh được** số lượng client tối đa mà Server JVM có thể duy trì đồng thời trước khi cạn kiệt tài nguyên bộ nhớ/threads.
   - *Cách xác minh*: Viết script mô phỏng (JMeter hoặc Python script) mở đồng thời 100, 500, 1.000 TCP sockets gửi request liên tục để đo RAM, CPU và độ trễ phản hồi.
2. **Khả năng hoạt động trên mạng 4G/5G khi có hiện tượng chuyển trạm (Handover)**:
   - *Hiện trạng*: Đã kiểm thử thành công trên Wi-Fi và mạng nội bộ. Chưa kiểm thử đo đạc thực tế khi thiết bị di chuyển nhanh giữa các trạm sóng di động gây đổi địa chỉ IP đột ngột.
   - *Cách xác minh*: Bật 4G trên điện thoại, vừa di chuyển ngoài đường vừa duy trì ván chơi PvP để kiểm tra cơ chế tự động kết nối lại (`auto-reconnect`) của `TcpSocketClient`.
