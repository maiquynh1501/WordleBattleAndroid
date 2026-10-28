# Thông số vẽ trên Visual Paradigm – UC-03, UC-04, UC-06

Tài liệu này làm theo giáo trình: đặc tả theo Chương 3 (mục 3.1.2, 3.2.1), thiết kế theo Chương 4 (Hình 4.1, 4.2, 4.3, 4.4, 4.8, 4.10, 4.12), rà soát theo checklist Chương 6 (Bảng 6.4). Mọi tên lớp, tên hàm và tên thuộc tính đều đã được đối chiếu với code.

## Mục lục

- [0. Quy tắc vẽ theo giáo trình](#0-quy-tắc-vẽ-theo-giáo-trình)
- [Giải thích các lớp (lớp nào làm gì trong code)](#giải-thích-các-lớp-lớp-nào-làm-gì-trong-code)
  - [Lớp thực thể (Entity): dữ liệu](#lớp-thực-thể-entity-dữ-liệu)
  - [Lớp dữ liệu phụ trợ (không phải lớp thực thể)](#lớp-dữ-liệu-phụ-trợ-không-phải-lớp-thực-thể)
  - [Enum: kiểu có giá trị cố định](#enum-kiểu-có-giá-trị-cố-định)
  - [Lớp giao diện (View): màn hình người dùng thấy](#lớp-giao-diện-view-màn-hình-người-dùng-thấy)
  - [Lớp XML layout: file giao diện nối với lớp View](#lớp-xml-layout-file-giao-diện-nối-với-lớp-view)
  - [Lớp điều khiển (Control): xử lý logic](#lớp-điều-khiển-control-xử-lý-logic)
  - [Lớp truy cập dữ liệu (DAO)](#lớp-truy-cập-dữ-liệu-dao)
- [S. ĐẶC TẢ CÁC CHỨC NĂNG (theo giáo trình mục 3.1.2 và mẫu kịch bản mục 3.2.1)](#s-đặc-tả-các-chức-năng-theo-giáo-trình-mục-312-và-mẫu-kịch-bản-mục-321)
  - [S1. Mô tả hệ thống bằng ngôn ngữ tự nhiên (5 bước của mục 3.1.2)](#s1-mô-tả-hệ-thống-bằng-ngôn-ngữ-tự-nhiên-5-bước-của-mục-312)
  - [S2. Kịch bản UC-03 – Chơi trận PvP thời gian thực](#s2-kịch-bản-uc-03--chơi-trận-pvp-thời-gian-thực)
  - [S3. Kịch bản UC-04 – Chơi trận PvE với bot](#s3-kịch-bản-uc-04--chơi-trận-pve-với-bot)
  - [S4. Kịch bản UC-06 – Xem bảng xếp hạng](#s4-kịch-bản-uc-06--xem-bảng-xếp-hạng)
- [A. THIẾT KẾ LỚP THỰC THỂ (vẽ chung 1 lần – lấy nguyên từ code)](#a-thiết-kế-lớp-thực-thể-vẽ-chung-1-lần--lấy-nguyên-từ-code)
  - [A1. Bước 1–4 (phần chữ ghi trong báo cáo, đúng với code)](#a1-bước-14-phần-chữ-ghi-trong-báo-cáo-đúng-với-code)
  - [A2. Các lớp trong package chung shared/model (module :shared, mỗi lớp một file)](#a2-các-lớp-trong-package-chung-sharedmodel-module-shared-mỗi-lớp-một-file)
  - [A2b. Các lớp trong package server/model (chỉ server dùng, mỗi lớp một file)](#a2b-các-lớp-trong-package-servermodel-chỉ-server-dùng-mỗi-lớp-một-file)
  - [A3. Quan hệ (theo Hình 4.1: chỉ aggregation / composition / generalization; đều có trong code)](#a3-quan-hệ-theo-hình-41-chỉ-aggregation--composition--generalization-đều-có-trong-code)
  - [A4. Quy tắc: lớp thực thể chung bao trùm lớp thực thể của từng chức năng](#a4-quy-tắc-lớp-thực-thể-chung-bao-trùm-lớp-thực-thể-của-từng-chức-năng)
- [B. THIẾT KẾ CSDL (vẽ chung 1 lần – đúng code)](#b-thiết-kế-csdl-vẽ-chung-1-lần--đúng-code)
  - [B1. CSDL server – CSDL chính của hệ thống (H2 + Exposed, khai báo trong server/db/DatabaseFactory.kt)](#b1-csdl-server--csdl-chính-của-hệ-thống-h2--exposed-khai-báo-trong-serverdbdatabasefactorykt)
  - [B2. Client không có CSDL riêng](#b2-client-không-có-csdl-riêng)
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
- [E. UC-06 – XEM BẢNG XẾP HẠNG](#e-uc-06--xem-bảng-xếp-hạng)
  - [E0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)](#e0-cách-làm-theo-giáo-trình-vì-sao-có-lớp-này-vì-sao-không-có-lớp-kia)
  - [E1. Giao diện](#e1-giao-diện)
  - [E2. Biểu đồ lớp thiết kế](#e2-biểu-đồ-lớp-thiết-kế)
  - [E3. Biểu đồ tuần tự – Xem bảng xếp hạng](#e3-biểu-đồ-tuần-tự--xem-bảng-xếp-hạng)
- [F. RÀ SOÁT THIẾT KẾ THEO CHECKLIST GIÁO TRÌNH (Bảng 6.4, mục 1–13)](#f-rà-soát-thiết-kế-theo-checklist-giáo-trình-bảng-64-mục-113)
- [G. CÂU HỎI CẦN HỎI THẦY / CÔ (chưa chắc giáo trình có yêu cầu hay không)](#g-câu-hỏi-cần-hỏi-thầy--cô-chưa-chắc-giáo-trình-có-yêu-cầu-hay-không)
  - [G1. Về client – server](#g1-về-client--server)
  - [G2. Về cách vẽ](#g2-về-cách-vẽ)
- [Mẫu câu kịch bản v.3 (mỗi câu ứng với 1 mũi tên)](#mẫu-câu-kịch-bản-v3-mỗi-câu-ứng-với-1-mũi-tên)
- [H. VIỆC CẦN LÀM Ở MÁY NHÀ (dán nguyên mục này cho Claude)](#h-việc-cần-làm-ở-máy-nhà-dán-nguyên-mục-này-cho-claude)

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
| Lớp thiết kế (H4.4, H4.8) | Lớp **View** chỉ có thuộc tính: điều khiển giao diện kiểu `link`, `submit`, `Table`, `Select`, cộng với dữ liệu mà màn đang giữ. Lớp **Control/DAO** vẽ đủ phương thức, có tham số và kiểu trả về. Mỗi lớp View nối Association với lớp **XML layout** của nó (chỉ có thuộc tính `id : Kiểu widget`), xem mục [Lớp XML layout](#lớp-xml-layout-file-giao-diện-nối-với-lớp-view). |
| Tuần tự (H4.10, H4.12) | Thứ tự lifeline: Actor → View → Control/DAO → Entity. Nhãn thông điệp chỉ dùng `click …`, `gọi`, `trả về` (nét đứt), `hiển thị`. Một lớp **tự gọi đúng tên hàm** của nó (mũi tên quay về chính nó). Entity tự gọi constructor `X()`. |
| Số biểu đồ tuần tự | Mỗi **chức năng** một biểu đồ: UC-03 một hình, UC-04 một hình; UC-06 (xem bảng xếp hạng) một hình. Giáo trình cho phép "lược bỏ cho gọn" các bước đóng gói thuộc tính con của thực thể (mục 4.3.2); ghi một câu như vậy dưới mỗi biểu đồ. |

> **Lưu ý về mạng.** Client và server nói chuyện qua TCP socket. Trên biểu đồ, mũi tên `ClientController → ServerController` nghĩa là gửi một gói tin, ví dụ `SEND_INVITE`; mũi tên từ server về client nghĩa là server gửi gói tin trả lời. Bạn có thể ghi tên gói tin trong ngoặc sau chữ "gọi" / "trả về" cho dễ hiểu.

---

## Giải thích các lớp (lớp nào làm gì trong code)

### Lớp thực thể (Entity): dữ liệu

> Theo yêu cầu của thầy, **mỗi lớp thực thể chỉ có một bản**. Các lớp dùng ở cả hai phía nằm trong module chung `:shared` (`shared/model/`), cả app Android lẫn server cùng dùng. Các lớp chỉ server cần (trận đang diễn ra, lời mời, phiên online) nằm ở `server/model/`. Client không có CSDL riêng: mọi dữ liệu đều do server lưu.

| Lớp | Ở đâu | Làm gì |
|---|---|---|
| **Player** | chung, `shared/model/Player.kt` | Một người chơi (bảng `tblPlayer`): tên, mật khẩu đã băm, điểm PvP, điểm PvE, tổng điểm. Server đọc / ghi CSDL; client chỉ giữ người đang đăng nhập trong bộ nhớ |
| **MatchRecord** | chung, `shared/model/MatchRecord.kt` | Kết quả một ván của một người chơi (bảng `tblMatchHistory`). Mỗi trận PvP có 2 bản ghi (mỗi người một), mỗi ván PvE hoặc luyện tập có 1: đối thủ, kết quả, điểm nhận, số lượt, thời gian, chế độ (`pvp` / `pve` / `practice`), từ bí mật |
| **LeaderboardEntry** | chung, `shared/model/LeaderboardEntry.kt` | Một dòng bảng xếp hạng do server tính rồi gửi về: tổng điểm, TB điểm đối thủ, TB lượt thắng, TB giây thắng, số ván, số thắng, cờ `isMe` để tô màu dòng của mình |
| **GameOpponent** | chung, `shared/model/GameOpponent.kt` (khai báo bằng `interface`) | Lớp cha chung cho "đối thủ" (id, tên, điểm), để màn chơi dùng được cho cả người lẫn bot |
| **OnlinePlayer** | chung, `shared/model/OnlinePlayer.kt` | Một người chơi trong danh sách ở sảnh PvP: tên, điểm, trạng thái (`idle` rảnh / `busy` bận / `offline`). Server gửi xuống đúng lớp này |
| **BotPlayer** | chung, `shared/model/BotPlayer.kt` | Bot đối thủ PvE. Có 3 bot cố định: "Bot - Dễ", "Bot - Trung bình", "Bot - Khó" |
| **PendingInvitation** | server, `server/model/PendingInvitation.kt` | Lời mời thách đấu đang chờ trả lời: giữ phiên online của người mời (`inviter`) và người được mời (`target`), lúc nào mời. Kèm hẹn giờ 15 giây (`timeoutJob`) để tự hủy |
| **MatchSession** | server, `server/model/MatchSession.kt` | Một trận PvP đang diễn ra: từ bí mật, trạng thái của 2 người chơi, trạng thái trận, người thắng, có hòa không. `shouldFinish()` dừng trận ngay khi có người đoán đúng; `determineResult()` chọn người thắng |
| **PlayerMatchState** | server, `server/model/PlayerMatchState.kt` | Trạng thái của 1 người trong trận: các từ đã đoán, kết quả màu, đã đoán đúng chưa, đã bỏ cuộc / mất kết nối chưa, số lượt bị hết giờ |
| **PlayerSession** | server, `server/model/PlayerSession.kt` | Một người đang online: giữ người chơi (`player : Player`, điểm luôn được cập nhật), kết nối socket, trạng thái `idle` / `busy` |

### Lớp dữ liệu phụ trợ (không phải lớp thực thể)

| Lớp | Ở đâu | Làm gì |
|---|---|---|
| **GuessResult** | client, `data/dictionary/GuessResult.kt` | Một hàng trên bảng 6×5: từ đã đoán và màu 5 ô. Được `GameViewModel` tạo, `BoardView` vẽ, bot dùng để chọn từ tiếp |
| **GameResultData** | client, `ui/game/GameViewModel.kt` | Gói 3 giá trị cho màn kết quả: ai thắng, điểm nhận, từ bí mật |

### Enum: kiểu có giá trị cố định

| Enum | Làm gì |
|---|---|
| **SkillLevel** | Độ khó của bot: Dễ / Trung bình / Khó (module chung, `shared/model/SkillLevel.kt`) |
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

### Lớp XML layout: file giao diện nối với lớp View

Theo slide "Quan hệ giữa các lớp" của giáo trình: mỗi lớp View có một lớp XML (file layout trong `app/src/main/res/layout/`) nối với nó bằng đường **Association** (nét liền, không mũi tên). Lớp XML chỉ có thuộc tính, ghi đúng `id : Kiểu widget` như trong file layout (giữ nguyên snake_case của id). Không có phương thức.

| Lớp View | Lớp XML | Vẽ ở |
|---|---|---|
| MainActivity | `activity_main.xml` | C2, D2 |
| MenuFragment | `fragment_menu.xml` | C2, D2, E2 |
| PvPLobbyFragment | `fragment_pvp_lobby.xml` (mỗi dòng người chơi là `item_online_player.xml`) | C2 |
| ChallengeConfirmDialog | `dialog_challenge_confirm.xml` | C2 |
| IncomingInviteDialog | `dialog_incoming_invite.xml` | C2 |
| PvELobbyFragment | `fragment_pve_lobby.xml` | D2 |
| GameFragment | `fragment_game.xml` (mỗi ô chữ của `BoardView` là `item_tile.xml`) | C2, D2 |
| ResultBottomSheetFragment | `bottom_sheet_result.xml` | C2, D2 |
| ExitBottomSheetFragment | `bottom_sheet_exit.xml` | (chỉ dùng ở ngoại lệ bỏ cuộc, không vẽ) |
| LeaderboardFragment | `fragment_leaderboard.xml` | E2 |
| LeaderboardAdapter | `item_leaderboard_entry.xml` | E2 |
| LoginFragment | `fragment_login.xml` | (đăng nhập, không thuộc UC-03/04/06) |
| SingleLobbyFragment | `fragment_single_lobby.xml` | (luyện tập, không thuộc UC-03/04/06) |

**activity_main.xml** ← MainActivity
```
-main : FrameLayout
-nav_host_fragment : FragmentContainerView
-layout_launching_overlay : FrameLayout
```

**fragment_login.xml** ← LoginFragment
```
-btn_tab_login : TextView
-btn_tab_register : TextView
-et_username : EditText
-et_password : EditText
-et_server_host : EditText
-tv_error : TextView
-btn_submit : Button
```

**fragment_menu.xml** ← MenuFragment
```
-ll_brand : LinearLayout
-tv_welcome : TextView
-btn_leaderboard : TextView
-btn_logout : TextView
-tv_total_score : TextView
-tv_total_games : TextView
-tv_total_wins : TextView
-card_practice : MaterialCardView
-tv_practice_subtitle : TextView
-card_pve : MaterialCardView
-tv_pve_subtitle : TextView
-card_pvp : MaterialCardView
-tv_pvp_subtitle : TextView
```

**fragment_pvp_lobby.xml** ← PvPLobbyFragment
```
-btn_back : ImageButton
-tv_online_count : TextView
-btn_leaderboard : TextView
-btn_logout : TextView
-layout_waiting_banner : LinearLayout
-tv_waiting_opponent : TextView
-btn_cancel_invite : TextView
-layout_stats : LinearLayout
-tv_stat_games : TextView
-tv_stat_wins : TextView
-tv_stat_score : TextView
-layout_online_list : LinearLayout
-tv_history_header : TextView
-layout_history_list : LinearLayout
-toast_container : FrameLayout
-tv_custom_toast : TextView
```

**item_online_player.xml** ← PvPLobbyFragment (mỗi dòng trong `layout_online_list`)
```
-card_player : LinearLayout
-view_status_dot : View
-tv_player_avatar : TextView
-tv_player_username : TextView
-tv_player_subtitle : TextView
-btn_action : TextView
```

**dialog_challenge_confirm.xml** ← ChallengeConfirmDialog
```
-tv_confirm_avatar : TextView
-tv_confirm_title : TextView
-tv_confirm_subtitle : TextView
-btn_confirm_cancel : TextView
-btn_confirm_send : TextView
```

**dialog_incoming_invite.xml** ← IncomingInviteDialog
```
-tv_invite_tag : TextView
-tv_invite_avatar : TextView
-tv_invite_title : TextView
-tv_invite_subtitle : TextView
-btn_invite_reject : TextView
-btn_invite_accept : TextView
```

**fragment_pve_lobby.xml** ← PvELobbyFragment
```
-btn_back : ImageButton
-btn_diff_easy : TextView
-btn_diff_medium : TextView
-btn_diff_hard : TextView
-tv_diff_desc : TextView
-btn_play : Button
-layout_stats : LinearLayout
-tv_stat_games : TextView
-tv_stat_wins : TextView
-tv_stat_best_time : TextView
-tv_history_header : TextView
-layout_history_list : LinearLayout
```

**fragment_single_lobby.xml** ← SingleLobbyFragment
```
-btn_back : ImageButton
-btn_play : Button
-layout_stats : LinearLayout
-tv_stat_games : TextView
-tv_stat_wins : TextView
-tv_stat_best_time : TextView
-card_avg_guesses : MaterialCardView
-tv_avg_guesses_val : TextView
-tv_history_header : TextView
-layout_history_list : LinearLayout
```

**fragment_game.xml** ← GameFragment
```
-ll_mode_info : LinearLayout
-header_avatar_box : FrameLayout
-tv_header_avatar_letter : TextView
-tv_game_mode : TextView
-tv_opponent_name : TextView
-tv_timer : TextView
-btn_exit : ImageButton
-layout_opp_container : LinearLayout
-tv_opp_name_label : TextView
-tv_opp_status_badge : TextView
-board_opponent : BoardView
-divider_boards : View
-layout_player_container : LinearLayout
-tv_player_label : TextView
-board_player : BoardView
-tv_player_done_status : TextView
-layout_waiting_opponent : LinearLayout
-keyboard_view : KeyboardView
-tv_toast_msg : TextView
```

**item_tile.xml** ← BoardView (mỗi ô chữ của bảng 6×5)
```
-tv_tile : TextView
```

**bottom_sheet_result.xml** ← ResultBottomSheetFragment
```
-tv_result_emoji : TextView
-tv_result_title : TextView
-tv_secret_word : TextView
-tv_res_score : TextView
-tv_res_guesses : TextView
-tv_res_time : TextView
-layout_rematch_waiting : LinearLayout
-tv_rematch_waiting : TextView
-btn_cancel_rematch : Button
-layout_rematch_declined : LinearLayout
-tv_rematch_decline_msg : TextView
-btn_rematch : Button
-btn_back_menu : Button
```

**bottom_sheet_exit.xml** ← ExitBottomSheetFragment
```
-tv_exit_subtitle : TextView
-btn_continue_game : Button
-btn_confirm_forfeit : Button
```

**fragment_leaderboard.xml** ← LeaderboardFragment
```
-btn_back : ImageButton
-tv_total_players : TextView
-rv_leaderboard : RecyclerView
```

**item_leaderboard_entry.xml** ← LeaderboardAdapter (mỗi dòng BXH)
```
-item_container : LinearLayout
-tv_rank : TextView
-avatar_box : FrameLayout
-tv_avatar_letter : TextView
-tv_username : TextView
-tv_user_sub : TextView
-tv_score : TextView
-tv_avg_opp : TextView
-tv_avg_guesses : TextView
-tv_avg_time : TextView
```

*Ghi chú khi vẽ:*
- *Có thể bỏ các khung chỉ dùng để xếp bố cục (`ll_brand`, `ll_mode_info`, `header_avatar_box`, `divider_boards`, `avatar_box`, `item_container`, `card_player`) cho gọn, như slide chỉ ghi widget. Giữ các khung có ẩn / hiện theo logic: `layout_waiting_banner`, `layout_online_list`, `layout_history_list`, `layout_stats`, `layout_waiting_opponent`, `layout_rematch_waiting`, `layout_rematch_declined`, `layout_launching_overlay`.*
- *Các file `item_*.xml` không bắt buộc vẽ; nếu vẽ thì nối với lớp nạp nó (cột "Lớp View" ở bảng trên).*
- *Trong code, Fragment đọc các widget qua ViewBinding (`binding : FragmentXxxBinding`); thuộc tính của lớp View ở C2, D2, E2 vẫn ghi theo id dạng camelCase như quy ước ở đầu tài liệu.*

### Lớp điều khiển (Control): xử lý logic

| Lớp | Phía | Làm gì |
|---|---|---|
| **PvPLobbyViewModel** | client | Tải danh sách online và lịch sử PvP; gửi / hủy / chấp nhận / từ chối lời mời |
| **PvELobbyViewModel** | client | Giữ độ khó đang chọn; tải lịch sử và thống kê PvE |
| **GameViewModel** | client | Điều khiển một ván: nhận phím, kiểm tra và chấm từ (PvE), chạy bot, đếm giờ, gửi lượt đoán và nhận kết quả từ server (PvP), xác định thắng thua, lưu kết quả, tái đấu, bỏ cuộc |
| **LeaderboardViewModel** | client | Yêu cầu server gửi bảng xếp hạng, nhận bảng của server và đánh dấu dòng của mình |
| **ClientController** | client | Lớp điều khiển duy nhất phía client (một bản cho cả app, `data/controller/ClientController.kt`). Mọi ViewModel chỉ gọi lớp này. Gồm: đăng nhập / đăng ký (`signIn`, `signUp`, `getSessionPlayer`, `connectSession`); gửi mọi yêu cầu lên server (mời, đoán từ, tái đấu, lấy BXH, lịch sử, gửi kết quả PvE…) và xử lý mọi gói tin server gửi về (`handleIncomingMessage`); giữ trong bộ nhớ người đang đăng nhập (`currentPlayer`), lịch sử (`serverHistory`) và bảng xếp hạng (`serverLeaderboard`) do server gửi về; gửi kết quả ván PvE / luyện tập lên server (`sendGameResult`); danh sách 3 bot (`getBotForSkill`). Không có CSDL trên máy |
| **ServerController** | server | Lớp điều khiển duy nhất phía server (`controller/ServerController.kt`). Nhận mọi gói tin từ client (`handleMessage`) rồi tự xử lý: đăng nhập / đăng ký, danh sách người đang online, lời mời (hủy sau 15 giây), trận PvP (chấm lượt, hẹn giờ 30 giây mỗi lượt, kết thúc trận, ghi lịch sử và cộng điểm, tái đấu, 15 giây kết nối lại khi rớt mạng), kết quả PvE và luyện tập, lịch sử và bảng xếp hạng |

Hai lớp tiện ích mạng không phải Control và không vẽ trên biểu đồ (gộp vào đường nối TCP): `TcpSocketClient` (client, giữ kết nối TCP, gửi / nhận từng dòng JSON UTF-8, PING 10 giây một lần, tự kết nối lại) và `ClientConnection` (server, một kết nối socket của một client).

### Lớp truy cập dữ liệu (DAO)

| Lớp | Phía | Làm gì |
|---|---|---|
| **DAO** | server | Lớp cha của các DAO server (`server/db/DAO.kt`), giữ kết nối CSDL `con : Database` do `DatabaseFactory.init()` mở. `PlayerDAO`, `MatchHistoryDAO` kế thừa lớp này |
| **PlayerDAO** | server | Đọc / ghi bảng `tblPlayer`: lấy danh sách người chơi, tìm theo id, cộng điểm PvP (`addPvpScore`), cộng điểm PvE (`recordPveResult`) |
| **MatchHistoryDAO** | server | Đọc / ghi bảng `tblMatchHistory`: lưu một ván (`recordMatch`, không cho ghi trùng), lấy lịch sử của một người, lấy toàn bộ lịch sử PvP và PvE để tính BXH (ván luyện tập không tính) |
| **ServerWordleDictionary** | server | Kho từ của server: chọn từ bí mật ngẫu nhiên, kiểm tra từ hợp lệ, chấm màu (PvP) |
| **WordleDictionary** | client | Kho từ của client: chọn từ, kiểm tra từ, chấm màu (PvE), và chiến lược chọn từ của bot theo độ khó (`botPickWord`) |

---

## S. ĐẶC TẢ CÁC CHỨC NĂNG (theo giáo trình mục 3.1.2 và mẫu kịch bản mục 3.2.1)

> Thứ tự trong báo cáo theo yêu cầu của thầy: **Đặc tả (mục S) → CSDL (mục B) → Lớp thực thể (mục A)** → rồi từng chức năng C, D, E. Mọi con số, thông báo và ngoại lệ dưới đây lấy đúng từ code.

### S1. Mô tả hệ thống bằng ngôn ngữ tự nhiên (5 bước của mục 3.1.2)

> Bước 1, 2, 4, 5 mô tả **cả hệ thống**. Bước 3 mô tả chi tiết **3 chức năng cá nhân** (UC-03, UC-04, UC-06); các chức năng còn lại chỉ tóm tắt một dòng (giống giáo trình: "chỉ có ba chức năng được mô tả chi tiết"). Phần này viết theo nghiệp vụ, không nhắc tới cách cài đặt.

**Bước 1: Mục đích của hệ thống.** Wordle Battle là hệ thống trò chơi đoán chữ trên điện thoại Android, gồm một server và nhiều client. Người chơi đoán một từ tiếng Anh bí mật có 5 chữ cái trong tối đa 6 lượt; sau mỗi lượt, mỗi ô chữ được tô màu để gợi ý: xanh (chữ đúng, đúng vị trí), vàng (chữ có trong từ nhưng sai vị trí), xám (chữ không có trong từ). Người chơi có thể luyện tập một mình, đấu với máy (bot) hoặc thách đấu người chơi khác đang online. Server lưu toàn bộ thông tin người chơi, kết quả các trận đấu, làm trọng tài trong trận đối kháng và tính bảng xếp hạng.

**Bước 2: Phạm vi hệ thống.** Những người được vào hệ thống và chức năng mỗi người được thực hiện:
- **Khách** (chưa đăng nhập):
  - Đăng kí tài khoản (tên đăng nhập, mật khẩu)
  - Đăng nhập
- **Người chơi** (đã đăng nhập):
  - Đăng xuất
  - Xem màn hình chính: lời chào, tổng điểm, số ván đã chơi, số ván thắng
  - Luyện tập một mình (không tính điểm)
  - **Chơi với máy (bot)** theo độ khó Dễ / Trung bình / Khó *(UC-04 – chức năng cá nhân)*
  - Xem danh sách người chơi: tên, điểm, trạng thái (rảnh / bận / không trực tuyến)
  - **Thách đấu một người chơi đang rảnh và chơi trận đối kháng**, có server làm trọng tài *(UC-03 – chức năng cá nhân)*
  - Nhận lời mời thách đấu: chấp nhận hoặc từ chối
  - Hủy lời mời mình đã gửi khi đối thủ chưa trả lời
  - Bỏ cuộc giữa trận; mời đối thủ tái đấu sau khi trận kết thúc
  - **Xem bảng xếp hạng toàn hệ thống** *(UC-06 – chức năng cá nhân)*
  - Xem lịch sử đấu đối kháng và lịch sử đấu với máy của mình

Những chức năng không đề cập đến thì mặc định không thuộc phạm vi của hệ thống (ví dụ: đổi mật khẩu, nhắn tin, quản trị viên).

**Bước 3: Hoạt động nghiệp vụ của các chức năng.**

*Các chức năng không thuộc phần cá nhân (tóm tắt):*
- Đăng kí / đăng nhập: khách nhập tên đăng nhập, mật khẩu (và địa chỉ server) → hệ thống kiểm tra trên server → thành công thì vào màn hình chính, sai thì báo lỗi.
- Luyện tập: người chơi chọn Luyện tập → bấm Bắt đầu → đoán từ bí mật trong 6 lượt, đồng hồ chỉ đếm thời gian chơi → hệ thống hiện kết quả; server lưu ván vào lịch sử nhưng không cộng điểm.
- Xem lịch sử đấu: ở sảnh đối kháng (hoặc màn chơi với máy), hệ thống hiện thống kê và danh sách các trận đối kháng (hoặc các ván đấu với máy) của người chơi, mới nhất trước.

*Các chức năng cá nhân (mô tả chi tiết):*

- **Người chơi thách đấu và chơi trận đối kháng (UC-03):** Người chơi đăng nhập vào hệ thống → chọn chức năng Người vs Người → hệ thống hiện sảnh đối kháng: số người đang trực tuyến, thống kê đối kháng của mình (số ván, số thắng, điểm đối kháng), danh sách người chơi (tên, điểm, trạng thái rảnh / bận / không trực tuyến; chỉ người đang rảnh mới có nút MỜI) và lịch sử đối kháng → Người chơi click MỜI ở dòng của người muốn thách đấu → hệ thống hiện hộp thoại "Thách đấu {tên}?" → Người chơi click Thách đấu → hệ thống gửi lời mời và hiện dải "Đang chờ phản hồi..." kèm nút Hủy lời mời; trên máy đối thủ hiện hộp thoại "{tên} muốn thách đấu bạn!" với nút Từ chối / Chấp nhận; lời mời tự hủy sau 15 giây nếu không có trả lời → Đối thủ click Chấp nhận → server chuyển cả hai người sang trạng thái bận, chọn ngẫu nhiên một từ bí mật và mở trận cho cả hai máy → hệ thống hiện màn chơi: tên đối thủ, đồng hồ 30 giây cho mỗi lượt, bảng của đối thủ, bảng của mình, bàn phím → Người chơi gõ 5 chữ và click ENTER → server kiểm tra từ có trong từ điển, chấm màu từng ô và gửi kết quả về; bảng của mình hiện hàng vừa đoán với màu từng ô, bảng của đối thủ chỉ hiện màu (không hiện chữ) để thấy tiến độ của nhau; hết 30 giây mà chưa gửi thì lượt đó bị tính là đã dùng. Hai người cùng đoán song song (không chờ nhau). Người nào dùng hết 6 lượt mà chưa đoán đúng thì dừng lại và chờ người kia ("Đang chờ đối thủ hoàn thành..."). Trận kết thúc ngay khi có một trong các trường hợp: một người đoán đúng, cả hai đã hết 6 lượt, một người bỏ cuộc hoặc mất kết nối quá 15 giây → server xác định kết quả: **ai đoán đúng trước thì thắng ngay**, trận dừng luôn và người kia không đoán tiếp; cả hai hết lượt mà không ai đoán đúng thì hòa; người bỏ cuộc hoặc mất kết nối thì thua → server lưu kết quả trận cho cả hai người và cộng điểm đối kháng: thắng 1 điểm, hòa 0,5 điểm, thua 0 điểm → hệ thống hiện bảng kết quả: thắng / hòa / thua, từ bí mật, điểm nhận, số lượt, thời gian, nút Tái đấu và Về menu → Người chơi click Về menu → hệ thống báo server người chơi rời trận, chuyển người chơi về trạng thái rảnh và quay lại sảnh đối kháng với điểm và lịch sử đã cập nhật.

- **Người chơi chơi với máy (UC-04):** Người chơi đăng nhập vào hệ thống → chọn chức năng Chơi với Bot → hệ thống hiện màn đấu với máy: 3 mức độ khó Dễ / Trung bình / Khó kèm mô tả, nút Bắt đầu, thống kê đấu với máy của mình (số ván, số thắng, thời gian thắng nhanh nhất) và lịch sử đấu với máy → Người chơi chọn một độ khó và click Bắt đầu → hệ thống chọn ngẫu nhiên một từ bí mật và hiện màn chơi: tên bot ("Bot - Dễ" / "Bot - Trung bình" / "Bot - Khó"), đồng hồ 30 giây cho mỗi lượt, bảng của bot, bảng của mình, bàn phím; trong lúc ván diễn ra người chơi ở trạng thái bận nên không ai mời được → Người chơi gõ 5 chữ và click ENTER → hệ thống kiểm tra từ hợp lệ, chấm màu và hiện hàng vừa đoán; hết 30 giây thì nếu đang gõ đủ 5 chữ hợp lệ hệ thống tự gửi, nếu không thì mất lượt. Cùng lúc, bot tự đoán trên bảng của nó sau mỗi khoảng thời gian tùy độ khó (Khó 3–8 giây, Trung bình 8–15 giây, Dễ 15–25 giây), bot khó hơn chọn từ thông minh hơn dựa trên màu các lượt trước. Bên nào dùng hết 6 lượt mà chưa đoán đúng thì dừng lại, bên kia đoán tiếp. Ván kết thúc ngay khi một bên đoán đúng, cả hai đã hết 6 lượt, hoặc người chơi bỏ cuộc → hệ thống xác định kết quả: **bên nào đoán đúng trước thì thắng ngay**, ván dừng luôn; cả hai hết lượt mà không bên nào đoán đúng thì hòa; người chơi bỏ cuộc thì thua → hệ thống hiện bảng kết quả: thắng / hòa / thua, từ bí mật, điểm, số lượt, thời gian → kết quả ván được gửi lên server; server lưu kết quả và cộng điểm đấu với máy: thắng 1, hòa 0,5, thua 0 (một ván chỉ được cộng điểm một lần) → Người chơi click Về menu → hệ thống quay lại màn đấu với máy, thống kê và lịch sử có thêm ván vừa chơi.

- **Người chơi xem bảng xếp hạng (UC-06):** Người chơi đăng nhập vào hệ thống → click Bảng xếp hạng ở màn hình chính → hệ thống lấy dữ liệu từ server và hiện tổng số người chơi cùng bảng xếp hạng mọi người chơi trong hệ thống, mỗi người một dòng: hạng (3 hạng đầu có huy chương), tên, số ván, số thắng, tổng điểm, điểm trung bình của các đối thủ đã gặp, số lượt trung bình khi thắng, thời gian trung bình khi thắng; dòng của chính người chơi có chữ "(bạn)" và được tô màu. Thứ tự xếp: tổng điểm giảm dần → điểm trung bình của các đối thủ đã gặp giảm dần → số lượt trung bình khi thắng tăng dần → thời gian trung bình khi thắng tăng dần → tên → Người chơi click Quay lại → hệ thống về màn hình chính.

**Bước 4: Thông tin các đối tượng cần xử lí, quản lí.**

Nhóm thông tin liên quan đến con người:
- Người chơi: tên đăng nhập, mật khẩu (lưu dạng mã hóa), điểm đối kháng, điểm đấu với máy, tổng điểm (bằng tổng hai loại điểm), trạng thái (rảnh / bận / không trực tuyến).
- Bot (máy): tên, độ khó (Dễ / Trung bình / Khó).

Nhóm thông tin liên quan đến thách đấu và trận đấu:
- Lời mời thách đấu: người mời, người được mời, thời điểm mời (hết hạn sau 15 giây).
- Trận đấu: mã trận, từ bí mật, hai người chơi, trạng thái trận (đang chơi / đã kết thúc), thời điểm bắt đầu, thời điểm kết thúc, người thắng hoặc hòa, thời gian mỗi lượt.
- Lượt đoán: từ đã đoán, màu của 5 ô.
- Kết quả trận (lịch sử đấu) của một người chơi: mã trận, người chơi, đối thủ, chế độ (đối kháng / đấu với máy / luyện tập), kết quả (thắng / hòa / thua), điểm nhận, số lượt và thời gian của mình, số lượt và thời gian của đối thủ, từ bí mật, thời điểm.

Nhóm thông tin liên quan đến thống kê:
- Bảng xếp hạng: mỗi người chơi một dòng gồm tổng điểm, số ván, số thắng, điểm trung bình của các đối thủ đã gặp, số lượt trung bình khi thắng, thời gian trung bình khi thắng.
- Thống kê đối kháng của một người chơi: số ván, số thắng, điểm đối kháng.
- Thống kê đấu với máy của một người chơi: số ván, số thắng, thời gian thắng nhanh nhất.

**Bước 5: Quan hệ giữa các đối tượng, thông tin.**
- Một người chơi có nhiều kết quả trận (lịch sử đấu).
- Một trận đối kháng có đúng 2 người chơi và tạo ra 2 kết quả trận, mỗi người một kết quả; một ván đấu với máy tạo ra 1 kết quả trận.
- Một người chơi có thể gửi nhiều lời mời và nhận nhiều lời mời; mỗi lời mời gồm đúng 1 người mời và 1 người được mời; một lời mời được chấp nhận tạo ra 1 trận đấu.
- Tại một thời điểm, một người chơi chỉ ở trong tối đa 1 trận; người đang bận không nhận được lời mời mới.
- Một trận có 1 từ bí mật; mỗi người chơi trong trận có tối đa 6 lượt đoán.
- Mỗi độ khó có đúng 1 bot; một bot đấu được nhiều ván với nhiều người chơi.
- Mỗi người chơi có đúng 1 dòng trên bảng xếp hạng, được tính từ các kết quả trận của người đó.

### S2. Kịch bản UC-03 – Chơi trận PvP thời gian thực

| Mục | Nội dung |
|---|---|
| Use case | Chơi trận PvP thời gian thực |
| Actor | Người chơi (Player), Đối thủ (Opponent) |
| Tiền điều kiện | Cả hai đã đăng nhập, đang kết nối tới server và đang rảnh (`idle`) |
| Hậu điều kiện | Kết quả trận được lưu thành 2 bản ghi `tblMatchHistory`; điểm PvP của hai người được cộng; cả hai trở về trạng thái rảnh khi rời màn kết quả |
| Kịch bản chính | 1. Tại màn hình chính, Player bấm thẻ **Người vs Người**.<br>2. Sảnh đối kháng hiện: danh sách người chơi online (tên, điểm, trạng thái, nút MỜI), thống kê và lịch sử PvP.<br>3. Player bấm **MỜI** ở dòng của Opponent.<br>4. Hộp thoại "Thách đấu Opponent?" hiện với nút Hủy / Thách đấu; Player bấm **Thách đấu**.<br>5. Sảnh hiện dải "Đang chờ phản hồi…". Trên máy Opponent hiện hộp thoại "Player muốn thách đấu bạn!" với nút Từ chối / Chấp nhận.<br>6. Opponent bấm **Chấp nhận**.<br>7. Cả hai máy chuyển sang màn chơi: đồng hồ 30 giây, bảng của đối thủ, bảng của mình, bàn phím.<br>8. Player gõ 5 chữ và bấm ENTER. Hàng vừa đoán đổi màu xanh/vàng/xám; Opponent thấy tiến độ của Player.<br>9. Lặp bước 8 (cả hai cùng chơi) đến khi một người đoán đúng hoặc cả hai hết 6 lượt.<br>10. Bảng kết quả hiện: thắng/thua/hòa, từ bí mật, điểm nhận (+1 / +0,5 / +0), số lượt, thời gian; nút **Tái đấu** và **VỀ MENU**.<br>11. Player bấm **VỀ MENU**; app báo server Player rời trận và quay lại màn trước khi vào trận (sảnh đối kháng), thống kê và điểm PvP đã cập nhật. |
| Ngoại lệ | 3a. Opponent đang bận: dòng của Opponent hiện "Đang bận" và nút BẬN (không bấm được); nếu Opponent vừa chuyển sang bận lúc Player gửi lời mời thì hiện "Đối thủ đang bận (trong trận đấu hoặc xem kết quả)."<br>3b. Opponent vừa offline: "Đối thủ đã offline."<br>4a. Opponent vừa vào trận khác (hoặc vừa offline) trong lúc hộp thoại "Thách đấu Opponent?" đang mở: Player bấm **Thách đấu** thì app không gửi lời mời và không hiện dải chờ, sảnh hiện "Đối thủ đang bận (trong trận đấu hoặc xem kết quả)." (hoặc "Đối thủ đã offline.").<br>5a. Quá 15 giây Opponent không trả lời: lời mời tự hủy, Player thấy "Hết thời gian chờ phản hồi."<br>6a. Opponent bấm **Từ chối**: Player thấy "Đối thủ đã từ chối lời mời."<br>8a. Từ chưa đủ 5 chữ: "Cần đủ 5 chữ cái!", không mất lượt.<br>8b. Từ không có trong từ điển: "Từ không có trong từ điển!", không mất lượt.<br>8c. Hết 30 giây mà chưa gửi: lượt đó bị tính là đã dùng (hết giờ).<br>9a. Một người bấm thoát và chọn **Bỏ cuộc**: người kia thắng.<br>9b. Một người mất kết nối: server chờ 15 giây để kết nối lại; quá thời gian thì người đó thua.<br>9c. Một người đã hết 6 lượt mà chưa đoán đúng: người đó chờ ("Đang chờ đối thủ hoàn thành..."); nếu người kia đoán đúng thì người kia thắng, nếu người kia cũng hết lượt thì hòa.<br>10a. Ai đoán đúng trước thì thắng ngay, trận dừng luôn, người kia không được đoán tiếp. Cả hai hết lượt mà không đoán đúng: hòa. |

### S3. Kịch bản UC-04 – Chơi trận PvE với bot

| Mục | Nội dung |
|---|---|
| Use case | Chơi trận PvE với bot |
| Actor | Người chơi (Player) |
| Tiền điều kiện | Player đã đăng nhập |
| Hậu điều kiện | Kết quả ván được gửi lên server; server ghi 1 bản ghi `tblMatchHistory` và cộng điểm PvE (máy không lưu gì) |
| Kịch bản chính | 1. Tại màn hình chính, Player bấm thẻ **Chơi với Bot**.<br>2. Màn PvE hiện: 3 nút độ khó Dễ / Trung bình / Khó, nút **BẮT ĐẦU PvE**, thống kê và lịch sử PvE.<br>3. Player chọn **Khó** rồi bấm **BẮT ĐẦU PvE**.<br>4. Màn chơi hiện: đồng hồ 30 giây, bảng của "Bot - Khó", bảng của mình, bàn phím.<br>5. Player gõ 5 chữ và bấm ENTER; hàng vừa đoán đổi màu. Bot tự đoán trên bảng của nó sau mỗi 3–8 giây.<br>6. Lặp bước 5 đến khi một bên đoán đúng hoặc cả hai hết 6 lượt.<br>7. Bảng kết quả hiện: thắng/thua/hòa, từ bí mật, điểm, số lượt, thời gian.<br>8. Player bấm **VỀ MENU**; app quay lại màn chơi với bot, thống kê và lịch sử PvE có ván vừa chơi. |
| Ngoại lệ | 5a. Từ chưa đủ 5 chữ: "Cần đủ 5 chữ cái!", không mất lượt.<br>5b. Từ không hợp lệ: "Từ không hợp lệ!", không mất lượt.<br>5c. Hết 30 giây: nếu đang gõ đủ 5 chữ hợp lệ thì tự gửi, nếu không thì mất lượt.<br>6a. Player bấm thoát và chọn **Bỏ cuộc** khi chưa đoán xong: ván kết thúc, Player thua.<br>7a. Không kết nối được server: bảng kết quả vẫn hiện, kèm thông báo "Chưa kết nối server, kết quả không được lưu."; ván đó không được lưu và không được cộng điểm.<br>7b. Server nhận trùng kết quả một ván (cùng `match_id`): không cộng điểm lần hai. |

### S4. Kịch bản UC-06 – Xem bảng xếp hạng

| Mục | Nội dung |
|---|---|
| Use case | Xem bảng xếp hạng |
| Actor | Người chơi (Player) |
| Tiền điều kiện | Player đã đăng nhập |
| Hậu điều kiện | Không thay đổi dữ liệu |
| Kịch bản chính | 1. Tại màn hình chính, Player bấm **Bảng xếp hạng**.<br>2. Màn bảng xếp hạng hiện số người chơi và danh sách: hạng (3 hạng đầu có huy chương), tên, số ván, số thắng, tổng điểm, điểm TB đối thủ, số lượt TB khi thắng, thời gian TB khi thắng; dòng của Player có chữ "(bạn)" và được tô màu.<br>3. Player bấm **Quay lại**; hệ thống trở về màn hình chính. |
| Ngoại lệ | 2a. Mất kết nối tới server: bảng xếp hạng chưa có dữ liệu (máy không lưu bảng riêng); khi kết nối lại và server trả lời thì bảng hiện ra.<br>2b. Hai người bằng tổng điểm: xếp theo điểm TB đối thủ đã gặp, rồi số lượt TB khi thắng, rồi thời gian TB khi thắng, rồi tên. |

---

## A. THIẾT KẾ LỚP THỰC THỂ (vẽ chung 1 lần – lấy nguyên từ code)

Theo yêu cầu của thầy, **mỗi lớp thực thể chỉ có một bản, client và server dùng chung**. Biểu đồ gồm **2 package giống code**:
- `shared/model` (module chung `:shared`, cả app Android lẫn server cùng dùng): `Player`, `MatchRecord`, `LeaderboardEntry`, `GameOpponent`, `OnlinePlayer`, `BotPlayer` và enum `SkillLevel`.
- `server/model` (chỉ server cần, vì đây là trạng thái lúc đang chơi do server làm trọng tài): `PlayerSession`, `PendingInvitation`, `MatchSession`, `PlayerMatchState` và enum `MatchStatus`.

Giống giáo trình đặt lớp thực thể chung trong gói `model` (mục 4.3.3). Mọi tên lớp, thuộc tính, kiểu dữ liệu và đường nối đều lấy đúng từ code.

Các lớp được trích từ danh từ trong mô tả hệ thống (giáo trình mục 3.2.2): người chơi, trận đấu, lời mời, kết quả trận (lịch sử đấu), bot, bảng xếp hạng. Khi vẽ có thể xếp 10 lớp thành 4 nhóm (đặt gần nhau trên biểu đồ, không phải package riêng):

| Nhóm | Lớp | Ghi chú |
|---|---|---|
| Lưu bền (có bảng CSDL trên server) | `Player`, `MatchRecord` | Thành bảng ở mục B |
| Chỉ tồn tại khi đang chơi | `PlayerSession`, `PendingInvitation`, `MatchSession`, `PlayerMatchState`, `OnlinePlayer` | Nằm trong RAM của server; kết quả trận được ghi sang `MatchRecord`. `OnlinePlayer` là dòng danh sách online server gửi xuống |
| Cố định | `GameOpponent`, `BotPlayer` | 3 bot sinh từ độ khó trong `ClientController.BOTS` |
| Thống kê | `LeaderboardEntry` | Toàn thuộc tính dẫn xuất, giống các lớp `TK...` của giáo trình |

> **Lớp thống kê:** giáo trình (mục 3.2.2, bước 5) cho lớp thống kê **kế thừa** thực thể tương ứng (ví dụ `TKSinhvien —▷ SinhvienKhoa`). Trong code, `LeaderboardEntry` là lớp riêng và chỉ giữ `id` của người chơi, nên biểu đồ vẽ **aggregation** theo đúng code (mục A3). Nếu thầy hỏi: Kotlin `data class` không kế thừa được `data class` khác, nên code chọn cách giữ `id`.

### A1. Bước 1–4 (phần chữ ghi trong báo cáo, đúng với code)

**Bước 1 – id.**
- Các lớp có id riêng: `Player.id`, `MatchRecord.id`, `MatchSession.matchId`, `PendingInvitation.id`, `PlayerMatchState.id`, `PlayerSession.id` (3 lớp sau sinh id bằng UUID khi tạo); `GameOpponent.id`.
- `LeaderboardEntry.id` chính là id của người chơi.
- `OnlinePlayer`, `BotPlayer` kế thừa `GameOpponent` nên không bổ sung id riêng.

**Bước 2 – Kiểu dữ liệu:** lấy đúng kiểu Kotlin trong code (`String`, `Int`, `Long`, `Double`, `Boolean`, `List`, `Set`, enum).

**Bước 3 – Quan hệ được chuyển thành aggregation / composition**, theo cách các lớp tham chiếu nhau trong code:
- Người chơi đang online → `PlayerSession` chứa 1 `Player`.
- Người chơi online mời người chơi online → `PendingInvitation` chứa 2 `PlayerSession` (người mời, người được mời), dạng "C chứa A và B".
- Hai người chơi thi đấu → `MatchSession` chứa 2 `PlayerMatchState` (composition); mỗi `PlayerMatchState` chứa 1 `Player`. Người thắng là một trong 2 `PlayerMatchState` đó (`winner`), nên không có đường nối riêng.
- Kết quả trận → `MatchRecord` chứa id người chơi và id đối thủ. Với ván PvE, đối thủ là bot: `opponentId` lưu id của `BotPlayer` (`bot_easy` / `bot_medium` / `bot_hard`); ván luyện tập không có đối thủ.
- Danh sách online → mỗi `OnlinePlayer` ứng với 1 `Player` (cùng `id`); `OnlinePlayer` và `BotPlayer` kế thừa `GameOpponent`.
- Bảng xếp hạng → mỗi `LeaderboardEntry` ứng với 1 `Player` (cùng `id`).

**Bước 4 – Thuộc tính đối tượng:**
- Lớp chứa khai báo thuộc tính có kiểu là lớp được chứa, số ít/số nhiều theo bội số:
  - `MatchSession`: `playerA`, `playerB`, `winner : PlayerMatchState`
  - `PlayerMatchState`: `player : Player`
  - `PlayerSession`: `player : Player`
  - `PendingInvitation`: `inviter`, `target : PlayerSession`
- Riêng `MatchRecord` (bảng CSDL) giữ **id** người chơi và đối thủ (`playerId`, `opponentId`) cùng **ảnh chụp** tên và điểm đối thủ tại lúc đấu (`opponentUsername`, `opponentTotalScore`). Lý do: đây là lịch sử, điểm phải là điểm lúc trận diễn ra chứ không phải điểm hiện tại, và trong CSDL nó nối với `tblPlayer` bằng khóa ngoại. `LeaderboardEntry`, `OnlinePlayer` cũng chỉ giữ `id` của người chơi.
- Trong code, `PlayerMatchState`, `PlayerSession`, `PendingInvitation`, `MatchSession` còn có `playerId`, `username`, `totalScore`, `inviterId`, `targetId`, `winnerId` dạng **thuộc tính lối tắt** (chỉ có `get()`, đọc lại từ đối tượng được chứa). Thuộc tính lối tắt không vẽ trên biểu đồ.
- `Player.totalScore`, `MatchRecord.score`, `MatchRecord.date` là **thuộc tính dẫn xuất có thật trong lớp** (tham số của constructor), nên vẫn vẽ ở lớp thực thể, giống `diemTBM` của giáo trình. Chúng chỉ bị bỏ ở bảng CSDL (Bước 5, mục B3). Trong Visual Paradigm có thể đánh dấu thuộc tính dẫn xuất bằng ô *Derived* (hiện thành `/totalScore`).

### A2. Các lớp trong package chung `shared/model` (module `:shared`, mỗi lớp một file)

**Player** — `shared/model/Player.kt` (bảng `tblPlayer`)
```
id : String
username : String
passwordHash : String
pvpScore : Double
pveScore : Double
totalScore : Double
```

**MatchRecord** — `shared/model/MatchRecord.kt` (bảng `tblMatchHistory`)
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

**LeaderboardEntry** — `shared/model/LeaderboardEntry.kt`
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

**GameOpponent** (lớp cha) — `shared/model/GameOpponent.kt`
```
id : String
username : String
totalScore : Double
```

**OnlinePlayer** (lớp con của GameOpponent) — `shared/model/OnlinePlayer.kt`
```
pvpScore : Double
status : String
```
(`id`, `username`, `totalScore` kế thừa từ `GameOpponent`, trong code là `override val`, nên không ghi lại ở lớp con.)

**BotPlayer** (lớp con của GameOpponent) — `shared/model/BotPlayer.kt`
```
skillLevel : SkillLevel
```
(`id`, `username`, `totalScore` kế thừa từ `GameOpponent`.)

### A2b. Các lớp trong package `server/model` (chỉ server dùng, mỗi lớp một file)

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
player : Player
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
player : Player
status : String
connection : ClientConnection
```

**Không vẽ lớp enum.** Giống Hình 4.1 của giáo trình, biểu đồ thực thể chỉ có các lớp thực thể. Các kiểu enum chỉ hiện trong kiểu dữ liệu của thuộc tính: `status : MatchStatus` (MatchSession) và `skillLevel : SkillLevel` (BotPlayer).

### A3. Quan hệ (theo Hình 4.1: chỉ aggregation / composition / generalization; đều có trong code)

Hình thoi đặt ở **lớp giữ thuộc tính tham chiếu**. Hình 4.1 không ghi bội số trên đường; cột bội số dưới đây chỉ để tham khảo khi làm CSDL. Cách đọc "A — B": số bên trái ghi ở đầu lớp thứ nhất của quan hệ, số bên phải ghi ở đầu lớp thứ hai; mỗi số trả lời câu "một đối tượng của lớp bên kia gắn với bao nhiêu đối tượng của lớp này".

| Quan hệ | Loại | Hình thoi ở | Bội số (tham khảo) | Thuộc tính trong code tạo ra quan hệ | Vì sao bội số như vậy |
|---|---|---|---|---|---|
| MatchSession ◆— PlayerMatchState | Composition | MatchSession | 1 — 2 | `playerA : PlayerMatchState`, `playerB : PlayerMatchState` (`winner : PlayerMatchState` trỏ tới một trong hai, nên **không** vẽ thêm đường) | Phía PlayerMatchState là **2**: mỗi trận luôn có đúng 2 người, `createMatch()` tạo cùng lúc `playerA` và `playerB`. Phía MatchSession là **1**: mỗi PlayerMatchState được tạo riêng cho một trận, không dùng lại cho trận khác (tái đấu cũng tạo trận và trạng thái mới). |
| PlayerMatchState ◇— Player | Aggregation | PlayerMatchState | 0..* — 1 | `player : Player` | Phía Player là **1**: trạng thái trong trận luôn là của đúng một người chơi. Phía PlayerMatchState là **0..***: người chơi chưa đấu trận nào thì không có trạng thái nào; mỗi trận đã đấu tạo thêm một PlayerMatchState mới cho người đó. |
| PendingInvitation ◇— PlayerSession | Aggregation | PendingInvitation | 0..* — 2 | `inviter : PlayerSession`, `target : PlayerSession` | Phía PlayerSession là **2**: mỗi lời mời luôn gồm đúng 2 người online, người mời và người được mời. Phía PendingInvitation là **0..***: một người online có thể không dính lời mời nào, hoặc cùng lúc mời nhiều người và được nhiều người mời. |
| PlayerSession ◇— Player | Aggregation | PlayerSession | 0..1 — 1 | `player : Player` | Phía Player là **1**: mỗi phiên online là của đúng một người chơi. Phía PlayerSession là **0..1**: người chơi offline thì không có phiên; đăng nhập ở máy thứ hai thì server đóng phiên cũ (`registerSession`), nên không bao giờ có 2 phiên cùng lúc. |
| MatchRecord ◇— Player | Aggregation | MatchRecord | 0..* — 1 | `playerId` (và `opponentId` khi là ván PvP) | Phía Player là **1**: mỗi bản ghi lịch sử là của đúng một người (`playerId`); trận PvP ghi 2 bản ghi riêng, mỗi người một bản. Phía MatchRecord là **0..***: người chơi mới chưa có bản ghi nào, mỗi ván đã chơi (PvP, PvE, luyện tập) thêm một bản ghi. |
| MatchRecord ◇— BotPlayer | Aggregation | MatchRecord | 0..* — 0..1 | `opponentId` = `BotPlayer.id` khi là ván PvE (client gửi trong `PVE_MATCH_RESULT`, server ghi ở `ServerController.handlePveMatchResult`) | Phía BotPlayer là **0..1**: bản ghi PvE có đối thủ là đúng một bot; bản ghi PvP có đối thủ là người, bản ghi luyện tập không có đối thủ. Phía MatchRecord là **0..***: mỗi bot xuất hiện trong mọi ván PvE người chơi đấu với nó, có thể chưa có ván nào. |
| OnlinePlayer ◇— Player | Aggregation | OnlinePlayer | 0..1 — 1 | `id` = id người chơi (server tạo trong `getAllOnlinePlayers` / `handleAllPlayersRequest`) | Phía Player là **1**: mỗi dòng danh sách online là của đúng một người. Phía OnlinePlayer là **0..1**: mỗi danh sách gửi xuống có tối đa một dòng cho mỗi người. |
| LeaderboardEntry ◇— Player | Aggregation | LeaderboardEntry | 1 — 1 | `id` = `player.id` (gán trong `ServerController.getLeaderboard`) | Cả hai phía là **1**: `getLeaderboard()` duyệt danh sách người chơi và tạo đúng một dòng cho mỗi người, kể cả người chưa đấu ván nào. |
| OnlinePlayer —▷ GameOpponent | Generalization / kế thừa (nét liền, tam giác rỗng ở GameOpponent), giống `NVQuanli —▷ Nhanvien` ở Hình 4.1 | GameOpponent | – | `data class OnlinePlayer(...) : GameOpponent` | Kế thừa không có bội số: OnlinePlayer **là một** GameOpponent. |
| BotPlayer —▷ GameOpponent | Generalization / kế thừa | GameOpponent | – | `data class BotPlayer(...) : GameOpponent` | Kế thừa không có bội số: BotPlayer **là một** GameOpponent. |

> Trong code, `GameOpponent` được khai báo bằng `interface` của Kotlin. Ở biểu đồ thực thể, nó được vẽ thành **lớp cha** với quan hệ **generalization**, giống cách giáo trình vẽ `Nhanvien` là lớp cha của `NVQuanli`, `Giangvien`…: "OnlinePlayer là một GameOpponent", "BotPlayer là một GameOpponent". Hai lớp con kế thừa 3 thuộc tính `id`, `username`, `totalScore` của lớp cha, nên trên biểu đồ chỉ ghi thuộc tính riêng của mỗi lớp con.

Cả 10 lớp đều được nối (10 đường nối). Hai package nối với nhau qua `Player` (`PlayerSession`, `PlayerMatchState` chứa `Player`). Mọi đường nối đều đến từ một thuộc tính hoặc lệnh gán có thật trong code.

### A4. Quy tắc: lớp thực thể chung bao trùm lớp thực thể của từng chức năng

Theo giáo trình (mục 4.3.1, bước 4), mọi lớp thực thể trong biểu đồ lớp chi tiết của UC-03, UC-04, UC-06 đều phải có trong biểu đồ thực thể chung ở trên, và giữ nguyên quan hệ giữa chúng. Biểu đồ chung đã có đủ.

Hai lớp dữ liệu phụ trợ **không phải lớp thực thể** (không nằm trong package `model`):

| Lớp | Vị trí trong code | Thuộc về |
|---|---|---|
| `GuessResult` | `data/dictionary/GuessResult.kt` | Kết quả chấm một từ, đi cùng `WordleDictionary` |
| `GameResultData` | `ui/game/GameViewModel.kt` | Dữ liệu hiển thị của màn kết quả |

Hai lớp này chỉ xuất hiện ở biểu đồ lớp chi tiết, trong nhóm "Lớp phụ trợ", không thuộc nhóm Entity.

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
| mode | varchar(16) | NOT NULL | giá trị: pvp / pve / practice | |
| secret_word | varchar(16) | NOT NULL | | "" (chuỗi rỗng) |
| created_at | bigint | NOT NULL | | |

Ràng buộc `uq_match_history_match_player` là UNIQUE trên cặp (match_id, player_id): mỗi người chơi chỉ có tối đa 1 bản ghi cho mỗi trận.

**Quan hệ:**
- `tblPlayer` 1 — n `tblMatchHistory`: khóa ngoại thật `tblMatchHistory.player_id → tblPlayer.id`.

> Ba thuộc tính dẫn xuất **không có cột** trong bảng, nhưng vẫn có trong lớp thực thể (giống giáo trình giữ `diemTBM` ở lớp `Dangkihoc` nhưng bỏ ở bảng `tblDangkihoc`). Code tính lại khi đọc:
> - `Player.totalScore` = `pvp_score + pve_score` (`PlayerDAO.mapRow`)
> - `MatchRecord.score` = `scoreForResult(result)`: win 1.0, draw 0.5, loss 0.0 (ván luyện tập luôn 0) (`MatchHistoryDAO.kt`)
> - `MatchRecord.date` = `created_at` định dạng "yyyy-MM-dd HH:mm"
>
> **Tên bảng:** bản cũ đặt tên `players`, `match_history`; `DatabaseFactory.init()` đổi sang `tblPlayer`, `tblMatchHistory` khi khởi động (`renameLegacyTables()`), giữ nguyên dữ liệu. Tên ràng buộc cũ (`players_username_unique`, `fk_match_history_player_id__id`, `uq_match_history_match_player`) được giữ để không tạo trùng ràng buộc.
>
> CSDL cũ còn 3 cột này sẽ được `DatabaseFactory.init()` xóa khi khởi động (`dropDerivedColumns()`), sau khi đã chuyển `total_score` cũ sang `pvp_score`.

### B2. Client không có CSDL riêng

Theo đề bài ("Server lưu toàn bộ thông tin và dữ liệu") và yêu cầu của thầy, app Android **không có CSDL**. Người chơi đang đăng nhập, lịch sử đấu và bảng xếp hạng chỉ được giữ trong bộ nhớ của `ClientController` trong lúc app chạy, và luôn lấy từ server (`LOGIN_RESPONSE`, `HISTORY_RESPONSE`, `LEADERBOARD_RESPONSE`). Trên máy chỉ lưu một cài đặt: địa chỉ server người dùng nhập ở màn đăng nhập (`SessionManager`, SharedPreferences), không phải dữ liệu của hệ thống.

### B3. Phần chữ trong báo cáo: 5 bước của giáo trình dẫn đến các bảng trên

Đầu vào là **biểu đồ lớp thực thể pha thiết kế ở mục A** (10 lớp, thuộc tính ở A2 / A2b, quan hệ và bội số ở A3). Mỗi bước dưới đây đều lấy từ biểu đồ đó.

**Bước 1 – Với mỗi lớp thực thể trong biểu đồ (mục A, 10 lớp), đề xuất một bảng.**

| Lớp thực thể (mục A) | Bảng đề xuất | Có trong code? |
|---|---|---|
| `Player` | `tblPlayer` | Có |
| `MatchRecord` | `tblMatchHistory` | Có |
| `PendingInvitation` | – | Không: lời mời chỉ sống 15 giây trong RAM server |
| `MatchSession` | – | Không: trận đang đấu chỉ ở RAM; khi kết thúc được ghi thành các dòng `tblMatchHistory` |
| `PlayerMatchState` | – | Không: là phần của `MatchSession` (composition), kết quả ghi vào `tblMatchHistory` |
| `PlayerSession` | – | Không: phiên online, mất khi ngắt kết nối |
| `GameOpponent`, `BotPlayer` | – | Không: 3 bot cố định, sinh trong `ClientController.BOTS` |
| `OnlinePlayer` | – | Không: danh sách online, server tạo mỗi lần gửi |
| `LeaderboardEntry` | – | Không: lớp thống kê, toàn thuộc tính dẫn xuất, tính từ `tblPlayer` và `tblMatchHistory` |

Biểu đồ thực thể của hệ thống gồm cả lớp **lưu bền** lẫn lớp **chỉ tồn tại lúc chạy** (cần cho biểu đồ lớp chi tiết của UC-03, UC-04, UC-06). Chỉ 2 lớp lưu bền được đề xuất bảng; các lớp còn lại dừng ở bước này.

Tên bảng đặt theo giáo trình: `tbl` + tên lớp: `tblPlayer`; `MatchRecord` là lịch sử đấu nên đặt `tblMatchHistory`. Code đã đặt tên bảng đúng như vậy.

**Bước 2 – Với mỗi lớp được đề xuất bảng, bỏ thuộc tính kiểu đối tượng, chuyển thuộc tính kiểu cơ bản thành cột** (thuộc tính lấy đúng từ mục A2, A2b):

| Lớp | Thuộc tính đối tượng bị bỏ | Thuộc tính cơ bản → cột |
|---|---|---|
| `Player` | (không có) | 6 thuộc tính → 6 cột `tblPlayer` (sau Bước 5 còn 5 cột, xem B1) |
| `MatchRecord` | (không có) | 16 thuộc tính → 16 cột `tblMatchHistory` (sau Bước 5 còn 14 cột, xem B1) |

Đổi kiểu Kotlin sang kiểu của hệ quản trị:

| Kiểu Kotlin | H2 |
|---|---|
| String | varchar(n) |
| Double | double |
| Int | int |
| Long | bigint |

Tên cột viết kiểu `snake_case` (`pvpScore` → `pvp_score`).

**Bước 3 – Xét quan hệ số lượng giữa các lớp (lấy từ bảng quan hệ A3) → quan hệ giữa các bảng.**

| Quan hệ trong biểu đồ (A3) | Bội số | Giữa hai bảng | Xử lý |
|---|---|---|---|
| `MatchRecord ◇— Player` (`playerId`) | n — 1 | `tblMatchHistory` – `tblPlayer` | 1 — n, giữ nguyên |
| `MatchRecord ◇— Player` (`opponentId`, ván PvP) | n — 1 | `tblMatchHistory` – `tblPlayer` | Hai người chơi đấu với nhau là quan hệ **n — n** giữa `tblPlayer` với chính nó; `tblMatchHistory` là **bảng trung gian** tách thành hai quan hệ 1 — n (`player_id`, `opponent_id`) |
| `MatchRecord ◇— BotPlayer` (`opponentId`, ván PvE) | n — 1 | `BotPlayer` không có bảng | Không tạo quan hệ bảng |
| Các quan hệ còn lại ở A3 | – | Ít nhất một đầu không có bảng | Không tạo quan hệ bảng |

Không có quan hệ 1 — 1 giữa các bảng, nên không cần gộp bảng.

**Bước 4 – Bổ sung khóa.**
- Khóa chính: `tblPlayer.id`, `tblMatchHistory.id`.
- Khóa ngoại: `tblMatchHistory.player_id` → `tblPlayer.id` (theo cách đặt tên `idA` / `aId` của giáo trình).
- `tblMatchHistory.opponent_id` **không** đặt khóa ngoại: với ván PvE nó chứa id bot (`bot_easy`…), với ván luyện tập để trống, mà các giá trị này không có trong bảng `tblPlayer`.
- Ràng buộc thêm: `tblPlayer.username` UNIQUE; (`match_id`, `player_id`) UNIQUE để mỗi người chỉ có 1 bản ghi cho mỗi trận.

**Bước 5 – Xét các thuộc tính gây dư thừa.**

*Thuộc tính trùng lặp:*
- `tblMatchHistory.opponent_username`, `opponent_total_score` trùng nghĩa với `tblPlayer.username` và tổng điểm (`pvp_score + pve_score`) của đối thủ. **Giữ lại** vì đây là ảnh chụp tại lúc đấu (điểm đối thủ lúc đó, không phải điểm hiện tại); với ván PvE đối thủ là bot, không có dòng nào trong `tblPlayer` để lấy ra.
- Một trận PvP có 2 dòng (mỗi người một dòng), nên `match_id`, `mode`, `secret_word`, `created_at` lặp ở cả 2 dòng, và `my_guesses` / `my_time` của người này chính là `opponent_guesses` / `opponent_time` của người kia. **Giữ lại** để lịch sử của một người đọc được bằng 1 truy vấn trên 1 bảng.

*Thuộc tính dẫn xuất:*
- `tblPlayer.total_score` = `pvp_score` + `pve_score` → **bỏ cột**.
- `tblMatchHistory.score` tính từ `result` và `mode`: thắng 1.0, hòa 0.5, thua 0.0, ván luyện tập luôn 0 → **bỏ cột**.
- `tblMatchHistory.date` là `created_at` định dạng thành chuỗi "yyyy-MM-dd HH:mm" → **bỏ cột**.
- Lớp thống kê `LeaderboardEntry` gồm toàn thuộc tính dẫn xuất → không có bảng (giống giáo trình "loại bỏ hết các bảng thống kê").

Sau bước 5 không có bảng nào chỉ còn lại một khóa ngoại, nên không bỏ bảng nào. Kết quả: 2 bảng `tblPlayer` (5 cột), `tblMatchHistory` (14 cột) như ở B1. Client không có bảng nào (B2).

### B4. Rà soát thiết kế CSDL theo checklist giáo trình (Bảng 6.4, mục 14–18)

| Mục | Câu hỏi | Kết quả | Ghi chú |
|---|---|---|---|
| 14 | Mỗi thực thể chuyển thành một bảng? | Y (có giải thích) | 2 lớp lưu bền có bảng. Lớp thống kê bị bỏ ở Bước 5 như giáo trình. `PendingInvitation`, `MatchSession`, `PlayerMatchState`, `PlayerSession` chỉ tồn tại trong RAM khi đang chơi; kết quả trận được ghi vào `tblMatchHistory`. Bot là danh sách cố định |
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

Không vẽ: `ExitBottomSheetFragment` (bảng "Thoát ván đấu?" chỉ có ở ngoại lệ 9a, biểu đồ tuần tự chỉ vẽ kịch bản chính), `LoginFragment` (đăng nhập là tiền điều kiện, không thuộc UC), `PvELobbyFragment` (UC-04), `LeaderboardFragment` (UC-06), `SingleLobbyFragment` (luyện tập, ngoài 3 UC).

**Bước 2 – Lớp giao diện.**
- Mỗi giao diện ở bước 1 thành một lớp View, giữ đúng tên lớp trong code.
- Thuộc tính là các thành phần nhận dữ liệu, hiện dữ liệu, submit (mục 3.2.3), đặt tên theo id trong file layout, kiểu `link` / `submit` / `Table` / `Label` / `Select` như Hình 4.4.
- **Thuộc tính ẩn** giữ dữ liệu trao đổi giữa các giao diện (giống `sv : Sinhvien` trong Hình 4.4): `player : OnlinePlayer` (người được mời), `invite : ReceiveInvitePayload` (lời mời nhận được), `currentInviteId` (lời mời đang mở), `resultData : GameResultData` (kết quả để hiện).
- Trang JSP của giáo trình không có phương thức. Lớp View ở đây chỉ ghi phương thức mà biểu đồ tuần tự cần **tự gọi**: `showChallengeConfirmDialog`, `renderOnlineList`, `handleIncomingInvite`, `handleGameStart`, `answer`, `showResultSheet`.

**Bước 3 – Lớp truy cập dữ liệu (DAO) và lớp điều khiển.**
- Trong giáo trình, trang JSP gọi thẳng DAO. App này gồm 2 chương trình (Android và server) nói chuyện qua TCP, nên cần thêm **lớp điều khiển** (Control, Bảng 1.3 của giáo trình) đứng giữa View và DAO. Thầy cũng yêu cầu vẽ cả client lẫn server.
  - Client: `PvPLobbyViewModel` (điều khiển sảnh), `GameViewModel` (điều khiển ván), `ClientController` (lớp điều khiển chung: gửi yêu cầu, nhận gói tin, giữ người chơi đang đăng nhập trong bộ nhớ).
  - Server: `ServerController` (nhận gói tin và xử lý: người đang online, lời mời, trận đấu).
- **DAO**: mỗi thao tác đọc / ghi dữ liệu mà kịch bản cần thành một phương thức DAO có tên, tham số, kiểu trả về:
  - Đọc danh sách người chơi, cộng điểm PvP → `PlayerDAO`.
  - Ghi lịch sử trận → `MatchHistoryDAO`.
  - Chọn từ bí mật, kiểm tra và chấm từ → `ServerWordleDictionary`.
  - Client không có DAO: trận PvP do server lưu (`MatchHistoryDAO.recordMatch`, `PlayerDAO.addPvpScore`), máy chỉ hiện dữ liệu server gửi về.
  - Giống lớp `DAO` của giáo trình: server có một lớp cha `DAO` giữ kết nối `con`; mọi DAO truy cập CSDL kế thừa lớp này (`PlayerDAO`, `MatchHistoryDAO`), đúng như `KihocDAO`, `DangkihocDAO`… kế thừa `DAO` trong giáo trình.
  - Kho từ (`ServerWordleDictionary`, `WordleDictionary`) đọc từ file, không dùng CSDL nên không kế thừa `DAO`.
- Không vẽ: `LoginViewModel` (đăng nhập), `TcpSocketClient` và `ClientConnection` (chi tiết đọc / ghi socket, gộp vào đường TCP), `DatabaseFactory` (chỉ mở kết nối CSDL lúc khởi động). Chỉ ghi các phương thức của `ClientController` / `ServerController` mà UC-03 dùng.

**Bước 4 – Lớp thực thể liên quan: lấy từ biểu đồ chung (mục A), giữ nguyên quan hệ.**
- `OnlinePlayer` (một dòng trong sảnh) và lớp cha `GameOpponent` (đối thủ; `GameViewModel.initPvpGame` nhận kiểu này), `Player` (người chơi, điểm), `PlayerSession` (phiên online), `PendingInvitation` (lời mời), `MatchSession`, `PlayerMatchState` (trận và trạng thái từng người), `MatchRecord` (kết quả trận do server lưu).
- Không có: `BotPlayer` (chỉ dùng ở PvE), `LeaderboardEntry` (UC-06).
- `GuessResult`, `GameResultData` là lớp phụ trợ, không phải thực thể (mục A4).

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

### C2. Biểu đồ lớp thiết kế

> **Cách vẽ:** chia biểu đồ thành 3 package giống code: `client` (ứng dụng Android), `server` và `shared` (module `:shared`, chứa lớp thực thể dùng chung). Các lớp xếp trong package của mình theo tầng View → Control → DAO → Entity. Giữa `client` và `server` chỉ có đường `ClientController – ServerController (TCP)`; các đường còn lại đi sang thực thể trong `shared`. D2, E2 chia y như vậy.
>
> **Lớp XML layout (vẽ phía trên các lớp View, nối Association):** `fragment_menu.xml` – MenuFragment · `fragment_pvp_lobby.xml` – PvPLobbyFragment · `dialog_challenge_confirm.xml` – ChallengeConfirmDialog · `activity_main.xml` – MainActivity · `dialog_incoming_invite.xml` – IncomingInviteDialog · `fragment_game.xml` – GameFragment · `bottom_sheet_result.xml` – ResultBottomSheetFragment. Thuộc tính lấy ở mục [Lớp XML layout](#lớp-xml-layout-file-giao-diện-nối-với-lớp-view).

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
updateSelfScore(score : Double)
fetchHistory()
```

**DAO (truy cập dữ liệu)**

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

**Entity (dùng chung, module `:shared` – vẽ trong package `shared`):** GameOpponent · OnlinePlayer · Player · MatchRecord

(`OnlinePlayer` chỉ ghi `pvpScore`, `status`; `id`, `username`, `totalScore` nằm ở lớp cha `GameOpponent`, như mục A2.)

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

**PlayerDAO (DAO – kế thừa `DAO`, truy vấn bảng `tblPlayer`)**
```
PlayerDAO()
getAllPlayers() : List<Player>
findById(id : String) : Player
addPvpScore(playerId : String, scoreDelta : Double) : Player
```

**MatchHistoryDAO (DAO – kế thừa `DAO`, truy vấn bảng `tblMatchHistory`)**
```
MatchHistoryDAO()
recordMatch(record : MatchRecord) : Boolean
```

**Entity (server):** PlayerSession · PendingInvitation · MatchSession · PlayerMatchState

Enum `MatchStatus` chỉ hiện ở kiểu thuộc tính `status : MatchStatus`, không nối (xem mục A2).

> **Kế thừa (generalization, nét liền, tam giác rỗng ở lớp cha).** Chỉ server có lớp `DAO` (client không có CSDL); trong phần chữ ghi `server::DAO` cho rõ package:
> - Package `server`: `PlayerDAO —▷ server::DAO`, `MatchHistoryDAO —▷ server::DAO`, giống `KihocDAO —▷ DAO` của giáo trình.
>
> Lớp `DAO` giữ kết nối `con` giống lớp `DAO` có `con : Connection` của giáo trình: kết nối do `DatabaseFactory.init()` mở.

**Đường nối**

| Nhóm | Các cặp |
|---|---|
| DAO – DAO (kế thừa, server) | `PlayerDAO` —▷ `server::DAO` · `MatchHistoryDAO` —▷ `server::DAO` |
| View – View | MenuFragment – PvPLobbyFragment · PvPLobbyFragment – ChallengeConfirmDialog · MainActivity – IncomingInviteDialog · MainActivity – GameFragment · GameFragment – ResultBottomSheetFragment · ResultBottomSheetFragment – MainActivity · MainActivity – PvPLobbyFragment |
| View – Control | PvPLobbyFragment – PvPLobbyViewModel · GameFragment – GameViewModel · ResultBottomSheetFragment – GameViewModel · MainActivity – ClientController · IncomingInviteDialog – ClientController |
| Control – Control | PvPLobbyViewModel – ClientController · GameViewModel – ClientController · ClientController – ServerController (TCP) |
| Control – DAO | ServerController – PlayerDAO · ServerController – ServerWordleDictionary · ServerController – MatchHistoryDAO |
| View – Entity | PvPLobbyFragment – OnlinePlayer · ChallengeConfirmDialog – OnlinePlayer · GameFragment – OnlinePlayer · ResultBottomSheetFragment – GameResultData |
| Control/DAO – Entity | GameViewModel – GameOpponent · ServerController – PlayerSession · ServerController – PendingInvitation · ServerController – MatchSession · ServerController – PlayerMatchState · ServerController – MatchRecord · PlayerDAO – Player · MatchHistoryDAO – MatchRecord · ClientController – OnlinePlayer · ClientController – Player · GameViewModel – GameResultData · GameViewModel – GuessResult |
| Entity – Entity | MatchSession ◆— PlayerMatchState (playerA, playerB, winner) · PlayerMatchState ◇— Player (player) · PendingInvitation ◇— PlayerSession (inviter, target) · PlayerSession ◇— Player (player) · MatchRecord ◇— Player (playerId, opponentId) · OnlinePlayer —▷ GameOpponent |

> **Mũi tên giữa server và client:** server gửi gói tin về client (`RECEIVE_INVITE`, `GAME_START`, `GUESS_RESULT`, `MATCH_END`…). Trên biểu đồ tuần tự, các mũi tên này đi từ ServerController tới ClientController hoặc GameViewModel (GameViewModel nghe gói tin của trận qua `ClientController.incomingMessages`). Tất cả đều chạy qua một đường nối duy nhất `ClientController – ServerController (TCP)` ở bảng trên, nên **không vẽ thêm đường nối trực tiếp** giữa lớp server và lớp client trong biểu đồ lớp.

### C3. Biểu đồ tuần tự – Thách đấu, chơi và kết thúc trận

**Lifeline:** Player (actor) · MenuFragment · PvPLobbyFragment · ChallengeConfirmDialog · MainActivity · IncomingInviteDialog · GameFragment · ResultBottomSheetFragment · PvPLobbyViewModel · GameViewModel · ClientController · ServerController · ServerWordleDictionary · PlayerDAO · MatchHistoryDAO · Player · OnlinePlayer · PlayerSession · PendingInvitation · MatchSession · PlayerMatchState · MatchRecord · GuessResult · Opponent (actor)

*(MainActivity có mặt trên cả hai máy: trên máy Opponent nó mở IncomingInviteDialog, trên máy Player nó chuyển sang GameFragment khi nhận GAME_START. `Player` không kèm "(actor)" là lớp thực thể Player.)*

> **Cột "Loại mũi tên (công cụ VP)"** ghi đúng tên công cụ cần chọn trong thanh công cụ biểu đồ tuần tự của Visual Paradigm:
> - **Call Message**: nét liền, đầu tam giác đặc. Gọi đồng bộ, bên gọi chờ kết quả. Thao tác của actor (click, gõ phím) cũng dùng Call Message.
> - **Self Message**: mũi tên vòng về chính lifeline đó (lớp tự gọi hàm của mình).
> - **Reply Message**: nét đứt. Trả kết quả về đúng nơi đã gọi; "hiển thị" cho actor là Reply Message khi nó đáp lại thao tác của chính actor đó.
> - **Send Message (TCP)**: nét liền, đầu mũi tên mở (bất đồng bộ). Gửi gói tin qua TCP rồi chạy tiếp, không chờ; gồm mọi gói client gửi lên và các gói server tự gửi xuống (RECEIVE_INVITE, GAME_START, MATCH_END) vì chúng không trả lời một yêu cầu của chính máy đó.
> - **Reply Message (TCP)**: nét đứt. Gói server trả lời đúng yêu cầu vừa gửi từ cùng máy (ALL_PLAYERS_RESPONSE, GUESS_RESULT, HISTORY_RESPONSE, LEADERBOARD_RESPONSE, PVE_MATCH_RESULT_ACK).
> - **Send Message** tới actor: màn tự hiện ra cho actor chưa thao tác gì, ví dụ bước 58 hộp thoại lời mời hiện trên máy Opponent, bước 98 màn chơi mở trên máy Player khi Opponent vừa đồng ý.
>
> Chữ "(TCP)" chỉ để nhắc mũi tên này đi qua mạng giữa client và server; trên VP vẫn chọn đúng công cụ Send Message / Reply Message, và ghi tên gói tin trên nhãn mũi tên.

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 1 | Player (actor) → MenuFragment | click Người vs Người (cardPvp) | Call Message | Người chơi mở sảnh đối kháng |
| 2 | MenuFragment → PvPLobbyFragment | gọi | Call Message | Mở sảnh đối kháng |
| 3 | PvPLobbyFragment → PvPLobbyViewModel | gọi | Call Message | Nhờ PvPLobbyViewModel tải dữ liệu của sảnh |
| 4 | PvPLobbyViewModel ↺ | loadData() | Self Message | Tải dữ liệu của sảnh: lấy người chơi đang đăng nhập, rồi nhờ ClientController làm mới danh sách người chơi (và lịch sử đấu, không vẽ) |
| 5 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController lấy người chơi đang đăng nhập (giữ trong bộ nhớ) |
| 6 | ClientController ↺ | getSessionPlayer() | Self Message | Lấy người chơi đang đăng nhập; ClientController giữ sẵn trong bộ nhớ từ lúc đăng nhập (không đọc CSDL) |
| 7 | ClientController → PvPLobbyViewModel | trả về | Reply Message | Trả người chơi (Player) về PvPLobbyViewModel |
| 8 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tên và mật khẩu đã băm giữ trong bộ nhớ), rồi gửi yêu cầu danh sách người chơi và lịch sử đấu |
| 9 | ClientController ↺ | connectSession() | Self Message | Bảo đảm đã đăng nhập với server (chưa thì đăng nhập lại bằng tên và mật khẩu đã băm giữ trong bộ nhớ), rồi gửi yêu cầu danh sách người chơi và lịch sử đấu |
| 10 | ClientController ↺ | fetchAllPlayers() | Self Message | Gửi yêu cầu lấy danh sách mọi người chơi kèm trạng thái online |
| 11 | ClientController → ServerController | gọi (ALL_PLAYERS_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu danh sách mọi người chơi |
| 12 | ServerController ↺ | handleAllPlayersRequest() | Self Message | Xử lý yêu cầu danh sách người chơi |
| 13 | ServerController → PlayerDAO | gọi | Call Message | Nhờ PlayerDAO đọc mọi người chơi trong tblPlayer của server |
| 14 | PlayerDAO ↺ | getAllPlayers() | Self Message | Đọc mọi người chơi trong tblPlayer của server |
| 15 | PlayerDAO → Player | gọi | Call Message | Đưa dữ liệu sang lớp Player để đóng gói |
| 16 | Player ↺ | Player() | Self Message | Đóng gói mỗi dòng tblPlayer thành đối tượng người chơi |
| 17 | Player → PlayerDAO | trả về | Reply Message | Trả đối tượng Player vừa đóng gói về PlayerDAO |
| 18 | PlayerDAO → ServerController | trả về | Reply Message | Trả kết quả của getAllPlayers() về ServerController |
| 19 | ServerController ↺ | getPlayerSession() (trạng thái online của từng người) | Self Message | Lấy phiên online để biết người chơi có online không, rảnh hay bận (trạng thái online của từng người) |
| 20 | ServerController → PlayerSession | gọi | Call Message | Lấy phiên online có sẵn trong bộ nhớ server (`playerSessions`, tạo lúc đăng nhập); không đọc CSDL nên không đóng gói |
| 21 | PlayerSession → ServerController | trả về | Reply Message | Trả phiên online (trạng thái, điểm) về ServerController |
| 22 | ServerController → ClientController | trả về (ALL_PLAYERS_RESPONSE) | Reply Message (TCP) | Server gửi về danh sách người chơi kèm điểm và trạng thái online |
| 23 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 24 | ClientController → OnlinePlayer | gọi | Call Message | Đưa dữ liệu sang lớp OnlinePlayer để đóng gói |
| 25 | OnlinePlayer ↺ | OnlinePlayer() | Self Message | Đóng gói người chơi nhận được thành đối tượng OnlinePlayer |
| 26 | OnlinePlayer → ClientController | trả về | Reply Message | Trả đối tượng OnlinePlayer vừa đóng gói về ClientController |
| 27 | ClientController → PvPLobbyViewModel | trả về | Reply Message | Chuyển dữ liệu của gói ALL_PLAYERS_RESPONSE về PvPLobbyViewModel |
| 28 | PvPLobbyViewModel → PvPLobbyFragment | trả về | Reply Message | Trả kết quả của loadData() về PvPLobbyFragment |
| 29 | PvPLobbyFragment ↺ | renderOnlineList() | Self Message | Vẽ danh sách người chơi với nút MỜI / BẬN / OFFLINE |
| 30 | PvPLobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy sảnh đối kháng: số người online, thống kê PvP, danh sách người chơi, lịch sử |
| 31 | Player (actor) → PvPLobbyFragment | click MỜI (btnAction) | Call Message | Người chơi chọn người muốn thách đấu |
| 32 | PvPLobbyFragment ↺ | showChallengeConfirmDialog() | Self Message | Mở hộp thoại xác nhận thách đấu với người vừa chọn |
| 33 | PvPLobbyFragment → ChallengeConfirmDialog | gọi | Call Message | Mở hộp thoại xác nhận thách đấu |
| 34 | ChallengeConfirmDialog → Player (actor) | hiển thị | Reply Message | Hiện hộp thoại "Thách đấu {tên}?" với nút HỦY / THÁCH ĐẤU |
| 35 | Player (actor) → ChallengeConfirmDialog | click Thách đấu (btnConfirmSend) | Call Message | Người chơi xác nhận gửi lời mời |
| 36 | ChallengeConfirmDialog → PvPLobbyFragment | trả về (người được mời) | Reply Message | Trả về PvPLobbyFragment: người được mời |
| 37 | PvPLobbyFragment → PvPLobbyViewModel | gọi | Call Message | Nhờ PvPLobbyViewModel bắt đầu gửi lời mời và bật dải chờ phản hồi |
| 38 | PvPLobbyViewModel ↺ | sendInvite() | Self Message | Bắt đầu gửi lời mời và bật dải chờ phản hồi |
| 39 | PvPLobbyViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi gói lời mời thách đấu lên server |
| 40 | ClientController ↺ | sendInvite() | Self Message | Gửi gói lời mời thách đấu lên server |
| 41 | ClientController → ServerController | gọi (SEND_INVITE) | Send Message (TCP) | Gửi lời mời thách đấu (id người được mời) lên server |
| 42 | ClientController → PvPLobbyViewModel | trả về | Reply Message | Trả kết quả của sendInvite() về PvPLobbyViewModel |
| 43 | PvPLobbyViewModel → PvPLobbyFragment | trả về | Reply Message | Trả kết quả của sendInvite() về PvPLobbyFragment |
| 44 | PvPLobbyFragment → Player (actor) | hiển thị (dải "Đang chờ phản hồi") | Reply Message | Hiện dải "Đang chờ phản hồi..." và nút HỦY LỜI MỜI |
| 45 | ServerController ↺ | sendInvite() | Self Message | Kiểm tra hai người rồi tạo lời mời |
| 46 | ServerController ↺ | getPlayerSession() (người mời và người được mời) | Self Message | Lấy phiên online để biết người chơi có online không, rảnh hay bận (người mời và người được mời) |
| 47 | ServerController → PlayerSession | gọi | Call Message | Lấy phiên online có sẵn trong bộ nhớ server (`playerSessions`, tạo lúc đăng nhập); không đọc CSDL nên không đóng gói |
| 48 | PlayerSession → ServerController | trả về | Reply Message | Trả phiên online (trạng thái, điểm) về ServerController |
| 49 | ServerController ↺ | getMatchForPlayer() (người được mời có đang trong trận không) | Self Message | Kiểm tra người đó có đang trong trận nào không (người được mời có đang trong trận không) |
| 50 | ServerController → PendingInvitation | gọi | Call Message | Đưa dữ liệu sang lớp PendingInvitation để đóng gói |
| 51 | PendingInvitation ↺ | PendingInvitation() | Self Message | Tạo lời mời đang chờ (người mời, người được mời, hẹn giờ 15 giây) |
| 52 | PendingInvitation → ServerController | trả về | Reply Message | Trả đối tượng PendingInvitation vừa đóng gói về ServerController |
| 53 | ServerController → ClientController | gọi (RECEIVE_INVITE, tới máy Opponent) | Send Message (TCP) | Server chuyển lời mời tới máy người được mời (tới máy Opponent) |
| 54 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 55 | ClientController → MainActivity | gọi | Call Message | Chuyển gói RECEIVE_INVITE vừa nhận tới MainActivity để xử lý |
| 56 | MainActivity ↺ | handleIncomingInvite() | Self Message | Nhận lời mời và mở hộp thoại lời mời |
| 57 | MainActivity → IncomingInviteDialog | gọi | Call Message | Mở hộp thoại lời mời |
| 58 | IncomingInviteDialog → Opponent (actor) | hiển thị | Send Message | Máy đối thủ hiện hộp thoại "{tên} muốn thách đấu bạn!" với nút TỪ CHỐI / CHẤP NHẬN |
| 59 | Opponent (actor) → IncomingInviteDialog | click Chấp nhận (btnInviteAccept) | Call Message | Đối thủ đồng ý vào trận |
| 60 | IncomingInviteDialog ↺ | answer() | Self Message | Xử lý câu trả lời của người được mời |
| 61 | IncomingInviteDialog → ClientController | gọi | Call Message | Nhờ ClientController gửi gói đồng ý lời mời lên server |
| 62 | ClientController ↺ | acceptInvite() | Self Message | Gửi gói đồng ý lời mời lên server |
| 63 | ClientController → ServerController | gọi (RESPOND_INVITE) | Send Message (TCP) | Gửi câu trả lời lời mời lên server |
| 64 | ServerController ↺ | respondInvite() | Self Message | Xử lý câu trả lời lời mời |
| 65 | ServerController ↺ | markPlayersBusyIfIdle() | Self Message | Đặt cả hai người sang bận nếu cả hai đang rảnh |
| 66 | ServerController → PlayerSession | gọi (đặt cả hai sang busy) | Call Message | Đổi trạng thái trong phiên online có sẵn của cả hai người sang busy |
| 67 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 68 | ServerController ↺ | createMatch() | Self Message | Tạo trận mới cho hai người |
| 69 | ServerController → ServerWordleDictionary | gọi | Call Message | Nhờ ServerWordleDictionary chọn ngẫu nhiên một từ bí mật 5 chữ |
| 70 | ServerWordleDictionary ↺ | getRandomWord() | Self Message | Chọn ngẫu nhiên một từ bí mật 5 chữ |
| 71 | ServerWordleDictionary → ServerController | trả về | Reply Message | Trả kết quả của getRandomWord() về ServerController |
| 72 | ServerController → PlayerMatchState | gọi | Call Message | Đưa dữ liệu sang lớp PlayerMatchState để đóng gói |
| 73 | PlayerMatchState ↺ | PlayerMatchState() (playerA, playerB) | Self Message | Tạo trạng thái trong trận cho từng người (playerA, playerB) |
| 74 | PlayerMatchState → ServerController | trả về | Reply Message | Trả đối tượng PlayerMatchState vừa đóng gói về ServerController |
| 75 | ServerController → MatchSession | gọi | Call Message | Đưa dữ liệu sang lớp MatchSession để đóng gói |
| 76 | MatchSession ↺ | MatchSession() | Self Message | Đóng gói trận mới: mã trận, từ bí mật, hai trạng thái người chơi |
| 77 | MatchSession → ServerController | trả về | Reply Message | Trả đối tượng MatchSession vừa đóng gói về ServerController |
| 78 | ServerController → ClientController | trả về (GAME_START, gửi cho cả hai máy) | Send Message (TCP) | Server báo trận bắt đầu (mã trận, đối thủ, thời gian mỗi lượt) cho cả hai máy (gửi cho cả hai máy) |
| 79 | ServerController ↺ | startPlayerTimer() (cho cả hai người) | Self Message | Bật đồng hồ 30 giây phía server cho lượt đầu của cả hai người; hết giờ mà chưa đoán thì lượt đó bị tính là đã dùng |
| 80 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 81 | ClientController → MainActivity | trả về | Reply Message | Chuyển dữ liệu của gói GAME_START về MainActivity |
| 82 | MainActivity ↺ | handleGameStart() | Self Message | Nhận lệnh bắt đầu trận và chuẩn bị chuyển sang màn chơi |
| 83 | MainActivity → ClientController | gọi (chuyển sang màn chơi) | Call Message | Nhờ ClientController báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) (chuyển sang màn chơi) |
| 84 | ClientController ↺ | setPlayerStatus() | Self Message | Báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 85 | ClientController → ServerController | gọi (SET_PLAYER_STATUS = busy) | Send Message (TCP) | Báo server trạng thái mới của người chơi: busy |
| 86 | ServerController ↺ | handleSetPlayerStatus() | Self Message | Nhận gói báo trạng thái busy của máy Player |
| 87 | ServerController ↺ | setPlayerStatus() | Self Message | Ghi trạng thái busy cho người chơi |
| 88 | ServerController → PlayerSession | gọi (status = busy) | Call Message | Đổi trạng thái trong phiên online có sẵn sang busy |
| 89 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 90 | MainActivity → GameFragment | gọi | Call Message | Mở màn chơi |
| 91 | GameFragment → OnlinePlayer | gọi (đối thủ của ván) | Call Message | Đưa dữ liệu sang lớp OnlinePlayer để đóng gói (đối thủ của ván) |
| 92 | OnlinePlayer ↺ | OnlinePlayer() | Self Message | Đóng gói người chơi nhận được thành đối tượng OnlinePlayer |
| 93 | OnlinePlayer → GameFragment | trả về | Reply Message | Trả đối tượng OnlinePlayer vừa đóng gói về GameFragment |
| 94 | GameFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel chuẩn bị ván PvP: lưu mã trận, đối thủ, thời gian mỗi lượt, bật đồng hồ 30 giây |
| 95 | GameViewModel ↺ | initPvpGame() | Self Message | Chuẩn bị ván PvP: lưu mã trận, đối thủ, thời gian mỗi lượt, bật đồng hồ 30 giây |
| 96 | GameViewModel ↺ | startPvpVisualTimer() | Self Message | Bật đồng hồ 30 giây đếm ngược trên màn cho lượt đầu |
| 97 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của initPvpGame() về GameFragment |
| 98 | GameFragment → Player (actor) | hiển thị | Send Message | Hiện màn chơi: đối thủ, đồng hồ 30 giây, hai bảng, bàn phím |

**loop** [chưa kết thúc trận]:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 99 | Player (actor) → GameFragment | gõ 5 chữ, click ENTER (keyboardView) | Call Message | Người chơi gửi một lượt đoán |
| 100 | GameFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel xử lý phím vừa bấm; ENTER thì gửi từ đang gõ |
| 101 | GameViewModel ↺ | handleKey() | Self Message | Xử lý phím vừa bấm; ENTER thì gửi từ đang gõ |
| 102 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi từ đoán lên server |
| 103 | ClientController ↺ | submitGuess() | Self Message | Gửi từ đoán lên server |
| 104 | ClientController → ServerController | gọi (SUBMIT_GUESS) | Send Message (TCP) | Gửi từ đoán (mã trận, từ) lên server |
| 105 | ServerController ↺ | submitGuess() | Self Message | Xử lý từ đoán của người chơi |
| 106 | ServerController → ServerWordleDictionary | gọi | Call Message | Nhờ ServerWordleDictionary kiểm tra từ có trong từ điển không |
| 107 | ServerWordleDictionary ↺ | isValidGuess() | Self Message | Kiểm tra từ có trong từ điển không |
| 108 | ServerWordleDictionary → ServerController | trả về | Reply Message | Trả kết quả của isValidGuess() về ServerController |
| 109 | ServerController → ServerWordleDictionary | gọi | Call Message | Nhờ ServerWordleDictionary chấm màu từng ô của từ đoán so với từ bí mật |
| 110 | ServerWordleDictionary ↺ | checkGuess() | Self Message | Chấm màu từng ô của từ đoán so với từ bí mật |
| 111 | ServerWordleDictionary → ServerController | trả về | Reply Message | Trả kết quả của checkGuess() về ServerController |
| 112 | ServerController → PlayerMatchState | gọi | Call Message | Nhờ đối tượng PlayerMatchState lưu từ vừa đoán và màu từng ô vào trạng thái của người chơi |
| 113 | PlayerMatchState ↺ | guesses.add(), results.add() | Self Message | Lưu từ vừa đoán và màu từng ô vào trạng thái của người chơi |
| 114 | PlayerMatchState → ServerController | trả về | Reply Message | Trả trạng thái đã cập nhật về ServerController |
| 115 | ServerController → ClientController | trả về (GUESS_RESULT) | Reply Message (TCP) | Server gửi về kết quả chấm màu của lượt đoán |
| 116 | ClientController → GameViewModel | trả về | Reply Message | Chuyển dữ liệu của gói GUESS_RESULT về GameViewModel |
| 117 | GameViewModel ↺ | handlePvpMessage() | Self Message | Xử lý gói tin của trận và cập nhật màn chơi |
| 118 | GameViewModel → GuessResult | gọi | Call Message | Đưa dữ liệu sang lớp GuessResult để đóng gói |
| 119 | GuessResult ↺ | GuessResult() | Self Message | Đóng gói từ đoán và màu 5 ô thành một hàng của bảng |
| 120 | GuessResult → GameViewModel | trả về | Reply Message | Trả đối tượng GuessResult vừa đóng gói về GameViewModel |
| 121 | GameViewModel ↺ | startPvpVisualTimer() | Self Message | Bật lại đồng hồ 30 giây trên màn cho lượt tiếp theo (khi chưa đoán đúng và còn lượt) |
| 122 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của handlePvpMessage() về GameFragment |
| 123 | GameFragment → Player (actor) | hiển thị | Reply Message | Hiện hàng vừa đoán với màu từng ô |
| 124 | ServerController ↺ | sendOpponentProgress() | Self Message | Tạo gói tiến độ của người vừa đoán (số lượt, màu 5 ô, không có chữ) để báo cho đối thủ |
| 125 | ServerController → ClientController | gọi (OPPONENT_PROGRESS, tới máy Opponent) | Send Message (TCP) | Gửi tiến độ của Player tới máy Opponent |
| 126 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về (trên máy Opponent) và chuyển tới nơi xử lý |
| 127 | ClientController → GameViewModel | trả về | Reply Message | Chuyển dữ liệu của gói OPPONENT_PROGRESS về GameViewModel trên máy Opponent |
| 128 | GameViewModel ↺ | handlePvpMessage() | Self Message | Xử lý gói tiến độ của đối thủ |
| 129 | GameViewModel → GuessResult | gọi | Call Message | Đưa màu 5 ô sang lớp GuessResult để đóng gói |
| 130 | GuessResult ↺ | GuessResult() (chỉ có màu, không có chữ) | Self Message | Đóng gói một hàng của bảng đối thủ: 5 ô màu, chữ để trống |
| 131 | GuessResult → GameViewModel | trả về | Reply Message | Trả đối tượng GuessResult vừa đóng gói về GameViewModel |
| 132 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của handlePvpMessage() về GameFragment |
| 133 | GameFragment → Opponent (actor) | hiển thị (bảng đối thủ thêm một hàng màu) | Send Message | Máy Opponent thấy bảng của Player thêm một hàng màu (không thấy chữ) |
| 134 | ServerController → MatchSession | gọi | Call Message | Nhờ đối tượng MatchSession kiểm tra trận đã đủ điều kiện kết thúc chưa |
| 135 | MatchSession ↺ | shouldFinish() | Self Message | Kiểm tra trận đã đủ điều kiện kết thúc chưa |
| 136 | MatchSession → ServerController | trả về | Reply Message | Trả kết quả của shouldFinish() về ServerController |
| 137 | ServerController ↺ | startPlayerTimer() (khi trận chưa kết thúc) | Self Message | Bật lại đồng hồ 30 giây phía server cho lượt tiếp theo của người vừa đoán |

**end loop**. Khi `shouldFinish() = true`:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 138 | ServerController ↺ | finishMatch() | Self Message | Kết thúc trận: ghi lịch sử, cộng điểm, báo kết quả cho hai máy |
| 139 | ServerController → MatchSession | gọi | Call Message | Nhờ đối tượng MatchSession xác định kết quả trận: ai thắng hay hòa |
| 140 | MatchSession ↺ | determineResult() | Self Message | Xác định kết quả trận: ai thắng hay hòa |
| 141 | MatchSession → ServerController | trả về | Reply Message | Trả kết quả của determineResult() về ServerController |
| 142 | ServerController ↺ | cancelPlayerTimer() (cả hai người) | Self Message | Tắt đồng hồ lượt của cả hai người vì trận đã kết thúc |
| 143 | ServerController ↺ | setPlayerStatus() (vẫn busy khi xem kết quả) | Self Message | Giữ busy cho người đang xem bảng kết quả (người đã rời trận thì về idle) |
| 144 | ServerController → PlayerSession | gọi | Call Message | Ghi trạng thái vào phiên online có sẵn của từng người |
| 145 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 146 | ServerController → MatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp MatchRecord để đóng gói |
| 147 | MatchRecord ↺ | MatchRecord() (2 bản ghi, mỗi người một) | Self Message | Đóng gói kết quả trận thành bản ghi lịch sử (2 bản ghi, mỗi người một) |
| 148 | MatchRecord → ServerController | trả về | Reply Message | Trả đối tượng MatchRecord vừa đóng gói về ServerController |
| 149 | ServerController → MatchHistoryDAO | gọi | Call Message | Nhờ MatchHistoryDAO ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 150 | MatchHistoryDAO ↺ | recordMatch() | Self Message | Ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 151 | MatchHistoryDAO → ServerController | trả về | Reply Message | Trả kết quả của recordMatch() về ServerController |
| 152 | ServerController → PlayerDAO | gọi | Call Message | Nhờ PlayerDAO cộng điểm PvP trong tblPlayer (thắng 1, hòa 0,5) |
| 153 | PlayerDAO ↺ | addPvpScore() (người thắng; hòa thì cả hai) | Self Message | Cộng điểm PvP trong tblPlayer (thắng 1, hòa 0,5) (người thắng; hòa thì cả hai) |
| 154 | PlayerDAO → ServerController | trả về | Reply Message | Trả kết quả của addPvpScore() về ServerController |
| 155 | ServerController ↺ | updatePlayerScores() | Self Message | Cập nhật điểm mới vào phiên online của người chơi |
| 156 | ServerController → PlayerSession | gọi | Call Message | Ghi điểm mới vào phiên online có sẵn trong bộ nhớ (`pvpScore`, `pveScore`, `totalScore`) |
| 157 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 158 | ServerController → ClientController | trả về (MATCH_END) | Send Message (TCP) | Server báo trận kết thúc: người thắng, từ bí mật, điểm mới |
| 159 | ClientController → GameViewModel | trả về | Reply Message | Chuyển dữ liệu của gói MATCH_END về GameViewModel |
| 160 | GameViewModel ↺ | handlePvpMessage() | Self Message | Xử lý gói tin của trận và cập nhật màn chơi |
| 161 | GameViewModel ↺ | saveResultAndFinalize() | Self Message | Chốt kết quả ván ở tầng màn chơi: tính điểm ván; trận PvP đã được server lưu nên máy không lưu gì |
| 162 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController cập nhật điểm và lịch sử theo kết quả server vừa gửi |
| 163 | ClientController ↺ | updateSelfScore() | Self Message | Ghi tổng điểm mới (yourTotalScore của MATCH_END) vào người chơi đang đăng nhập trong bộ nhớ |
| 164 | ClientController ↺ | fetchHistory() | Self Message | Gửi yêu cầu lấy lại lịch sử đấu, vì trận vừa chơi đã được server lưu |
| 165 | ClientController → ServerController | gọi (HISTORY_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu lịch sử đấu của mình |
| 166 | ClientController → GameViewModel | trả về | Reply Message | Trả kết quả của updateSelfScore(), fetchHistory() về GameViewModel |
| 167 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của saveResultAndFinalize() về GameFragment |
| 168 | GameFragment ↺ | showResultSheet() | Self Message | Mở bảng kết quả của ván |
| 169 | GameFragment → ResultBottomSheetFragment | gọi | Call Message | Mở bảng kết quả |
| 170 | ResultBottomSheetFragment → Player (actor) | hiển thị | Reply Message | Hiện bảng kết quả: thắng / hòa / thua, từ bí mật, điểm, số lượt, thời gian |
| 171 | Player (actor) → ResultBottomSheetFragment | click VỀ MENU (btnBackMenu) | Call Message | Người chơi rời bảng kết quả, quay lại màn trước |
| 172 | ResultBottomSheetFragment → GameViewModel | gọi | Call Message | Nhờ GameViewModel rời trận khi người chơi bấm VỀ MENU |
| 173 | GameViewModel ↺ | leaveMatch() | Self Message | Rời trận khi người chơi bấm VỀ MENU |
| 174 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi gói báo rời trận lên server |
| 175 | ClientController ↺ | leaveMatch() | Self Message | Gửi gói báo rời trận lên server |
| 176 | ClientController → ServerController | gọi (LEAVE_MATCH) | Send Message (TCP) | Báo server mình rời trận |
| 177 | ServerController ↺ | leaveMatch() | Self Message | Xử lý người chơi rời trận đã kết thúc |
| 178 | ServerController ↺ | setPlayerStatus() (idle) | Self Message | Đặt người vừa rời trận về idle |
| 179 | ServerController → PlayerSession | gọi (đặt lại idle) | Call Message | Đổi trạng thái trong phiên online có sẵn của người chơi về idle |
| 180 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 181 | ResultBottomSheetFragment → MainActivity | gọi (quay lại màn trước khi vào trận) | Call Message | Nhờ MainActivity quay lại màn trước khi vào trận |
| 182 | MainActivity → ClientController | gọi | Call Message | Nhờ ClientController báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 183 | ClientController ↺ | setPlayerStatus() | Self Message | Báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 184 | ClientController → ServerController | gọi (SET_PLAYER_STATUS = idle) | Send Message (TCP) | Báo server trạng thái mới của người chơi: idle |
| 185 | ServerController ↺ | handleSetPlayerStatus() | Self Message | Nhận gói báo trạng thái idle của máy Player |
| 186 | ServerController ↺ | setPlayerStatus() | Self Message | Ghi trạng thái idle cho người chơi |
| 187 | ServerController → PlayerSession | gọi (status = idle) | Call Message | Đổi trạng thái trong phiên online có sẵn sang idle |
| 188 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 189 | MainActivity → PvPLobbyFragment | gọi | Call Message | Mở sảnh đối kháng |
| 190 | PvPLobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy sảnh đối kháng: số người online, thống kê PvP, danh sách người chơi, lịch sử |

**alt** tại bước 59: *[Từ chối]* Opponent click Từ chối (btnInviteReject) → IncomingInviteDialog ↺ answer() → gọi ClientController ↺ rejectInvite() → gọi ServerController (RESPOND_INVITE) → ServerController ↺ respondInvite() → trả về ClientController (INVITE_RESULT, tới máy Player) ↺ handleIncomingMessage() → PvPLobbyViewModel → PvPLobbyFragment hiển thị "Đối thủ đã từ chối lời mời."

*Ghi chú (đúng như code chạy):*
- *Bước 41, 63, 104, 176 (và mọi mũi tên ClientController → ServerController): gửi gói tin qua TCP là **gửi bất đồng bộ**. `sendToServer()` ghi gói lên socket rồi trả về ngay, không chờ server trả lời. Vì vậy sau bước 41, client đi tiếp ở bước 42–44 (hiện dải chờ), còn server xử lý song song từ bước 45. Trên Visual Paradigm vẽ các mũi tên này là **Asynchronous Message** (đầu mũi tên mở), không có mũi tên trả về trực tiếp; câu trả lời của server là một gói tin riêng đi ngược lại (ví dụ RECEIVE_INVITE, GAME_START).*
- *Bước 38: `sendInvite()` kiểm tra lại trạng thái của Opponent trong danh sách online mới nhất. Nếu Opponent đã bận hoặc offline (đổi trong lúc hộp thoại còn mở) thì hàm trả về lý do (`target_busy` / `target_offline`), không gửi gói (bỏ bước 39–44), và sảnh hiện thông báo tương ứng (ngoại lệ 4a của S2). Khi gửi được, hàm trả về rỗng (`null`) và sảnh mới hiện "Đã gửi lời mời tới {tên}...".*
- *Bước 9: `connectSession()` còn gửi `HISTORY_REQUEST` để hiện lịch sử PvP (không thuộc chức năng cá nhân nên không vẽ).*
- *Bước 83: mỗi lần chuyển màn, MainActivity báo trạng thái cho server (màn chơi → busy, các màn khác → idle); `setPlayerStatus()` chỉ gửi khi trạng thái đổi, nên lúc mở sảnh (đang idle) không có gói nào.*
- *Bước 95: `initPvpGame()` còn chạy nền `getSessionPlayer()` (lấy người chơi trong bộ nhớ như bước 6) và `listenToPvpNetworkMessages()` để GameViewModel nghe các gói của trận qua `ClientController.incomingMessages` (vì vậy các mũi tên gói trận đi từ ClientController tới GameViewModel).*
- *Bước 189: khi sảnh hiện lại, `PvPLobbyFragment.onResume()` gọi lại `loadData()` (như bước 3–30).*
- *`GAME_START` (bước 78) và `MATCH_END` (bước 158) được gửi riêng cho từng máy (`sendGameStart()`, `sendMatchEnd()` gọi hai lần); vẽ gộp thành một mũi tên ghi "gửi cho cả hai máy".*
- *Trận PvP do server lưu và cộng điểm (`recordMatch()`, `addPvpScore()`); máy không lưu gì. Sau `fetchHistory()`, server trả `HISTORY_RESPONSE` và `ClientController` cập nhật lịch sử trong bộ nhớ; xem lịch sử không thuộc chức năng cá nhân nên không vẽ tiếp.*
- *Thông điệp 113, 135, 140 là thao tác trên entity có trong code (`guesses.add`, `shouldFinish()`, `determineResult()`).*

*Các việc chạy nền của server **không vẽ thành mũi tên** (đúng như code, lược bỏ cho gọn theo giáo trình mục 4.3.2):*
- *`broadcastOnlinePlayersUpdate()`: gửi `ONLINE_PLAYERS_UPDATE` (danh sách người chơi và trạng thái) cho **mọi máy đang online** để người khác ở sảnh thấy Player, Opponent chuyển sang "Đang bận" / rảnh lại. Gọi ở 5 chỗ: trong `respondInvite()` sau bước 65, trong `handleSetPlayerStatus()` (busy và idle), cuối `finishMatch()`, trong `leaveMatch()`. Không vẽ vì gói này đi tới người chơi khác, không phải hai actor của kịch bản.*
- *`cleanUpAllInvitesForPlayers()` (trong `respondInvite()` sau bước 65) và `cleanUpAllInvitesForPlayer()` (trong `handleSetPlayerStatus()` khi busy): hủy các lời mời khác đang chờ có dính tới hai người, báo "Đối thủ đang bận" cho người mời thứ ba.*
- *`markPlayerLeftFinishedMatches()` (trong `handleSetPlayerStatus()` khi idle): đánh dấu người chơi đã rời trận đã kết thúc.*
- *`scheduleFinishedMatchRelease()` (cuối `finishMatch()`): hẹn 60 giây, nếu người chơi vẫn đứng ở bảng kết quả thì tự trả về idle.*
- *Trong `finishMatch()`, các hàm phụ `matchDuration()`, `pvpRecord()`, `persistRecord()`, `applyPvpScore()` tính thời gian, tạo bản ghi và gọi `recordMatch()` / `addPvpScore()` / `updatePlayerScores()`; đã vẽ gộp vào các bước đóng gói `MatchRecord`, `recordMatch()`, `addPvpScore()`, `updatePlayerScores()`.*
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
| 4, 8 | Khung chứa mọi màn: chuyển màn và báo trạng thái rảnh/bận cho server | `MainActivity` |

Không vẽ: `ExitBottomSheetFragment` (chỉ có ở ngoại lệ 6a, biểu đồ tuần tự chỉ vẽ kịch bản chính), `PvPLobbyFragment` và các hộp thoại mời (UC-03), `LoginFragment`.

**Bước 2 – Lớp giao diện.** Thuộc tính lấy từ id trong layout: 3 nút độ khó kiểu `Select`, nút Bắt đầu kiểu `submit`, lịch sử kiểu `Table`. Thuộc tính ẩn: `resultData : GameResultData`.

**Bước 3 – DAO và lớp điều khiển.**
- Lớp điều khiển: `PvELobbyViewModel` (giữ độ khó, tải lịch sử), `GameViewModel` (điều khiển ván và lượt của bot), `ClientController` (lấy bot theo độ khó, gửi kết quả lên server), `ServerController` (nhận kết quả, lưu lịch sử, cộng điểm PvE, cập nhật điểm của phiên online) ở server.
- DAO:
  - Chọn từ, kiểm tra, chấm từ, bot chọn từ → `WordleDictionary`.
  - Client không có DAO: kết quả ván được gửi lên server (`ClientController.sendGameResult`), server lưu (`MatchHistoryDAO.recordMatch`) và cộng điểm (`PlayerDAO.recordPveResult`).
  - Ghi lịch sử và cộng điểm PvE trên server → `MatchHistoryDAO`, `PlayerDAO`.
- Không vẽ: `ServerWordleDictionary` (ván PvE được chấm ngay trên máy, server chỉ nhận kết quả), `TcpSocketClient` (gộp vào đường TCP). Chỉ ghi các phương thức của `ClientController` / `ServerController` mà UC-04 dùng.

**Bước 4 – Lớp thực thể liên quan.** `BotPlayer` và lớp cha `GameOpponent` (đối thủ), `Player`, `MatchRecord` (dùng chung), `PlayerSession` (server). Quan hệ giữ nguyên như mục A3. Không có các lớp của trận PvP (`MatchSession`, `PlayerMatchState`, `PendingInvitation`).

**Thiết kế động.**
- Vẽ **một** biểu đồ tuần tự cho cả chức năng: chọn độ khó → chơi (loop người chơi và loop bot) → kết thúc và gửi kết quả lên server.
- Lượt của bot là một vòng lặp riêng chạy song song với lượt của người chơi: vẽ thành loop thứ hai, đặt cùng loop của người chơi trong một khung `par`.
- Máy không lưu ván: mất kết nối thì kết quả không được lưu (ngoại lệ 7a của S3), không có bước gửi lại.

### D1. Giao diện

| Màn | Nội dung |
|---|---|
| **MenuFragment** (View) | Thẻ **CHƠI VỚI BOT** (cardPve) |
| **PvELobbyFragment** (View) – `fragment_pve_lobby.xml` | Tiêu đề "PvE — Chơi với Bot", "30 giây/lượt · 6 lượt tối đa". Chọn độ khó: Dễ / Trung bình / Khó. Mô tả độ khó. Nút **BẮT ĐẦU PvE**. Ô thống kê: Ván PvE · Thắng · Tốt nhất. Lịch sử PvE |
| **GameFragment** (View) | Đầu màn: "PvE", "vs Bot - Khó", đồng hồ "30s", nút X. Bảng của bot, bảng của bạn, dòng báo lỗi (ví dụ "Từ không hợp lệ!"), bàn phím |
| **ResultBottomSheetFragment** (View) | "CHIẾN THẮNG!" / "HÒA!" / "THUA!", "Từ bí mật: …", Điểm · Lượt · Thời gian. Nút TÁI ĐẤU (chơi ván mới với cùng bot), **VỀ MENU** |

### D2. Biểu đồ lớp thiết kế

> **Lớp XML layout (vẽ phía trên các lớp View, nối Association):** `fragment_menu.xml` – MenuFragment · `fragment_pve_lobby.xml` – PvELobbyFragment · `activity_main.xml` – MainActivity · `fragment_game.xml` – GameFragment · `bottom_sheet_result.xml` – ResultBottomSheetFragment. Thuộc tính lấy ở mục [Lớp XML layout](#lớp-xml-layout-file-giao-diện-nối-với-lớp-view).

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
determineWinner(myG : Int, oppG : Int) : String
saveResultAndFinalize(winner : String, myG : Int, myT : Double, oppG : Int, oppT : Double, serverTotalScore : Double)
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
sendGameResult(mode : String, result : String, guesses : Int, timeSeconds : Double, opponentId : String, opponentUsername : String, opponentGuesses : Int, secretWord : String, matchId : String) : Boolean
handleIncomingMessage(msg : Message)
setSelfScores(pvpScore : Double, pveScore : Double, totalScore : Double)
fetchHistory()
```

**DAO (truy cập dữ liệu)**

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

**Entity (dùng chung, module `:shared` – vẽ trong package `shared`):** BotPlayer · GameOpponent · Player · MatchRecord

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

**MatchHistoryDAO (DAO – kế thừa `DAO`, truy vấn bảng `tblMatchHistory`)**
```
MatchHistoryDAO()
recordMatch(record : MatchRecord) : Boolean
```

**PlayerDAO (DAO – kế thừa `DAO`, truy vấn bảng `tblPlayer`)**
```
PlayerDAO()
recordPveResult(playerId : String, result : String) : Player
```

**Entity (server):** PlayerSession

Các enum `SkillLevel`, `TileStatus`, `GameType` chỉ hiện ở kiểu của thuộc tính/tham số, không nối (xem mục A2)

> **Kế thừa (generalization, nét liền, tam giác rỗng ở lớp cha).** Chỉ server có lớp `DAO` (client không có CSDL); trong phần chữ ghi `server::DAO` cho rõ package:
> - Package `server`: `PlayerDAO —▷ server::DAO`, `MatchHistoryDAO —▷ server::DAO`, giống `KihocDAO —▷ DAO` của giáo trình.
>
> Lớp `DAO` giữ kết nối `con` giống lớp `DAO` có `con : Connection` của giáo trình: kết nối do `DatabaseFactory.init()` mở.

**Đường nối**

| Nhóm | Các cặp |
|---|---|
| DAO – DAO (kế thừa, server) | `PlayerDAO` —▷ `server::DAO` · `MatchHistoryDAO` —▷ `server::DAO` |
| View – View | MenuFragment – PvELobbyFragment · PvELobbyFragment – MainActivity · MainActivity – GameFragment · GameFragment – ResultBottomSheetFragment · ResultBottomSheetFragment – MainActivity · MainActivity – PvELobbyFragment |
| View – Control | PvELobbyFragment – PvELobbyViewModel · PvELobbyFragment – ClientController (lấy bot theo độ khó) · GameFragment – GameViewModel · ResultBottomSheetFragment – GameViewModel · MainActivity – ClientController |
| Control – DAO | GameViewModel – WordleDictionary · ServerController – MatchHistoryDAO · ServerController – PlayerDAO |
| Control – Control | PvELobbyViewModel – ClientController · GameViewModel – ClientController · ClientController – ServerController (TCP) |
| DAO – Entity | WordleDictionary – GuessResult · MatchHistoryDAO – MatchRecord · PlayerDAO – Player |
| Control/View – Entity | GameFragment – BotPlayer · ClientController – BotPlayer · ClientController – Player · GameViewModel – BotPlayer · GameViewModel – GuessResult · GameViewModel – GameResultData · ServerController – MatchRecord · ServerController – PlayerSession · ResultBottomSheetFragment – GameResultData |
| Entity – Entity | MatchRecord ◇— Player (playerId) · PlayerSession ◇— Player (player) · MatchRecord ◇— BotPlayer (opponentId) · BotPlayer —▷ GameOpponent |

> Mũi tên server ↔ client (`PVE_MATCH_RESULT`, `PVE_MATCH_RESULT_ACK`) chạy qua đường `ClientController – ServerController (TCP)`, không vẽ thêm đường nối.

### D3. Biểu đồ tuần tự – Chọn độ khó, chơi với bot và lưu kết quả

**Lifeline:** Player (actor) · MenuFragment · PvELobbyFragment · MainActivity · GameFragment · ResultBottomSheetFragment · PvELobbyViewModel · GameViewModel · ClientController · ServerController · WordleDictionary · PlayerDAO · MatchHistoryDAO · BotPlayer · GuessResult · MatchRecord · PlayerSession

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
| 65 | GameViewModel ↺ | saveResultAndFinalize() | Self Message | Chốt kết quả ván ở tầng màn chơi: tính điểm ván rồi nhờ ClientController gửi kết quả lên server; máy không lưu gì |
| 66 | GameViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi kết quả ván lên server |
| 67 | ClientController ↺ | sendGameResult() (mode = pve) | Self Message | Gửi kết quả ván PvE lên server; trả false nếu chưa kết nối (khi đó màn chơi báo kết quả không được lưu) |
| 68 | ClientController → ServerController | gọi (PVE_MATCH_RESULT) | Send Message (TCP) | Gửi kết quả ván PvE lên server |
| 69 | ClientController → GameViewModel | trả về | Reply Message | Trả kết quả của sendGameResult() (đã gửi được hay chưa) về GameViewModel |
| 70 | ServerController ↺ | handlePveMatchResult() | Self Message | Xử lý kết quả ván PvE gửi lên |
| 71 | ServerController → MatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp MatchRecord để đóng gói |
| 72 | MatchRecord ↺ | MatchRecord() | Self Message | Đóng gói kết quả trận thành bản ghi lịch sử |
| 73 | MatchRecord → ServerController | trả về | Reply Message | Trả đối tượng MatchRecord vừa đóng gói về ServerController |
| 74 | ServerController → MatchHistoryDAO | gọi | Call Message | Nhờ MatchHistoryDAO ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 75 | MatchHistoryDAO ↺ | recordMatch() | Self Message | Ghi bản ghi trận vào tblMatchHistory (không cho ghi trùng một trận) |
| 76 | MatchHistoryDAO → ServerController | trả về | Reply Message | Trả kết quả của recordMatch() về ServerController |
| 77 | ServerController → PlayerDAO | gọi | Call Message | Nhờ PlayerDAO cộng điểm PvE cho người chơi theo kết quả ván |
| 78 | PlayerDAO ↺ | recordPveResult() | Self Message | Cộng điểm PvE cho người chơi theo kết quả ván |
| 79 | PlayerDAO → ServerController | trả về | Reply Message | Trả kết quả của recordPveResult() về ServerController |
| 80 | ServerController ↺ | updatePlayerScores() | Self Message | Cập nhật điểm mới vào phiên online của người chơi |
| 81 | ServerController → PlayerSession | gọi | Call Message | Ghi điểm mới vào phiên online có sẵn trong bộ nhớ (`pvpScore`, `pveScore`, `totalScore`) |
| 82 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 83 | ServerController → ClientController | trả về (PVE_MATCH_RESULT_ACK) | Reply Message (TCP) | Server xác nhận đã ghi ván PvE, kèm điểm mới (PvP, PvE, tổng) |
| 84 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 85 | ClientController ↺ | setSelfScores() | Self Message | Ghi điểm mới từ gói xác nhận vào người chơi đang đăng nhập trong bộ nhớ |
| 86 | ClientController ↺ | fetchHistory() | Self Message | Gửi yêu cầu lấy lại lịch sử để màn PvE hiện ván vừa chơi |
| 87 | ClientController → ServerController | gọi (HISTORY_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu lịch sử đấu của mình |
| 88 | GameViewModel → GameFragment | trả về | Reply Message | Trả kết quả của saveResultAndFinalize() về GameFragment |
| 89 | GameFragment ↺ | showResultSheet() | Self Message | Mở bảng kết quả của ván |
| 90 | GameFragment → ResultBottomSheetFragment | gọi | Call Message | Mở bảng kết quả |
| 91 | ResultBottomSheetFragment → Player (actor) | hiển thị | Reply Message | Hiện bảng kết quả: thắng / hòa / thua, từ bí mật, điểm, số lượt, thời gian |
| 92 | Player (actor) → ResultBottomSheetFragment | click VỀ MENU (btnBackMenu) | Call Message | Người chơi rời bảng kết quả, quay lại màn trước |
| 93 | ResultBottomSheetFragment → MainActivity | gọi (quay lại màn trước khi vào ván) | Call Message | Nhờ MainActivity quay lại màn trước khi vào ván |
| 94 | MainActivity → ClientController | gọi | Call Message | Nhờ ClientController báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 95 | ClientController ↺ | setPlayerStatus() | Self Message | Báo trạng thái rảnh / bận cho server (chỉ gửi khi trạng thái đổi) |
| 96 | ClientController → ServerController | gọi (SET_PLAYER_STATUS = idle) | Send Message (TCP) | Báo server trạng thái mới của người chơi: idle |
| 97 | ServerController ↺ | handleSetPlayerStatus() | Self Message | Nhận gói báo trạng thái idle của máy Player |
| 98 | ServerController ↺ | setPlayerStatus() | Self Message | Ghi trạng thái idle cho người chơi |
| 99 | ServerController → PlayerSession | gọi (status = idle) | Call Message | Đổi trạng thái trong phiên online có sẵn sang idle |
| 100 | PlayerSession → ServerController | trả về | Reply Message | Phiên online đã cập nhật, quay lại ServerController |
| 101 | MainActivity → PvELobbyFragment | gọi | Call Message | Mở màn chơi với bot |
| 102 | PvELobbyFragment → Player (actor) | hiển thị | Reply Message | Người chơi thấy màn chơi với bot: chọn độ khó, thống kê và lịch sử PvE |

*Ghi chú (đúng như code chạy):*
- *Bước 3: khi mở, PvELobbyFragment tải thống kê và lịch sử PvE (không thuộc chức năng cá nhân, không vẽ).*
- *Bước 14: mỗi lần chuyển màn, MainActivity báo trạng thái cho server (màn chơi → busy, các màn khác → idle); chỉ gửi khi trạng thái đổi.*
- *Bước 26: `initGame()` còn chạy nền `getSessionPlayer()` (lấy người chơi trong bộ nhớ).*
- *Bước 101: khi màn PvE hiện lại, `PvELobbyFragment.onResume()` gọi lại `loadPlayer()` để làm mới thống kê và lịch sử PvE (không vẽ).*
- *Bước 69–88: gửi kết quả và nhận xác nhận chạy nền; bảng kết quả hiện ngay khi có `gameResult`, không chờ server trả lời.*
- *Mất kết nối (ngoại lệ 7a của S3): `sendGameResult()` trả false, không có bước 68 trở đi; màn chơi báo "Chưa kết nối server, kết quả không được lưu."*
- *Hai loop (lượt của người chơi và lượt của bot) chạy cùng lúc. Trên Visual Paradigm đặt cả hai trong một khung **par** (Combined Fragment, operator `par`), mỗi loop là một operand, ngăn bằng đường nét đứt.*

*Các việc chạy nền của server **không vẽ thành mũi tên** (đúng như code):*
- *Trong `handleSetPlayerStatus()` (busy và idle): `cleanUpAllInvitesForPlayer()` (khi busy, hủy lời mời đang chờ của người chơi), `markPlayerLeftFinishedMatches()` (khi idle) và `broadcastOnlinePlayersUpdate()` (gửi `ONLINE_PLAYERS_UPDATE` cho mọi máy đang online để người khác thấy người chơi đang bận chơi với bot). Không vẽ vì gói đi tới người chơi khác.*

---

## E. UC-06 – XEM BẢNG XẾP HẠNG

### E0. Cách làm theo giáo trình (vì sao có lớp này, vì sao không có lớp kia)

Đầu vào: kịch bản S4 và biểu đồ lớp thực thể chung (mục A).

**Bước 1 – Thiết kế giao diện.**

| Bước trong kịch bản S4 | Giao diện | Lớp |
|---|---|---|
| 1 | Màn hình chính: nút BXH | `MenuFragment` |
| 2 | Bảng xếp hạng | `LeaderboardFragment` |
| 2 | Một dòng của bảng xếp hạng | `LeaderboardAdapter` |

Không vẽ: các màn chơi và hộp thoại (UC-03, UC-04), `LoginFragment`; phần lịch sử đấu ở `PvPLobbyFragment`, `PvELobbyFragment` (không thuộc chức năng cá nhân).

**Bước 2 – Lớp giao diện.** Bảng xếp hạng kiểu `Table`, số người chơi kiểu `Label`, nút Quay lại kiểu `submit`. Danh sách đang hiện được giữ ở lớp điều khiển (`entries`).

**Bước 3 – DAO và lớp điều khiển.**
- Lớp điều khiển: `LeaderboardViewModel`, `ClientController` (gửi yêu cầu, nhận gói tin) ở client; `ServerController` ở server.
- Hàm `ServerController.getLeaderboard` tương ứng lớp `TKHoclucDAO` của giáo trình: tính thống kê từ dữ liệu. Giáo trình tính bằng câu SQL; ở đây code tính trong Kotlin từ 2 DAO, nên đặt ở lớp Control.
- DAO:
  - Lấy mọi người chơi → `PlayerDAO.getAllPlayers`.
  - Lấy toàn bộ lịch sử để tính thống kê → `MatchHistoryDAO.getAllCompetitiveRecords`.
  - Client không có DAO: người chơi đang đăng nhập (để đánh dấu dòng của mình) lấy từ bộ nhớ của `ClientController.getSessionPlayer`.
- Chỉ ghi các phương thức của `ClientController` / `ServerController` mà UC-06 dùng (UC-06 chỉ đọc dữ liệu, không đụng tới người online hay trận đấu).

**Bước 4 – Lớp thực thể liên quan.** `Player`, `MatchRecord` (dữ liệu nguồn), `LeaderboardEntry` (lớp thống kê, giống `TKLoaihocluc` của giáo trình). Cả ba nằm trong module chung `:shared`.

**Thiết kế động.**
- UC-06 chỉ có một chức năng (xem bảng xếp hạng) nên vẽ **một** biểu đồ tuần tự.
- Bảng xếp hạng chỉ do server tính; máy không có bảng tạm.

### E1. Giao diện

| Màn | Nội dung |
|---|---|
| **MenuFragment** (View) | Nút **BXH** (btnLeaderboard) |
| **LeaderboardFragment** (View) – `fragment_leaderboard.xml` | Tiêu đề "BẢNG XẾP HẠNG", "x người chơi". Ghi chú "Xếp theo: 1. Tổng điểm ↓ 2. TB điểm đối thủ ↓ 3. TB lượt thắng ↑ 4. TB giây thắng ↑". Bảng: # · Người chơi (x ván · y thắng) · Điểm · TB đ.thủ · TB lượt · TB giây. Nút Quay lại |
| **LeaderboardAdapter** (View) – `item_leaderboard_entry.xml` | Mỗi dòng của bảng xếp hạng: hạng (3 hạng đầu có huy chương), chữ cái đầu tên, tên (thêm "(bạn)" nếu là mình), "x ván · y thắng", Điểm, TB đ.thủ, TB lượt, TB giây |

### E2. Biểu đồ lớp thiết kế

> **Lớp XML layout (vẽ phía trên các lớp View, nối Association):** `fragment_menu.xml` – MenuFragment · `fragment_leaderboard.xml` – LeaderboardFragment · `item_leaderboard_entry.xml` – LeaderboardAdapter. Thuộc tính lấy ở mục [Lớp XML layout](#lớp-xml-layout-file-giao-diện-nối-với-lớp-view).

#### Package `client` (ứng dụng Android)

**View (giao diện)**

**MenuFragment (View)**
```
btnLeaderboard : link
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

**Control (điều khiển)**

**LeaderboardViewModel (Control)**
```
entries : StateFlow<List<LeaderboardEntry>>
```
Phương thức:
```
loadLeaderboard()
```

**ClientController (Control – client)**
```
getSessionPlayer() : Player
fetchLeaderboard()
handleIncomingMessage(msg : Message)
```

**DAO (truy cập dữ liệu)**

**Entity (dùng chung, module `:shared` – vẽ trong package `shared`):** LeaderboardEntry · Player · MatchRecord

#### Package `server`

**Control (điều khiển)**

**ServerController (Control – server)**
```
handleLeaderboardRequest(connection : ClientConnection)
getLeaderboard(currentUserId : String) : List<LeaderboardEntry>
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

**PlayerDAO (DAO – kế thừa `DAO`, truy vấn bảng `tblPlayer`)**
```
PlayerDAO()
getAllPlayers() : List<Player>
```

**MatchHistoryDAO (DAO – kế thừa `DAO`, truy vấn bảng `tblMatchHistory`)**
```
MatchHistoryDAO()
getAllCompetitiveRecords() : List<MatchRecord>
```


> **Kế thừa (generalization, nét liền, tam giác rỗng ở lớp cha).** Chỉ server có lớp `DAO` (client không có CSDL); trong phần chữ ghi `server::DAO` cho rõ package:
> - Package `server`: `PlayerDAO —▷ server::DAO`, `MatchHistoryDAO —▷ server::DAO`, giống `KihocDAO —▷ DAO` của giáo trình.
>
> Lớp `DAO` giữ kết nối `con` giống lớp `DAO` có `con : Connection` của giáo trình: kết nối do `DatabaseFactory.init()` mở.

**Đường nối**

| Nhóm | Các cặp |
|---|---|
| DAO – DAO (kế thừa, server) | `PlayerDAO` —▷ `server::DAO` · `MatchHistoryDAO` —▷ `server::DAO` |
| View – View | MenuFragment – LeaderboardFragment · LeaderboardFragment – LeaderboardAdapter |
| View – Control | LeaderboardFragment – LeaderboardViewModel |
| Control – Control / DAO | LeaderboardViewModel – ClientController · ClientController – ServerController (TCP) · ServerController – PlayerDAO · ServerController – MatchHistoryDAO |
| Control/DAO – Entity | PlayerDAO – Player · MatchHistoryDAO – MatchRecord · ServerController – LeaderboardEntry · ClientController – LeaderboardEntry · ClientController – Player · LeaderboardViewModel – Player |
| Entity – Entity | MatchRecord ◇— Player (playerId) · LeaderboardEntry ◇— Player (id) |

### E3. Biểu đồ tuần tự – Xem bảng xếp hạng

**Lifeline:** Player (actor) · MenuFragment · LeaderboardFragment · LeaderboardAdapter · LeaderboardViewModel · ClientController · ServerController · PlayerDAO · MatchHistoryDAO · Player · MatchRecord · LeaderboardEntry

*(Cột "Loại mũi tên (công cụ VP)": xem chú thích ở mục C3.)*

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 1 | Player (actor) → MenuFragment | click BXH (btnLeaderboard) | Call Message | Người chơi mở bảng xếp hạng |
| 2 | MenuFragment → LeaderboardFragment | gọi | Call Message | Mở màn bảng xếp hạng |
| 3 | LeaderboardFragment → LeaderboardViewModel | gọi | Call Message | Nhờ LeaderboardViewModel tải bảng xếp hạng từ server |
| 4 | LeaderboardViewModel ↺ | loadLeaderboard() | Self Message | Yêu cầu server gửi bảng xếp hạng |
| 5 | LeaderboardViewModel → ClientController | gọi | Call Message | Nhờ ClientController gửi yêu cầu bảng xếp hạng lên server |
| 6 | ClientController ↺ | fetchLeaderboard() | Self Message | Gửi yêu cầu lấy bảng xếp hạng từ server |
| 7 | ClientController → ServerController | gọi (LEADERBOARD_REQUEST) | Send Message (TCP) | Gửi lên server yêu cầu bảng xếp hạng |

Server xử lý yêu cầu ở bước 7:

| # | Từ → Tới | Nhãn | Loại mũi tên (công cụ VP) | Ý nghĩa |
|---|---|---|---|---|
| 8 | ServerController ↺ | handleLeaderboardRequest() | Self Message | Xử lý yêu cầu bảng xếp hạng |
| 9 | ServerController ↺ | getLeaderboard() | Self Message | Tính bảng xếp hạng từ danh sách người chơi và lịch sử đấu |
| 10 | ServerController → PlayerDAO | gọi | Call Message | Nhờ PlayerDAO đọc mọi người chơi trong tblPlayer của server |
| 11 | PlayerDAO ↺ | getAllPlayers() | Self Message | Đọc mọi người chơi trong tblPlayer của server |
| 12 | PlayerDAO → Player | gọi | Call Message | Đưa dữ liệu sang lớp Player để đóng gói |
| 13 | Player ↺ | Player() | Self Message | Đóng gói mỗi dòng tblPlayer thành đối tượng người chơi |
| 14 | Player → PlayerDAO | trả về | Reply Message | Trả đối tượng Player vừa đóng gói về PlayerDAO |
| 15 | PlayerDAO → ServerController | trả về | Reply Message | Trả kết quả của getAllPlayers() về ServerController |
| 16 | ServerController → MatchHistoryDAO | gọi | Call Message | Nhờ MatchHistoryDAO đọc toàn bộ lịch sử trong tblMatchHistory để tính thống kê |
| 17 | MatchHistoryDAO ↺ | getAllCompetitiveRecords() | Self Message | Đọc toàn bộ lịch sử trong tblMatchHistory để tính thống kê |
| 18 | MatchHistoryDAO → MatchRecord | gọi | Call Message | Đưa dữ liệu sang lớp MatchRecord để đóng gói |
| 19 | MatchRecord ↺ | MatchRecord() | Self Message | Đóng gói mỗi dòng tblMatchHistory thành đối tượng MatchRecord |
| 20 | MatchRecord → MatchHistoryDAO | trả về | Reply Message | Trả đối tượng MatchRecord vừa đóng gói về MatchHistoryDAO |
| 21 | MatchHistoryDAO → ServerController | trả về | Reply Message | Trả kết quả của getAllCompetitiveRecords() về ServerController |
| 22 | ServerController → LeaderboardEntry | gọi | Call Message | Đưa dữ liệu sang lớp LeaderboardEntry để đóng gói |
| 23 | LeaderboardEntry ↺ | LeaderboardEntry() | Self Message | Đóng gói thống kê của từng người thành một dòng bảng xếp hạng |
| 24 | LeaderboardEntry → ServerController | trả về | Reply Message | Trả đối tượng LeaderboardEntry vừa đóng gói về ServerController |
| 25 | ServerController → ClientController | trả về (LEADERBOARD_RESPONSE) | Reply Message (TCP) | Server gửi về bảng xếp hạng |
| 26 | ClientController ↺ | handleIncomingMessage() | Self Message | Đọc gói tin JSON server gửi về và chuyển tới nơi xử lý |
| 27 | ClientController → LeaderboardEntry | gọi | Call Message | Đưa dữ liệu sang lớp LeaderboardEntry để đóng gói |
| 28 | LeaderboardEntry ↺ | LeaderboardEntry() | Self Message | Giải mã gói tin thành các đối tượng LeaderboardEntry |
| 29 | LeaderboardEntry → ClientController | trả về | Reply Message | Trả đối tượng LeaderboardEntry vừa đóng gói về ClientController |
| 30 | ClientController → LeaderboardViewModel | trả về | Reply Message | Chuyển dữ liệu của gói LEADERBOARD_RESPONSE về LeaderboardViewModel |
| 31 | LeaderboardViewModel → ClientController | gọi (để đánh dấu dòng của mình) | Call Message | Nhờ ClientController lấy người chơi đang đăng nhập (giữ trong bộ nhớ) (để đánh dấu dòng của mình) |
| 32 | ClientController ↺ | getSessionPlayer() | Self Message | Lấy người chơi đang đăng nhập trong bộ nhớ (không đọc CSDL) |
| 33 | ClientController → LeaderboardViewModel | trả về | Reply Message | Trả kết quả của getSessionPlayer() về LeaderboardViewModel |
| 34 | LeaderboardViewModel → LeaderboardFragment | trả về | Reply Message | Trả kết quả của loadLeaderboard() về LeaderboardFragment |
| 35 | LeaderboardFragment → LeaderboardAdapter | gọi | Call Message | Mở bảng các dòng xếp hạng |
| 36 | LeaderboardAdapter ↺ | submitList() | Self Message | Đưa danh sách dòng xếp hạng vào bảng để vẽ |
| 37 | LeaderboardFragment → Player (actor) | hiển thị (bảng xếp hạng) | Reply Message | Người chơi thấy bảng xếp hạng do server tính, dòng của mình được tô màu |

*Ghi chú (đúng như code chạy):*
- *Bước 32: `getSessionPlayer()` lấy người chơi đang đăng nhập trong bộ nhớ của ClientController.*
- *Mất kết nối (ngoại lệ 2a của S4): server không trả lời nên bảng chưa có dữ liệu; mở lại màn thì yêu cầu được gửi lại.*

---

## F. RÀ SOÁT THIẾT KẾ THEO CHECKLIST GIÁO TRÌNH (Bảng 6.4, mục 1–13)

| Mục | Câu hỏi | Kết quả | Ở đâu trong tài liệu |
|---|---|---|---|
| 2 | Từng mô-đun được mô tả? | Y | Mỗi UC có giao diện, biểu đồ lớp, biểu đồ tuần tự (C, D, E) |
| 3 | Mọi điều kiện ngoại lệ đã được xử lý? | Y | Ngoại lệ liệt kê ở S2–S4; nhánh **alt** trong biểu đồ tuần tự (ví dụ từ chối lời mời ở C3) và ghi chú dưới mỗi biểu đồ (mất kết nối, hết giờ) |
| 4 | Thiết kế phù hợp hướng đối tượng? | Y | Tách View / Control / DAO / Entity; mỗi DAO server kế thừa lớp cha `DAO` như giáo trình |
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
| 1 | Phần **thiết kế lớp thực thể** và **thiết kế CSDL** có cần cả phía server lẫn phía client không? | **Đã chốt với thầy:** thực thể dùng chung một bản (module `:shared`), CSDL chỉ có ở server (mục A, B). | – |
| 2 | Client có được giữ CSDL riêng không? | **Đã chốt với thầy:** không; server lưu toàn bộ dữ liệu, client không có CSDL (mục B2). | – |
| 3 | Có được để một lớp thực thể có cả ở server và client không? | **Đã chốt với thầy:** không; mỗi lớp thực thể chỉ một bản, nằm trong module chung `:shared` (mục A). | – |
| 4 | Các lớp **chỉ sống trong RAM của server khi đang chơi** (`MatchSession`, `PlayerMatchState`, `PendingInvitation`, `PlayerSession`) có được coi là lớp thực thể không? Checklist chương 6 (mục 14) hỏi "mỗi thực thể có thành một bảng không". | Có, vì chúng là danh từ của bài toán (trận đấu, lời mời…) theo mục 3.2.2; ở B3 / B4 giải thích vì sao không có bảng. | Không coi là thực thể: chuyển chúng sang nhóm "lớp phụ trợ" như `GuessResult`. Hoặc phải lưu trận đấu vào CSDL (thêm bảng trận đấu, thay đổi lớn). |
| 5 | Giáo trình chỉ có 3 tầng **View – DAO – Entity** (trang JSP gọi thẳng DAO). App có thêm **lớp điều khiển** (các ViewModel và `ClientController` ở client; `ServerController` ở server). Vẽ như vậy có được không? | Có vẽ lớp điều khiển, ghi rõ (Control), dựa theo Bảng 1.3 của giáo trình. | Nếu chỉ được 3 tầng: phải ghép lớp điều khiển vào View hoặc DAO trên biểu đồ (không còn khớp code). |
| 6 | **Mũi tên giữa client và server** (qua TCP) vẽ thế nào? | Vẽ thẳng `ClientController` → `ServerController`, ghi tên gói tin trong ngoặc, ví dụ "gọi (SEND_INVITE)". Biểu đồ lớp chỉ có 1 đường nối "TCP". | Vẽ chi tiết hơn: thêm `TcpSocketClient`, `ClientConnection` và các bước ghi / đọc socket. |
| 7 | Phần **"bao gồm frontend và backend"** trong biểu đồ lớp chi tiết: đặt 2 phía chung một hình hay tách 2 hình? | Chung một hình, mỗi lớp ghi "(… – client)" hoặc "(… – server)". | Tách thành 2 hình cho mỗi chức năng. |

### G2. Về cách vẽ

| # | Câu hỏi | Đang làm | Nếu thầy / cô nói khác |
|---|---|---|---|
| 8 | Biểu đồ tuần tự dài (UC-03 có 183 thông điệp, 28 lifeline). Vẽ **1 hình** cho mỗi chức năng có được không, hay phải tách theo giai đoạn? | 1 hình cho UC-03, 1 hình cho UC-04; 1 hình cho UC-06 (xem bảng xếp hạng). | Tách UC-03, UC-04 thành 2 hình theo giai đoạn (vào trận / kết thúc trận). |
| 9 | Có cần vẽ **biểu đồ hoạt động** (bước 1 của mục 4.3.2) không? Yêu cầu chỉ ghi biểu đồ tuần tự. | Không vẽ. | Vẽ thêm 1 biểu đồ hoạt động cho mỗi chức năng. |
| 10 | Kotlin `interface` (`GameOpponent`) vẽ **generalization** (nét liền) hay **realization** (nét đứt)? | Generalization, giống Hình 4.1 và 4.4. | Đổi sang realization. |
| 11 | **Lớp thống kê**: giáo trình cho lớp thống kê kế thừa thực thể (`TKSinhvien —▷ SinhvienKhoa`). Code để `LeaderboardEntry` giữ `id` người chơi. Vẽ aggregation như code có được không? | Aggregation theo code, có ghi chú (mục A). | Vẽ generalization (không còn khớp code), hoặc sửa code cho lớp thống kê kế thừa. |
| 12 | **Thuộc tính dẫn xuất** (`totalScore`, `score`, `date`): giữ ở lớp thực thể, bỏ ở bảng (giống `diemTBM`). Đúng chưa? | Giữ ở lớp, bỏ ở bảng; có thể đánh dấu `/totalScore`. | Bỏ luôn ở lớp thực thể. |
| 13 | Thuộc tính kiểu danh sách viết `List<String>` (Kotlin) hay `String[]` (như giáo trình)? | `List<…>` cho đúng code. | Đổi sang `X[]`. |
| 14 | Lớp **View có phương thức** (Fragment có hàm, trang JSP thì không). Có được ghi phương thức ở lớp View không? | Chỉ ghi phương thức mà biểu đồ tuần tự cần tự gọi. | Bỏ hết phương thức ở lớp View, sửa các mũi tên tự gọi tương ứng. |
| 15 | Tên bảng đã đổi sang `tblPlayer`, `tblMatchHistory`; **tên cột** vẫn kiểu `player_id`, `pvp_score`. Có cần đổi tên cột theo kiểu giáo trình (`tblPlayerid`, …) không? | Giữ tên cột hiện tại. | Đổi tên cột trong code và CSDL (cần migration). |
| 16 | **Thứ tự trình bày** trong báo cáo: Đặc tả → CSDL → Lớp thực thể → từng chức năng. Hay Lớp thực thể trước CSDL như giáo trình (4.1 rồi 4.2)? | Theo thứ tự yêu cầu của thầy: Đặc tả → CSDL → Lớp thực thể. | Đổi chỗ B và A. |

> Gợi ý khi hỏi: mang theo 1 hình biểu đồ thực thể (mục A) và 1 hình biểu đồ tuần tự đã vẽ, hỏi các câu **1, 2, 4, 5, 8** trước. Đây là những câu ảnh hưởng nhiều nhất tới khối lượng phải vẽ lại.

## Mẫu câu kịch bản v.3 (mỗi câu ứng với 1 mũi tên)

Ví dụ cho bước 1–10 của E3:
1. Tại MenuFragment, Player (actor) click nút BXH.
2. MenuFragment gọi LeaderboardFragment.
3. LeaderboardFragment gọi lớp LeaderboardViewModel yêu cầu tải bảng xếp hạng.
4. Lớp LeaderboardViewModel gọi hàm loadLeaderboard().
5. Hàm loadLeaderboard() gọi lớp ClientController.
6. Lớp ClientController gọi hàm fetchLeaderboard().
7. Hàm fetchLeaderboard() gửi gói tin LEADERBOARD_REQUEST tới lớp ServerController.
8. Lớp ServerController gọi hàm handleLeaderboardRequest().
9. Hàm handleLeaderboardRequest() gọi hàm getLeaderboard() của chính lớp ServerController.
10. Hàm getLeaderboard() gọi lớp PlayerDAO.

Các bước sau viết tiếp theo đúng mẫu đó, mỗi mũi tên một câu.

---

## H. VIỆC CẦN LÀM Ở MÁY NHÀ (dán nguyên mục này cho Claude)

> Đây chỉ là **yêu cầu**, không phải cách làm. Tài liệu này được viết khi chưa có đủ source, nên tên lớp, tên hàm và số bước ở các mục trên có thể lệch với code thật. Hãy đọc source trước, tự đề xuất cách sửa cho mình duyệt rồi mới làm.

### H1. Yêu cầu của đề và của thầy

1. **Hệ thống có một server và nhiều client. Server lưu toàn bộ thông tin và dữ liệu.** Client không giữ CSDL riêng.
2. **Không để lớp thực thể có cả ở server và client.** Mỗi lớp thực thể chỉ có một bản, client và server dùng chung.
3. Mỗi chức năng vẽ **một** biểu đồ tuần tự, không tách hình.
4. Bài cá nhân gồm 3 chức năng: **UC-03** thách đấu và chơi đối kháng, **UC-04** chơi với máy, **UC-06** xem bảng xếp hạng (xem lịch sử đấu không thuộc phần cá nhân).
5. Luật thắng thua: **ai đoán đúng trước thì thắng ngay**; người hết 6 lượt mà chưa đúng thì chờ người kia; cả hai hết lượt thì hòa; bỏ cuộc hoặc mất kết nối thì thua.

### H2. Cách làm việc

- Sửa code cho đúng các yêu cầu ở H1, build và chạy được, rồi mới viết lại các phần báo cáo tương ứng trong file này.
- Báo cáo phải lấy đúng từ code sau khi sửa: tên lớp, tên hàm, thuộc tính, thứ tự gọi.
- Làm từng phần; xong mỗi phần thì dừng lại cho mình duyệt.
- Giao diện (các màn hình) giữ nguyên.

### H3. Phần tài liệu đã viết trên máy cơ quan (cần đối chiếu lại với source)

- Mục **S1** viết theo giáo trình mục 3.1.2 (cả hệ thống + 3 chức năng cá nhân).
- Mục **Lớp XML layout**: các file XML nối với lớp View.
- UC-06 đã thu gọn còn xem bảng xếp hạng.
- Các mục A, B, C, D, E, S2–S4 vẫn viết theo code cũ (client có CSDL riêng, thực thể tách hai bên), cần viết lại sau khi code đáp ứng H1.
