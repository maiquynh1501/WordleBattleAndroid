# Thông số vẽ trên Visual Paradigm – UC-03, UC-04, UC-06

Tài liệu này làm theo giáo trình: đặc tả theo Chương 3 (mục 3.1.2, 3.2.1), thiết kế theo Chương 4 (Hình 4.1, 4.2, 4.3, 4.4, 4.8, 4.10, 4.12), rà soát theo checklist Chương 6 (Bảng 6.4). Mọi tên lớp, tên hàm và tên thuộc tính đều đã được đối chiếu với code.

## Mục lục

- [0. Quy tắc vẽ theo giáo trình](#0-quy-tắc-vẽ-theo-giáo-trình)
- [Giải thích các lớp (lớp nào làm gì trong code)](#giải-thích-các-lớp-lớp-nào-làm-gì-trong-code)
  - [Lớp thực thể (Entity): dữ liệu](#lớp-thực-thể-entity-dữ-liệu)
  - [Lớp dữ liệu phụ trợ (không phải lớp thực thể)](#lớp-dữ-liệu-phụ-trợ-không-phải-lớp-thực-thể)
  - [Enum: kiểu có giá trị cố định](#enum-kiểu-có-giá-trị-cố-định)
  - [Lớp giao diện (View): màn hình người dùng thấy](#lớp-giao-diện-view-màn-hình-người-dùng-thấy)
  - [Lớp điều khiển (Control): xử lý logic](#lớp-điều-khiển-control-xử-lý-logic)
  - [Lớp truy cập dữ liệu (DAO)](#lớp-truy-cập-dữ-liệu-dao)
- [S. ĐẶC TẢ CÁC CHỨC NĂNG (theo giáo trình mục 3.1.2 và mẫu kịch bản mục 3.2.1)](#s-đặc-tả-các-chức-năng-theo-giáo-trình-mục-312-và-mẫu-kịch-bản-mục-321)
  - [S1. Mô tả hệ thống (5 bước của mục 3.1.2)](#s1-mô-tả-hệ-thống-5-bước-của-mục-312)
  - [S2. Kịch bản UC-03 – Chơi trận PvP thời gian thực](#s2-kịch-bản-uc-03--chơi-trận-pvp-thời-gian-thực)
  - [S3. Kịch bản UC-04 – Chơi trận PvE với bot](#s3-kịch-bản-uc-04--chơi-trận-pve-với-bot)
  - [S4. Kịch bản UC-06 – Tra cứu bảng xếp hạng và lịch sử](#s4-kịch-bản-uc-06--tra-cứu-bảng-xếp-hạng-và-lịch-sử)
- [A. THIẾT KẾ LỚP THỰC THỂ (vẽ chung 1 lần – lấy nguyên từ code)](#a-thiết-kế-lớp-thực-thể-vẽ-chung-1-lần--lấy-nguyên-từ-code)
  - [A1. Bước 1–4 (phần chữ ghi trong báo cáo, đúng với code)](#a1-bước-14-phần-chữ-ghi-trong-báo-cáo-đúng-với-code)
  - [A2. Các lớp thực thể phía server (server/model, mỗi lớp một file), đúng thuộc tính trong code](#a2-các-lớp-thực-thể-phía-server-servermodel-mỗi-lớp-một-file-đúng-thuộc-tính-trong-code)
  - [A2b. Các lớp thực thể phía client (app/.../data/model, đúng thuộc tính trong code)](#a2b-các-lớp-thực-thể-phía-client-appdatamodel-đúng-thuộc-tính-trong-code)
  - [A3. Quan hệ (theo Hình 4.1: chỉ aggregation / composition / generalization; đều có trong code)](#a3-quan-hệ-theo-hình-41-chỉ-aggregation--composition--generalization-đều-có-trong-code)
  - [A4. Quy tắc: lớp thực thể chung bao trùm lớp thực thể của từng chức năng](#a4-quy-tắc-lớp-thực-thể-chung-bao-trùm-lớp-thực-thể-của-từng-chức-năng)
- [B. THIẾT KẾ CSDL (vẽ chung 1 lần – đúng code)](#b-thiết-kế-csdl-vẽ-chung-1-lần--đúng-code)
  - [B1. CSDL server – CSDL chính của hệ thống (H2 + Exposed, khai báo trong server/db/DatabaseFactory.kt)](#b1-csdl-server--csdl-chính-của-hệ-thống-h2--exposed-khai-báo-trong-serverdbdatabasefactorykt)
  - [B2. CSDL cục bộ trên điện thoại – bản sao, không phải CSDL chính (Room, data/local/AppDatabase.kt, tên wordle_battle_db, version 5)](#b2-csdl-cục-bộ-trên-điện-thoại--bản-sao-không-phải-csdl-chính-room-datalocalappdatabasekt-tên-wordle_battle_db-version-5)
  - [B3. Phần chữ trong báo cáo: 5 bước của giáo trình dẫn đến các bảng trên](#b3-phần-chữ-trong-báo-cáo-5-bước-của-giáo-trình-dẫn-đến-các-bảng-trên)
  - [B4. Rà soát thiết kế CSDL theo checklist giáo trình (Bảng 6.4, mục 14–18)](#b4-rà-soát-thiết-kế-csdl-theo-checklist-giáo-trình-bảng-64-mục-1418)
- [C. UC-03 – CHƠI TRẬN PvP THỜI GIAN THỰC](#c-uc-03--chơi-trận-pvp-thời-gian-thực)
  - [C0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)](#c0-cách-làm-theo-giáo-trình-vì-sao-có-lớp-này-vì-sao-không-có-lớp-kia)
  - [C1. Giao diện (lấy theo các file layout)](#c1-giao-diện-lấy-theo-các-file-layout)
  - [C2. Biểu đồ lớp thiết kế](#c2-biểu-đồ-lớp-thiết-kế)
  - [C3. Biểu đồ tuần tự – Thách đấu, chơi và kết thúc trận](#c3-biểu-đồ-tuần-tự--thách-đấu-chơi-và-kết-thúc-trận)
- [D. UC-04 – CHƠI TRẬN PvE VỚI BOT](#d-uc-04--chơi-trận-pve-với-bot)
  - [D0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)](#d0-cách-làm-theo-giáo-trình-vì-sao-có-lớp-này-vì-sao-không-có-lớp-kia)
  - [D1. Giao diện](#d1-giao-diện)
  - [D2. Biểu đồ lớp thiết kế](#d2-biểu-đồ-lớp-thiết-kế)
  - [D3. Biểu đồ tuần tự – Chọn độ khó, chơi với bot và lưu kết quả](#d3-biểu-đồ-tuần-tự--chọn-độ-khó-chơi-với-bot-và-lưu-kết-quả)
- [E. UC-06 – TRA CỨU BẢNG XẾP HẠNG & LỊCH SỬ](#e-uc-06--tra-cứu-bảng-xếp-hạng--lịch-sử)
  - [E0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)](#e0-cách-làm-theo-giáo-trình-vì-sao-có-lớp-này-vì-sao-không-có-lớp-kia)
  - [E1. Giao diện](#e1-giao-diện)
  - [E2. Biểu đồ lớp thiết kế](#e2-biểu-đồ-lớp-thiết-kế)
  - [E3. Tuần tự (a) – Xem bảng xếp hạng](#e3-tuần-tự-a--xem-bảng-xếp-hạng)
  - [E3. Tuần tự (b) – Xem lịch sử đấu PvP](#e3-tuần-tự-b--xem-lịch-sử-đấu-pvp)
  - [E3. Tuần tự (c) – Xem lịch sử đấu PvE](#e3-tuần-tự-c--xem-lịch-sử-đấu-pve)
- [F. RÀ SOÁT THIẾT KẾ THEO CHECKLIST GIÁO TRÌNH (Bảng 6.4, mục 1–13)](#f-rà-soát-thiết-kế-theo-checklist-giáo-trình-bảng-64-mục-113)
- [G. CÂU HỎI CẦN HỎI THẦY / CÔ (chưa chắc giáo trình có yêu cầu hay không)](#g-câu-hỏi-cần-hỏi-thầy--cô-chưa-chắc-giáo-trình-có-yêu-cầu-hay-không)
  - [G1. Về client – server](#g1-về-client--server)
  - [G2. Về cách vẽ](#g2-về-cách-vẽ)
- [Mẫu câu kịch bản v.3 (mỗi câu ứng với 1 mũi tên)](#mẫu-câu-kịch-bản-v3-mỗi-câu-ứng-với-1-mũi-tên)

> Thứ tự khi chép sang báo cáo theo yêu cầu của thầy: **S (đặc tả) → B (CSDL) → A (lớp thực thể)** → rồi từng chức năng **C (UC-03) → D (UC-04) → E (UC-06)**. Mục 0, "Giải thích các lớp", F và "Mẫu câu" là phần hướng dẫn và tham khảo.

**Quy ước**
- Sau mỗi lớp ghi vai trò: **(View)**, **(Control)**, **(DAO)** hoặc **(Entity)**.
- Actor: `Player` (người chơi thực hiện chức năng) và `Opponent` (đối thủ, chỉ có ở UC-03).
- Thuộc tính của lớp View lấy theo id trong file layout, viết dạng camelCase. Ví dụ `card_pvp` → `cardPvp`.

## 0. Quy tắc vẽ theo giáo trình

| Biểu đồ | Cách vẽ |
|---|---|
| Lớp thực thể (H4.1) | Chỉ vẽ thuộc tính, **không vẽ phương thức**. Thuộc tính đối tượng thể hiện quan hệ chứa; phía "nhiều" dùng kiểu danh sách (giáo trình viết `X[]`, Kotlin viết `List<X>`; tài liệu này giữ `List<X>` cho đúng code; `MutableList` / `MutableSet` trong code ghi gọn là `List` / `Set`). Phần tử có thể đứng riêng → aggregation (thoi rỗng). Phần tử bị sở hữu → composition (thoi đặc). |
| CSDL (H4.2) | Vẽ ER diagram. Khóa chính là `id`. Khóa ngoại trỏ tới bảng cha. Quan hệ 1–n vẽ crow's foot. |
| Giao diện (H4.3) | Mỗi màn là một khung wireframe: tiêu đề, nhãn, bảng, nút. Các màn nối với nhau bằng mũi tên. |
| Lớp thiết kế (H4.4, H4.8) | Lớp **View** chỉ có thuộc tính: điều khiển giao diện kiểu `link`, `submit`, `Table`, `Select`, cộng với dữ liệu mà màn đang giữ. Lớp **Control/DAO** vẽ đủ phương thức, có tham số và kiểu trả về. |
| Tuần tự (H4.10, H4.12) | Thứ tự lifeline: Actor → View → Control/DAO → Entity. Nhãn thông điệp chỉ dùng `click …`, `gọi`, `trả về` (nét đứt), `hiển thị`. Một lớp **tự gọi đúng tên hàm** của nó (mũi tên quay về chính nó). Entity tự gọi constructor `X()`. |
| Số biểu đồ tuần tự | Mỗi **chức năng** một biểu đồ: UC-03 một hình, UC-04 một hình; UC-06 có 2 chức năng nên 2 nhóm hình: (a) xem bảng xếp hạng; xem lịch sử đấu, ở 2 màn khác nhau nên gồm (b) xem lịch sử đấu PvP và (c) xem lịch sử đấu PvE. Giáo trình cho phép "lược bỏ cho gọn" các bước đóng gói thuộc tính con của thực thể (mục 4.3.2); ghi một câu như vậy dưới mỗi biểu đồ. |

> **Lưu ý về mạng.** Client và server nói chuyện qua TCP socket. Trên biểu đồ, mũi tên `ClientController → ServerController` nghĩa là gửi một gói tin, ví dụ `SEND_INVITE`; mũi tên từ server về client nghĩa là server gửi gói tin trả lời. Bạn có thể ghi tên gói tin trong ngoặc sau chữ "gọi" / "trả về" cho dễ hiểu.

---

## Giải thích các lớp (lớp nào làm gì trong code)

### Lớp thực thể (Entity): dữ liệu

| Lớp | Ở đâu | Làm gì |
|---|---|---|
| **ServerPlayerEntity** | server, `model/ServerPlayerEntity.kt` | Một người chơi lưu trong bảng `tblPlayer`: tên, mật khẩu đã băm, điểm PvP, điểm PvE, tổng điểm |
| **ServerMatchRecord** | server, `model/ServerMatchRecord.kt` | Một dòng lịch sử đấu trong bảng `tblMatchHistory`. Mỗi trận PvP có 2 dòng (mỗi người một dòng), mỗi ván PvE có 1 dòng: đối thủ, kết quả, điểm nhận, số lượt, thời gian, từ bí mật |
| **PendingInvitation** | server, `model/PendingInvitation.kt` | Lời mời thách đấu đang chờ trả lời: giữ phiên online của người mời (`inviter`) và người được mời (`target`), lúc nào mời. Kèm hẹn giờ 15 giây (`timeoutJob`) để tự hủy |
| **MatchSession** | server, `model/MatchSession.kt` | Một trận PvP đang diễn ra: từ bí mật, trạng thái của 2 người chơi, trạng thái trận (đang chơi / kết thúc), người thắng, có hòa không. Có hàm `shouldFinish()` và `determineResult()` để quyết định kết quả |
| **PlayerMatchState** | server, `model/PlayerMatchState.kt` | Trạng thái của 1 người trong trận: các từ đã đoán, kết quả màu, đã đoán đúng chưa, đã bỏ cuộc / mất kết nối chưa, số lượt bị hết giờ |
| **PlayerSession** | server, `model/PlayerSession.kt` | Một người đang online: giữ bản sao người chơi (`player : ServerPlayerEntity`, điểm luôn được cập nhật), kết nối socket, trạng thái `idle` (rảnh) / `busy` (đang chơi) |
| **LeaderboardEntryDto** | server, `model/LeaderboardEntryDto.kt` | Một dòng bảng xếp hạng do server tính rồi gửi về client: tổng điểm, TB điểm đối thủ, TB lượt thắng, TB giây thắng, số ván, số thắng |
| **Player** | client, `data/model/Player.kt` | Người chơi đang đăng nhập trên điện thoại: thông tin, điểm, và danh sách lịch sử (`gameHistory`) |
| **GameRecord** | client, `data/model/GameRecord.kt` | Một ván đã chơi, lưu ở bảng Room `tblGameRecord`. Có thêm `syncStatus` (PENDING / SYNCED) để biết ván PvE đã gửi lên server chưa |
| **GameOpponent** | client, `data/model/GameOpponent.kt` (khai báo bằng `interface`) | Lớp cha chung cho "đối thủ" (id, tên, điểm), để màn chơi dùng được cho cả người lẫn bot |
| **OnlinePlayer** | client, `data/model/OnlinePlayer.kt` | Một dòng trong danh sách người chơi online ở sảnh PvP: tên, điểm, trạng thái (`idle` rảnh / `busy` bận / `offline`) |
| **BotPlayer** | client, `data/model/BotPlayer.kt` | Bot đối thủ PvE. Có 3 bot cố định: "Bot - Dễ", "Bot - Trung bình", "Bot - Khó" |
| **LeaderboardEntry** | client, `data/model/LeaderboardEntry.kt` | Dòng bảng xếp hạng phía client (chép từ `LeaderboardEntryDto`), có thêm cờ `isMe` để tô màu dòng của mình |

### Lớp dữ liệu phụ trợ (không phải lớp thực thể)

| Lớp | Ở đâu | Làm gì |
|---|---|---|
| **GuessResult** | client, `data/dictionary/GuessResult.kt` | Một hàng trên bảng 6×5: từ đã đoán và màu 5 ô. Được `GameViewModel` tạo, `BoardView` vẽ, bot dùng để chọn từ tiếp |
| **GameResultData** | client, `ui/game/GameViewModel.kt` | Gói 3 giá trị cho màn kết quả: ai thắng, điểm nhận, từ bí mật |
| **PlayerEntity** | client, `data/local/PlayerEntity.kt` | Dạng lưu của `Player` vào bảng Room `tblPlayer` trên điện thoại |

### Enum: kiểu có giá trị cố định

| Enum | Làm gì |
|---|---|
| **SkillLevel** | Độ khó của bot: Dễ / Trung bình / Khó |
| **TileStatus** | Màu ô chữ: xanh (đúng vị trí) / vàng (sai vị trí) / xám (không có) / trống / đang gõ |
| **MatchStatus** | Trạng thái trận PvP trên server: chờ / đang chơi / kết thúc |
| **GameType** | Loại ván: luyện tập / PvE / PvP |
| **GameMode** | Chế độ ghi vào lịch sử đấu (gồm cả tên cũ `SINGLEPLAYER`, `MULTIPLAYER` để đọc dữ liệu cũ) |

### Lớp giao diện (View): màn hình người dùng thấy

| Lớp | Làm gì |
|---|---|
| **MainActivity** | Activity duy nhất chứa mọi màn hình. Khi server báo có lời mời, mở hộp thoại `IncomingInviteDialog` (`handleIncomingInvite`); chuyển sang màn chơi khi server báo bắt đầu trận (`handleGameStart`); mỗi lần chuyển màn báo trạng thái rảnh / bận cho server |
| **MenuFragment** | Màn hình chính: lời chào, tổng điểm, 3 thẻ Luyện tập / Chơi với Bot / Người vs Người, nút BXH, Thoát |
| **PvPLobbyFragment** | Sảnh đối kháng: danh sách người chơi online kèm nút MỜI, dải "đang chờ phản hồi", thống kê và lịch sử PvP |
| **ChallengeConfirmDialog** | Hộp thoại "Thách đấu …?" kèm nút Hủy / Thách đấu (do PvPLobbyFragment mở; `ui/pvp/ChallengeConfirmDialog.kt`, layout `dialog_challenge_confirm.xml`) |
| **IncomingInviteDialog** | Hộp thoại "… muốn thách đấu bạn!" kèm nút Từ chối / Chấp nhận, trên máy người được mời (do MainActivity mở; `ui/pvp/IncomingInviteDialog.kt`, layout `dialog_incoming_invite.xml`). Gửi câu trả lời lên server (`answer`) |
| **PvELobbyFragment** | Màn chọn độ khó bot, nút Bắt đầu PvE, thống kê và lịch sử PvE |
| **GameFragment** | Màn chơi: đồng hồ, bảng của đối thủ, bảng của mình, bàn phím; mở bảng kết quả khi ván kết thúc (`showResultSheet`) |
| **ResultBottomSheetFragment** | Bảng kết quả trượt lên: thắng / thua / hòa, từ bí mật, điểm, số lượt, thời gian, nút Tái đấu và Về menu |
| **ExitBottomSheetFragment** | Bảng hỏi "Thoát ván đấu?" kèm nút Tiếp tục / Bỏ cuộc |
| **LeaderboardFragment** | Màn bảng xếp hạng: số người chơi, ghi chú cách xếp hạng, bảng xếp hạng, nút Quay lại |
| **LeaderboardAdapter** | Đổ từng dòng `LeaderboardEntry` vào danh sách của màn BXH |

### Lớp điều khiển (Control): xử lý logic

| Lớp | Phía | Làm gì |
|---|---|---|
| **PvPLobbyViewModel** | client | Tải danh sách online và lịch sử PvP; gửi / hủy / chấp nhận / từ chối lời mời |
| **PvELobbyViewModel** | client | Giữ độ khó đang chọn; tải lịch sử và thống kê PvE |
| **GameViewModel** | client | Điều khiển một ván: nhận phím, kiểm tra và chấm từ (PvE), chạy bot, đếm giờ, gửi lượt đoán và nhận kết quả từ server (PvP), xác định thắng thua, lưu kết quả, tái đấu, bỏ cuộc |
| **LeaderboardViewModel** | client | Yêu cầu server gửi bảng xếp hạng; trong lúc chờ (hoặc khi mất mạng) hiện tạm bảng tính từ dữ liệu trên máy, có dữ liệu server thì thay bằng bảng của server; đánh dấu dòng của mình |
| **ClientController** | client | Lớp điều khiển duy nhất phía client (một bản cho cả app, `data/controller/ClientController.kt`). Mọi ViewModel chỉ gọi lớp này. Gồm: đăng nhập / đăng ký và phiên trên máy (`signIn`, `signUp`, `getSessionPlayer`, `connectSession`); gửi mọi yêu cầu lên server (mời, đoán từ, tái đấu, lấy BXH, lịch sử, gửi kết quả PvE…) và xử lý mọi gói tin server gửi về (`handleIncomingMessage`); lưu ván và điểm vào Room (`saveGameResult`); bảng xếp hạng tạm trên máy (`getLocalLeaderboard`); danh sách 3 bot (`getBotForSkill`) |
| **ServerController** | server | Lớp điều khiển duy nhất phía server (`controller/ServerController.kt`). Nhận mọi gói tin từ client (`handleMessage`) rồi tự xử lý: đăng nhập / đăng ký, danh sách người đang online, lời mời (hủy sau 15 giây), trận PvP (chấm lượt, hẹn giờ 30 giây mỗi lượt, kết thúc trận, ghi lịch sử và cộng điểm, tái đấu, 15 giây kết nối lại khi rớt mạng), kết quả PvE, lịch sử và bảng xếp hạng |

Hai lớp tiện ích mạng không phải Control và không vẽ trên biểu đồ (gộp vào đường nối TCP): `TcpSocketClient` (client, giữ kết nối TCP, gửi / nhận từng dòng JSON UTF-8, PING 10 giây một lần, tự kết nối lại) và `ClientConnection` (server, một kết nối socket của một client).

### Lớp truy cập dữ liệu (DAO)

| Lớp | Phía | Làm gì |
|---|---|---|
| **DAO** | server | Lớp cha của các DAO server (`server/db/DAO.kt`), giữ kết nối CSDL `con : Database` do `DatabaseFactory.init()` mở. `ExposedPlayerRepository`, `ExposedMatchHistoryRepository` kế thừa lớp này |
| **DAO** | client | Lớp cha của các DAO Room (`data/local/DAO.kt`), giữ kết nối `con : RoomDatabase` (Room truyền `AppDatabase` vào khi tạo DAO). `PlayerDao`, `GameRecordDao` kế thừa lớp này |
| **PlayerRepository** | server | Đọc / ghi bảng `tblPlayer`: lấy danh sách người chơi, tìm theo id, cộng điểm PvP (`addPvpScore`), cộng điểm PvE (`recordPveResult`) |
| **MatchHistoryRepository** | server | Đọc / ghi bảng `tblMatchHistory`: lưu một trận (`recordMatch`, không cho ghi trùng), lấy lịch sử của một người, lấy toàn bộ lịch sử để tính BXH |
| **ServerWordleDictionary** | server | Kho từ của server: chọn từ bí mật ngẫu nhiên, kiểm tra từ hợp lệ, chấm màu (PvP) |
| **WordleDictionary** | client | Kho từ của client: chọn từ, kiểm tra từ, chấm màu (PvE), và chiến lược chọn từ của bot theo độ khó (`botPickWord`) |
| **GameRecordDao** | client | Truy vấn bảng Room `tblGameRecord`: thêm bản ghi, lấy lịch sử của một người, đánh dấu đã đồng bộ, lấy các ván PvE chưa gửi |
| **PlayerDao** | client | Truy vấn bảng Room `tblPlayer`: đọc / cập nhật thông tin và điểm của người chơi trên máy, lấy mọi người chơi (cho bảng xếp hạng tạm) |

---

## S. ĐẶC TẢ CÁC CHỨC NĂNG (theo giáo trình mục 3.1.2 và mẫu kịch bản mục 3.2.1)

> Thứ tự trong báo cáo theo yêu cầu của thầy: **Đặc tả (mục S) → CSDL (mục B) → Lớp thực thể (mục A)** → rồi từng chức năng C, D, E. Mọi con số, thông báo và ngoại lệ dưới đây lấy đúng từ code.

### S1. Mô tả hệ thống (5 bước của mục 3.1.2)

**Bước 1 – Mục đích.** Wordle Battle là ứng dụng Android cho phép người chơi đoán từ tiếng Anh 5 chữ cái trong 6 lượt, đấu với người khác qua mạng (PvP) hoặc với bot (PvE), và xem bảng xếp hạng cùng lịch sử đấu. Một server Kotlin quản lý người chơi online, trận PvP, điểm và lịch sử.

**Bước 2 – Phạm vi (người dùng và chức năng của các UC cá nhân).**
- Người chơi (đã đăng nhập):
  - UC-03: thách đấu một người chơi online và chơi trận PvP thời gian thực.
  - UC-04: chọn độ khó và chơi một ván với bot.
  - UC-06: xem bảng xếp hạng và xem lịch sử đấu (PvP và PvE).
- Đối thủ: người chơi khác đang online, nhận và trả lời lời mời (tham gia gián tiếp vào UC-03).

**Bước 3 – Nghiệp vụ từng chức năng.**
- **UC-03 – Chơi trận PvP thời gian thực:** Người chơi vào sảnh đối kháng → hệ thống hiện danh sách người chơi online (tên, điểm, trạng thái rảnh/bận) → người chơi bấm MỜI một người rảnh và xác nhận → đối thủ nhận hộp thoại lời mời (15 giây) → đối thủ chấp nhận → server chọn một từ bí mật và mở trận cho cả hai → mỗi người đoán tối đa 6 lần, mỗi lượt 30 giây; sau mỗi lần đoán, người chơi thấy màu các ô của mình và tiến độ của đối thủ → trận kết thúc khi một người đoán đúng, cả hai hết lượt, hoặc một người bỏ cuộc/mất kết nối → hệ thống hiện kết quả (thắng/thua/hòa, từ bí mật, điểm) và cộng điểm: thắng 1, hòa 0,5, thua 0.
- **UC-04 – Chơi trận PvE với bot:** Người chơi chọn Chơi với Bot → chọn độ khó Dễ / Trung bình / Khó → bấm Bắt đầu → máy chọn từ bí mật → người chơi và bot cùng đoán trên hai bảng riêng, mỗi lượt của người chơi 30 giây; bot đoán sau mỗi khoảng thời gian tùy độ khó (Khó 3–8 giây, Trung bình 8–15 giây, Dễ 15–25 giây) → ván kết thúc khi một bên đoán đúng hoặc cả hai hết 6 lượt → hệ thống hiện kết quả, lưu ván vào máy và gửi kết quả lên server để cộng điểm PvE.
- **UC-06 – Tra cứu bảng xếp hạng và lịch sử:** Người chơi mở Bảng xếp hạng → hệ thống hiện danh sách mọi người chơi: hạng, tên, số ván, số thắng, tổng điểm, điểm TB đối thủ, số lượt TB và thời gian TB khi thắng; dòng của chính mình được tô màu. Thứ tự xếp: tổng điểm giảm dần → điểm trung bình của các đối thủ đã gặp giảm dần → số lượt trung bình khi thắng tăng dần → thời gian trung bình khi thắng tăng dần → tên. Ở sảnh đối kháng, người chơi xem lịch sử các trận PvP của mình, mới nhất trước: đối thủ, kết quả, điểm, số lượt, thời gian.

**Bước 4 – Đối tượng cần quản lý và thuộc tính.**
- Người chơi: tên đăng nhập, mật khẩu (lưu dạng băm), điểm PvP, điểm PvE, tổng điểm.
- Người chơi online: người chơi, kết nối, trạng thái rảnh/bận.
- Lời mời thách đấu: người mời, người được mời, thời điểm mời.
- Trận đấu: từ bí mật, trạng thái, thời điểm bắt đầu/kết thúc, người thắng, có hòa không.
- Trạng thái của một người trong trận: các từ đã đoán, màu các ô, đã đoán đúng chưa, bỏ cuộc/mất kết nối, số lượt hết giờ.
- Bản ghi lịch sử đấu: người chơi, đối thủ, kết quả, điểm nhận, số lượt và thời gian của hai bên, chế độ (PvP/PvE), từ bí mật, thời điểm.
- Bot: tên, độ khó.
- Dòng bảng xếp hạng: người chơi, tổng điểm, điểm TB đối thủ, số lượt TB khi thắng, thời gian TB khi thắng, số ván, số thắng.

**Bước 5 – Quan hệ.**
- Một người chơi có nhiều bản ghi lịch sử; mỗi trận PvP tạo 2 bản ghi (mỗi người một bản), mỗi ván PvE tạo 1 bản ghi.
- Một người chơi có tối đa một phiên online; một lời mời gồm 2 người chơi online.
- Một trận gồm đúng 2 trạng thái người chơi; người thắng là một trong hai.
- Một bản ghi PvE có đối thủ là một bot; mỗi độ khó có đúng một bot.
- Mỗi người chơi có một dòng trên bảng xếp hạng.

### S2. Kịch bản UC-03 – Chơi trận PvP thời gian thực

| Mục | Nội dung |
|---|---|
| Use case | Chơi trận PvP thời gian thực |
| Actor | Người chơi (Player), Đối thủ (Opponent) |
| Tiền điều kiện | Cả hai đã đăng nhập, đang kết nối tới server và đang rảnh (`idle`) |
| Hậu điều kiện | Kết quả trận được lưu thành 2 bản ghi `tblMatchHistory`; điểm PvP của hai người được cộng; cả hai trở về trạng thái rảnh khi rời màn kết quả |
| Kịch bản chính | 1. Tại màn hình chính, Player bấm thẻ **Người vs Người**.<br>2. Sảnh đối kháng hiện: danh sách người chơi online (tên, điểm, trạng thái, nút MỜI), thống kê và lịch sử PvP.<br>3. Player bấm **MỜI** ở dòng của Opponent.<br>4. Hộp thoại "Thách đấu Opponent?" hiện với nút Hủy / Thách đấu; Player bấm **Thách đấu**.<br>5. Sảnh hiện dải "Đang chờ phản hồi…". Trên máy Opponent hiện hộp thoại "Player muốn thách đấu bạn!" với nút Từ chối / Chấp nhận.<br>6. Opponent bấm **Chấp nhận**.<br>7. Cả hai máy chuyển sang màn chơi: đồng hồ 30 giây, bảng của đối thủ, bảng của mình, bàn phím.<br>8. Player gõ 5 chữ và bấm ENTER. Hàng vừa đoán đổi màu xanh/vàng/xám; Opponent thấy tiến độ của Player.<br>9. Lặp bước 8 (cả hai cùng chơi) đến khi một người đoán đúng hoặc cả hai hết 6 lượt.<br>10. Bảng kết quả hiện: thắng/thua/hòa, từ bí mật, điểm nhận (+1 / +0,5 / +0), số lượt, thời gian; nút **Tái đấu** và **VỀ MENU**.<br>11. Player bấm **VỀ MENU**; app báo server Player rời trận và quay lại màn trước khi vào trận (sảnh đối kháng), thống kê và điểm PvP đã cập nhật. |
| Ngoại lệ | 3a. Opponent đang bận: dòng của Opponent hiện "Đang bận" và nút BẬN (không bấm được); nếu Opponent vừa chuyển sang bận lúc Player gửi lời mời thì hiện "Đối thủ đang bận (trong trận đấu hoặc xem kết quả)."<br>3b. Opponent vừa offline: "Đối thủ đã offline."<br>4a. Opponent vừa vào trận khác (hoặc vừa offline) trong lúc hộp thoại "Thách đấu Opponent?" đang mở: Player bấm **Thách đấu** thì app không gửi lời mời và không hiện dải chờ, sảnh hiện "Đối thủ đang bận (trong trận đấu hoặc xem kết quả)." (hoặc "Đối thủ đã offline.").<br>5a. Quá 15 giây Opponent không trả lời: lời mời tự hủy, Player thấy "Hết thời gian chờ phản hồi."<br>6a. Opponent bấm **Từ chối**: Player thấy "Đối thủ đã từ chối lời mời."<br>8a. Từ chưa đủ 5 chữ: "Cần đủ 5 chữ cái!", không mất lượt.<br>8b. Từ không có trong từ điển: "Từ không có trong từ điển!", không mất lượt.<br>8c. Hết 30 giây mà chưa gửi: lượt đó bị tính là đã dùng (hết giờ).<br>9a. Một người bấm thoát và chọn **Bỏ cuộc**: người kia thắng.<br>9b. Một người mất kết nối: server chờ 15 giây để kết nối lại; quá thời gian thì người đó thua.<br>10a. Cả hai đoán đúng cùng lúc: ít lượt hơn thắng; bằng lượt thì nhanh hơn thắng; bằng cả hai thì hòa. Cả hai hết lượt mà không đoán đúng: hòa. |

### S3. Kịch bản UC-04 – Chơi trận PvE với bot

| Mục | Nội dung |
|---|---|
| Use case | Chơi trận PvE với bot |
| Actor | Người chơi (Player) |
| Tiền điều kiện | Player đã đăng nhập |
| Hậu điều kiện | Ván được lưu vào máy (Room); kết quả được gửi lên server, server ghi 1 bản ghi `tblMatchHistory` và cộng điểm PvE |
| Kịch bản chính | 1. Tại màn hình chính, Player bấm thẻ **Chơi với Bot**.<br>2. Màn PvE hiện: 3 nút độ khó Dễ / Trung bình / Khó, nút **BẮT ĐẦU PvE**, thống kê và lịch sử PvE.<br>3. Player chọn **Khó** rồi bấm **BẮT ĐẦU PvE**.<br>4. Màn chơi hiện: đồng hồ 30 giây, bảng của "Bot - Khó", bảng của mình, bàn phím.<br>5. Player gõ 5 chữ và bấm ENTER; hàng vừa đoán đổi màu. Bot tự đoán trên bảng của nó sau mỗi 3–8 giây.<br>6. Lặp bước 5 đến khi một bên đoán đúng hoặc cả hai hết 6 lượt.<br>7. Bảng kết quả hiện: thắng/thua/hòa, từ bí mật, điểm, số lượt, thời gian.<br>8. Player bấm **VỀ MENU**; app quay lại màn chơi với bot, thống kê và lịch sử PvE có ván vừa chơi. |
| Ngoại lệ | 5a. Từ chưa đủ 5 chữ: "Cần đủ 5 chữ cái!", không mất lượt.<br>5b. Từ không hợp lệ: "Từ không hợp lệ!", không mất lượt.<br>5c. Hết 30 giây: nếu đang gõ đủ 5 chữ hợp lệ thì tự gửi, nếu không thì mất lượt.<br>6a. Player bấm thoát và chọn **Bỏ cuộc** khi chưa đoán xong: ván kết thúc, Player thua.<br>7a. Không kết nối được server: ván vẫn lưu trên máy với trạng thái `PENDING`; khi kết nối lại, app tự gửi lên server và chỉ đánh dấu `SYNCED` khi server xác nhận (`PVE_MATCH_RESULT_ACK`).<br>7b. Server nhận trùng kết quả một ván (cùng `match_id`): không cộng điểm lần hai. |

### S4. Kịch bản UC-06 – Tra cứu bảng xếp hạng và lịch sử

| Mục | Nội dung |
|---|---|
| Use case | Tra cứu bảng xếp hạng và lịch sử đấu (gồm 2 chức năng: xem bảng xếp hạng; xem lịch sử đấu PvP và PvE) |
| Actor | Người chơi (Player) |
| Tiền điều kiện | Player đã đăng nhập |
| Hậu điều kiện | Không thay đổi dữ liệu |
| Kịch bản chính | 1. Tại màn hình chính, Player bấm **Bảng xếp hạng**.<br>2. Màn bảng xếp hạng hiện số người chơi và danh sách: hạng (3 hạng đầu có huy chương), tên, số ván, số thắng, tổng điểm, điểm TB đối thủ, số lượt TB khi thắng, thời gian TB khi thắng; dòng của Player có chữ "(bạn)" và được tô màu.<br>3. Player quay về màn hình chính và bấm thẻ **Người vs Người**.<br>4. Sảnh đối kháng hiện phần thống kê PvP (số ván, số thắng, điểm PvP) và lịch sử đối kháng của Player, mới nhất trước: kết quả (THẮNG / HÒA / THUA), đối thủ, điểm nhận.<br>5. Player quay về màn hình chính và bấm thẻ **Chơi với Bot**.<br>6. Màn PvE hiện thống kê (số ván PvE, số thắng, thời gian thắng nhanh nhất) và lịch sử PvE của Player, mới nhất trước: độ khó của bot, kết quả, điểm, số lượt, thời gian. |
| Ngoại lệ | 2a. Chưa nhận được dữ liệu từ server hoặc mất kết nối: hiện tạm bảng xếp hạng tính từ dữ liệu trên máy (Room); khi dữ liệu server về thì thay bằng bảng của server.<br>2b. Hai người bằng tổng điểm: xếp theo điểm TB đối thủ đã gặp, rồi số lượt TB khi thắng, rồi thời gian TB khi thắng, rồi tên.<br>4a. Player chưa chơi trận PvP nào: hiện "CHƯA CÓ LỊCH SỬ ĐỐI KHÁNG" và "Hãy thách đấu ai đó!".<br>4b. Có trận PvP đã chơi trên máy nhưng chưa có trên server: vẫn được hiện cùng lịch sử từ server.<br>6a. Có ván PvE chưa gửi được lên server (mất mạng): vẫn hiện trong lịch sử PvE, lấy từ dữ liệu trên máy.<br>6b. Player chưa chơi ván PvE nào: hiện "CHƯA CÓ LỊCH SỬ PvE" và "Hãy thử đấu với Bot!". |

---

## A. THIẾT KẾ LỚP THỰC THỂ (vẽ chung 1 lần – lấy nguyên từ code)

Biểu đồ gồm **2 package giống code**: `server/model` (7 lớp thực thể và enum `MatchStatus`, mỗi lớp một file) và `app/.../data/model` (phía **client**, Android), giống giáo trình đặt lớp thực thể chung trong gói `model` (mục 4.3.3). Mọi tên lớp, thuộc tính, kiểu dữ liệu và đường nối đều lấy đúng từ code.

Các lớp được trích từ danh từ trong mô tả hệ thống (giáo trình mục 3.2.2): người chơi, trận đấu, lời mời, lịch sử đấu, bot, bảng xếp hạng. Để người đọc dễ theo dõi, khi vẽ có thể xếp 13 lớp thành 4 nhóm (đặt gần nhau trên biểu đồ, không phải package riêng):

| Nhóm | Lớp | Ghi chú |
|---|---|---|
| Lưu bền (có bảng CSDL) | `ServerPlayerEntity`, `ServerMatchRecord` (server); `Player`, `GameRecord` (client, bản sao trên máy) | Thành bảng ở mục B |
| Chỉ tồn tại khi đang chơi | `PlayerSession`, `PendingInvitation`, `MatchSession`, `PlayerMatchState` (server); `OnlinePlayer` (client) | Nằm trong RAM; kết quả trận được ghi sang `ServerMatchRecord` |
| Cố định | `GameOpponent`, `BotPlayer` | 3 bot sinh từ độ khó trong `ClientController.BOTS` |
| Thống kê | `LeaderboardEntryDto` (server), `LeaderboardEntry` (client) | Toàn thuộc tính dẫn xuất, giống các lớp `TK...` của giáo trình |

> **Lớp thống kê:** giáo trình (mục 3.2.2, bước 5) cho lớp thống kê **kế thừa** thực thể tương ứng (ví dụ `TKSinhvien —▷ SinhvienKhoa`). Trong code, `LeaderboardEntryDto` / `LeaderboardEntry` là lớp riêng và chỉ giữ `id` của người chơi, nên biểu đồ vẽ **aggregation** theo đúng code (mục A3). Nếu thầy hỏi: Kotlin `data class` không kế thừa được `data class` khác, nên code chọn cách giữ `id`.

### A1. Bước 1–4 (phần chữ ghi trong báo cáo, đúng với code)

**Bước 1 – id.**
- Các lớp có id riêng: `ServerPlayerEntity.id`, `ServerMatchRecord.id`, `MatchSession.matchId`, `PendingInvitation.id`, `PlayerMatchState.id`, `PlayerSession.id` (3 lớp sau sinh id bằng UUID khi tạo).
- `LeaderboardEntryDto.id` chính là id của người chơi.
- Phía client: `Player.id`, `GameRecord.id`, `GameOpponent.id`, `LeaderboardEntry.id` (đều nhận đúng id do server cấp). `OnlinePlayer`, `BotPlayer` kế thừa `GameOpponent` nên không bổ sung id riêng.

**Bước 2 – Kiểu dữ liệu:** lấy đúng kiểu Kotlin trong code (`String`, `Int`, `Long`, `Double`, `Boolean`, `List`, `Set`, enum).

**Bước 3 – Quan hệ được chuyển thành aggregation / composition**, theo cách các lớp tham chiếu nhau trong code:
- Người chơi đang online → `PlayerSession` chứa 1 `ServerPlayerEntity`.
- Người chơi online mời người chơi online → `PendingInvitation` chứa 2 `PlayerSession` (người mời, người được mời), dạng "C chứa A và B".
- Hai người chơi thi đấu → `MatchSession` chứa 2 `PlayerMatchState` (composition); mỗi `PlayerMatchState` chứa 1 `ServerPlayerEntity`. Người thắng là một trong 2 `PlayerMatchState` đó (`winner`), nên không có đường nối riêng.
- Kết quả trận → `ServerMatchRecord` chứa id người chơi và id đối thủ. Với ván PvE, đối thủ là bot: `opponentId` lưu id của `BotPlayer` (`bot_easy` / `bot_medium` / `bot_hard`).
- Bảng xếp hạng → mỗi `LeaderboardEntryDto` ứng với 1 `ServerPlayerEntity` (cùng `id`).
- Phía client: `Player` chứa danh sách `GameRecord` (`gameHistory`). `GameRecord` lưu thông tin đối thủ lấy từ `GameOpponent`; `OnlinePlayer` và `BotPlayer` kế thừa `GameOpponent`. Mỗi `LeaderboardEntry` ứng với 1 `Player` (cùng `id`).

**Bước 4 – Thuộc tính đối tượng:**
- Lớp chứa khai báo thuộc tính có kiểu là lớp được chứa, số ít/số nhiều theo bội số:
  - `MatchSession`: `playerA`, `playerB`, `winner : PlayerMatchState`
  - `PlayerMatchState`: `player : ServerPlayerEntity`
  - `PlayerSession`: `player : ServerPlayerEntity`
  - `PendingInvitation`: `inviter`, `target : PlayerSession`
  - `Player`: `gameHistory : List<GameRecord>` (số nhiều)
- Riêng `ServerMatchRecord`, `GameRecord` (bảng CSDL) giữ **id** đối thủ (`playerId`, `opponentId`) cùng **ảnh chụp** tên và điểm đối thủ tại lúc đấu (`opponentUsername`, `opponentTotalScore`). Lý do: đây là lịch sử, điểm phải là điểm lúc trận diễn ra chứ không phải điểm hiện tại, và trong CSDL chúng nối với `tblPlayer` bằng khóa ngoại. `LeaderboardEntryDto`, `LeaderboardEntry` gồm toàn số liệu tính ra nên cũng chỉ giữ `id`.
- Trong code, `PlayerMatchState`, `PlayerSession`, `PendingInvitation`, `MatchSession` còn có `playerId`, `username`, `totalScore`, `inviterId`, `targetId`, `winnerId` dạng **thuộc tính lối tắt** (chỉ có `get()`, đọc lại từ đối tượng được chứa). Thuộc tính lối tắt không vẽ trên biểu đồ.
- Ngược lại, `ServerPlayerEntity.totalScore`, `ServerMatchRecord.score`, `ServerMatchRecord.date` là **thuộc tính dẫn xuất có thật trong lớp** (tham số của constructor), nên vẫn vẽ ở lớp thực thể, giống `diemTBM` của giáo trình. Chúng chỉ bị bỏ ở bảng CSDL (Bước 5, mục B3). Trong Visual Paradigm có thể đánh dấu thuộc tính dẫn xuất bằng ô *Derived* (hiện thành `/totalScore`).

### A2. Các lớp thực thể phía server (`server/model`, mỗi lớp một file), đúng thuộc tính trong code

**ServerPlayerEntity** — `server/model/ServerPlayerEntity.kt` (bảng `tblPlayer`)
```
id : String
username : String
passwordHash : String
pvpScore : Double
pveScore : Double
totalScore : Double
```

**ServerMatchRecord** — `server/model/ServerMatchRecord.kt` (bảng `tblMatchHistory`)
```
id : String
matchId : String
playerId : String
opponentId : String
opponentUsername : String
opponentTotalScore : Double
result : String
score : Double
myGuesses : Int
opponentGuesses : Int
myTime : Double
opponentTime : Double
mode : String
secretWord : String
createdAt : Long
date : String
```

**PendingInvitation** — `server/model/PendingInvitation.kt`
```
id : String
inviter : PlayerSession
target : PlayerSession
createdAt : Long
timeoutJob : Job
```

**MatchSession** — `server/model/MatchSession.kt`
```
matchId : String
secretWord : String
playerA : PlayerMatchState
playerB : PlayerMatchState
status : MatchStatus
createdAt : Long
finishedAt : Long
winner : PlayerMatchState
isDraw : Boolean
leftPlayers : Set<String>
```

**PlayerMatchState** — `server/model/PlayerMatchState.kt`
```
id : String
player : ServerPlayerEntity
guesses : List<String>
results : List<List<String>>
solved : Boolean
failed : Boolean
disconnected : Boolean
forfeited : Boolean
guessTimestamps : List<Long>
lastGuessStartTime : Long
timedOutCount : Int
```

**PlayerSession** — `server/model/PlayerSession.kt`
```
id : String
player : ServerPlayerEntity
status : String
connection : ClientConnection
```

**LeaderboardEntryDto** — `server/model/LeaderboardEntryDto.kt`
```
id : String
username : String
totalScore : Double
avgOpponentScore : Double
avgGuessesWin : Double
avgTimeWin : Double
gamesPlayed : Int
wins : Int
isMe : Boolean
```

**Không vẽ lớp enum.** Giống Hình 4.1 của giáo trình, biểu đồ thực thể chỉ có các lớp thực thể. Các kiểu enum chỉ hiện trong kiểu dữ liệu của thuộc tính, ví dụ `status : MatchStatus` (MatchSession) và `skillLevel : SkillLevel` (BotPlayer). Giá trị của các enum xem ở mục "Giải thích các lớp".


### A2b. Các lớp thực thể phía client (`app/.../data/model`, đúng thuộc tính trong code)

**Player** — `data/model/Player.kt`
```
id : String
username : String
passwordHash : String
totalScore : Double
cachedPvpScore : Double
cachedPveScore : Double
isScoreSynced : Boolean
gameHistory : List<GameRecord>
```

**GameRecord** — `data/model/GameRecord.kt`
```
id : String
playerId : String
opponentId : String
opponentUsername : String
opponentTotalScore : Double
result : String
score : Double
myGuesses : Int
opponentGuesses : Int
myTime : Double
opponentTime : Double
date : String
mode : String
opponentSkillLevel : String
syncStatus : String
```

**GameOpponent** (lớp cha) — `data/model/GameOpponent.kt`
```
id : String
username : String
totalScore : Double
```

**OnlinePlayer** (lớp con của GameOpponent) — `data/model/OnlinePlayer.kt`
```
pvpScore : Double
status : String
```
(`id`, `username`, `totalScore` kế thừa từ `GameOpponent`, trong code là `override val`, nên không ghi lại ở lớp con.)

**LeaderboardEntry** — `data/model/LeaderboardEntry.kt`
```
id : String
username : String
totalScore : Double
avgOpponentScore : Double
avgGuessesWin : Double
avgTimeWin : Double
gamesPlayed : Int
wins : Int
isMe : Boolean
```

**BotPlayer** (lớp con của GameOpponent) — `app/.../data/model/BotPlayer.kt`
```
skillLevel : SkillLevel
```
(`id`, `username`, `totalScore` kế thừa từ `GameOpponent`, trong code là `override val`, nên không ghi lại ở lớp con.)


### A3. Quan hệ (theo Hình 4.1: chỉ aggregation / composition / generalization; đều có trong code)

Hình thoi đặt ở **lớp giữ thuộc tính tham chiếu**. Hình 4.1 không ghi bội số trên đường; cột bội số dưới đây chỉ để tham khảo khi làm CSDL. Cách đọc "A — B": số bên trái ghi ở đầu lớp thứ nhất của quan hệ, số bên phải ghi ở đầu lớp thứ hai; mỗi số trả lời câu "một đối tượng của lớp bên kia gắn với bao nhiêu đối tượng của lớp này".

| Quan hệ | Loại | Hình thoi ở | Bội số (tham khảo) | Thuộc tính trong code tạo ra quan hệ | Vì sao bội số như vậy |
|---|---|---|---|---|---|
| MatchSession ◆— PlayerMatchState | Composition | MatchSession | 1 — 2 | `playerA : PlayerMatchState`, `playerB : PlayerMatchState` (`winner : PlayerMatchState` trỏ tới một trong hai, nên **không** vẽ thêm đường) | Phía PlayerMatchState là **2**: mỗi trận luôn có đúng 2 người, `createMatch()` tạo cùng lúc `playerA` và `playerB`, không thể ít hay nhiều hơn. Phía MatchSession là **1**: mỗi PlayerMatchState được tạo riêng cho một trận, không dùng lại cho trận khác (tái đấu cũng tạo trận và trạng thái mới). |
| PlayerMatchState ◇— ServerPlayerEntity | Aggregation | PlayerMatchState | 0..* — 1 | `player : ServerPlayerEntity` | Phía ServerPlayerEntity là **1**: trạng thái trong trận luôn là của đúng một người chơi (`player`). Phía PlayerMatchState là **0..***: người chơi chưa đấu trận nào thì không có trạng thái nào; mỗi trận đã đấu tạo thêm một PlayerMatchState mới cho người đó. |
| PendingInvitation ◇— PlayerSession | Aggregation | PendingInvitation | 0..* — 2 | `inviter : PlayerSession`, `target : PlayerSession` | Phía PlayerSession là **2**: mỗi lời mời luôn gồm đúng 2 người online, người mời (`inviter`) và người được mời (`target`). Phía PendingInvitation là **0..***: một người online có thể không dính lời mời nào, hoặc cùng lúc mời nhiều người và được nhiều người mời (mỗi cặp "người mời → người được mời" là một lời mời riêng). |
| PlayerSession ◇— ServerPlayerEntity | Aggregation | PlayerSession | 0..1 — 1 | `player : ServerPlayerEntity` | Phía ServerPlayerEntity là **1**: mỗi phiên online là của đúng một người chơi. Phía PlayerSession là **0..1**: người chơi offline thì không có phiên; đăng nhập ở máy thứ hai thì server đóng phiên cũ (`registerSession`), nên không bao giờ có 2 phiên cùng lúc. |
| ServerMatchRecord ◇— ServerPlayerEntity | Aggregation | ServerMatchRecord | 0..* — 1 | `playerId` (và `opponentId` khi là ván PvP) | Phía ServerPlayerEntity là **1**: mỗi bản ghi lịch sử là của đúng một người (`playerId`); trận PvP ghi 2 bản ghi riêng, mỗi người một bản. Phía ServerMatchRecord là **0..***: người chơi mới chưa có bản ghi nào, mỗi ván đã đấu thêm một bản ghi. |
| ServerMatchRecord ◇— BotPlayer | Aggregation | ServerMatchRecord | 0..* — 0..1 | `opponentId` = `BotPlayer.id` khi là ván PvE (client gửi trong `PVE_MATCH_RESULT`, server ghi ở `ServerController.handlePveMatchResult`) | Phía BotPlayer là **0..1**: bản ghi PvE có đối thủ là đúng một bot, bản ghi PvP có đối thủ là người nên không có bot. Phía ServerMatchRecord là **0..***: mỗi bot (Dễ / Trung bình / Khó) xuất hiện trong mọi ván PvE người chơi đấu với nó, có thể chưa có ván nào. |
| LeaderboardEntryDto ◇— ServerPlayerEntity | Aggregation | LeaderboardEntryDto | 1 — 1 | `id` = `player.id` (gán trong `ServerController.getLeaderboard`) | Cả hai phía là **1**: `getLeaderboard()` duyệt danh sách người chơi và tạo đúng một dòng cho mỗi người, kể cả người chưa đấu ván nào; mỗi dòng ứng với đúng một người (cùng `id`). |
| Player ◇— GameRecord | Aggregation | Player | 1 — 0..* | `Player.gameHistory : List<GameRecord>` (bản ghi trỏ ngược lại bằng `GameRecord.playerId`; cả hai là **một** đường) | Phía Player là **1**: mỗi ván lưu trên máy là của đúng một người (`playerId`). Phía GameRecord là **0..***: người chơi chưa chơi ván nào thì `gameHistory` rỗng, mỗi ván chơi xong (luyện tập, PvE, PvP) thêm một bản ghi. |
| GameRecord ◇— GameOpponent | Aggregation | GameRecord | 0..* — 0..1 | `opponentId`, `opponentUsername`, `opponentTotalScore` lấy từ `opponent : GameOpponent` (`GameViewModel.saveResultAndFinalize`) | Phía GameOpponent là **0..1**: ván PvE có đối thủ là bot, ván PvP có đối thủ là người (`OnlinePlayer`), còn ván **luyện tập** không có đối thủ (`opponentId = ""`, tên ghi "Luyện tập"). Phía GameRecord là **0..***: cùng một đối thủ (một bot hay một người) có thể có trong nhiều ván, hoặc chưa ván nào. |
| OnlinePlayer —▷ GameOpponent | Generalization / kế thừa (nét liền, tam giác rỗng ở GameOpponent), giống `NVQuanli —▷ Nhanvien` ở Hình 4.1 | GameOpponent | – | `data class OnlinePlayer(...) : GameOpponent` | Kế thừa không có bội số: OnlinePlayer **là một** GameOpponent (`data class OnlinePlayer(...) : GameOpponent`), không phải hai đối tượng nối với nhau. |
| BotPlayer —▷ GameOpponent | Generalization / kế thừa | GameOpponent | – | `data class BotPlayer(...) : GameOpponent` | Kế thừa không có bội số: BotPlayer **là một** GameOpponent. |
| LeaderboardEntry ◇— Player | Aggregation | LeaderboardEntry | 0..1 — 0..1 | `id` = id người chơi (`LeaderboardViewModel` so `entry.id == player.id` để tính `isMe`) | Phía Player là **0..1**: trên điện thoại, `Player` chỉ là các tài khoản đã đăng nhập trên máy đó; phần lớn dòng bảng xếp hạng là người chơi khác nên không có Player tương ứng (chỉ dòng `isMe` khớp). Phía LeaderboardEntry là **0..1**: mỗi bảng xếp hạng có một dòng cho mỗi người, nhưng khi chưa tải bảng thì chưa có dòng nào. |


> Trong code, `GameOpponent` được khai báo bằng `interface` của Kotlin. Ở biểu đồ thực thể, nó được vẽ thành **lớp cha** với quan hệ **generalization**, giống cách giáo trình vẽ `Nhanvien` là lớp cha của `NVQuanli`, `Giangvien`…: "OnlinePlayer là một GameOpponent", "BotPlayer là một GameOpponent". Hai lớp con kế thừa 3 thuộc tính `id`, `username`, `totalScore` của lớp cha, nên trên biểu đồ chỉ ghi thuộc tính riêng của mỗi lớp con. Nếu thầy hỏi, đây là cách cài đặt lớp cha bằng interface trong Kotlin.

Cả 13 lớp đều được nối. Hai package nối với nhau qua `BotPlayer`: bot ở client, còn id bot được ghi vào `ServerMatchRecord.opponentId` ở server. Mọi đường nối đều đến từ một thuộc tính hoặc lệnh gán có thật trong code.

### A4. Quy tắc: lớp thực thể chung bao trùm lớp thực thể của từng chức năng

Theo giáo trình (mục 4.3.1, bước 4), mọi lớp thực thể trong biểu đồ lớp chi tiết của UC-03, UC-04, UC-06 đều phải có trong biểu đồ thực thể chung ở trên, và giữ nguyên quan hệ giữa chúng. Biểu đồ chung đã có đủ.

Ba lớp dữ liệu phụ trợ đã được **chuyển ra khỏi package `data/model` ngay trong code**, nên không còn là lớp thực thể:

| Lớp | Vị trí mới trong code | Thuộc về |
|---|---|---|
| `GuessResult` | `data/dictionary/GuessResult.kt` | Kết quả chấm một từ, đi cùng `WordleDictionary` |
| `PlayerEntity` | `data/local/PlayerEntity.kt` | Dạng lưu Room của `Player`, đi cùng `AppDatabase`, `PlayerDao` |
| `GameResultData` | `ui/game/GameViewModel.kt` (vốn đã ở đây) | Dữ liệu hiển thị của màn kết quả |

Ba lớp này chỉ xuất hiện ở biểu đồ lớp chi tiết, trong nhóm "Lớp phụ trợ", không thuộc nhóm Entity.

---

## B. THIẾT KẾ CSDL (vẽ chung 1 lần – đúng code)

### B1. CSDL server – CSDL chính của hệ thống (H2 + Exposed, khai báo trong `server/db/DatabaseFactory.kt`)

Đây là biểu đồ CSDL cần vẽ (kiểu Hình 4.2 của giáo trình): 2 bảng `tblPlayer`, `tblMatchHistory`, nối 1 — n qua `player_id`. Bảng dưới là **kết quả sau cả 5 bước** ở mục B3 (đã bỏ thuộc tính dẫn xuất).

> Exposed tạo cột **NOT NULL** cho mọi cột không gọi `.nullable()`. Trong code không cột nào gọi `.nullable()`, nên **tất cả các cột đều NOT NULL**.

**Bảng `tblPlayer`**
```
id : varchar(64)
username : varchar(32)
password_hash : varchar(128)
pvp_score : double
pve_score : double
```

Ràng buộc từng cột:

| Cột | Kiểu | Null | Khóa / ràng buộc | Mặc định |
|---|---|---|---|---|
| id | varchar(64) | NOT NULL | PK | |
| username | varchar(32) | NOT NULL | UNIQUE | |
| password_hash | varchar(128) | NOT NULL | | |
| pvp_score | double | NOT NULL | | 0.0 |
| pve_score | double | NOT NULL | | 0.0 |

**Bảng `tblMatchHistory`**
```
id : varchar(128)
match_id : varchar(128)
player_id : varchar(128)
opponent_id : varchar(128)
opponent_username : varchar(128)
opponent_total_score : double
result : varchar(16)
my_guesses : int
opponent_guesses : int
my_time : double
opponent_time : double
mode : varchar(16)
secret_word : varchar(16)
created_at : bigint
```

Ràng buộc từng cột:

| Cột | Kiểu | Null | Khóa / ràng buộc | Mặc định |
|---|---|---|---|---|
| id | varchar(128) | NOT NULL | PK | |
| match_id | varchar(128) | NOT NULL | UNIQUE (match_id, player_id) | |
| player_id | varchar(128) | NOT NULL | FK → tblPlayer.id; UNIQUE (match_id, player_id) | |
| opponent_id | varchar(128) | NOT NULL | | |
| opponent_username | varchar(128) | NOT NULL | | |
| opponent_total_score | double | NOT NULL | | 0.0 |
| result | varchar(16) | NOT NULL | giá trị: win / draw / loss | |
| my_guesses | int | NOT NULL | | 0 |
| opponent_guesses | int | NOT NULL | | 0 |
| my_time | double | NOT NULL | | 0.0 |
| opponent_time | double | NOT NULL | | 0.0 |
| mode | varchar(16) | NOT NULL | giá trị: pvp / pve | |
| secret_word | varchar(16) | NOT NULL | | "" (chuỗi rỗng) |
| created_at | bigint | NOT NULL | | |

Ràng buộc `uq_match_history_match_player` là UNIQUE trên cặp (match_id, player_id): mỗi người chơi chỉ có tối đa 1 bản ghi cho mỗi trận.

**Quan hệ:**
- `tblPlayer` 1 — n `tblMatchHistory`: khóa ngoại thật `tblMatchHistory.player_id → tblPlayer.id`.

> Ba thuộc tính dẫn xuất **không có cột** trong bảng, nhưng vẫn có trong lớp thực thể (giống giáo trình giữ `diemTBM` ở lớp `Dangkihoc` nhưng bỏ ở bảng `tblDangkihoc`). Code tính lại khi đọc:
> - `ServerPlayerEntity.totalScore` = `pvp_score + pve_score` (`ExposedPlayerRepository.mapRow`)
> - `ServerMatchRecord.score` = `scoreForResult(result)`: win 1.0, draw 0.5, loss 0.0 (`MatchHistoryRepository.kt`)
> - `ServerMatchRecord.date` = `created_at` định dạng "yyyy-MM-dd HH:mm"
>
> **Tên bảng:** bản cũ đặt tên `players`, `match_history`; `DatabaseFactory.init()` đổi sang `tblPlayer`, `tblMatchHistory` khi khởi động (`renameLegacyTables()`), giữ nguyên dữ liệu. Tên ràng buộc cũ (`players_username_unique`, `fk_match_history_player_id__id`, `uq_match_history_match_player`) được giữ để không tạo trùng ràng buộc.
>
> CSDL cũ còn 3 cột này sẽ được `DatabaseFactory.init()` xóa khi khởi động (`dropDerivedColumns()`), sau khi đã chuyển `total_score` cũ sang `pvp_score`.

### B2. CSDL cục bộ trên điện thoại – bản sao, không phải CSDL chính (Room, `data/local/AppDatabase.kt`, tên `wordle_battle_db`, version 5)

> Room chỉ lưu **người đang đăng nhập trên máy đó** và các ván chơi trên máy đó, để hiện ngay và dùng khi mất mạng. Dữ liệu chính thức (điểm, lịch sử, bảng xếp hạng của mọi người) nằm ở server (B1). Trong báo cáo có thể chỉ ghi ngắn phần này, không bắt buộc vẽ thành biểu đồ CSDL riêng.

> Room đặt **NOT NULL** cho thuộc tính có kiểu Kotlin không nullable, và cho phép NULL với kiểu có dấu `?`. Kiểu Kotlin được ánh xạ sang SQLite như sau: String → TEXT, Double → REAL, Int / Boolean → INTEGER.
>
> Với CSDL tạo mới, Room không khai báo DEFAULT; giá trị mặc định do Kotlin gán khi tạo đối tượng. Riêng các cột được thêm bằng migration (`MIGRATION_1_2`, `MIGRATION_2_3`) có DEFAULT trên những máy nâng cấp từ bản cũ; các giá trị này được ghi trong cột "Mặc định" bên dưới.
>
> `MIGRATION_4_5` đổi tên bảng cũ `players`, `game_records` thành `tblPlayer`, `tblGameRecord` theo cách đặt tên của giáo trình, giữ nguyên dữ liệu.

**Bảng `tblPlayer`**
```
id : TEXT
username : TEXT
passwordHash : TEXT
totalScore : REAL
pvpScore : REAL
pveScore : REAL
isScoreSynced : INTEGER (0/1)
```

Ràng buộc từng cột:

| Cột | Kiểu | Null | Khóa | Mặc định |
|---|---|---|---|---|
| id | TEXT | NOT NULL | PK | |
| username | TEXT | NOT NULL | | |
| passwordHash | TEXT | NOT NULL | | |
| totalScore | REAL | NOT NULL | | |
| pvpScore | REAL | NOT NULL | | 0.0 (qua migration) |
| pveScore | REAL | NOT NULL | | 0.0 (qua migration) |
| isScoreSynced | INTEGER (0/1) | NOT NULL | | 0 (qua migration) |

**Bảng `tblGameRecord`**
```
id : TEXT
playerId : TEXT
opponentId : TEXT
opponentUsername : TEXT
opponentTotalScore : REAL
result : TEXT
score : REAL
myGuesses : INTEGER
opponentGuesses : INTEGER
myTime : REAL
opponentTime : REAL
date : TEXT
mode : TEXT
opponentSkillLevel : TEXT
syncStatus : TEXT
```

Ràng buộc từng cột:

| Cột | Kiểu | Null | Khóa | Mặc định |
|---|---|---|---|---|
| id | TEXT | NOT NULL | PK | |
| playerId | TEXT | NOT NULL | FK → tblPlayer.id (trên biểu đồ; Room không khai báo) | |
| opponentId | TEXT | NOT NULL | | |
| opponentUsername | TEXT | NOT NULL | | |
| opponentTotalScore | REAL | NOT NULL | | |
| result | TEXT | NOT NULL | | |
| score | REAL | NOT NULL | | |
| myGuesses | INTEGER | NOT NULL | | |
| opponentGuesses | INTEGER | NOT NULL | | |
| myTime | REAL | NOT NULL | | |
| opponentTime | REAL | NOT NULL | | |
| date | TEXT | NOT NULL | | |
| mode | TEXT | NOT NULL | | |
| opponentSkillLevel | TEXT | **NULL** | | |
| syncStatus | TEXT | NOT NULL | | 'SYNCED' (qua migration) |

**Quan hệ:** `tblPlayer` 1 — n `tblGameRecord`: `tblGameRecord.playerId` là khóa ngoại tới `tblPlayer.id`. Trong cài đặt Room, ràng buộc này không được khai báo vì khi đăng nhập, id người chơi trên máy có thể được đổi sang id do server cấp (`ClientController.signIn`): các bản ghi được chuyển sang id mới (`updatePlayerIdForRecords`) trước khi dòng người chơi cũ bị xóa, nên nếu có FK thì bước chuyển này sẽ bị chặn. Đây là CSDL bản sao; ràng buộc khóa ngoại được đặt ở CSDL chính trên server.

> **Cách vẽ trên Visual Paradigm:** nối `tblPlayer` → `tblGameRecord` bằng Non-identifying Relationship (nét đứt). Trong Relationship Specification → tab Foreign Key Column Mapping, ở dòng `id` chọn cột **playerId** có sẵn (không để `<Unspecified>`, nếu không VP sẽ tạo thêm cột mới). `playerId` phải cùng kiểu với `tblPlayer.id` (TEXT) thì mới hiện trong danh sách.

### B3. Phần chữ trong báo cáo: 5 bước của giáo trình dẫn đến các bảng trên

Đầu vào là **biểu đồ lớp thực thể pha thiết kế ở mục A** (13 lớp, thuộc tính ở A2 / A2b, quan hệ và bội số ở A3). Mỗi bước dưới đây đều lấy từ biểu đồ đó.

**Bước 1 – Với mỗi lớp thực thể trong biểu đồ (mục A, 13 lớp), đề xuất một bảng.**

| Lớp thực thể (mục A) | Bảng đề xuất | Có trong code? |
|---|---|---|
| `ServerPlayerEntity` | `tblPlayer` (server) | Có |
| `ServerMatchRecord` | `tblMatchHistory` (server) | Có |
| `Player` | `tblPlayer` (client, Room) | Có |
| `GameRecord` | `tblGameRecord` (client, Room) | Có |
| `PendingInvitation` | – | Không: lời mời chỉ sống 15 giây trong RAM server |
| `MatchSession` | – | Không: trận đang đấu chỉ ở RAM; khi kết thúc được ghi thành các dòng `tblMatchHistory` |
| `PlayerMatchState` | – | Không: là phần của `MatchSession` (composition), kết quả ghi vào `tblMatchHistory` |
| `PlayerSession` | – | Không: phiên online, mất khi ngắt kết nối |
| `GameOpponent`, `BotPlayer` | – | Không: 3 bot cố định, sinh trong `ClientController.BOTS` |
| `OnlinePlayer` | – | Không: danh sách online, server gửi mỗi lần hỏi |
| `LeaderboardEntryDto`, `LeaderboardEntry` | – | Không: lớp thống kê, toàn thuộc tính dẫn xuất, tính bằng truy vấn trên `tblPlayer` và `tblMatchHistory` |

Biểu đồ thực thể của hệ thống gồm cả lớp **lưu bền** lẫn lớp **chỉ tồn tại lúc chạy** (cần cho biểu đồ lớp chi tiết của UC-03, UC-04, UC-06). Chỉ 4 lớp lưu bền được đề xuất bảng; các lớp còn lại dừng ở bước này.

Tên bảng đặt theo giáo trình: `tbl` + tên lớp (`tblPlayer`, `tblMatchHistory`; phía máy là `tblPlayer`, `tblGameRecord`). Code đã đổi tên bảng đúng như vậy.

**Bước 2 – Với mỗi lớp được đề xuất bảng, bỏ thuộc tính kiểu đối tượng, chuyển thuộc tính kiểu cơ bản thành cột** (thuộc tính lấy đúng từ mục A2, A2b):

| Lớp | Thuộc tính đối tượng bị bỏ | Thuộc tính cơ bản → cột |
|---|---|---|
| `ServerPlayerEntity` | (không có) | 6 thuộc tính → 6 cột `tblPlayer` (sau Bước 5 còn 5 cột, xem B1) |
| `ServerMatchRecord` | (không có) | 16 thuộc tính → 16 cột `tblMatchHistory` (sau Bước 5 còn 14 cột, xem B1) |
| `Player` | `gameHistory : List<GameRecord>` | 7 thuộc tính còn lại → 7 cột `tblPlayer` (B2); `cachedPvpScore`, `cachedPveScore` lưu thành `pvpScore`, `pveScore` |
| `GameRecord` | (không có) | 15 thuộc tính → 15 cột `tblGameRecord` (B2) |

Đổi kiểu Kotlin sang kiểu của hệ quản trị:

| Kiểu Kotlin | Server (H2) | Client (SQLite / Room) |
|---|---|---|
| String | varchar(n) | TEXT |
| Double | double | REAL |
| Int | int | INTEGER |
| Long | bigint | – |
| Boolean | – | INTEGER (0/1) |

Tên cột server viết kiểu `snake_case` (`pvpScore` → `pvp_score`); Room giữ nguyên tên thuộc tính.

**Bước 3 – Xét quan hệ số lượng giữa các lớp (lấy từ bảng quan hệ A3) → quan hệ giữa các bảng.**

| Quan hệ trong biểu đồ (A3) | Bội số | Giữa hai bảng | Xử lý |
|---|---|---|---|
| `ServerMatchRecord ◇— ServerPlayerEntity` (`playerId`) | n — 1 | `tblMatchHistory` – `tblPlayer` | 1 — n, giữ nguyên |
| `ServerMatchRecord ◇— ServerPlayerEntity` (`opponentId`, ván PvP) | n — 1 | `tblMatchHistory` – `tblPlayer` | Hai người chơi đấu với nhau là quan hệ **n — n** giữa `tblPlayer` với chính nó; `tblMatchHistory` là **bảng trung gian** tách thành hai quan hệ 1 — n (`player_id`, `opponent_id`) |
| `ServerMatchRecord ◇— BotPlayer` (`opponentId`, ván PvE) | n — 1 | `BotPlayer` không có bảng | Không tạo quan hệ bảng |
| `Player ◇— GameRecord` (`gameHistory`) | 1 — n | `tblPlayer` – `tblGameRecord` | 1 — n, giữ nguyên |
| Các quan hệ còn lại ở A3 | – | Ít nhất một đầu không có bảng | Không tạo quan hệ bảng |

Không có quan hệ 1 — 1 giữa các bảng, nên không cần gộp bảng.

**Bước 4 – Bổ sung khóa.**
- Khóa chính: `tblPlayer.id`, `tblMatchHistory.id`, `tblPlayer.id` (Room), `tblGameRecord.id` (Room).
- Khóa ngoại: `tblMatchHistory.player_id` → `tblPlayer.id` (theo cách đặt tên `idA` / `aId` của giáo trình).
- `tblMatchHistory.opponent_id` **không** đặt khóa ngoại: với ván PvE nó chứa id bot (`bot_easy`…), mà bot không có trong bảng `tblPlayer`.
- Ràng buộc thêm: `tblPlayer.username` UNIQUE; (`match_id`, `player_id`) UNIQUE để mỗi người chỉ có 1 bản ghi cho mỗi trận.
- Phía client: `tblGameRecord.playerId` là khóa ngoại tới `tblPlayer.id`. Room không khai báo ràng buộc này vì id người chơi trên máy có thể được đổi sang id server khi đăng nhập (xem B2).

**Bước 5 – Xét các thuộc tính gây dư thừa.**

*Thuộc tính trùng lặp:*
- `tblMatchHistory.opponent_username`, `opponent_total_score` trùng nghĩa với `tblPlayer.username` và tổng điểm (`pvp_score + pve_score`) của đối thủ. **Giữ lại** vì đây là ảnh chụp tại lúc đấu (điểm đối thủ lúc đó, không phải điểm hiện tại); với ván PvE đối thủ là bot, không có dòng nào trong `tblPlayer` để lấy ra.
- Một trận PvP có 2 dòng (mỗi người một dòng), nên `match_id`, `mode`, `secret_word`, `created_at` lặp ở cả 2 dòng, và `my_guesses` / `my_time` của người này chính là `opponent_guesses` / `opponent_time` của người kia. **Giữ lại** để lịch sử của một người đọc được bằng 1 truy vấn trên 1 bảng.

*Thuộc tính dẫn xuất:*
- `tblPlayer.total_score` = `pvp_score` + `pve_score` → **bỏ cột**.
- `tblMatchHistory.score` tính từ `result`: thắng 1.0, hòa 0.5, thua 0.0 → **bỏ cột**.
- `tblMatchHistory.date` là `created_at` định dạng thành chuỗi "yyyy-MM-dd HH:mm" → **bỏ cột**.
- Lớp thống kê `LeaderboardEntryDto`, `LeaderboardEntry` gồm toàn thuộc tính dẫn xuất → không có bảng (giống giáo trình "loại bỏ hết các bảng thống kê").
- Phía client (bản sao Room) vẫn giữ `tblPlayer.totalScore` và `tblGameRecord.score` để hiện điểm ngay khi mất mạng; đây là dữ liệu tạm, không phải CSDL chính.

Sau bước 5 không có bảng nào chỉ còn lại một khóa ngoại, nên không bỏ bảng nào. Kết quả: server có 2 bảng `tblPlayer` (5 cột), `tblMatchHistory` (14 cột) như ở B1; client có 2 bảng `tblPlayer`, `tblGameRecord`.

### B4. Rà soát thiết kế CSDL theo checklist giáo trình (Bảng 6.4, mục 14–18)

| Mục | Câu hỏi | Kết quả | Ghi chú |
|---|---|---|---|
| 14 | Mỗi thực thể chuyển thành một bảng? | Y (có giải thích) | 4 lớp lưu bền có bảng. Lớp thống kê bị bỏ ở Bước 5 như giáo trình. `PendingInvitation`, `MatchSession`, `PlayerMatchState`, `PlayerSession` chỉ tồn tại trong RAM khi đang chơi; kết quả trận được ghi vào `tblMatchHistory`. Bot là danh sách cố định |
| 15 | Mỗi thuộc tính ánh xạ tới một trường của bảng? | Y | Trừ thuộc tính dẫn xuất (`totalScore`, `score`, `date`) đã bỏ ở Bước 5 |
| 16 | Mỗi trường khóa có chỉ mục? | Y | PK `tblPlayer.id`, `tblMatchHistory.id`; UNIQUE `tblPlayer.username`; UNIQUE (`match_id`, `player_id`) |
| 17 | Khóa ngoại NOT NULL? | Y | `tblMatchHistory.player_id` NOT NULL. `opponent_id` không phải khóa ngoại (chứa cả id bot) |
| 18 | Không vi phạm toàn vẹn tham chiếu? | Y | Không ghi được lịch sử cho `player_id` không tồn tại (test `SchemaConstraintsTest`) |

---

## C. UC-03 – CHƠI TRẬN PvP THỜI GIAN THỰC

### C0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)

Đầu vào: kịch bản S2 (giáo trình mục 3.2.1) và biểu đồ lớp thực thể chung (mục A). Các bước theo mục 4.3.1 (thiết kế tĩnh) và 4.3.2 (thiết kế động).

**Bước 1 – Thiết kế giao diện: mỗi giao diện xuất hiện trong kịch bản là một màn.**

| Bước trong kịch bản S2 | Giao diện | Lớp |
|---|---|---|
| 1 | Màn hình chính, bấm "Người vs Người" | `MenuFragment` |
| 2–3 | Sảnh đối kháng, danh sách người online, nút MỜI | `PvPLobbyFragment` |
| 4 | Hộp thoại "Thách đấu …?" | `ChallengeConfirmDialog` |
| 5–6 | Hộp thoại lời mời trên máy Opponent | `IncomingInviteDialog` |
| 5, 7 | Khung chứa mọi màn: nhận lời mời và lệnh vào trận dù người chơi đang ở màn nào | `MainActivity` |
| 7–9 | Màn chơi | `GameFragment` |
| 10–11 | Bảng kết quả | `ResultBottomSheetFragment` |
| Ngoại lệ 9a | Hỏi "Thoát ván đấu?" | `ExitBottomSheetFragment` |

Không vẽ: `LoginFragment` (đăng nhập là tiền điều kiện, không thuộc UC), `PvELobbyFragment` (UC-04), `LeaderboardFragment` (UC-06), `SingleLobbyFragment` (luyện tập, ngoài 3 UC).

**Bước 2 – Lớp giao diện.**
- Mỗi giao diện ở bước 1 thành một lớp View, giữ đúng tên lớp trong code.
- Thuộc tính là các thành phần nhận dữ liệu, hiện dữ liệu, submit (mục 3.2.3), đặt tên theo id trong file layout, kiểu `link` / `submit` / `Table` / `Label` / `Select` như Hình 4.4.
- **Thuộc tính ẩn** giữ dữ liệu trao đổi giữa các giao diện (giống `sv : Sinhvien` trong Hình 4.4): `player : OnlinePlayer` (người được mời), `invite : ReceiveInvitePayload` (lời mời nhận được), `currentInviteId` (lời mời đang mở), `resultData : GameResultData` (kết quả để hiện).
- Trang JSP của giáo trình không có phương thức. Lớp View ở đây chỉ ghi phương thức mà biểu đồ tuần tự cần **tự gọi**: `showChallengeConfirmDialog`, `renderOnlineList`, `handleIncomingInvite`, `handleGameStart`, `answer`, `showResultSheet`.

**Bước 3 – Lớp truy cập dữ liệu (DAO) và lớp điều khiển.**
- Trong giáo trình, trang JSP gọi thẳng DAO. App này gồm 2 chương trình (Android và server) nói chuyện qua TCP, nên cần thêm **lớp điều khiển** (Control, Bảng 1.3 của giáo trình) đứng giữa View và DAO. Thầy cũng yêu cầu vẽ cả client lẫn server.
  - Client: `PvPLobbyViewModel` (điều khiển sảnh), `GameViewModel` (điều khiển ván), `ClientController` (lớp điều khiển chung: gửi yêu cầu, nhận gói tin, lưu ván vào máy).
  - Server: `ServerController` (nhận gói tin và xử lý: người đang online, lời mời, trận đấu).
- **DAO**: mỗi thao tác đọc / ghi dữ liệu mà kịch bản cần thành một phương thức DAO có tên, tham số, kiểu trả về:
  - Đọc danh sách người chơi, cộng điểm PvP → `PlayerRepository`.
  - Ghi lịch sử trận → `MatchHistoryRepository`.
  - Chọn từ bí mật, kiểm tra và chấm từ → `ServerWordleDictionary`.
  - Lưu ván vào máy → `GameRecordDao`, `PlayerDao` (do `ClientController.saveGameResult` gọi).
  - Giống lớp `DAO` của giáo trình: mỗi phía có một lớp cha `DAO` giữ kết nối `con`; mọi DAO truy cập CSDL kế thừa lớp này (server: `ExposedPlayerRepository`, `ExposedMatchHistoryRepository`; client: `PlayerDao`, `GameRecordDao`). Phía server, phần khai báo các hàm là interface `PlayerRepository`, `MatchHistoryRepository` (giáo trình khuyên DAO dạng interface).
  - Kho từ (`ServerWordleDictionary`, `WordleDictionary`) đọc từ file, không dùng CSDL nên không kế thừa `DAO`.
- Không vẽ: `LoginViewModel` (đăng nhập), `TcpSocketClient` và `ClientConnection` (chi tiết đọc / ghi socket, gộp vào đường TCP), `DatabaseFactory` (chỉ mở kết nối CSDL lúc khởi động). Chỉ ghi các phương thức của `ClientController` / `ServerController` mà UC-03 dùng.

**Bước 4 – Lớp thực thể liên quan: lấy từ biểu đồ chung (mục A), giữ nguyên quan hệ.**
- `OnlinePlayer` (một dòng trong sảnh), `ServerPlayerEntity` (người chơi, điểm), `PlayerSession` (phiên online), `PendingInvitation` (lời mời), `MatchSession`, `PlayerMatchState` (trận và trạng thái từng người), `ServerMatchRecord` (lịch sử trên server), `Player`, `GameRecord` (ván lưu trên máy).
- Không có: `BotPlayer`, `GameOpponent` (chỉ dùng ở PvE), `LeaderboardEntryDto`, `LeaderboardEntry` (UC-06).
- `GuessResult`, `GameResultData`, `PlayerEntity` là lớp phụ trợ, không phải thực thể (mục A4).

**Thiết kế động (mục 4.3.2, bước 2): kịch bản v.3 và biểu đồ tuần tự.**
- Vẽ **một** biểu đồ tuần tự cho cả chức năng: thách đấu → vào trận → đoán từ (loop) → kết thúc trận.
- Mỗi mũi tên ứng với một câu kịch bản v.3 (mẫu ở cuối tài liệu). Tên hành động trùng tên phương thức trong biểu đồ lớp.
- Thầy chỉ yêu cầu biểu đồ tuần tự, nên không vẽ biểu đồ hoạt động (bước 1 của mục 4.3.2).
- **Lược bỏ cho gọn** (giáo trình cho phép): các bước đóng gói thuộc tính con của thực thể; việc server ghi gói tin ra socket (`ClientConnection.send`), thay bằng một mũi tên "trả về (tên gói tin)"; việc phát lại danh sách người online cho người chơi khác (`broadcastOnlinePlayersUpdate`); việc dọn các lời mời khác (`cleanUpAllInvitesForPlayer(s)`); hẹn giờ 15 giây của lời mời và 60 giây tự trả về idle. Tiến độ đối thủ (`OPPONENT_PROGRESS`), đồng hồ 30 giây mỗi lượt (`startPlayerTimer`, `startPvpVisualTimer`) và phần server xử lý `SET_PLAYER_STATUS` **được vẽ**. Những chỗ lược bỏ đều có ghi chú dưới biểu đồ C3, ghi đúng tên hàm.

### C1. Giao diện (lấy theo các file layout)

| Màn | Nội dung |
|---|---|
| **MenuFragment** (View) – `fragment_menu.xml` | "Xin chào, {tên}", TỔNG ĐIỂM, Ván, Thắng. Thẻ: LUYỆN TẬP · CHƠI VỚI BOT · **NGƯỜI VS NGƯỜI**. Nút BXH, THOÁT |
| **PvPLobbyFragment** (View) – `fragment_pvp_lobby.xml` | Tiêu đề "ĐỐI KHÁNG", "x người trực tuyến". Ô thống kê: Ván PvP · Thắng · Điểm PvP. "NGƯỜI CHƠI ONLINE": mỗi dòng (`item_online_player.xml`) gồm chấm trạng thái · chữ cái đầu · tên · "x.xđ" (rảnh) / "Đang bận · x.xđ" / "Không trực tuyến" · nút **MỜI** (rảnh) / CHỜ... (đang mời người này) / BẬN / OFFLINE. Dải chờ "Đang chờ phản hồi...", "Đối thủ: {tên}", nút HỦY LỜI MỜI. Ô thông báo nổi (`tv_custom_toast`) hiện kết quả lời mời. Lịch sử đối kháng. Nút Quay lại, BXH, THOÁT |
| **MainActivity** (View – khung chứa mọi màn) – `activity_main.xml` | Vùng hiển thị các màn (`nav_host_fragment`). Lớp phủ "⚔ Đang chuẩn bị trận đấu..." (`layout_launching_overlay`) hiện khoảng 0,8 giây trước khi vào màn chơi. Không có nút riêng |
| **ChallengeConfirmDialog** (View) – `dialog_challenge_confirm.xml` | Chữ cái đầu, "Thách đấu {tên}?", điểm PvP "x.xđ". Nút HỦY, **THÁCH ĐẤU** |
| **IncomingInviteDialog** (View, trên máy Opponent) – `dialog_incoming_invite.xml` | Nhãn "LỜI MỜI ĐẤU", chữ cái đầu, "{tên} muốn thách đấu bạn!", "Điểm: x.x". Nút TỪ CHỐI, **CHẤP NHẬN** |
| **GameFragment** (View) – `fragment_game.xml` | Đầu màn: "PvP", "vs {đối thủ}", đồng hồ "30s", nút X (thoát). Bảng đối thủ (nhãn tên đối thủ, "đang đoán..." / "✓ n" / "✗"), bảng của bạn (nhãn "Bạn"), dòng báo lỗi (ví dụ "Cần đủ 5 chữ cái!"), "Đang chờ đối thủ hoàn thành..." khi mình đã xong, bàn phím |
| **ResultBottomSheetFragment** (View) – `bottom_sheet_result.xml` | Biểu tượng và tiêu đề "CHIẾN THẮNG!" / "HÒA!" / "THUA!", "Từ bí mật: …", Điểm "+1.0" · Lượt "3/6" · Thời gian "45s". Nút TÁI ĐẤU, **VỀ MENU**. Khi đã mời tái đấu: "Đang chờ đối thủ xác nhận tái đấu..." và nút HỦY YÊU CẦU |
| **ExitBottomSheetFragment** (View) – `bottom_sheet_exit.xml` | "Thoát ván đấu?", "Bạn sẽ bị tính thua (0 điểm).". Nút TIẾP TỤC CHƠI, BỎ CUỘC |

### C2. Biểu đồ lớp thiết kế

> **Cách vẽ:** chia biểu đồ thành 2 package giống biểu đồ CSDL: `client` (ứng dụng Android) và `server`. Các lớp xếp trong package của mình theo tầng View → Control → DAO → Entity. Giữa hai package chỉ có đường `ClientController – ServerController (TCP)` (và đường thực thể nối sang bot ở UC-04). D2, E2 chia y như vậy.

#### Package `client` (ứng dụng Android)

**View (giao diện)**

**MenuFragment (View)**
```
tvWelcome : Label
tvTotalScore : Label
cardPvp : link
btnLeaderboard : link
```

**PvPLobbyFragment (View)**
```
tvOnlineCount : Label
layoutOnlineList : Table
btnAction : link
layoutWaitingBanner : Label
tvWaitingOpponent : Label
btnCancelInvite : submit
tvCustomToast : Label
layoutHistoryList : Table
```
Phương thức:
```
showChallengeConfirmDialog(player : OnlinePlayer)
renderOnlineList(list : List<OnlinePlayer>)
```

**ChallengeConfirmDialog (View)**
```
tvConfirmTitle : Label
tvConfirmSubtitle : Label
btnConfirmCancel : submit
btnConfirmSend : submit
player : OnlinePlayer
```

**MainActivity (View – khung chứa các màn; mở IncomingInviteDialog, chuyển sang màn chơi, báo rảnh/bận cho server mỗi khi chuyển màn)**
```
layoutLaunchingOverlay : Label
currentInviteId : String
```
Phương thức:
```
handleIncomingInvite(invite : ReceiveInvitePayload)
handleGameStart(gameStart : GameStartPayload)
```

**IncomingInviteDialog (View)**
```
tvInviteTitle : Label
tvInviteSubtitle : Label
btnInviteReject : submit
btnInviteAccept : submit
invite : ReceiveInvitePayload
```
Phương thức:
```
answer(accept : Boolean)
```

**GameFragment (View)**
```
tvGameMode : Label
tvOpponentName : Label
tvTimer : Label
boardOpponent : Table
boardPlayer : Table
tvToastMsg : Label
keyboardView : Keyboard
btnExit : submit
```
Phương thức:
```
showResultSheet(result : GameResultData)
```

**ResultBottomSheetFragment (View)**
```
tvResultTitle : Label
tvSecretWord : Label
tvResScore : Label
tvResGuesses : Label
tvResTime : Label
btnRematch : submit
btnBackMenu : submit
resultData : GameResultData
```

**ExitBottomSheetFragment (View)**
```
tvExitSubtitle : Label
btnContinueGame : submit
btnConfirmForfeit : submit
```

**Control (điều khiển)**

**PvPLobbyViewModel (Control – client)**
```
loadData()
sendInvite(targetId : String) : String
cancelInvite()
acceptInvite(fromId : String)
rejectInvite(fromId : String)
```

**GameViewModel (Control – client)**
```
initPvpGame(matchId : String, opp : GameOpponent, timeoutSeconds : Int)
handleKey(key : String)
handlePvpMessage(msg : Message, targetMatchId : String)
handleForfeit()
requestRematch()
leaveMatch()
saveResultAndFinalize(winner : String, myG : Int, myT : Double, oppG : Int, oppT : Double, serverTotalScore : Double)
startPvpVisualTimer()
```

**ClientController (Control – client, một bản cho cả app)**
```
getSessionPlayer() : Player
connectSession(player : Player)
fetchAllPlayers()
sendInvite(targetId : String)
cancelInvite(targetId : String)
acceptInvite(fromId : String)
rejectInvite(fromId : String)
setPlayerStatus(status : String)
handleIncomingMessage(msg : Message)
submitGuess(matchId : String, guess : String)
requestRematch(matchId : String)
leaveMatch(matchId : String)
saveGameResult(player : Player, record : GameRecord, authoritativeTotalScore : Double) : Player
updateSelfScore(score : Double)
```

**DAO (truy cập dữ liệu)**

**DAO (DAO – lớp cha của các DAO Room, `data/local/DAO.kt`)**
```
con : RoomDatabase
```
Phương thức:
```
DAO(con : RoomDatabase)
```

**GameRecordDao (DAO – Room)**
```
insertRecord(record : GameRecord)
getRecordsForPlayer(playerId : String) : List<GameRecord>
```

**PlayerDao (DAO – Room)**
```
getPlayerById(id : String) : PlayerEntity
updatePlayer(player : PlayerEntity)
```

**Lớp phụ trợ (không phải entity; vẽ như lớp thường)**

**GuessResult** — `data/dictionary/GuessResult.kt`
```
word : String
tiles : List<TileStatus>
```

**GameResultData** — `ui/game/GameViewModel.kt`
```
winner : String
score : Double
secretWord : String
```

**PlayerEntity** — `data/local/PlayerEntity.kt` (bảng Room `tblPlayer`)
```
id : String
username : String
passwordHash : String
totalScore : Double
pvpScore : Double
pveScore : Double
isScoreSynced : Boolean
```

**Entity (client):** OnlinePlayer · GameRecord · Player

#### Package `server`

**Control (điều khiển)**

**ServerController (Control – server)**
```
handleMessage(connection : ClientConnection, rawLine : String)
handleAllPlayersRequest(connection : ClientConnection)
getPlayerSession(playerId : String) : PlayerSession
getSession(playerId : String) : ClientConnection
setPlayerStatus(playerId : String, status : String) : Boolean
updatePlayerScores(playerId : String, pvpScore : Double, pveScore : Double, totalScore : Double) : Boolean
markPlayersBusyIfIdle(playerAId : String, playerBId : String) : Boolean
getMatchForPlayer(playerId : String) : MatchSession
sendInvite(inviterConnection : ClientConnection, payloadStr : String)
respondInvite(targetPlayerId : String, inviterPlayerId : String, accept : Boolean)
cancelInvite(inviterId : String, targetId : String)
handleInviteTimeout(inviteKey : String, inviterId : String, targetId : String)
createMatch(matchId : String, playerAId : String, playerAUsername : String, playerATotalScore : Double, playerBId : String, playerBUsername : String, playerBTotalScore : Double, customSecretWord : String) : MatchSession
submitGuess(playerId : String, payloadStr : String)
handleGuessTimeout(matchId : String, playerId : String)
finishMatch(session : MatchSession)
leaveMatch(playerId : String, payloadStr : String)
requestRematch(requesterId : String, payloadStr : String)
handleSetPlayerStatus(connection : ClientConnection, payloadStr : String)
sendOpponentProgress(matchId : String, toPlayerId : String, playerState : PlayerMatchState, result : List<String>)
startPlayerTimer(session : MatchSession, playerId : String)
cancelPlayerTimer(playerId : String)
```

**DAO (truy cập dữ liệu)**

**DAO (DAO – lớp cha của các DAO server, `server/db/DAO.kt`)**
```
con : Database
```
Phương thức:
```
DAO()
```

**ServerWordleDictionary (DAO – kho từ, `object`)**
```
getRandomWord() : String
isValidGuess(word : String) : Boolean
checkGuess(guess : String, secret : String) : List<String>
```

**PlayerRepository (DAO – interface: khai báo các hàm; lớp cài đặt `ExposedPlayerRepository`)**
```
getAllPlayers() : List<ServerPlayerEntity>
findById(id : String) : ServerPlayerEntity
addPvpScore(playerId : String, scoreDelta : Double) : ServerPlayerEntity
```

**ExposedPlayerRepository (DAO – kế thừa `DAO`, cài đặt `PlayerRepository`)**
Phương thức:
```
ExposedPlayerRepository()
```
*(Các hàm của `PlayerRepository` được cài đặt ở đây, không ghi lại; xem đường kế thừa.)*

**MatchHistoryRepository (DAO – interface: khai báo các hàm; lớp cài đặt `ExposedMatchHistoryRepository`)**
```
recordMatch(record : ServerMatchRecord) : Boolean
```

**ExposedMatchHistoryRepository (DAO – kế thừa `DAO`, cài đặt `MatchHistoryRepository`)**
Phương thức:
```
ExposedMatchHistoryRepository()
```
*(Các hàm của `MatchHistoryRepository` được cài đặt ở đây, không ghi lại; xem đường kế thừa.)*

**Entity (server):** ServerPlayerEntity · PlayerSession · PendingInvitation · MatchSession · PlayerMatchState · ServerMatchRecord

Enum `MatchStatus` chỉ hiện ở kiểu thuộc tính `status : MatchStatus`, không nối (xem mục A2).

> **Kế thừa (generalization, nét liền, tam giác rỗng ở lớp cha).** Có hai lớp cùng tên `DAO`, mỗi package một lớp; ghi `client::DAO`, `server::DAO` (cách ghi tên lớp kèm package của UML) để phân biệt:
> - Package `client`: `PlayerDao —▷ client::DAO`, `GameRecordDao —▷ client::DAO`.
> - Package `server`: `ExposedPlayerRepository —▷ server::DAO`, `ExposedMatchHistoryRepository —▷ server::DAO`; `ExposedPlayerRepository —▷ PlayerRepository`, `ExposedMatchHistoryRepository —▷ MatchHistoryRepository` (trong code là Kotlin interface; vẽ thành generalization như quy ước giáo trình).
>
> Trên Visual Paradigm, mỗi lớp `DAO` nằm trong package của nó nên trên hình chỉ cần ghi tên `DAO`; mũi tên kế thừa không bao giờ đi qua ranh giới hai package. Lớp `DAO` giữ kết nối `con` giống lớp `DAO` có `con : Connection` của giáo trình: server lấy kết nối do `DatabaseFactory.init()` mở, client nhận `AppDatabase` từ Room. `ServerController` chỉ gọi interface (`PlayerRepository`, `MatchHistoryRepository`), nên đường nối Control – DAO và lifeline trong biểu đồ tuần tự dùng tên interface; lớp `Exposed…` là phần cài đặt thật, có cùng các phương thức.

**Đường nối**

| Nhóm | Các cặp |
|---|---|
| DAO – DAO (kế thừa, client) | `PlayerDao` —▷ `client::DAO` · `GameRecordDao` —▷ `client::DAO` |
| DAO – DAO (kế thừa, server) | `ExposedPlayerRepository` —▷ `server::DAO` · `ExposedMatchHistoryRepository` —▷ `server::DAO` · `ExposedPlayerRepository` —▷ `PlayerRepository` · `ExposedMatchHistoryRepository` —▷ `MatchHistoryRepository` |
| View – View | MenuFragment – PvPLobbyFragment · PvPLobbyFragment – ChallengeConfirmDialog · MainActivity – IncomingInviteDialog · MainActivity – GameFragment · GameFragment – ResultBottomSheetFragment · GameFragment – ExitBottomSheetFragment · ResultBottomSheetFragment – MainActivity · MainActivity – PvPLobbyFragment |
| View – Control | PvPLobbyFragment – PvPLobbyViewModel · GameFragment – GameViewModel · ResultBottomSheetFragment – GameViewModel · MainActivity – ClientController · IncomingInviteDialog – ClientController |
| Control – Control | PvPLobbyViewModel – ClientController · GameViewModel – ClientController · ClientController – ServerController (TCP) |
| Control – DAO | ClientController – GameRecordDao · ClientController – PlayerDao · ServerController – PlayerRepository · ServerController – ServerWordleDictionary · ServerController – MatchHistoryRepository |
| View – Entity | PvPLobbyFragment – OnlinePlayer · ChallengeConfirmDialog – OnlinePlayer · GameFragment – OnlinePlayer · ResultBottomSheetFragment – GameResultData |
| Control/DAO – Entity | ServerController – PlayerSession · ServerController – PendingInvitation · ServerController – MatchSession · ServerController – PlayerMatchState · ServerController – ServerMatchRecord · PlayerRepository – ServerPlayerEntity · MatchHistoryRepository – ServerMatchRecord · ClientController – OnlinePlayer · ClientController – GameRecord · ClientController – Player · GameViewModel – GameRecord · GameViewModel – GameResultData · GameViewModel – GuessResult · GameRecordDao – GameRecord · PlayerDao – PlayerEntity |
| Entity – Entity | MatchSession ◆— PlayerMatchState (playerA, playerB, winner) · PlayerMatchState ◇— ServerPlayerEntity (player) · PendingInvitation ◇— PlayerSession (inviter, target) · PlayerSession ◇— ServerPlayerEntity (player) · ServerMatchRecord ◇— ServerPlayerEntity (playerId, opponentId) · Player ◇— GameRecord (gameHistory) |

> **Mũi tên giữa server và client:** server gửi gói tin về client (`RECEIVE_INVITE`, `GAME_START`, `GUESS_RESULT`, `MATCH_END`…). Trên biểu đồ tuần tự, các mũi tên này đi từ ServerController tới ClientController hoặc GameViewModel (GameViewModel nghe gói tin của trận qua `ClientController.incomingMessages`). Tất cả đều chạy qua một đường nối duy nhất `ClientController – ServerController (TCP)` ở bảng trên, nên **không vẽ thêm đường nối trực tiếp** giữa lớp server và lớp client trong biểu đồ lớp.

### C3. Biểu đồ tuần tự – Thách đấu, chơi và kết thúc trận

**Lifeline:** Player (actor) · MenuFragment · PvPLobbyFragment · ChallengeConfirmDialog · MainActivity · IncomingInviteDialog · GameFragment · ResultBottomSheetFragment · PvPLobbyViewModel · GameViewModel · ClientController · ServerController · ServerWordleDictionary · GameRecordDao · PlayerDao · PlayerRepository · MatchHistoryRepository · Player · ServerPlayerEntity · OnlinePlayer · PlayerSession · PendingInvitation · MatchSession · PlayerMatchState · ServerMatchRecord · GameRecord · GuessResult · Opponent (actor)

*(MainActivity có mặt trên cả hai máy: trên máy Opponent nó mở IncomingInviteDialog, trên máy Player nó chuyển sang GameFragment khi nhận GAME_START. `Player` không kèm "(actor)" là lớp thực thể Player.)*

> **Cột "Loại mũi tên (công cụ VP)"** ghi đúng tên công cụ cần chọn trong thanh công cụ biểu đồ tuần tự của Visual Paradigm:
> - **Call Message**: nét liền, đầu tam giác đặc. Gọi đồng bộ, bên gọi chờ kết quả. Thao tác của actor (click, gõ phím) cũng dùng Call Message.
> - **Self Message**: mũi tên vòng về chính lifeline đó (lớp tự gọi hàm của mình).
> - **Reply Message**: nét đứt. Trả kết quả về đúng nơi đã gọi; "hiển thị" cho actor là Reply Message khi nó đáp lại thao tác của chính actor đó.
> - **Send Message (TCP)**: nét liền, đầu mũi tên mở (bất đồng bộ). Gửi gói tin qua TCP rồi chạy tiếp, không chờ; gồm mọi gói client gửi lên và các gói server tự gửi xuống (RECEIVE_INVITE, GAME_START, MATCH_END) vì chúng không trả lời một yêu cầu của chính máy đó.
> - **Reply Message (TCP)**: nét đứt. Gói server trả lời đúng yêu cầu vừa gửi từ cùng máy (ALL_PLAYERS_RESPONSE, GUESS_RESULT, HISTORY_RESPONSE, LEADERBOARD_RESPONSE, PVE_MATCH_RESULT_ACK).
> - **Send Message** tới actor: màn tự hiện ra cho actor chưa thao tác gì, ví dụ bước 67 hộp thoại lời mời hiện trên máy Opponent, bước 107 màn chơi mở trên máy Player khi Opponent vừa đồng ý.
>
> Chữ "(TCP)" chỉ để nhắc mũi tên này đi qua mạng giữa client và server; trên VP vẫn chọn đúng công cụ Send Message / Reply Message, và ghi tên gói tin trên nhãn mũi tên.

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 1 | Player (actor) → MenuFragment | click Người vs Người (cardPvp) | Call Message | Người chơi mở sảnh đối kháng |
| 2 | MenuFragment → PvPLobbyFragment | gọi | Call Message | Mở sảnh đối kháng |
| 3 | PvPLobbyFragment → PvPLobbyViewModel | gọi | Call Message | Nhờ PvPLobbyViewModel tải dữ liệu của sảnh: người chơi, danh sách online, lịch sử |
| 4 | PvPLobbyViewModel ↺ | loadData() | Self Message | Tải dữ liệu của sảnh: người chơi, danh sách online, lịch sử |
| 5 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 6 | ClientController ↺ | getSessionPlayer() | Self Message | Lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 7 | ClientController → PlayerDao | gọi | Call Message | Nhờ PlayerDao đọc dòng người chơi theo id trong tblPlayer |
| 8 | PlayerDao ↺ | getPlayerById() | Self Message | Đọc dòng người chơi theo id trong tblPlayer |
| 9 | PlayerDao → ClientController | trả về | Reply Message | Trả kết quả của getPlayerById() về ClientController |
| 10 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 11 | GameRecordDao ↺ | getRecordsForPlayer() | Self Message | Đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 12 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của getRecordsForPlayer() về ClientController |
| 13 | ClientController → Player | gọi | Call Message | Đưa dữ liệu sang lớp Player để đóng gói |
| 14 | Player ↺ | Player() | Self Message | Đóng gói thông tin người chơi và lịch sử ván thành đối tượng Player |
| 15 | Player → ClientController | trả về | Reply Message | Trả đối tượng Player vừa đóng gói về ClientController |
| 16 | ClientController → PvPLobbyViewModel | trả về | Reply Message | Trả kết quả của getSessionPlayer() về PvPLobbyViewModel |
| 17 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tài khoản đã lưu), rồi làm mới danh sách người chơi, lịch sử và gửi các ván PvE chưa đồng bộ |
| 18 | ClientController ↺ | connectSession() | Self Message | Bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tài khoản đã lưu), rồi làm mới danh sách người chơi, lịch sử và gửi các ván PvE chưa đồng bộ |
| 19 | ClientController ↺ | fetchAllPlayers() | Self Message | Gửi yêu cầu lấy danh sách mọi người chơi kèm trạng thái online |
| 20 | ClientController → ServerController | gọi (ALL_PLAYERS_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu danh sách mọi người chơi |
| 21 | ServerController ↺ | handleAllPlayersRequest() | Self Message | Xử lý yêu cầu danh sách người chơi |
| 22 | ServerController → PlayerRepository | gọi | Call Message | Nhờ PlayerRepository đọc mọi người chơi trong tblPlayer của server |
| 23 | PlayerRepository ↺ | getAllPlayers() | Self Message | Đọc mọi người chơi trong tblPlayer của server |
| 24 | PlayerRepository → ServerPlayerEntity | gọi | Call Message | Đưa dữ liệu sang lớp ServerPlayerEntity để đóng gói |
| 25 | ServerPlayerEntity ↺ | ServerPlayerEntity() | Self Message | Đóng gói mỗi dòng tblPlayer thành đối tượng người chơi |
| 26 | ServerPlayerEntity → PlayerRepository | trả về | Reply Message | Trả đối tượng ServerPlayerEntity vừa đóng gói về PlayerRepository |
| 27 | PlayerRepository → ServerController | trả về | Reply Message | Trả kết quả của getAllPlayers() về ServerController |
| 28 | ServerController ↺ | getPlayerSession() (trạng thái online của từng người) | Self Message | Lấy phiên online để biết người chơi có online không, rảnh hay bận (trạng thái online của từng người) |
| 29 | ServerController → PlayerSession | gọi | Call Message | Lấy phiên online có sẵn trong bộ nhớ server (`playerSessions`, tạo lúc đăng nhập); không đọc CSDL nên không đóng gói |
| 30 | PlayerSession → ServerController | trả về | Reply Message | Trả phiên online (trạng thái, điểm) về ServerController |
| 31 | ServerController → ClientController | trả về (ALL_PLAYERS_RESPONSE) | Reply Message (TCP) | Server gửi về danh sách người chơi kèm điểm và trạng thái online |
| 32 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 33 | ClientController → OnlinePlayer | gọi | Call Message | Đưa dữ liệu sang lớp OnlinePlayer để đóng gói |
| 34 | OnlinePlayer ↺ | OnlinePlayer() | Self Message | Đóng gói người chơi nhận được thành đối tượng OnlinePlayer |
| 35 | OnlinePlayer → ClientController | trả về | Reply Message | Trả đối tượng OnlinePlayer vừa đóng gói về ClientController |
| 36 | ClientController → PvPLobbyViewModel | trả về | Reply Message | Chuyển dữ liệu của gói ALL_PLAYERS_RESPONSE về PvPLobbyViewModel |
| 37 | PvPLobbyViewModel → PvPLobbyFragment | trả về | Reply Message | Trả kết quả của loadData() về PvPLobbyFragment |
| 38 | PvPLobbyFragment ↺ | renderOnlineList() | Self Message | Vẽ danh sách người chơi với nút MỜI / BẬN / OFFLINE |
| 39 | PvPLobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy sảnh đối kháng: số người online, thống kê PvP, danh sách người chơi, lịch sử |
| 40 | Player (actor) → PvPLobbyFragment | click MỜI (btnAction) | Call Message | Người chơi chọn người muốn thách đấu |
| 41 | PvPLobbyFragment ↺ | showChallengeConfirmDialog() | Self Message | Mở hộp thoại xác nhận thách đấu với người vừa chọn |
| 42 | PvPLobbyFragment → ChallengeConfirmDialog | gọi | Call Message | Mở hộp thoại xác nhận thách đấu |
| 43 | ChallengeConfirmDialog → Player (actor) | hiển thị | Reply Message | Hiện hộp thoại "Thách đấu {tên}?" với nút HỦY / THÁCH ĐẤU |
| 44 | Player (actor) → ChallengeConfirmDialog | click Thách đấu (btnConfirmSend) | Call Message | Người chơi xác nhận gửi lời mời |
| 45 | ChallengeConfirmDialog → PvPLobbyFragment | trả về (người được mời) | Reply Message | Trả về PvPLobbyFragment: người được mời |
| 46 | PvPLobbyFragment → PvPLobbyViewModel | gọi | Call Message | Nhờ PvPLobbyViewModel bắt đầu gửi lời mời và bật dải chờ phản hồi |
| 47 | PvPLobbyViewModel ↺ | sendInvite() | Self Message | Bắt đầu gửi lời mời và bật dải chờ phản hồi |
| 48 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi gói lời mời thách đấu lên server |
| 49 | ClientController ↺ | sendInvite() | Self Message | Gửi gói lời mời thách đấu lên server |
| 50 | ClientController → ServerController | gọi (SEND_INVITE) | Send Message (TCP) | Gửi lời mời thách đấu (id người được mời) lên server |
| 51 | ClientController → PvPLobbyViewModel | trả về | Reply Message | Trả kết quả của sendInvite() về PvPLobbyViewModel |
| 52 | PvPLobbyViewModel → PvPLobbyFragment | trả về | Reply Message | Trả kết quả của sendInvite() về PvPLobbyFragment |
| 53 | PvPLobbyFragment → Player (actor) | hiển thị (dải "Đang chờ phản hồi") | Reply Message | Hiện dải "Đang chờ phản hồi..." và nút HỦY LỜI MỜI |
| 54 | ServerController ↺ | sendInvite() | Self Message | Kiểm tra hai người rồi tạo lời mời |
| 55 | ServerController ↺ | getPlayerSession() (người mời và người được mời) | Self Message | Lấy phiên online để biết người chơi có online không, rảnh hay bận (người mời và người được mời) |
| 56 | ServerController → PlayerSession | gọi | Call Message | Lấy phiên online có sẵn trong bộ nhớ server (`playerSessions`, tạo lúc đăng nhập); không đọc CSDL nên không đóng gói |
| 57 | PlayerSession → ServerController | trả về | Reply Message | Trả phiên online (trạng thái, điểm) về ServerController |
| 58 | ServerController ↺ | getMatchForPlayer() (người được mời có đang trong trận không) | Self Message | Kiểm tra người đó có đang trong trận nào không (người được mời có đang trong trận không) |
| 59 | ServerController → PendingInvitation | gọi | Call Message | Đưa dữ liệu sang lớp PendingInvitation để đóng gói |
| 60 | PendingInvitation ↺ | PendingInvitation() | Self Message | Tạo lời mời đang chờ (người mời, người được mời, hẹn giờ 15 giây) |
| 61 | PendingInvitation → ServerController | trả về | Reply Message | Trả đối tượng PendingInvitation vừa đóng gói về ServerController |
| 62 | ServerController → ClientController | gọi (RECEIVE_INVITE, tới máy Opponent) | Send Message (TCP) | Server chuyển lời mời tới máy người được mời (tới máy Opponent) |
| 63 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 64 | ClientController → MainActivity | gọi | Call Message | Chuyển gói RECEIVE_INVITE vừa nhận tới MainActivity để xử lý |
| 65 | MainActivity ↺ | handleIncomingInvite() | Self Message | Nhận lời mời và mở hộp thoại lời mời |
| 66 | MainActivity → IncomingInviteDialog | gọi | Call Message | Mở hộp thoại lời mời |
| 67 | IncomingInviteDialog → Opponent (actor) | hiển thị | Send Message | Máy đối thủ hiện hộp thoại "{tên} muốn thách đấu bạn!" với nút TỪ CHỐI / CHẤP NHẬN |
| 68 | Opponent (actor) → IncomingInviteDialog | click Chấp nhận (btnInviteAccept) | Call Message | Đối thủ đồng ý vào trận |
| 69 | IncomingInviteDialog ↺ | answer() | Self Message | Xử lý câu trả lời của người được mời |
| 70 | IncomingInviteDialog → ClientController | gọi | Call Message | Nhờ ClientController gửi gói đồng ý lời mời lên server |
| 71 | ClientController ↺ | acceptInvite() | Self Message | Gửi gói đồng ý lời mời lên server |
| 72 | ClientController → ServerController | gọi (RESPOND_INVITE) | Send Message (TCP) | Gửi câu trả lời lời mời lên server |
| 73 | ServerController ↺ | respondInvite() | Self Message | Xử lý câu trả lời lời mời |
| 74 | ServerController ↺ | markPlayersBusyIfIdle() | Self Message | Đặt cả hai người sang bận nếu cả hai đang rảnh |
| 75 | ServerController → PlayerSession | gọi (đặt cả hai sang busy) | Call Message | Đổi trạng thái trong phiên online có sẵn của cả hai người sang busy |
| 76 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 77 | ServerController ↺ | createMatch() | Self Message | Tạo trận mới cho hai người |
| 78 | ServerController → ServerWordleDictionary | gọi | Call Message | Nhờ ServerWordleDictionary chọn ngẫu nhiên một từ bí mật 5 chữ |
| 79 | ServerWordleDictionary ↺ | getRandomWord() | Self Message | Chọn ngẫu nhiên một từ bí mật 5 chữ |
| 80 | ServerWordleDictionary → ServerController | trả về | Reply Message | Trả kết quả của getRandomWord() về ServerController |
| 81 | ServerController → PlayerMatchState | gọi | Call Message | Đưa dữ liệu sang lớp PlayerMatchState để đóng gói |
| 82 | PlayerMatchState ↺ | PlayerMatchState() (playerA, playerB) | Self Message | Tạo trạng thái trong trận cho từng người (playerA, playerB) |
| 83 | PlayerMatchState → ServerController | trả về | Reply Message | Trả đối tượng PlayerMatchState vừa đóng gói về ServerController |
| 84 | ServerController → MatchSession | gọi | Call Message | Đưa dữ liệu sang lớp MatchSession để đóng gói |
| 85 | MatchSession ↺ | MatchSession() | Self Message | Đóng gói trận mới: mã trận, từ bí mật, hai trạng thái người chơi |
| 86 | MatchSession → ServerController | trả về | Reply Message | Trả đối tượng MatchSession vừa đóng gói về ServerController |
| 87 | ServerController → ClientController | trả về (GAME_START, gửi cho cả hai máy) | Send Message (TCP) | Server báo trận bắt đầu (mã trận, đối thủ, thời gian mỗi lượt) cho cả hai máy (gửi cho cả hai máy) |
| 88 | ServerController ↺ | startPlayerTimer() (cho cả hai người) | Self Message | Bật đồng hồ 30 giây phía server cho lượt đầu của cả hai người; hết giờ mà chưa đoán thì lượt đó bị tính là đã dùng |
| 89 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 90 | ClientController → MainActivity | trả về | Reply Message | Chuyển dữ liệu của gói GAME_START về MainActivity |
| 91 | MainActivity ↺ | handleGameStart() | Self Message | Nhận lệnh bắt đầu trận và chuẩn bị chuyển sang màn chơi |
| 92 | MainActivity → ClientController | gọi (chuyển sang màn chơi) | Call Message | Nhờ ClientController báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) (chuyển sang màn chơi) |
| 93 | ClientController ↺ | setPlayerStatus() | Self Message | Báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 94 | ClientController → ServerController | gọi (SET_PLAYER_STATUS = busy) | Send Message (TCP) | Báo server trạng thái mới của người chơi: busy |
| 95 | ServerController ↺ | handleSetPlayerStatus() | Self Message | Nhận gói báo trạng thái busy của máy Player |
| 96 | ServerController ↺ | setPlayerStatus() | Self Message | Ghi trạng thái busy cho người chơi |
| 97 | ServerController → PlayerSession | gọi (status = busy) | Call Message | Đổi trạng thái trong phiên online có sẵn sang busy |
| 98 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 99 | MainActivity → GameFragment | gọi | Call Message | Mở màn chơi |
| 100 | GameFragment → OnlinePlayer | gọi (đối thủ của ván) | Call Message | Đưa dữ liệu sang lớp OnlinePlayer để đóng gói (đối thủ của ván) |
| 101 | OnlinePlayer ↺ | OnlinePlayer() | Self Message | Đóng gói người chơi nhận được thành đối tượng OnlinePlayer |
| 102 | OnlinePlayer → GameFragment | trả về | Reply Message | Trả đối tượng OnlinePlayer vừa đóng gói về GameFragment |
| 103 | GameFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel chuẩn bị ván PvP: lưu mã trận, đối thủ, thời gian mỗi lượt, bật đồng hồ 30 giây |
| 104 | GameViewModel ↺ | initPvpGame() | Self Message | Chuẩn bị ván PvP: lưu mã trận, đối thủ, thời gian mỗi lượt, bật đồng hồ 30 giây |
| 105 | GameViewModel ↺ | startPvpVisualTimer() | Self Message | Bật đồng hồ 30 giây đếm ngược trên màn cho lượt đầu |
| 106 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của initPvpGame() về GameFragment |
| 107 | GameFragment → Player (actor) | hiển thị | Send Message | Hiện màn chơi: đối thủ, đồng hồ 30 giây, hai bảng, bàn phím |

**loop** [chưa kết thúc trận]:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 108 | Player (actor) → GameFragment | gõ 5 chữ, click ENTER (keyboardView) | Call Message | Người chơi gửi một lượt đoán |
| 109 | GameFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel xử lý phím vừa bấm; ENTER thì gửi từ đang gõ |
| 110 | GameViewModel ↺ | handleKey() | Self Message | Xử lý phím vừa bấm; ENTER thì gửi từ đang gõ |
| 111 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi từ đoán lên server |
| 112 | ClientController ↺ | submitGuess() | Self Message | Gửi từ đoán lên server |
| 113 | ClientController → ServerController | gọi (SUBMIT_GUESS) | Send Message (TCP) | Gửi từ đoán (mã trận, từ) lên server |
| 114 | ServerController ↺ | submitGuess() | Self Message | Xử lý từ đoán của người chơi |
| 115 | ServerController → ServerWordleDictionary | gọi | Call Message | Nhờ ServerWordleDictionary kiểm tra từ có trong từ điển không |
| 116 | ServerWordleDictionary ↺ | isValidGuess() | Self Message | Kiểm tra từ có trong từ điển không |
| 117 | ServerWordleDictionary → ServerController | trả về | Reply Message | Trả kết quả của isValidGuess() về ServerController |
| 118 | ServerController → ServerWordleDictionary | gọi | Call Message | Nhờ ServerWordleDictionary chấm màu từng ô của từ đoán so với từ bí mật |
| 119 | ServerWordleDictionary ↺ | checkGuess() | Self Message | Chấm màu từng ô của từ đoán so với từ bí mật |
| 120 | ServerWordleDictionary → ServerController | trả về | Reply Message | Trả kết quả của checkGuess() về ServerController |
| 121 | ServerController → PlayerMatchState | gọi | Call Message | Nhờ đối tượng PlayerMatchState lưu từ vừa đoán và màu từng ô vào trạng thái của người chơi |
| 122 | PlayerMatchState ↺ | guesses.add(), results.add() | Self Message | Lưu từ vừa đoán và màu từng ô vào trạng thái của người chơi |
| 123 | PlayerMatchState → ServerController | trả về | Reply Message | Trả trạng thái đã cập nhật về ServerController |
| 124 | ServerController → ClientController | trả về (GUESS_RESULT) | Reply Message (TCP) | Server gửi về kết quả chấm màu của lượt đoán |
| 125 | ClientController → GameViewModel | trả về | Reply Message | Chuyển dữ liệu của gói GUESS_RESULT về GameViewModel |
| 126 | GameViewModel ↺ | handlePvpMessage() | Self Message | Xử lý gói tin của trận và cập nhật màn chơi |
| 127 | GameViewModel → GuessResult | gọi | Call Message | Đưa dữ liệu sang lớp GuessResult để đóng gói |
| 128 | GuessResult ↺ | GuessResult() | Self Message | Đóng gói từ đoán và màu 5 ô thành một hàng của bảng |
| 129 | GuessResult → GameViewModel | trả về | Reply Message | Trả đối tượng GuessResult vừa đóng gói về GameViewModel |
| 130 | GameViewModel ↺ | startPvpVisualTimer() | Self Message | Bật lại đồng hồ 30 giây trên màn cho lượt tiếp theo (khi chưa đoán đúng và còn lượt) |
| 131 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của handlePvpMessage() về GameFragment |
| 132 | GameFragment → Player (actor) | hiển thị | Reply Message | Hiện hàng vừa đoán với màu từng ô |
| 133 | ServerController ↺ | sendOpponentProgress() | Self Message | Tạo gói tiến độ của người vừa đoán (số lượt, màu 5 ô, không có chữ) để báo cho đối thủ |
| 134 | ServerController → ClientController | gọi (OPPONENT_PROGRESS, tới máy Opponent) | Send Message (TCP) | Gửi tiến độ của Player tới máy Opponent |
| 135 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về (trên máy Opponent) và chuyển tới nơi xử lý |
| 136 | ClientController → GameViewModel | trả về | Reply Message | Chuyển dữ liệu của gói OPPONENT_PROGRESS về GameViewModel trên máy Opponent |
| 137 | GameViewModel ↺ | handlePvpMessage() | Self Message | Xử lý gói tiến độ của đối thủ |
| 138 | GameViewModel → GuessResult | gọi | Call Message | Đưa màu 5 ô sang lớp GuessResult để đóng gói |
| 139 | GuessResult ↺ | GuessResult() (chỉ có màu, không có chữ) | Self Message | Đóng gói một hàng của bảng đối thủ: 5 ô màu, chữ để trống |
| 140 | GuessResult → GameViewModel | trả về | Reply Message | Trả đối tượng GuessResult vừa đóng gói về GameViewModel |
| 141 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của handlePvpMessage() về GameFragment |
| 142 | GameFragment → Opponent (actor) | hiển thị (bảng đối thủ thêm một hàng màu) | Send Message | Máy Opponent thấy bảng của Player thêm một hàng màu (không thấy chữ) |
| 143 | ServerController → MatchSession | gọi | Call Message | Nhờ đối tượng MatchSession kiểm tra trận đã đủ điều kiện kết thúc chưa |
| 144 | MatchSession ↺ | shouldFinish() | Self Message | Kiểm tra trận đã đủ điều kiện kết thúc chưa |
| 145 | MatchSession → ServerController | trả về | Reply Message | Trả kết quả của shouldFinish() về ServerController |
| 146 | ServerController ↺ | startPlayerTimer() (khi trận chưa kết thúc) | Self Message | Bật lại đồng hồ 30 giây phía server cho lượt tiếp theo của người vừa đoán |

**end loop**. Khi `shouldFinish() = true`:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 147 | ServerController ↺ | finishMatch() | Self Message | Kết thúc trận: ghi lịch sử, cộng điểm, báo kết quả cho hai máy |
| 148 | ServerController → MatchSession | gọi | Call Message | Nhờ đối tượng MatchSession xác định kết quả trận: ai thắng hay hòa |
| 149 | MatchSession ↺ | determineResult() | Self Message | Xác định kết quả trận: ai thắng hay hòa |
| 150 | MatchSession → ServerController | trả về | Reply Message | Trả kết quả của determineResult() về ServerController |
| 151 | ServerController ↺ | cancelPlayerTimer() (cả hai người) | Self Message | Tắt đồng hồ lượt của cả hai người vì trận đã kết thúc |
| 152 | ServerController ↺ | setPlayerStatus() (vẫn busy khi xem kết quả) | Self Message | Giữ busy cho người đang xem bảng kết quả (người đã rời trận thì về idle) |
| 153 | ServerController → PlayerSession | gọi | Call Message | Ghi trạng thái vào phiên online có sẵn của từng người |
| 154 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 155 | ServerController → ServerMatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp ServerMatchRecord để đóng gói |
| 156 | ServerMatchRecord ↺ | ServerMatchRecord() (2 bản ghi, mỗi người một) | Self Message | Đóng gói kết quả trận thành bản ghi lịch sử (2 bản ghi, mỗi người một) |
| 157 | ServerMatchRecord → ServerController | trả về | Reply Message | Trả đối tượng ServerMatchRecord vừa đóng gói về ServerController |
| 158 | ServerController → MatchHistoryRepository | gọi | Call Message | Nhờ MatchHistoryRepository ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 159 | MatchHistoryRepository ↺ | recordMatch() | Self Message | Ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 160 | MatchHistoryRepository → ServerController | trả về | Reply Message | Trả kết quả của recordMatch() về ServerController |
| 161 | ServerController → PlayerRepository | gọi | Call Message | Nhờ PlayerRepository cộng điểm PvP trong tblPlayer (thắng 1, hòa 0,5) |
| 162 | PlayerRepository ↺ | addPvpScore() (người thắng; hòa thì cả hai) | Self Message | Cộng điểm PvP trong tblPlayer (thắng 1, hòa 0,5) (người thắng; hòa thì cả hai) |
| 163 | PlayerRepository → ServerController | trả về | Reply Message | Trả kết quả của addPvpScore() về ServerController |
| 164 | ServerController ↺ | updatePlayerScores() | Self Message | Cập nhật điểm mới vào phiên online của người chơi |
| 165 | ServerController → PlayerSession | gọi | Call Message | Ghi điểm mới vào phiên online có sẵn trong bộ nhớ (`pvpScore`, `pveScore`, `totalScore`) |
| 166 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 167 | ServerController → ClientController | trả về (MATCH_END) | Send Message (TCP) | Server báo trận kết thúc: người thắng, từ bí mật, điểm mới |
| 168 | ClientController → GameViewModel | trả về | Reply Message | Chuyển dữ liệu của gói MATCH_END về GameViewModel |
| 169 | GameViewModel ↺ | handlePvpMessage() | Self Message | Xử lý gói tin của trận và cập nhật màn chơi |
| 170 | GameViewModel ↺ | saveResultAndFinalize() | Self Message | Chốt kết quả ván ở tầng màn chơi: tính điểm ván (thắng 1, hòa 0,5, thua 0), đóng gói GameRecord, nhờ ClientController lưu, tạo dữ liệu cho bảng kết quả |
| 171 | GameViewModel → GameRecord | gọi | Call Message | Đưa dữ liệu sang lớp GameRecord để đóng gói |
| 172 | GameRecord ↺ | GameRecord() (syncStatus = SYNCED) | Self Message | Đóng gói ván vừa xong thành một bản ghi lịch sử (syncStatus = SYNCED) |
| 173 | GameRecord → GameViewModel | trả về | Reply Message | Trả đối tượng GameRecord vừa đóng gói về GameViewModel |
| 174 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController lưu ván vừa xong vào máy và cập nhật điểm của người chơi |
| 175 | ClientController ↺ | saveGameResult() | Self Message | Ghi GameRecord vào tblGameRecord, tính điểm mới, ghi lại tblPlayer, trả Player đã cập nhật (chỉ lo phần lưu trữ trên máy) |
| 176 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao ghi ván vừa xong vào bảng tblGameRecord |
| 177 | GameRecordDao ↺ | insertRecord() | Self Message | Ghi ván vừa xong vào bảng tblGameRecord |
| 178 | GameRecordDao ↺ | getRecordsForPlayer() | Self Message | Đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 179 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của insertRecord(), getRecordsForPlayer() về ClientController |
| 180 | ClientController → PlayerDao | gọi | Call Message | Nhờ PlayerDao đọc dòng người chơi theo id trong tblPlayer |
| 181 | PlayerDao ↺ | getPlayerById() | Self Message | Đọc dòng người chơi theo id trong tblPlayer |
| 182 | PlayerDao ↺ | updatePlayer() | Self Message | Ghi lại điểm mới của người chơi vào tblPlayer |
| 183 | PlayerDao → ClientController | trả về | Reply Message | Trả kết quả của getPlayerById(), updatePlayer() về ClientController |
| 184 | ClientController → GameViewModel | trả về | Reply Message | Trả kết quả của saveGameResult() về GameViewModel |
| 185 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController cập nhật điểm mới của mình trong danh sách người chơi đang giữ |
| 186 | ClientController ↺ | updateSelfScore() | Self Message | Cập nhật điểm mới của mình trong danh sách người chơi đang giữ |
| 187 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của saveResultAndFinalize() về GameFragment |
| 188 | GameFragment ↺ | showResultSheet() | Self Message | Mở bảng kết quả của ván |
| 189 | GameFragment → ResultBottomSheetFragment | gọi | Call Message | Mở bảng kết quả |
| 190 | ResultBottomSheetFragment → Player (actor) | hiển thị | Reply Message | Hiện bảng kết quả: thắng / hòa / thua, từ bí mật, điểm, số lượt, thời gian |
| 191 | Player (actor) → ResultBottomSheetFragment | click VỀ MENU (btnBackMenu) | Call Message | Người chơi rời bảng kết quả, quay lại màn trước |
| 192 | ResultBottomSheetFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel rời trận khi người chơi bấm VỀ MENU |
| 193 | GameViewModel ↺ | leaveMatch() | Self Message | Rời trận khi người chơi bấm VỀ MENU |
| 194 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi gói báo rời trận lên server |
| 195 | ClientController ↺ | leaveMatch() | Self Message | Gửi gói báo rời trận lên server |
| 196 | ClientController → ServerController | gọi (LEAVE_MATCH) | Send Message (TCP) | Báo server mình rời trận |
| 197 | ServerController ↺ | leaveMatch() | Self Message | Xử lý người chơi rời trận đã kết thúc |
| 198 | ServerController ↺ | setPlayerStatus() (idle) | Self Message | Đặt người vừa rời trận về idle |
| 199 | ServerController → PlayerSession | gọi (đặt lại idle) | Call Message | Đổi trạng thái trong phiên online có sẵn của người chơi về idle |
| 200 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 201 | ResultBottomSheetFragment → MainActivity | gọi (quay lại màn trước khi vào trận) | Call Message | Nhờ MainActivity quay lại màn trước khi vào trận |
| 202 | MainActivity → ClientController | gọi | Call Message | Nhờ ClientController báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 203 | ClientController ↺ | setPlayerStatus() | Self Message | Báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 204 | ClientController → ServerController | gọi (SET_PLAYER_STATUS = idle) | Send Message (TCP) | Báo server trạng thái mới của người chơi: idle |
| 205 | ServerController ↺ | handleSetPlayerStatus() | Self Message | Nhận gói báo trạng thái idle của máy Player |
| 206 | ServerController ↺ | setPlayerStatus() | Self Message | Ghi trạng thái idle cho người chơi |
| 207 | ServerController → PlayerSession | gọi (status = idle) | Call Message | Đổi trạng thái trong phiên online có sẵn sang idle |
| 208 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 209 | MainActivity → PvPLobbyFragment | gọi | Call Message | Mở sảnh đối kháng |
| 210 | PvPLobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy sảnh đối kháng: số người online, thống kê PvP, danh sách người chơi, lịch sử |

**alt** tại bước 68: *[Từ chối]* Opponent click Từ chối (btnInviteReject) → IncomingInviteDialog ↺ answer() → gọi ClientController ↺ rejectInvite() → gọi ServerController (RESPOND_INVITE) → ServerController ↺ respondInvite() → trả về ClientController (INVITE_RESULT, tới máy Player) ↺ handleIncomingMessage() → PvPLobbyViewModel → PvPLobbyFragment hiển thị "Đối thủ đã từ chối lời mời."

*Ghi chú (đúng như code chạy):*
- *Bước 50, 72, 113, 196 (và mọi mũi tên ClientController → ServerController): gửi gói tin qua TCP là **gửi bất đồng bộ**. `sendToServer()` ghi gói lên socket rồi trả về ngay, không chờ server trả lời. Vì vậy sau bước 50, client đi tiếp ở bước 51–53 (hiện dải chờ), còn server xử lý song song từ bước 54. Trên Visual Paradigm vẽ các mũi tên này là **Asynchronous Message** (đầu mũi tên mở), không có mũi tên trả về trực tiếp; câu trả lời của server là một gói tin riêng đi ngược lại (ví dụ RECEIVE_INVITE, GAME_START).*
- *Bước 47: `sendInvite()` kiểm tra lại trạng thái của Opponent trong danh sách online mới nhất. Nếu Opponent đã bận hoặc offline (đổi trong lúc hộp thoại còn mở) thì hàm trả về lý do (`target_busy` / `target_offline`), không gửi gói (bỏ bước 48–53), và sảnh hiện thông báo tương ứng (ngoại lệ 4a của S2). Khi gửi được, hàm trả về rỗng (`null`) và sảnh mới hiện "Đã gửi lời mời tới {tên}...".*
- *Bước 18: `connectSession()` còn gửi `HISTORY_REQUEST` để hiện lịch sử PvP (vẽ ở E3 (b)) và gửi lại các ván PvE chưa đồng bộ; không vẽ lại ở đây.*
- *Bước 92: mỗi lần chuyển màn, MainActivity báo trạng thái cho server (màn chơi → busy, các màn khác → idle); `setPlayerStatus()` chỉ gửi khi trạng thái đổi, nên lúc mở sảnh (đang idle) không có gói nào.*
- *Bước 104: `initPvpGame()` còn chạy nền `getSessionPlayer()` (đọc Room giống bước 6–15) và `listenToPvpNetworkMessages()` để GameViewModel nghe các gói của trận qua `ClientController.incomingMessages` (vì vậy các mũi tên gói trận đi từ ClientController tới GameViewModel).*
- *Bước 209: khi sảnh hiện lại, `PvPLobbyFragment.onResume()` gọi lại `loadData()` (như bước 3–39).*
- *`GAME_START` (bước 87) và `MATCH_END` (bước 167) được gửi riêng cho từng máy (`sendGameStart()`, `sendMatchEnd()` gọi hai lần); vẽ gộp thành một mũi tên ghi "gửi cho cả hai máy".*
- *Bước 174–187: việc lưu chạy nền (coroutine); bảng kết quả hiện ngay khi có `gameResult`, không chờ lưu xong.*
- *Thông điệp 122, 144, 149 là thao tác trên entity có trong code (`guesses.add`, `shouldFinish()`, `determineResult()`).*

*Các việc chạy nền của server **không vẽ thành mũi tên** (đúng như code, lược bỏ cho gọn theo giáo trình mục 4.3.2):*
- *`broadcastOnlinePlayersUpdate()`: gửi `ONLINE_PLAYERS_UPDATE` (danh sách người chơi và trạng thái) cho **mọi máy đang online** để người khác ở sảnh thấy Player, Opponent chuyển sang "Đang bận" / rảnh lại. Gọi ở 5 chỗ: trong `respondInvite()` sau bước 74, trong `handleSetPlayerStatus()` (busy và idle), cuối `finishMatch()`, trong `leaveMatch()`. Không vẽ vì gói này đi tới người chơi khác, không phải hai actor của kịch bản.*
- *`cleanUpAllInvitesForPlayers()` (trong `respondInvite()` sau bước 74) và `cleanUpAllInvitesForPlayer()` (trong `handleSetPlayerStatus()` khi busy): hủy các lời mời khác đang chờ có dính tới hai người, báo "Đối thủ đang bận" cho người mời thứ ba.*
- *`markPlayerLeftFinishedMatches()` (trong `handleSetPlayerStatus()` khi idle): đánh dấu người chơi đã rời trận đã kết thúc.*
- *`scheduleFinishedMatchRelease()` (cuối `finishMatch()`): hẹn 60 giây, nếu người chơi vẫn đứng ở bảng kết quả thì tự trả về idle.*
- *Trong `finishMatch()`, các hàm phụ `matchDuration()`, `pvpRecord()`, `persistRecord()`, `applyPvpScore()` tính thời gian, tạo bản ghi và gọi `recordMatch()` / `addPvpScore()` / `updatePlayerScores()`; đã vẽ gộp vào các bước đóng gói `ServerMatchRecord`, `recordMatch()`, `addPvpScore()`, `updatePlayerScores()`.*
- *`handleGuessTimeout()`: chạy khi đồng hồ server hết 30 giây mà người chơi chưa đoán (ngoại lệ 8c), không thuộc luồng chính.*

---

## D. UC-04 – CHƠI TRẬN PvE VỚI BOT

### D0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)

Đầu vào: kịch bản S3 và biểu đồ lớp thực thể chung (mục A).

**Bước 1 – Thiết kế giao diện.**

| Bước trong kịch bản S3 | Giao diện | Lớp |
|---|---|---|
| 1 | Màn hình chính, bấm "Chơi với Bot" | `MenuFragment` |
| 2–3 | Chọn độ khó, nút Bắt đầu, lịch sử PvE | `PvELobbyFragment` |
| 4–6 | Màn chơi (bảng của bot, bảng của mình) | `GameFragment` |
| 7–8 | Bảng kết quả | `ResultBottomSheetFragment` |
| Ngoại lệ 6a | Hỏi "Thoát ván đấu?" | `ExitBottomSheetFragment` |
| 4, 8 | Khung chứa mọi màn: chuyển màn và báo trạng thái rảnh/bận cho server | `MainActivity` |

Không vẽ: `PvPLobbyFragment` và các hộp thoại mời (UC-03), `LoginFragment`.

**Bước 2 – Lớp giao diện.** Thuộc tính lấy từ id trong layout: 3 nút độ khó kiểu `Select`, nút Bắt đầu kiểu `submit`, lịch sử kiểu `Table`. Thuộc tính ẩn: `resultData : GameResultData`.

**Bước 3 – DAO và lớp điều khiển.**
- Lớp điều khiển: `PvELobbyViewModel` (giữ độ khó, tải lịch sử), `GameViewModel` (điều khiển ván và lượt của bot), `ClientController` (lấy bot theo độ khó, lưu ván vào máy, gửi kết quả lên server), `ServerController` (nhận kết quả, cập nhật điểm của phiên online) ở server.
- DAO:
  - Chọn từ, kiểm tra, chấm từ, bot chọn từ → `WordleDictionary`.
  - Lưu ván vào máy, đánh dấu đã đồng bộ → `GameRecordDao`, `PlayerDao`.
  - Ghi lịch sử và cộng điểm PvE trên server → `MatchHistoryRepository`, `PlayerRepository`.
- Không vẽ: `ServerWordleDictionary` (ván PvE được chấm ngay trên máy, server chỉ nhận kết quả), `TcpSocketClient` (gộp vào đường TCP). Chỉ ghi các phương thức của `ClientController` / `ServerController` mà UC-04 dùng.

**Bước 4 – Lớp thực thể liên quan.** `BotPlayer` và lớp cha `GameOpponent` (đối thủ), `GameRecord`, `Player` (ván lưu trên máy), `ServerMatchRecord`, `ServerPlayerEntity`, `PlayerSession` (server). Quan hệ giữ nguyên như mục A3. Không có các lớp của trận PvP (`MatchSession`, `PlayerMatchState`, `PendingInvitation`).

**Thiết kế động.**
- Vẽ **một** biểu đồ tuần tự cho cả chức năng: chọn độ khó → chơi (loop) → kết thúc, lưu và gửi kết quả.
- Lượt của bot là một vòng lặp riêng, ghi thành chú thích ngay sau loop của người chơi để biểu đồ không quá dài.
- Lược bỏ: đồng bộ các ván `PENDING` khi kết nối lại (`syncPendingPveMatches`), vì đó là ngoại lệ 7a của S3; luồng giống bước gửi kết quả ở cuối biểu đồ.

### D1. Giao diện

| Màn | Nội dung |
|---|---|
| **MenuFragment** (View) | Thẻ **CHƠI VỚI BOT** (cardPve) |
| **PvELobbyFragment** (View) – `fragment_pve_lobby.xml` | Tiêu đề "PvE — Chơi với Bot", "30 giây/lượt · 6 lượt tối đa". Chọn độ khó: Dễ / Trung bình / Khó. Mô tả độ khó. Nút **BẮT ĐẦU PvE**. Ô thống kê: Ván PvE · Thắng · Tốt nhất. Lịch sử PvE |
| **GameFragment** (View) | Đầu màn: "PvE", "vs Bot - Khó", đồng hồ "30s", nút X. Bảng của bot, bảng của bạn, dòng báo lỗi (ví dụ "Từ không hợp lệ!"), bàn phím |
| **ResultBottomSheetFragment** (View) | "CHIẾN THẮNG!" / "HÒA!" / "THUA!", "Từ bí mật: …", Điểm · Lượt · Thời gian. Nút TÁI ĐẤU (chơi ván mới với cùng bot), **VỀ MENU** |
| **ExitBottomSheetFragment** (View) – `bottom_sheet_exit.xml` | "Thoát ván đấu?", "Bạn sẽ bị tính thua (0 điểm).". Nút TIẾP TỤC CHƠI, BỎ CUỘC (ngoại lệ 6a của S3) |

### D2. Biểu đồ lớp thiết kế

#### Package `client` (ứng dụng Android)

**View (giao diện)**

**MenuFragment (View)**
```
cardPve : link
```

**PvELobbyFragment (View)**
```
btnDiffEasy : Select
btnDiffMedium : Select
btnDiffHard : Select
tvDiffDesc : Label
btnPlay : submit
layoutHistoryList : Table
```

**MainActivity (View – khung chứa các màn; báo rảnh/bận cho server mỗi khi chuyển màn)**

*(UC-04 không dùng thuộc tính nào của MainActivity; lớp này chỉ gửi trạng thái qua `ClientController.setPlayerStatus()`.)*

**GameFragment (View)**
```
tvGameMode : Label
tvOpponentName : Label
tvTimer : Label
boardOpponent : Table
boardPlayer : Table
tvToastMsg : Label
keyboardView : Keyboard
btnExit : submit
```
Phương thức:
```
showResultSheet(result : GameResultData)
```

**ResultBottomSheetFragment (View)**
```
tvResultTitle : Label
tvSecretWord : Label
tvResScore : Label
tvResGuesses : Label
tvResTime : Label
btnRematch : submit
btnBackMenu : submit
resultData : GameResultData
```

**ExitBottomSheetFragment (View)**
```
tvExitSubtitle : Label
btnContinueGame : submit
btnConfirmForfeit : submit
```

**Control (điều khiển)**

**PvELobbyViewModel (Control)**
```
difficulty : StateFlow<SkillLevel>
```
Phương thức:
```
setDifficulty(level : SkillLevel)
loadPlayer()
```

**GameViewModel (Control)**
```
secretWord : String
```
Phương thức:
```
initGame(type : GameType, opp : GameOpponent)
handleKey(key : String)
doSubmit(word : String)
skipTurn()
startTurnTimer()
startBotLoop()
checkResolution()
determineWinner(myG : Int, myT : Double, oppG : Int, oppT : Double) : String
saveResultAndFinalize(winner : String, myG : Int, myT : Double, oppG : Int, oppT : Double, serverTotalScore : Double)
handleForfeit()
getBotDelayMs(skill : SkillLevel) : Long
```

**ClientController (Control – client; `BOTS`, `getBotForSkill`, `getDifficultyForBot` nằm trong `companion object`, mỗi độ khó đúng 1 bot không tên: "Bot - Dễ" / "Bot - Trung bình" / "Bot - Khó")**
```
BOTS : List<BotPlayer>
```
Phương thức:
```
getBotForSkill(skill : SkillLevel) : BotPlayer
getDifficultyForBot(username : String) : SkillLevel
setPlayerStatus(status : String)
saveGameResult(player : Player, record : GameRecord, authoritativeTotalScore : Double) : Player
sendPveMatchResult(result : String, guesses : Int, timeSeconds : Double, opponentId : String, opponentUsername : String, opponentGuesses : Int, secretWord : String, matchId : String)
syncPendingPveMatches()
handleIncomingMessage(msg : Message)
```

**DAO (truy cập dữ liệu)**

**DAO (DAO – lớp cha của các DAO Room, `data/local/DAO.kt`)**
```
con : RoomDatabase
```
Phương thức:
```
DAO(con : RoomDatabase)
```

**WordleDictionary (DAO – kho từ phía client, `object`)**
```
VALID_GUESSES : List<String>
```
Phương thức:
```
getRandomWord() : String
isValidWord(word : String) : Boolean
checkGuess(guess : String, secret : String) : List<TileStatus>
botPickWord(previousGuesses : List<GuessResult>, allWords : List<String>, skill : SkillLevel) : String
```

**GameRecordDao (DAO – Room)**
```
insertRecord(record : GameRecord)
getRecordsForPlayer(playerId : String) : List<GameRecord>
markRecordSynced(id : String, matchPattern : String)
```

**PlayerDao (DAO – Room)**
```
updatePlayer(player : PlayerEntity)
getPlayerById(id : String) : PlayerEntity
```

**Lớp phụ trợ (không phải entity; vẽ như lớp thường)**

**GuessResult** — `data/dictionary/GuessResult.kt`
```
word : String
tiles : List<TileStatus>
```

**GameResultData** — `ui/game/GameViewModel.kt`
```
winner : String
score : Double
secretWord : String
```

**PlayerEntity** — `data/local/PlayerEntity.kt` (bảng Room `tblPlayer`)
```
id : String
username : String
passwordHash : String
totalScore : Double
pvpScore : Double
pveScore : Double
isScoreSynced : Boolean
```

**Entity (client):** BotPlayer · GameOpponent · GameRecord · Player

#### Package `server`

**Control (điều khiển)**

**ServerController (Control – server)**
```
handlePveMatchResult(connection : ClientConnection, payloadStr : String)
updatePlayerScores(playerId : String, pvpScore : Double, pveScore : Double, totalScore : Double) : Boolean
handleSetPlayerStatus(connection : ClientConnection, payloadStr : String)
setPlayerStatus(playerId : String, status : String) : Boolean
```

**DAO (truy cập dữ liệu)**

**DAO (DAO – lớp cha của các DAO server, `server/db/DAO.kt`)**
```
con : Database
```
Phương thức:
```
DAO()
```

**MatchHistoryRepository (DAO – interface: khai báo các hàm; lớp cài đặt `ExposedMatchHistoryRepository`)**
```
recordMatch(record : ServerMatchRecord) : Boolean
```

**ExposedMatchHistoryRepository (DAO – kế thừa `DAO`, cài đặt `MatchHistoryRepository`)**
Phương thức:
```
ExposedMatchHistoryRepository()
```
*(Các hàm của `MatchHistoryRepository` được cài đặt ở đây, không ghi lại; xem đường kế thừa.)*

**PlayerRepository (DAO – interface: khai báo các hàm; lớp cài đặt `ExposedPlayerRepository`)**
```
recordPveResult(playerId : String, result : String) : ServerPlayerEntity
```

**ExposedPlayerRepository (DAO – kế thừa `DAO`, cài đặt `PlayerRepository`)**
Phương thức:
```
ExposedPlayerRepository()
```
*(Các hàm của `PlayerRepository` được cài đặt ở đây, không ghi lại; xem đường kế thừa.)*

**Entity (server):** ServerMatchRecord · ServerPlayerEntity · PlayerSession

Các enum `SkillLevel`, `TileStatus`, `GameType` chỉ hiện ở kiểu của thuộc tính/tham số, không nối (xem mục A2)

> **Kế thừa (generalization, nét liền, tam giác rỗng ở lớp cha).** Có hai lớp cùng tên `DAO`, mỗi package một lớp; ghi `client::DAO`, `server::DAO` (cách ghi tên lớp kèm package của UML) để phân biệt:
> - Package `client`: `PlayerDao —▷ client::DAO`, `GameRecordDao —▷ client::DAO`.
> - Package `server`: `ExposedPlayerRepository —▷ server::DAO`, `ExposedMatchHistoryRepository —▷ server::DAO`; `ExposedPlayerRepository —▷ PlayerRepository`, `ExposedMatchHistoryRepository —▷ MatchHistoryRepository` (trong code là Kotlin interface; vẽ thành generalization như quy ước giáo trình).
>
> Trên Visual Paradigm, mỗi lớp `DAO` nằm trong package của nó nên trên hình chỉ cần ghi tên `DAO`; mũi tên kế thừa không bao giờ đi qua ranh giới hai package. Lớp `DAO` giữ kết nối `con` giống lớp `DAO` có `con : Connection` của giáo trình: server lấy kết nối do `DatabaseFactory.init()` mở, client nhận `AppDatabase` từ Room. `ServerController` chỉ gọi interface (`PlayerRepository`, `MatchHistoryRepository`), nên đường nối Control – DAO và lifeline trong biểu đồ tuần tự dùng tên interface; lớp `Exposed…` là phần cài đặt thật, có cùng các phương thức.

**Đường nối**

| Nhóm | Các cặp |
|---|---|
| DAO – DAO (kế thừa, client) | `PlayerDao` —▷ `client::DAO` · `GameRecordDao` —▷ `client::DAO` |
| DAO – DAO (kế thừa, server) | `ExposedPlayerRepository` —▷ `server::DAO` · `ExposedMatchHistoryRepository` —▷ `server::DAO` · `ExposedPlayerRepository` —▷ `PlayerRepository` · `ExposedMatchHistoryRepository` —▷ `MatchHistoryRepository` |
| View – View | MenuFragment – PvELobbyFragment · PvELobbyFragment – MainActivity · MainActivity – GameFragment · GameFragment – ResultBottomSheetFragment · GameFragment – ExitBottomSheetFragment · ResultBottomSheetFragment – MainActivity · MainActivity – PvELobbyFragment |
| View – Control | PvELobbyFragment – PvELobbyViewModel · PvELobbyFragment – ClientController (lấy bot theo độ khó) · GameFragment – GameViewModel · ResultBottomSheetFragment – GameViewModel · MainActivity – ClientController |
| Control – DAO | GameViewModel – WordleDictionary · ClientController – GameRecordDao · ClientController – PlayerDao · ServerController – MatchHistoryRepository · ServerController – PlayerRepository |
| Control – Control | PvELobbyViewModel – ClientController · GameViewModel – ClientController · ClientController – ServerController (TCP) |
| DAO – Entity | GameRecordDao – GameRecord · PlayerDao – PlayerEntity · WordleDictionary – GuessResult · MatchHistoryRepository – ServerMatchRecord · PlayerRepository – ServerPlayerEntity |
| Control/View – Entity | GameFragment – BotPlayer · ClientController – BotPlayer · ClientController – Player · GameViewModel – BotPlayer · GameViewModel – GuessResult · GameViewModel – GameRecord · GameViewModel – GameResultData · ServerController – ServerMatchRecord · ServerController – PlayerSession · ResultBottomSheetFragment – GameResultData |
| Entity – Entity | ServerMatchRecord ◇— ServerPlayerEntity (playerId) · PlayerSession ◇— ServerPlayerEntity (player) · ServerMatchRecord ◇— BotPlayer (opponentId) · Player ◇— GameRecord (gameHistory) · GameRecord ◇— GameOpponent (opponent) · BotPlayer —▷ GameOpponent |

> Mũi tên server ↔ client (`PVE_MATCH_RESULT`, `PVE_MATCH_RESULT_ACK`) chạy qua đường `ClientController – ServerController (TCP)`, không vẽ thêm đường nối.

### D3. Biểu đồ tuần tự – Chọn độ khó, chơi với bot và lưu kết quả

**Lifeline:** Player (actor) · MenuFragment · PvELobbyFragment · MainActivity · GameFragment · ResultBottomSheetFragment · PvELobbyViewModel · GameViewModel · ClientController · ServerController · WordleDictionary · GameRecordDao · PlayerDao · PlayerRepository · MatchHistoryRepository · BotPlayer · GuessResult · GameRecord · ServerMatchRecord · PlayerSession

*(Cột "Loại mũi tên (công cụ VP)": xem chú thích ở mục C3.)*

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 1 | Player (actor) → MenuFragment | click Chơi với Bot (cardPve) | Call Message | Người chơi mở màn chơi với bot |
| 2 | MenuFragment → PvELobbyFragment | gọi | Call Message | Mở màn chơi với bot |
| 3 | PvELobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy màn chơi với bot: chọn độ khó, thống kê và lịch sử PvE |
| 4 | Player (actor) → PvELobbyFragment | click Khó (btnDiffHard) | Call Message | Người chơi chọn độ khó Khó |
| 5 | PvELobbyFragment → PvELobbyViewModel | gọi | Call Message | Nhờ PvELobbyViewModel lưu độ khó vừa chọn |
| 6 | PvELobbyViewModel ↺ | setDifficulty() | Self Message | Lưu độ khó vừa chọn |
| 7 | PvELobbyViewModel → PvELobbyFragment | trả về | Reply Message | Trả kết quả của setDifficulty() về PvELobbyFragment |
| 8 | PvELobbyFragment → Player (actor) | hiển thị (mô tả độ khó) | Reply Message | Đánh dấu độ khó vừa chọn và hiện mô tả của nó |
| 9 | Player (actor) → PvELobbyFragment | click BẮT ĐẦU PvE (btnPlay) | Call Message | Người chơi bắt đầu ván với bot |
| 10 | PvELobbyFragment → ClientController | gọi | Call Message | Nhờ ClientController lấy bot đúng độ khó đã chọn (mỗi độ khó có đúng 1 bot) |
| 11 | ClientController ↺ | getBotForSkill() | Self Message | Lấy bot đúng độ khó đã chọn (mỗi độ khó có đúng 1 bot) |
| 12 | ClientController → PvELobbyFragment | trả về (bot có sẵn trong BOTS) | Reply Message | Trả về PvELobbyFragment: bot có sẵn trong BOTS |
| 13 | PvELobbyFragment → MainActivity | gọi (chuyển sang màn chơi) | Call Message | Nhờ MainActivity chuyển sang màn chơi |
| 14 | MainActivity → ClientController | gọi | Call Message | Nhờ ClientController báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 15 | ClientController ↺ | setPlayerStatus() | Self Message | Báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 16 | ClientController → ServerController | gọi (SET_PLAYER_STATUS = busy) | Send Message (TCP) | Báo server trạng thái mới của người chơi: busy |
| 17 | ServerController ↺ | handleSetPlayerStatus() | Self Message | Nhận gói báo trạng thái busy của máy Player |
| 18 | ServerController ↺ | setPlayerStatus() | Self Message | Ghi trạng thái busy cho người chơi |
| 19 | ServerController → PlayerSession | gọi (status = busy) | Call Message | Đổi trạng thái trong phiên online có sẵn sang busy |
| 20 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 21 | MainActivity → GameFragment | gọi | Call Message | Mở màn chơi |
| 22 | GameFragment → BotPlayer | gọi (đối thủ của ván) | Call Message | Đưa dữ liệu sang lớp BotPlayer để đóng gói (đối thủ của ván) |
| 23 | BotPlayer ↺ | BotPlayer() | Self Message | Đóng gói thông tin bot (id, tên "Bot - Khó", độ khó) |
| 24 | BotPlayer → GameFragment | trả về | Reply Message | Trả đối tượng BotPlayer vừa đóng gói về GameFragment |
| 25 | GameFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel bắt đầu ván PvE: chọn từ bí mật, đặt đối thủ là bot |
| 26 | GameViewModel ↺ | initGame() | Self Message | Bắt đầu ván PvE: chọn từ bí mật, đặt đối thủ là bot |
| 27 | GameViewModel → WordleDictionary | gọi | Call Message | Nhờ WordleDictionary chọn ngẫu nhiên một từ bí mật 5 chữ |
| 28 | WordleDictionary ↺ | getRandomWord() | Self Message | Chọn ngẫu nhiên một từ bí mật 5 chữ |
| 29 | WordleDictionary → GameViewModel | trả về | Reply Message | Trả kết quả của getRandomWord() về GameViewModel |
| 30 | GameViewModel ↺ | startTurnTimer() | Self Message | Bật đồng hồ 30 giây cho lượt hiện tại |
| 31 | GameViewModel ↺ | startBotLoop() | Self Message | Bắt đầu vòng lặp lượt đoán của bot (chạy song song với người chơi) |
| 32 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của initGame() về GameFragment |
| 33 | GameFragment → Player (actor) | hiển thị | Reply Message | Hiện màn chơi: đối thủ, đồng hồ 30 giây, hai bảng, bàn phím |

**loop** [chưa ai đoán đúng và còn lượt]:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 34 | Player (actor) → GameFragment | gõ 5 chữ, click ENTER (keyboardView) | Call Message | Người chơi gửi một lượt đoán |
| 35 | GameFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel xử lý phím vừa bấm; ENTER thì gửi từ đang gõ |
| 36 | GameViewModel ↺ | handleKey() | Self Message | Xử lý phím vừa bấm; ENTER thì gửi từ đang gõ |
| 37 | GameViewModel → WordleDictionary | gọi | Call Message | Nhờ WordleDictionary kiểm tra từ có trong từ điển không |
| 38 | WordleDictionary ↺ | isValidWord() | Self Message | Kiểm tra từ có trong từ điển không |
| 39 | WordleDictionary → GameViewModel | trả về | Reply Message | Trả kết quả của isValidWord() về GameViewModel |
| 40 | GameViewModel ↺ | doSubmit() | Self Message | Kiểm tra từ và chấm màu từng ô cho lượt đoán của người chơi |
| 41 | GameViewModel → WordleDictionary | gọi | Call Message | Nhờ WordleDictionary chấm màu từng ô của từ đoán so với từ bí mật |
| 42 | WordleDictionary ↺ | checkGuess() | Self Message | Chấm màu từng ô của từ đoán so với từ bí mật |
| 43 | WordleDictionary → GameViewModel | trả về | Reply Message | Trả kết quả của checkGuess() về GameViewModel |
| 44 | GameViewModel → GuessResult | gọi | Call Message | Đưa dữ liệu sang lớp GuessResult để đóng gói |
| 45 | GuessResult ↺ | GuessResult() | Self Message | Đóng gói từ đoán và màu 5 ô thành một hàng của bảng |
| 46 | GuessResult → GameViewModel | trả về | Reply Message | Trả đối tượng GuessResult vừa đóng gói về GameViewModel |
| 47 | GameViewModel ↺ | startTurnTimer() | Self Message | Bật đồng hồ 30 giây cho lượt hiện tại |
| 48 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của handleKey() về GameFragment |
| 49 | GameFragment → Player (actor) | hiển thị | Reply Message | Hiện hàng vừa đoán với màu từng ô |

**end loop**.

**loop** [lượt của bot: chưa ai thắng và bot còn lượt], chạy **song song** với loop trên (`startBotLoop()` ở bước 31 chạy nó trong một coroutine riêng):

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 50 | GameViewModel ↺ | getBotDelayMs() | Self Message | Tính thời gian chờ của bot theo độ khó (Khó 3–8 giây, Trung bình 8–15 giây, Dễ 15–25 giây) rồi chờ |
| 51 | GameViewModel → WordleDictionary | gọi | Call Message | Nhờ WordleDictionary chọn từ cho bot |
| 52 | WordleDictionary ↺ | botPickWord() | Self Message | Chọn từ cho bot dựa trên các lượt bot đã đoán và độ khó |
| 53 | WordleDictionary → GameViewModel | trả về | Reply Message | Trả từ bot chọn về GameViewModel |
| 54 | GameViewModel → WordleDictionary | gọi | Call Message | Nhờ WordleDictionary chấm màu từ của bot |
| 55 | WordleDictionary ↺ | checkGuess() | Self Message | Chấm màu từng ô của từ bot đoán so với từ bí mật |
| 56 | WordleDictionary → GameViewModel | trả về | Reply Message | Trả kết quả của checkGuess() về GameViewModel |
| 57 | GameViewModel → GuessResult | gọi | Call Message | Đưa dữ liệu sang lớp GuessResult để đóng gói |
| 58 | GuessResult ↺ | GuessResult() | Self Message | Đóng gói từ của bot và màu 5 ô thành một hàng của bảng bot |
| 59 | GuessResult → GameViewModel | trả về | Reply Message | Trả đối tượng GuessResult vừa đóng gói về GameViewModel |
| 60 | GameViewModel → GameFragment | trả về | Reply Message | Báo GameFragment vẽ thêm hàng mới trên bảng bot |
| 61 | GameFragment → Player (actor) | hiển thị (bảng bot thêm một hàng) | Send Message | Người chơi thấy bảng của bot thêm một hàng màu (bot tự đoán, người chơi không thao tác) |
| 62 | GameViewModel ↺ | checkResolution() (khi bot đoán đúng hoặc hết 6 lượt) | Self Message | Bot đã xong: kiểm tra ván đã kết thúc chưa |

**end loop**. Khi có người đoán đúng hoặc cả hai hết lượt:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 63 | GameViewModel ↺ | checkResolution() | Self Message | Kiểm tra ván đã kết thúc chưa (có bên đoán đúng hoặc cả hai hết lượt) |
| 64 | GameViewModel ↺ | determineWinner() | Self Message | So số lượt rồi thời gian để chọn bên thắng (hoặc hòa) |
| 65 | GameViewModel ↺ | saveResultAndFinalize() | Self Message | Chốt kết quả ván ở tầng màn chơi: tính điểm ván (thắng 1, hòa 0,5, thua 0), đóng gói GameRecord, nhờ ClientController lưu, tạo dữ liệu cho bảng kết quả |
| 66 | GameViewModel → GameRecord | gọi | Call Message | Đưa dữ liệu sang lớp GameRecord để đóng gói |
| 67 | GameRecord ↺ | GameRecord() (syncStatus = PENDING) | Self Message | Đóng gói ván vừa xong thành một bản ghi lịch sử (syncStatus = PENDING) |
| 68 | GameRecord → GameViewModel | trả về | Reply Message | Trả đối tượng GameRecord vừa đóng gói về GameViewModel |
| 69 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController lưu ván vừa xong vào máy và cập nhật điểm của người chơi |
| 70 | ClientController ↺ | saveGameResult() | Self Message | Ghi GameRecord vào tblGameRecord, tính điểm mới, ghi lại tblPlayer, trả Player đã cập nhật (chỉ lo phần lưu trữ trên máy) |
| 71 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao ghi ván vừa xong vào bảng tblGameRecord |
| 72 | GameRecordDao ↺ | insertRecord() | Self Message | Ghi ván vừa xong vào bảng tblGameRecord |
| 73 | GameRecordDao ↺ | getRecordsForPlayer() | Self Message | Đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 74 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của insertRecord(), getRecordsForPlayer() về ClientController |
| 75 | ClientController → PlayerDao | gọi | Call Message | Nhờ PlayerDao đọc dòng người chơi theo id trong tblPlayer |
| 76 | PlayerDao ↺ | getPlayerById() | Self Message | Đọc dòng người chơi theo id trong tblPlayer |
| 77 | PlayerDao ↺ | updatePlayer() | Self Message | Ghi lại điểm mới của người chơi vào tblPlayer |
| 78 | PlayerDao → ClientController | trả về | Reply Message | Trả kết quả của getPlayerById(), updatePlayer() về ClientController |
| 79 | ClientController → GameViewModel | trả về | Reply Message | Trả kết quả của saveGameResult() về GameViewModel |
| 80 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi kết quả ván PvE lên server để ghi lịch sử và cộng điểm |
| 81 | ClientController ↺ | sendPveMatchResult() | Self Message | Gửi kết quả ván PvE lên server để ghi lịch sử và cộng điểm |
| 82 | ClientController → ServerController | gọi (PVE_MATCH_RESULT) | Send Message (TCP) | Gửi kết quả ván PvE lên server |
| 83 | ServerController ↺ | handlePveMatchResult() | Self Message | Xử lý kết quả ván PvE gửi lên |
| 84 | ServerController → ServerMatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp ServerMatchRecord để đóng gói |
| 85 | ServerMatchRecord ↺ | ServerMatchRecord() | Self Message | Đóng gói kết quả trận thành bản ghi lịch sử |
| 86 | ServerMatchRecord → ServerController | trả về | Reply Message | Trả đối tượng ServerMatchRecord vừa đóng gói về ServerController |
| 87 | ServerController → MatchHistoryRepository | gọi | Call Message | Nhờ MatchHistoryRepository ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 88 | MatchHistoryRepository ↺ | recordMatch() | Self Message | Ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 89 | MatchHistoryRepository → ServerController | trả về | Reply Message | Trả kết quả của recordMatch() về ServerController |
| 90 | ServerController → PlayerRepository | gọi | Call Message | Nhờ PlayerRepository cộng điểm PvE cho người chơi theo kết quả ván |
| 91 | PlayerRepository ↺ | recordPveResult() | Self Message | Cộng điểm PvE cho người chơi theo kết quả ván |
| 92 | PlayerRepository → ServerController | trả về | Reply Message | Trả kết quả của recordPveResult() về ServerController |
| 93 | ServerController ↺ | updatePlayerScores() | Self Message | Cập nhật điểm mới vào phiên online của người chơi |
| 94 | ServerController → PlayerSession | gọi | Call Message | Ghi điểm mới vào phiên online có sẵn trong bộ nhớ (`pvpScore`, `pveScore`, `totalScore`) |
| 95 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 96 | ServerController → ClientController | trả về (PVE_MATCH_RESULT_ACK) | Reply Message (TCP) | Server xác nhận đã ghi ván PvE (kèm điểm mới) |
| 97 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 98 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao đánh dấu ván PvE đã được server ghi (SYNCED) |
| 99 | GameRecordDao ↺ | markRecordSynced() | Self Message | Đánh dấu ván PvE đã được server ghi (SYNCED) |
| 100 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của markRecordSynced() về ClientController |
| 101 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của saveResultAndFinalize() về GameFragment |
| 102 | GameFragment ↺ | showResultSheet() | Self Message | Mở bảng kết quả của ván |
| 103 | GameFragment → ResultBottomSheetFragment | gọi | Call Message | Mở bảng kết quả |
| 104 | ResultBottomSheetFragment → Player (actor) | hiển thị | Reply Message | Hiện bảng kết quả: thắng / hòa / thua, từ bí mật, điểm, số lượt, thời gian |
| 105 | Player (actor) → ResultBottomSheetFragment | click VỀ MENU (btnBackMenu) | Call Message | Người chơi rời bảng kết quả, quay lại màn trước |
| 106 | ResultBottomSheetFragment → MainActivity | gọi (quay lại màn trước khi vào ván) | Call Message | Nhờ MainActivity quay lại màn trước khi vào ván |
| 107 | MainActivity → ClientController | gọi | Call Message | Nhờ ClientController báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 108 | ClientController ↺ | setPlayerStatus() | Self Message | Báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 109 | ClientController → ServerController | gọi (SET_PLAYER_STATUS = idle) | Send Message (TCP) | Báo server trạng thái mới của người chơi: idle |
| 110 | ServerController ↺ | handleSetPlayerStatus() | Self Message | Nhận gói báo trạng thái idle của máy Player |
| 111 | ServerController ↺ | setPlayerStatus() | Self Message | Ghi trạng thái idle cho người chơi |
| 112 | ServerController → PlayerSession | gọi (status = idle) | Call Message | Đổi trạng thái trong phiên online có sẵn sang idle |
| 113 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 114 | MainActivity → PvELobbyFragment | gọi | Call Message | Mở màn chơi với bot |
| 115 | PvELobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy màn chơi với bot: chọn độ khó, thống kê và lịch sử PvE |

*Ghi chú (đúng như code chạy):*
- *Bước 3: khi mở, PvELobbyFragment tải thống kê và lịch sử PvE (vẽ ở E3 (c)).*
- *Bước 14: mỗi lần chuyển màn, MainActivity báo trạng thái cho server (màn chơi → busy, các màn khác → idle); chỉ gửi khi trạng thái đổi.*
- *Bước 26: `initGame()` còn chạy nền `getSessionPlayer()` (đọc Room).*
- *Bước 114: khi màn PvE hiện lại, `PvELobbyFragment.onResume()` gọi lại `loadPlayer()` (luồng như E3 (c)).*
- *Bước 69–101: việc lưu và gửi chạy nền (coroutine); bảng kết quả hiện ngay khi có `gameResult`, không chờ server trả lời.*
- *Bước 97: sau khi đánh dấu `SYNCED`, ClientController gửi thêm `HISTORY_REQUEST` để làm mới lịch sử (luồng như E3 (c)).*
- *Mất kết nối (ngoại lệ 7a của S3): `sendPveMatchResult()` không gửi, ván giữ `PENDING`; lần kết nối sau `syncPendingPveMatches()` gửi lại, phần server giống các bước trên.*
- *Hai loop (lượt của người chơi và lượt của bot) chạy cùng lúc. Trên Visual Paradigm đặt cả hai trong một khung **par** (Combined Fragment, operator `par`), mỗi loop là một operand, ngăn bằng đường nét đứt.*

*Các việc chạy nền của server **không vẽ thành mũi tên** (đúng như code):*
- *Trong `handleSetPlayerStatus()` (busy và idle): `cleanUpAllInvitesForPlayer()` (khi busy, hủy lời mời đang chờ của người chơi), `markPlayerLeftFinishedMatches()` (khi idle) và `broadcastOnlinePlayersUpdate()` (gửi `ONLINE_PLAYERS_UPDATE` cho mọi máy đang online để người khác thấy người chơi đang bận chơi với bot). Không vẽ vì gói đi tới người chơi khác.*

---

## E. UC-06 – TRA CỨU BẢNG XẾP HẠNG & LỊCH SỬ

### E0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)

Đầu vào: kịch bản S4 và biểu đồ lớp thực thể chung (mục A).

**Bước 1 – Thiết kế giao diện.**

| Bước trong kịch bản S4 | Giao diện | Lớp |
|---|---|---|
| 1, 3 | Màn hình chính: nút BXH, thẻ Người vs Người | `MenuFragment` |
| 2 | Bảng xếp hạng | `LeaderboardFragment` |
| 2 | Một dòng của bảng xếp hạng | `LeaderboardAdapter` |
| 4 | Phần thống kê và lịch sử đối kháng ở sảnh PvP | `PvPLobbyFragment` |
| 5 | Màn hình chính: thẻ Chơi với Bot | `MenuFragment` |
| 6 | Phần thống kê và lịch sử PvE ở màn chọn bot | `PvELobbyFragment` |

Không vẽ: các màn chơi và hộp thoại (UC-03, UC-04), `LoginFragment`.

**Bước 2 – Lớp giao diện.** Bảng xếp hạng kiểu `Table`, số người chơi kiểu `Label`, nút Quay lại kiểu `submit`. Danh sách đang hiện được giữ ở lớp điều khiển (`entries`, `pvpHistory`, `pveHistory`).

**Bước 3 – DAO và lớp điều khiển.**
- Lớp điều khiển: `LeaderboardViewModel`, `PvPLobbyViewModel`, `PvELobbyViewModel`, `ClientController` (gửi yêu cầu, nhận gói tin, bảng tạm trên máy) ở client; `ServerController` ở server.
- Hàm `ServerController.getLeaderboard` tương ứng lớp `TKHoclucDAO` của giáo trình: tính thống kê từ dữ liệu. Giáo trình tính bằng câu SQL; ở đây code tính trong Kotlin từ 2 DAO, nên đặt ở lớp Control.
- DAO:
  - Lấy mọi người chơi → `PlayerRepository.getAllPlayers`.
  - Lấy toàn bộ lịch sử để tính thống kê → `MatchHistoryRepository.getAllCompetitiveRecords`.
  - Lấy lịch sử của một người trên server → `MatchHistoryRepository.getHistoryForPlayer`.
  - Lấy người chơi và lịch sử trên máy (dùng cho lịch sử PvE) → `PlayerDao.getPlayerById`, `GameRecordDao.getRecordsForPlayer`.
  - Tính bảng tạm từ dữ liệu trên máy → `ClientController.getLocalLeaderboard`, đọc `PlayerDao.getAllPlayers` và `GameRecordDao.getRecordsForPlayer`.
- Chỉ ghi các phương thức của `ClientController` / `ServerController` mà UC-06 dùng (UC-06 chỉ đọc dữ liệu, không đụng tới người online hay trận đấu).

**Bước 4 – Lớp thực thể liên quan.** `ServerPlayerEntity`, `ServerMatchRecord` (dữ liệu nguồn), `LeaderboardEntryDto`, `LeaderboardEntry` (lớp thống kê, giống `TKLoaihocluc` của giáo trình), `Player` (để đánh dấu dòng của mình), `GameRecord` (một dòng lịch sử).

**Thiết kế động.**
- UC-06 gồm **2 chức năng khác nhau**, mỗi chức năng một biểu đồ: (a) xem bảng xếp hạng; xem lịch sử đấu, chia theo 2 màn: (b) xem lịch sử đấu PvP ở sảnh đối kháng, (c) xem lịch sử đấu PvE ở màn chơi với bot.
- Khối opt: bảng tạm tính từ Room, hiện trước trong lúc chờ server (ngoại lệ 2a).
- Lược bỏ: việc ghép các trận đã chơi trên máy nhưng chưa có trên server (ngoại lệ 4b) – `PvPLobbyViewModel` tự ghép lịch sử server với lịch sử trên máy ngay khi được tạo (khối `init`), không phải một bước người chơi thấy.

### E1. Giao diện

| Màn | Nội dung |
|---|---|
| **MenuFragment** (View) | Nút **BXH** (btnLeaderboard), thẻ **NGƯỜI VS NGƯỜI** (cardPvp), thẻ **CHƠI VỚI BOT** (cardPve) |
| **LeaderboardFragment** (View) – `fragment_leaderboard.xml` | Tiêu đề "BẢNG XẾP HẠNG", "x người chơi". Ghi chú "Xếp theo: 1. Tổng điểm ↓ 2. TB điểm đối thủ ↓ 3. TB lượt thắng ↑ 4. TB giây thắng ↑". Bảng: # · Người chơi (x ván · y thắng) · Điểm · TB đ.thủ · TB lượt · TB giây. Nút Quay lại |
| **LeaderboardAdapter** (View) – `item_leaderboard_entry.xml` | Mỗi dòng của bảng xếp hạng: hạng (3 hạng đầu có huy chương), chữ cái đầu tên, tên (thêm "(bạn)" nếu là mình), "x ván · y thắng", Điểm, TB đ.thủ, TB lượt, TB giây |
| **PvPLobbyFragment** (View) – phần lịch sử | Ô thống kê: Ván PvP · Thắng · Điểm PvP. "LỊCH SỬ ĐỐI KHÁNG (n ván)": mỗi dòng gồm nhãn THẮNG / HÒA / THUA · "vs {đối thủ}" · "+x.xđ". Chưa có trận: tiêu đề "CHƯA CÓ LỊCH SỬ ĐỐI KHÁNG", dòng "Hãy thách đấu ai đó!" |
| **PvELobbyFragment** (View) – phần lịch sử | Ô thống kê: Ván PvE · Thắng · Tốt nhất (thời gian thắng nhanh nhất). "LỊCH SỬ PvE (n ván)": mỗi dòng gồm nhãn THẮNG / HÒA / THUA · "Bot - {độ khó} · n lượt" · thời gian "m:ss" · "+x.xđ". Chưa có ván: tiêu đề "CHƯA CÓ LỊCH SỬ PvE", dòng "Hãy thử đấu với Bot!" |

### E2. Biểu đồ lớp thiết kế

#### Package `client` (ứng dụng Android)

**View (giao diện)**

**MenuFragment (View)**
```
btnLeaderboard : link
cardPvp : link
cardPve : link
```

**LeaderboardFragment (View)**
```
btnBack : submit
tvTotalPlayers : Label
rvLeaderboard : Table
```

**LeaderboardAdapter (View – mỗi dòng là `item_leaderboard_entry.xml`)**
```
tvRank : Label
tvUsername : Label
tvUserSub : Label
tvScore : Label
tvAvgOpp : Label
tvAvgGuesses : Label
tvAvgTime : Label
```
Phương thức:
```
submitList(newList : List<LeaderboardEntry>)
```

**PvPLobbyFragment (View)**
```
tvStatGames : Label
tvStatWins : Label
tvStatScore : Label
tvHistoryHeader : Label
layoutHistoryList : Table
```
Phương thức:
```
renderHistoryList(history : List<GameRecord>)
```

**PvELobbyFragment (View)**
```
tvStatGames : Label
tvStatWins : Label
tvStatBestTime : Label
tvHistoryHeader : Label
layoutHistoryList : Table
```
Phương thức:
```
renderHistoryList(history : List<GameRecord>)
```

**Control (điều khiển)**

**LeaderboardViewModel (Control)**
```
entries : StateFlow<List<LeaderboardEntry>>
```
Phương thức:
```
loadLeaderboard()
```

**PvPLobbyViewModel (Control)**
```
pvpHistory : StateFlow<List<GameRecord>>
```
Phương thức:
```
loadData()
```

**PvELobbyViewModel (Control)**
```
pveHistory : StateFlow<List<GameRecord>>
```
Phương thức:
```
loadPlayer()
combineAndDeduplicatePvE(serverRecs : List<GameRecord>, localRecs : List<GameRecord>) : List<GameRecord>
```

**ClientController (Control – client)**
```
getSessionPlayer() : Player
connectSession(player : Player)
fetchLeaderboard()
fetchHistory()
handleIncomingMessage(msg : Message)
getLocalLeaderboard(currentUserId : String) : List<LeaderboardEntry>
```

**DAO (truy cập dữ liệu)**

**DAO (DAO – lớp cha của các DAO Room, `data/local/DAO.kt`)**
```
con : RoomDatabase
```
Phương thức:
```
DAO(con : RoomDatabase)
```

**PlayerDao (DAO – Room)**
```
getAllPlayers() : List<PlayerEntity>
getPlayerById(id : String) : PlayerEntity
```

**GameRecordDao (DAO – Room)**
```
getRecordsForPlayer(playerId : String) : List<GameRecord>
insertRecords(records : List<GameRecord>)
markRecordSynced(id : String, matchPattern : String)
```

**Entity (client):** LeaderboardEntry · Player · GameRecord

#### Package `server`

**Control (điều khiển)**

**ServerController (Control – server)**
```
handleLeaderboardRequest(connection : ClientConnection)
handleHistoryRequest(connection : ClientConnection)
getLeaderboard(currentUserId : String) : List<LeaderboardEntryDto>
```

**DAO (truy cập dữ liệu)**

**DAO (DAO – lớp cha của các DAO server, `server/db/DAO.kt`)**
```
con : Database
```
Phương thức:
```
DAO()
```

**PlayerRepository (DAO – interface: khai báo các hàm; lớp cài đặt `ExposedPlayerRepository`)**
```
getAllPlayers() : List<ServerPlayerEntity>
```

**ExposedPlayerRepository (DAO – kế thừa `DAO`, cài đặt `PlayerRepository`)**
Phương thức:
```
ExposedPlayerRepository()
```
*(Các hàm của `PlayerRepository` được cài đặt ở đây, không ghi lại; xem đường kế thừa.)*

**MatchHistoryRepository (DAO – interface: khai báo các hàm; lớp cài đặt `ExposedMatchHistoryRepository`)**
```
getHistoryForPlayer(playerId : String, username : String) : List<ServerMatchRecord>
getAllCompetitiveRecords() : List<ServerMatchRecord>
```

**ExposedMatchHistoryRepository (DAO – kế thừa `DAO`, cài đặt `MatchHistoryRepository`)**
Phương thức:
```
ExposedMatchHistoryRepository()
```
*(Các hàm của `MatchHistoryRepository` được cài đặt ở đây, không ghi lại; xem đường kế thừa.)*

**Entity (server):** ServerPlayerEntity · ServerMatchRecord · LeaderboardEntryDto

> **Kế thừa (generalization, nét liền, tam giác rỗng ở lớp cha).** Có hai lớp cùng tên `DAO`, mỗi package một lớp; ghi `client::DAO`, `server::DAO` (cách ghi tên lớp kèm package của UML) để phân biệt:
> - Package `client`: `PlayerDao —▷ client::DAO`, `GameRecordDao —▷ client::DAO`.
> - Package `server`: `ExposedPlayerRepository —▷ server::DAO`, `ExposedMatchHistoryRepository —▷ server::DAO`; `ExposedPlayerRepository —▷ PlayerRepository`, `ExposedMatchHistoryRepository —▷ MatchHistoryRepository` (trong code là Kotlin interface; vẽ thành generalization như quy ước giáo trình).
>
> Trên Visual Paradigm, mỗi lớp `DAO` nằm trong package của nó nên trên hình chỉ cần ghi tên `DAO`; mũi tên kế thừa không bao giờ đi qua ranh giới hai package. Lớp `DAO` giữ kết nối `con` giống lớp `DAO` có `con : Connection` của giáo trình: server lấy kết nối do `DatabaseFactory.init()` mở, client nhận `AppDatabase` từ Room. `ServerController` chỉ gọi interface (`PlayerRepository`, `MatchHistoryRepository`), nên đường nối Control – DAO và lifeline trong biểu đồ tuần tự dùng tên interface; lớp `Exposed…` là phần cài đặt thật, có cùng các phương thức.

**Đường nối**

| Nhóm | Các cặp |
|---|---|
| DAO – DAO (kế thừa, client) | `PlayerDao` —▷ `client::DAO` · `GameRecordDao` —▷ `client::DAO` |
| DAO – DAO (kế thừa, server) | `ExposedPlayerRepository` —▷ `server::DAO` · `ExposedMatchHistoryRepository` —▷ `server::DAO` · `ExposedPlayerRepository` —▷ `PlayerRepository` · `ExposedMatchHistoryRepository` —▷ `MatchHistoryRepository` |
| View – View | MenuFragment – LeaderboardFragment · LeaderboardFragment – LeaderboardAdapter · MenuFragment – PvPLobbyFragment · MenuFragment – PvELobbyFragment |
| View – Control | LeaderboardFragment – LeaderboardViewModel · PvPLobbyFragment – PvPLobbyViewModel · PvELobbyFragment – PvELobbyViewModel |
| Control – Control / DAO | LeaderboardViewModel – ClientController · PvPLobbyViewModel – ClientController · PvELobbyViewModel – ClientController · ClientController – ServerController (TCP) · ClientController – PlayerDao · ClientController – GameRecordDao · ServerController – PlayerRepository · ServerController – MatchHistoryRepository |
| Control/DAO – Entity | PlayerRepository – ServerPlayerEntity · MatchHistoryRepository – ServerMatchRecord · ServerController – LeaderboardEntryDto · ClientController – LeaderboardEntry · ClientController – GameRecord · ClientController – Player · PlayerDao – PlayerEntity · GameRecordDao – GameRecord · LeaderboardViewModel – Player · PvPLobbyViewModel – Player · PvELobbyViewModel – Player · PvELobbyViewModel – GameRecord |
| Entity – Entity | ServerMatchRecord ◇— ServerPlayerEntity (playerId) · LeaderboardEntryDto ◇— ServerPlayerEntity (id) · LeaderboardEntry ◇— Player (id) · Player ◇— GameRecord (gameHistory) |

### E3. Tuần tự (a) – Xem bảng xếp hạng

**Lifeline:** Player (actor) · MenuFragment · LeaderboardFragment · LeaderboardAdapter · LeaderboardViewModel · ClientController · ServerController · GameRecordDao · PlayerDao · PlayerRepository · MatchHistoryRepository · Player · ServerPlayerEntity · ServerMatchRecord · LeaderboardEntryDto · LeaderboardEntry

*(Cột "Loại mũi tên (công cụ VP)": xem chú thích ở mục C3.)*

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 1 | Player (actor) → MenuFragment | click BXH (btnLeaderboard) | Call Message | Người chơi mở bảng xếp hạng |
| 2 | MenuFragment → LeaderboardFragment | gọi | Call Message | Mở màn bảng xếp hạng |
| 3 | LeaderboardFragment → LeaderboardViewModel | gọi | Call Message | Nhờ LeaderboardViewModel tải bảng xếp hạng: bảng tạm trên máy trước, bảng server sau |
| 4 | LeaderboardViewModel ↺ | loadLeaderboard() | Self Message | Tải bảng xếp hạng: bảng tạm trên máy trước, bảng server sau |
| 5 | LeaderboardViewModel → ClientController | gọi | Call Message | Nhờ ClientController lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 6 | ClientController ↺ | getSessionPlayer() | Self Message | Lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 7 | ClientController → PlayerDao | gọi | Call Message | Nhờ PlayerDao đọc dòng người chơi theo id trong tblPlayer |
| 8 | PlayerDao ↺ | getPlayerById() | Self Message | Đọc dòng người chơi theo id trong tblPlayer |
| 9 | PlayerDao → ClientController | trả về | Reply Message | Trả kết quả của getPlayerById() về ClientController |
| 10 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 11 | GameRecordDao ↺ | getRecordsForPlayer() | Self Message | Đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 12 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của getRecordsForPlayer() về ClientController |
| 13 | ClientController → Player | gọi | Call Message | Đưa dữ liệu sang lớp Player để đóng gói |
| 14 | Player ↺ | Player() | Self Message | Đóng gói thông tin người chơi và lịch sử ván thành đối tượng Player |
| 15 | Player → ClientController | trả về | Reply Message | Trả đối tượng Player vừa đóng gói về ClientController |
| 16 | ClientController → LeaderboardViewModel | trả về | Reply Message | Trả kết quả của getSessionPlayer() về LeaderboardViewModel |
| 17 | LeaderboardViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi yêu cầu lấy bảng xếp hạng từ server |
| 18 | ClientController ↺ | fetchLeaderboard() | Self Message | Gửi yêu cầu lấy bảng xếp hạng từ server |
| 19 | ClientController → ServerController | gọi (LEADERBOARD_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu bảng xếp hạng |

**opt** [chưa có dữ liệu server – luôn đúng ở lần mở màn đầu tiên]: hiện bảng tạm tính trên máy

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 20 | LeaderboardViewModel → ClientController | gọi | Call Message | Nhờ ClientController tính bảng xếp hạng tạm từ dữ liệu trên máy |
| 21 | ClientController ↺ | getLocalLeaderboard() | Self Message | Tính bảng xếp hạng tạm từ dữ liệu trên máy |
| 22 | ClientController → PlayerDao | gọi | Call Message | Nhờ PlayerDao đọc mọi người chơi trong tblPlayer trên máy |
| 23 | PlayerDao ↺ | getAllPlayers() | Self Message | Đọc mọi người chơi trong tblPlayer trên máy |
| 24 | PlayerDao → ClientController | trả về | Reply Message | Trả kết quả của getAllPlayers() về ClientController |
| 25 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 26 | GameRecordDao ↺ | getRecordsForPlayer() (từng người) | Self Message | Đọc mọi ván của người chơi trong bảng tblGameRecord trên máy (từng người) |
| 27 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của getRecordsForPlayer() về ClientController |
| 28 | ClientController → LeaderboardEntry | gọi | Call Message | Đưa dữ liệu sang lớp LeaderboardEntry để đóng gói |
| 29 | LeaderboardEntry ↺ | LeaderboardEntry() | Self Message | Đóng gói mỗi dòng xếp hạng thành đối tượng trên máy |
| 30 | LeaderboardEntry → ClientController | trả về | Reply Message | Trả đối tượng LeaderboardEntry vừa đóng gói về ClientController |
| 31 | ClientController → LeaderboardViewModel | trả về | Reply Message | Trả kết quả của getLocalLeaderboard() về LeaderboardViewModel |
| 32 | LeaderboardViewModel → LeaderboardFragment | trả về | Reply Message | Trả kết quả của loadLeaderboard() về LeaderboardFragment |
| 33 | LeaderboardFragment → LeaderboardAdapter | gọi | Call Message | Mở bảng các dòng xếp hạng |
| 34 | LeaderboardAdapter ↺ | submitList() | Self Message | Đưa danh sách dòng xếp hạng vào bảng để vẽ |
| 35 | LeaderboardFragment → Player (actor) | hiển thị (bảng tạm) | Reply Message | Hiện tạm bảng xếp hạng tính trên máy trong lúc chờ server |

**end opt**. Server xử lý yêu cầu ở bước 19:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 36 | ServerController ↺ | handleLeaderboardRequest() | Self Message | Xử lý yêu cầu bảng xếp hạng |
| 37 | ServerController ↺ | getLeaderboard() | Self Message | Tính bảng xếp hạng từ danh sách người chơi và lịch sử đấu |
| 38 | ServerController → PlayerRepository | gọi | Call Message | Nhờ PlayerRepository đọc mọi người chơi trong tblPlayer của server |
| 39 | PlayerRepository ↺ | getAllPlayers() | Self Message | Đọc mọi người chơi trong tblPlayer của server |
| 40 | PlayerRepository → ServerPlayerEntity | gọi | Call Message | Đưa dữ liệu sang lớp ServerPlayerEntity để đóng gói |
| 41 | ServerPlayerEntity ↺ | ServerPlayerEntity() | Self Message | Đóng gói mỗi dòng tblPlayer thành đối tượng người chơi |
| 42 | ServerPlayerEntity → PlayerRepository | trả về | Reply Message | Trả đối tượng ServerPlayerEntity vừa đóng gói về PlayerRepository |
| 43 | PlayerRepository → ServerController | trả về | Reply Message | Trả kết quả của getAllPlayers() về ServerController |
| 44 | ServerController → MatchHistoryRepository | gọi | Call Message | Nhờ MatchHistoryRepository đọc toàn bộ lịch sử trong tblMatchHistory để tính thống kê |
| 45 | MatchHistoryRepository ↺ | getAllCompetitiveRecords() | Self Message | Đọc toàn bộ lịch sử trong tblMatchHistory để tính thống kê |
| 46 | MatchHistoryRepository → ServerMatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp ServerMatchRecord để đóng gói |
| 47 | ServerMatchRecord ↺ | ServerMatchRecord() | Self Message | Đóng gói mỗi dòng tblMatchHistory thành đối tượng ServerMatchRecord |
| 48 | ServerMatchRecord → MatchHistoryRepository | trả về | Reply Message | Trả đối tượng ServerMatchRecord vừa đóng gói về MatchHistoryRepository |
| 49 | MatchHistoryRepository → ServerController | trả về | Reply Message | Trả kết quả của getAllCompetitiveRecords() về ServerController |
| 50 | ServerController → LeaderboardEntryDto | gọi | Call Message | Đưa dữ liệu sang lớp LeaderboardEntryDto để đóng gói |
| 51 | LeaderboardEntryDto ↺ | LeaderboardEntryDto() | Self Message | Đóng gói thống kê của từng người thành một dòng bảng xếp hạng |
| 52 | LeaderboardEntryDto → ServerController | trả về | Reply Message | Trả đối tượng LeaderboardEntryDto vừa đóng gói về ServerController |
| 53 | ServerController → ClientController | trả về (LEADERBOARD_RESPONSE) | Reply Message (TCP) | Server gửi về bảng xếp hạng |
| 54 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 55 | ClientController → LeaderboardEntry | gọi | Call Message | Đưa dữ liệu sang lớp LeaderboardEntry để đóng gói |
| 56 | LeaderboardEntry ↺ | LeaderboardEntry() | Self Message | Đóng gói mỗi dòng xếp hạng thành đối tượng trên máy |
| 57 | LeaderboardEntry → ClientController | trả về | Reply Message | Trả đối tượng LeaderboardEntry vừa đóng gói về ClientController |
| 58 | ClientController → LeaderboardViewModel | trả về | Reply Message | Chuyển dữ liệu của gói LEADERBOARD_RESPONSE về LeaderboardViewModel |
| 59 | LeaderboardViewModel → ClientController | gọi (để đánh dấu dòng của mình) | Call Message | Nhờ ClientController lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy (để đánh dấu dòng của mình) |
| 60 | ClientController ↺ | getSessionPlayer() | Self Message | Lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 61 | ClientController → LeaderboardViewModel | trả về | Reply Message | Trả kết quả của getSessionPlayer() về LeaderboardViewModel |
| 62 | LeaderboardViewModel → LeaderboardFragment | trả về | Reply Message | Trả kết quả của loadLeaderboard() về LeaderboardFragment |
| 63 | LeaderboardFragment → LeaderboardAdapter | gọi | Call Message | Mở bảng các dòng xếp hạng |
| 64 | LeaderboardAdapter ↺ | submitList() | Self Message | Đưa danh sách dòng xếp hạng vào bảng để vẽ |
| 65 | LeaderboardFragment → Player (actor) | hiển thị (bảng của server, thay bảng tạm) | Reply Message | Thay bảng tạm bằng bảng xếp hạng của server |

*Ghi chú (đúng như code chạy):*
- *Bước 60: `getSessionPlayer()` đọc Room giống bước 6–15; vẽ gọn một mũi tên.*
- *Mất kết nối (ngoại lệ 2a của S4): server không trả lời, màn giữ bảng tạm của khối opt.*

### E3. Tuần tự (b) – Xem lịch sử đấu PvP

**Lifeline:** Player (actor) · MenuFragment · PvPLobbyFragment · PvPLobbyViewModel · ClientController · ServerController · GameRecordDao · PlayerDao · MatchHistoryRepository · ServerMatchRecord · GameRecord · Player

*(Cột "Loại mũi tên (công cụ VP)": xem chú thích ở mục C3.)*

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 1 | Player (actor) → MenuFragment | click Người vs Người (cardPvp) | Call Message | Người chơi mở sảnh đối kháng |
| 2 | MenuFragment → PvPLobbyFragment | gọi | Call Message | Mở sảnh đối kháng |
| 3 | PvPLobbyFragment → PvPLobbyViewModel | gọi | Call Message | Nhờ PvPLobbyViewModel tải dữ liệu của sảnh: người chơi, danh sách online, lịch sử |
| 4 | PvPLobbyViewModel ↺ | loadData() | Self Message | Tải dữ liệu của sảnh: người chơi, danh sách online, lịch sử |
| 5 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 6 | ClientController ↺ | getSessionPlayer() | Self Message | Lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 7 | ClientController → PlayerDao | gọi | Call Message | Nhờ PlayerDao đọc dòng người chơi theo id trong tblPlayer |
| 8 | PlayerDao ↺ | getPlayerById() | Self Message | Đọc dòng người chơi theo id trong tblPlayer |
| 9 | PlayerDao → ClientController | trả về | Reply Message | Trả kết quả của getPlayerById() về ClientController |
| 10 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 11 | GameRecordDao ↺ | getRecordsForPlayer() | Self Message | Đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 12 | GameRecordDao → GameRecord | gọi | Call Message | Đưa dữ liệu sang lớp GameRecord để đóng gói |
| 13 | GameRecord ↺ | GameRecord() | Self Message | Đóng gói mỗi dòng tblGameRecord thành đối tượng GameRecord |
| 14 | GameRecord → GameRecordDao | trả về | Reply Message | Trả đối tượng GameRecord vừa đóng gói về GameRecordDao |
| 15 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của getRecordsForPlayer() về ClientController |
| 16 | ClientController → Player | gọi | Call Message | Đưa dữ liệu sang lớp Player để đóng gói |
| 17 | Player ↺ | Player() | Self Message | Đóng gói thông tin người chơi và lịch sử ván thành đối tượng Player |
| 18 | Player → ClientController | trả về | Reply Message | Trả đối tượng Player vừa đóng gói về ClientController |
| 19 | ClientController → PvPLobbyViewModel | trả về (lịch sử trên máy) | Reply Message | Trả về PvPLobbyViewModel: lịch sử trên máy |
| 20 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tài khoản đã lưu), rồi làm mới danh sách người chơi, lịch sử và gửi các ván PvE chưa đồng bộ |
| 21 | ClientController ↺ | connectSession() | Self Message | Bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tài khoản đã lưu), rồi làm mới danh sách người chơi, lịch sử và gửi các ván PvE chưa đồng bộ |
| 22 | ClientController ↺ | fetchHistory() | Self Message | Gửi yêu cầu lấy lịch sử đấu của mình trên server |
| 23 | ClientController → ServerController | gọi (HISTORY_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu lịch sử đấu của mình |
| 24 | ServerController ↺ | handleHistoryRequest() | Self Message | Xử lý yêu cầu lịch sử đấu |
| 25 | ServerController → MatchHistoryRepository | gọi | Call Message | Nhờ MatchHistoryRepository đọc lịch sử đấu của một người trong tblMatchHistory |
| 26 | MatchHistoryRepository ↺ | getHistoryForPlayer() | Self Message | Đọc lịch sử đấu của một người trong tblMatchHistory |
| 27 | MatchHistoryRepository → ServerMatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp ServerMatchRecord để đóng gói |
| 28 | ServerMatchRecord ↺ | ServerMatchRecord() | Self Message | Đóng gói mỗi dòng tblMatchHistory thành đối tượng ServerMatchRecord |
| 29 | ServerMatchRecord → MatchHistoryRepository | trả về | Reply Message | Trả đối tượng ServerMatchRecord vừa đóng gói về MatchHistoryRepository |
| 30 | MatchHistoryRepository → ServerController | trả về | Reply Message | Trả kết quả của getHistoryForPlayer() về ServerController |
| 31 | ServerController → ClientController | trả về (HISTORY_RESPONSE) | Reply Message (TCP) | Server gửi về lịch sử đấu của người chơi |
| 32 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 33 | ClientController → GameRecord | gọi | Call Message | Đưa dữ liệu sang lớp GameRecord để đóng gói |
| 34 | GameRecord ↺ | GameRecord() | Self Message | Đóng gói mỗi bản ghi lịch sử nhận từ server thành đối tượng GameRecord |
| 35 | GameRecord → ClientController | trả về | Reply Message | Trả đối tượng GameRecord vừa đóng gói về ClientController |
| 36 | ClientController → GameRecordDao | gọi (lưu lịch sử server vào máy) | Call Message | Nhờ GameRecordDao ghi các bản ghi lịch sử nhận từ server vào tblGameRecord (lưu lịch sử server vào máy) |
| 37 | GameRecordDao ↺ | insertRecords() | Self Message | Ghi các bản ghi lịch sử nhận từ server vào tblGameRecord |
| 38 | GameRecordDao ↺ | markRecordSynced() | Self Message | Đánh dấu ván PvE đã được server ghi (SYNCED) |
| 39 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của insertRecords(), markRecordSynced() về ClientController |
| 40 | ClientController → PvPLobbyViewModel | trả về (lịch sử server) | Reply Message | Trả về PvPLobbyViewModel: lịch sử server |
| 41 | PvPLobbyViewModel → PvPLobbyFragment | trả về | Reply Message | Trả kết quả của loadData() về PvPLobbyFragment |
| 42 | PvPLobbyFragment ↺ | renderHistoryList() | Self Message | Vẽ danh sách lịch sử đấu lên màn |
| 43 | PvPLobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy sảnh đối kháng: số người online, thống kê PvP, danh sách người chơi, lịch sử |

*Ghi chú (đúng như code chạy):*
- *Bước 21: `connectSession()` còn gửi `ALL_PLAYERS_REQUEST` (danh sách online, vẽ ở C3).*
- *Bước 41: PvPLobbyViewModel ghép lịch sử server với các trận PvP chỉ có trên máy (ngoại lệ 4b), bỏ trùng theo mã trận, mới nhất trước; phần ghép nằm trong khối `init` (không có tên hàm riêng). Khi lịch sử server về, ViewModel gọi lại `getSessionPlayer()` để làm mới.*

### E3. Tuần tự (c) – Xem lịch sử đấu PvE

**Lifeline:** Player (actor) · MenuFragment · PvELobbyFragment · PvELobbyViewModel · ClientController · ServerController · GameRecordDao · PlayerDao · MatchHistoryRepository · ServerMatchRecord · GameRecord · Player

*(Cột "Loại mũi tên (công cụ VP)": xem chú thích ở mục C3.)*

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 1 | Player (actor) → MenuFragment | click Chơi với Bot (cardPve) | Call Message | Người chơi mở màn chơi với bot |
| 2 | MenuFragment → PvELobbyFragment | gọi | Call Message | Mở màn chơi với bot |
| 3 | PvELobbyFragment → PvELobbyViewModel | gọi | Call Message | Nhờ PvELobbyViewModel tải người chơi, thống kê và lịch sử PvE |
| 4 | PvELobbyViewModel ↺ | loadPlayer() | Self Message | Tải người chơi, thống kê và lịch sử PvE |
| 5 | PvELobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 6 | ClientController ↺ | getSessionPlayer() | Self Message | Lấy người chơi đang đăng nhập (id lưu trong phiên) từ CSDL trên máy |
| 7 | ClientController → PlayerDao | gọi | Call Message | Nhờ PlayerDao đọc dòng người chơi theo id trong tblPlayer |
| 8 | PlayerDao ↺ | getPlayerById() | Self Message | Đọc dòng người chơi theo id trong tblPlayer |
| 9 | PlayerDao → ClientController | trả về | Reply Message | Trả kết quả của getPlayerById() về ClientController |
| 10 | ClientController → GameRecordDao | gọi | Call Message | Nhờ GameRecordDao đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 11 | GameRecordDao ↺ | getRecordsForPlayer() | Self Message | Đọc mọi ván của người chơi trong bảng tblGameRecord trên máy |
| 12 | GameRecordDao → GameRecord | gọi | Call Message | Đưa dữ liệu sang lớp GameRecord để đóng gói |
| 13 | GameRecord ↺ | GameRecord() | Self Message | Đóng gói mỗi dòng tblGameRecord thành đối tượng GameRecord |
| 14 | GameRecord → GameRecordDao | trả về | Reply Message | Trả đối tượng GameRecord vừa đóng gói về GameRecordDao |
| 15 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của getRecordsForPlayer() về ClientController |
| 16 | ClientController → Player | gọi | Call Message | Đưa dữ liệu sang lớp Player để đóng gói |
| 17 | Player ↺ | Player() | Self Message | Đóng gói thông tin người chơi và lịch sử ván thành đối tượng Player |
| 18 | Player → ClientController | trả về | Reply Message | Trả đối tượng Player vừa đóng gói về ClientController |
| 19 | ClientController → PvELobbyViewModel | trả về (lịch sử trên máy, gồm cả ván PENDING) | Reply Message | Trả về PvELobbyViewModel: lịch sử trên máy, gồm cả ván PENDING |
| 20 | PvELobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tài khoản đã lưu), rồi làm mới danh sách người chơi, lịch sử và gửi các ván PvE chưa đồng bộ |
| 21 | ClientController ↺ | connectSession() | Self Message | Bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tài khoản đã lưu), rồi làm mới danh sách người chơi, lịch sử và gửi các ván PvE chưa đồng bộ |
| 22 | ClientController ↺ | fetchHistory() | Self Message | Gửi yêu cầu lấy lịch sử đấu của mình trên server |
| 23 | ClientController → ServerController | gọi (HISTORY_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu lịch sử đấu của mình |
| 24 | ServerController ↺ | handleHistoryRequest() | Self Message | Xử lý yêu cầu lịch sử đấu |
| 25 | ServerController → MatchHistoryRepository | gọi | Call Message | Nhờ MatchHistoryRepository đọc lịch sử đấu của một người trong tblMatchHistory |
| 26 | MatchHistoryRepository ↺ | getHistoryForPlayer() | Self Message | Đọc lịch sử đấu của một người trong tblMatchHistory |
| 27 | MatchHistoryRepository → ServerMatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp ServerMatchRecord để đóng gói |
| 28 | ServerMatchRecord ↺ | ServerMatchRecord() | Self Message | Đóng gói mỗi dòng tblMatchHistory thành đối tượng ServerMatchRecord |
| 29 | ServerMatchRecord → MatchHistoryRepository | trả về | Reply Message | Trả đối tượng ServerMatchRecord vừa đóng gói về MatchHistoryRepository |
| 30 | MatchHistoryRepository → ServerController | trả về | Reply Message | Trả kết quả của getHistoryForPlayer() về ServerController |
| 31 | ServerController → ClientController | trả về (HISTORY_RESPONSE) | Reply Message (TCP) | Server gửi về lịch sử đấu của người chơi |
| 32 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 33 | ClientController → GameRecord | gọi | Call Message | Đưa dữ liệu sang lớp GameRecord để đóng gói |
| 34 | GameRecord ↺ | GameRecord() | Self Message | Đóng gói mỗi bản ghi lịch sử nhận từ server thành đối tượng GameRecord |
| 35 | GameRecord → ClientController | trả về | Reply Message | Trả đối tượng GameRecord vừa đóng gói về ClientController |
| 36 | ClientController → GameRecordDao | gọi (lưu lịch sử server vào máy) | Call Message | Nhờ GameRecordDao ghi các bản ghi lịch sử nhận từ server vào tblGameRecord (lưu lịch sử server vào máy) |
| 37 | GameRecordDao ↺ | insertRecords() | Self Message | Ghi các bản ghi lịch sử nhận từ server vào tblGameRecord |
| 38 | GameRecordDao ↺ | markRecordSynced() | Self Message | Đánh dấu ván PvE đã được server ghi (SYNCED) |
| 39 | GameRecordDao → ClientController | trả về | Reply Message | Trả kết quả của insertRecords(), markRecordSynced() về ClientController |
| 40 | ClientController → PvELobbyViewModel | trả về (lịch sử server) | Reply Message | Trả về PvELobbyViewModel: lịch sử server |
| 41 | PvELobbyViewModel ↺ | combineAndDeduplicatePvE() | Self Message | Ghép lịch sử PvE trên máy với lịch sử server, bỏ ván trùng |
| 42 | PvELobbyViewModel → PvELobbyFragment | trả về | Reply Message | Trả kết quả của loadPlayer() về PvELobbyFragment |
| 43 | PvELobbyFragment ↺ | renderHistoryList() | Self Message | Vẽ danh sách lịch sử đấu lên màn |
| 44 | PvELobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy màn chơi với bot: chọn độ khó, thống kê và lịch sử PvE |

*Ghi chú (đúng như code chạy):*
- *Bước 21: `connectSession()` còn gửi `ALL_PLAYERS_REQUEST` và gửi lại các ván PvE chưa đồng bộ (`syncPendingPveMatches()`).*
- *Bước 41: ván PvE được chấm và lưu trên máy trước rồi mới gửi lên server, nên màn PvE ghép lịch sử trên máy (bước 6–19) với lịch sử server bằng `combineAndDeduplicatePvE()`. Ván chưa gửi được (`syncStatus = PENDING`) vẫn hiện (ngoại lệ 6a của S4).*

---

## F. RÀ SOÁT THIẾT KẾ THEO CHECKLIST GIÁO TRÌNH (Bảng 6.4, mục 1–13)

| Mục | Câu hỏi | Kết quả | Ở đâu trong tài liệu |
|---|---|---|---|
| 2 | Từng mô-đun được mô tả? | Y | Mỗi UC có giao diện, biểu đồ lớp, biểu đồ tuần tự (C, D, E) |
| 3 | Mọi điều kiện ngoại lệ đã được xử lý? | Y | Ngoại lệ liệt kê ở S2–S4; nhánh **alt** trong biểu đồ tuần tự (ví dụ từ chối lời mời ở C3; khối opt bảng tạm khi chưa có dữ liệu server ở E3 (a)) |
| 4 | Thiết kế phù hợp hướng đối tượng? | Y | Tách View / Control / DAO / Entity; DAO server dạng interface có lớp cài đặt |
| 9 | Các mô-đun độc lập nhau? | Y | Client và server chỉ trao đổi qua gói tin JSON trên TCP. Mỗi phía có đúng một lớp điều khiển chung (`ClientController`, `ServerController`); View / ViewModel không gọi thẳng socket hay DAO |
| 10 | Bố cục màn hình giống mô tả trong đặc tả? | Y | C1, D1, E1 lấy từ file layout, khớp các bước trong S2–S4 |
| 12 | Thông báo lỗi đã được xác định? | Y | Các câu thông báo trong S2–S4 lấy đúng chuỗi trong code |
| 13 | Mô tả chương trình khớp logic phân tích? | Y | Tên phương thức trên biểu đồ lớp và tuần tự đúng tên trong code |

Mục 14–18 (CSDL) xem B4.

---

## G. CÂU HỎI CẦN HỎI THẦY / CÔ (chưa chắc giáo trình có yêu cầu hay không)

Giáo trình làm ví dụ một **trang web chạy trên một máy, một CSDL**. App này là **app Android + server riêng**, nên có những chỗ giáo trình không nói rõ. Cột "Đang làm" là cách tài liệu này đang trình bày; cột cuối ghi phải sửa gì nếu thầy / cô bảo khác.

### G1. Về client – server

| # | Câu hỏi | Đang làm | Nếu thầy / cô nói khác |
|---|---|---|---|
| 1 | Phần **thiết kế lớp thực thể** và **thiết kế CSDL** (làm chung 1 lần) có cần cả phía server lẫn phía client không? Yêu cầu chỉ ghi "client và server" ở biểu đồ lớp chi tiết. | Vẽ cả hai, chia 2 package `server/model` và `app/.../data/model` (mục A). | Chỉ vẽ client: bỏ 7 lớp server ở A, và các lớp server trong biểu đồ chi tiết C, D, E không được ghi là Entity nữa. Chỉ vẽ server: bỏ `Player`, `GameRecord`, `OnlinePlayer`, `BotPlayer`, `GameOpponent`, `LeaderboardEntry`. |
| 2 | App có **2 CSDL**: H2 trên server (dữ liệu chính của mọi người chơi) và Room trên điện thoại (bản lưu tạm của người đang đăng nhập). Phần thiết kế CSDL vẽ cái nào? | Vẽ CSDL server làm chính (B1); Room ghi ngắn là bản lưu tạm (B2). | Vẽ cả hai thành 2 biểu đồ, hoặc chỉ vẽ một cái. |
| 3 | Có các **cặp lớp cùng nghĩa** ở hai phía: `Player` / `ServerPlayerEntity`, `GameRecord` / `ServerMatchRecord`, `LeaderboardEntry` / `LeaderboardEntryDto`. Vẽ cả hai hay chỉ một? | Vẽ cả hai, vì đúng là 2 lớp khác nhau trong 2 chương trình. | Chỉ vẽ một: phải ghi chú lớp còn lại là "bản sao", hoặc gộp code thành module dùng chung (thay đổi lớn). |
| 4 | Các lớp **chỉ sống trong RAM của server khi đang chơi** (`MatchSession`, `PlayerMatchState`, `PendingInvitation`, `PlayerSession`) có được coi là lớp thực thể không? Checklist chương 6 (mục 14) hỏi "mỗi thực thể có thành một bảng không". | Có, vì chúng là danh từ của bài toán (trận đấu, lời mời…) theo mục 3.2.2; ở B3 / B4 giải thích vì sao không có bảng. | Không coi là thực thể: chuyển chúng sang nhóm "lớp phụ trợ" như `GuessResult`. Hoặc phải lưu trận đấu vào CSDL (thêm bảng trận đấu, thay đổi lớn). |
| 5 | Giáo trình chỉ có 3 tầng **View – DAO – Entity** (trang JSP gọi thẳng DAO). App có thêm **lớp điều khiển** (các ViewModel và `ClientController` ở client; `ServerController` ở server). Vẽ như vậy có được không? | Có vẽ lớp điều khiển, ghi rõ (Control), dựa theo Bảng 1.3 của giáo trình. | Nếu chỉ được 3 tầng: phải ghép lớp điều khiển vào View hoặc DAO trên biểu đồ (không còn khớp code). |
| 6 | **Mũi tên giữa client và server** (qua TCP) vẽ thế nào? | Vẽ thẳng `ClientController` → `ServerController`, ghi tên gói tin trong ngoặc, ví dụ "gọi (SEND_INVITE)". Biểu đồ lớp chỉ có 1 đường nối "TCP". | Vẽ chi tiết hơn: thêm `TcpSocketClient`, `ClientConnection` và các bước ghi / đọc socket. |
| 7 | Phần **"bao gồm frontend và backend"** trong biểu đồ lớp chi tiết: đặt 2 phía chung một hình hay tách 2 hình? | Chung một hình, mỗi lớp ghi "(… – client)" hoặc "(… – server)". | Tách thành 2 hình cho mỗi chức năng. |

### G2. Về cách vẽ

| # | Câu hỏi | Đang làm | Nếu thầy / cô nói khác |
|---|---|---|---|
| 8 | Biểu đồ tuần tự dài (UC-03 có 183 thông điệp, 28 lifeline). Vẽ **1 hình** cho mỗi chức năng có được không, hay phải tách theo giai đoạn? | 1 hình cho UC-03, 1 hình cho UC-04; UC-06 có 2 chức năng (xem bảng xếp hạng, xem lịch sử đấu) nên vẽ riêng, xem lịch sử đấu chia PvP / PvE. | Tách UC-03, UC-04 thành 2 hình theo giai đoạn (vào trận / kết thúc trận). |
| 9 | Có cần vẽ **biểu đồ hoạt động** (bước 1 của mục 4.3.2) không? Yêu cầu chỉ ghi biểu đồ tuần tự. | Không vẽ. | Vẽ thêm 1 biểu đồ hoạt động cho mỗi chức năng. |
| 10 | Kotlin `interface` (`GameOpponent`, `PlayerRepository`, `MatchHistoryRepository`) vẽ **generalization** (nét liền) hay **realization** (nét đứt)? | Generalization, giống Hình 4.1 và 4.4. | Đổi sang realization. |
| 11 | **Lớp thống kê**: giáo trình cho lớp thống kê kế thừa thực thể (`TKSinhvien —▷ SinhvienKhoa`). Code để `LeaderboardEntryDto` giữ `id` người chơi. Vẽ aggregation như code có được không? | Aggregation theo code, có ghi chú (mục A). | Vẽ generalization (không còn khớp code), hoặc sửa code cho lớp thống kê kế thừa. |
| 12 | **Thuộc tính dẫn xuất** (`totalScore`, `score`, `date`): giữ ở lớp thực thể, bỏ ở bảng (giống `diemTBM`). Đúng chưa? | Giữ ở lớp, bỏ ở bảng; có thể đánh dấu `/totalScore`. | Bỏ luôn ở lớp thực thể. |
| 13 | Thuộc tính kiểu danh sách viết `List<GameRecord>` (Kotlin) hay `GameRecord[]` (như giáo trình)? | `List<…>` cho đúng code. | Đổi sang `X[]`. |
| 14 | Lớp **View có phương thức** (Fragment có hàm, trang JSP thì không). Có được ghi phương thức ở lớp View không? | Chỉ ghi phương thức mà biểu đồ tuần tự cần tự gọi. | Bỏ hết phương thức ở lớp View, sửa các mũi tên tự gọi tương ứng. |
| 15 | Tên bảng đã đổi sang `tblPlayer`, `tblMatchHistory`; **tên cột** vẫn kiểu `player_id`, `pvp_score`. Có cần đổi tên cột theo kiểu giáo trình (`tblPlayerid`, …) không? | Giữ tên cột hiện tại. | Đổi tên cột trong code và CSDL (cần migration). |
| 16 | **Thứ tự trình bày** trong báo cáo: Đặc tả → CSDL → Lớp thực thể → từng chức năng. Hay Lớp thực thể trước CSDL như giáo trình (4.1 rồi 4.2)? | Theo thứ tự yêu cầu của thầy: Đặc tả → CSDL → Lớp thực thể. | Đổi chỗ B và A. |

> Gợi ý khi hỏi: mang theo 1 hình biểu đồ thực thể (mục A) và 1 hình biểu đồ tuần tự đã vẽ, hỏi các câu **1, 2, 4, 5, 8** trước. Đây là những câu ảnh hưởng nhiều nhất tới khối lượng phải vẽ lại.

## Mẫu câu kịch bản v.3 (mỗi câu ứng với 1 mũi tên)

Ví dụ cho bước 1–10 của E3(a):
1. Tại MenuFragment, Player (actor) click nút BXH.
2. MenuFragment gọi LeaderboardFragment.
3. LeaderboardFragment gọi lớp LeaderboardViewModel yêu cầu tải bảng xếp hạng.
4. Lớp LeaderboardViewModel gọi hàm loadLeaderboard().
5. Hàm loadLeaderboard() gọi lớp ClientController.
6. Lớp ClientController gọi hàm fetchLeaderboard().
7. Hàm fetchLeaderboard() gửi gói tin LEADERBOARD_REQUEST tới lớp ServerController.
8. Lớp ServerController gọi hàm handleLeaderboardRequest().
9. Hàm handleLeaderboardRequest() gọi hàm getLeaderboard() của chính lớp ServerController.
10. Hàm getLeaderboard() gọi lớp PlayerRepository.

Các bước sau viết tiếp theo đúng mẫu đó, mỗi mũi tên một câu.
