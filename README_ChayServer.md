# Hướng dẫn chạy server và kết nối máy ảo / điện thoại

Tài liệu này hướng dẫn chạy server trên laptop, rồi cho **máy ảo** và/hoặc **điện thoại thật cắm cáp USB** vào chơi cùng nhau (ví dụ 2 máy ảo, hoặc 1 máy ảo + 1 điện thoại).

Mọi lệnh dưới đây chạy trong **PowerShell**, ở thư mục `android` của dự án.

---

## 0. Điều kiện trước khi làm

- File `app/src/main/java/com/example/wordlebattle/data/network/NetworkConfig.kt`, dòng 10, phải là:

  ```kotlin
  var serverHost: String = "127.0.0.1"
  ```

  Nếu đang là `"10.0.2.2"` thì app chỉ chạy được trên máy ảo, điện thoại thật không vào được. Đổi xong thì build và cài lại app (**Run** trong Android Studio).
- Điện thoại thật: đã bật **Tùy chọn nhà phát triển → Gỡ lỗi USB (USB debugging)**, cắm cáp vào laptop và bấm **Cho phép** khi điện thoại hỏi.

---

## 1. Chạy server

Mở một cửa sổ PowerShell riêng cho server (để nguyên, không tắt trong lúc chơi):

```powershell
.\gradlew.bat :server:run
```

Chạy thành công khi thấy dòng:

```
[Server] Listening for TCP connections on port 9090...
```

Cách khác: mở `server/src/main/kotlin/com/example/wordlebattle/server/ServerApp.kt` trong Android Studio, bấm nút **Run** cạnh `fun main()`.

Dữ liệu (người chơi, lịch sử đấu) lưu ở `server/server_data/wordle_server_db.mv.db`. Tắt server thì dữ liệu vẫn còn.

---

## 2. Xem danh sách máy

Mở các máy ảo và/hoặc cắm điện thoại, rồi mở **một cửa sổ PowerShell khác**:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
```

Kết quả ví dụ:

```
List of devices attached
emulator-5554   device
emulator-5556   device
R58M12ABCDE     device
```

- `emulator-...` là máy ảo, mã còn lại là điện thoại thật.
- Cột cuối phải là `device`. Nếu là `unauthorized` thì mở khóa điện thoại và bấm **Cho phép gỡ lỗi USB**; nếu là `offline` thì rút cáp cắm lại.

---

## 3. Chạy adb reverse cho từng máy

Lệnh này nối cổng 9090 trên máy (máy ảo hoặc điện thoại) sang cổng 9090 của server trên laptop. **Mỗi máy chạy một lần**, thay mã máy bằng mã ở bước 2:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s emulator-5554 reverse tcp:9090 tcp:9090
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s emulator-5556 reverse tcp:9090 tcp:9090
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s R58M12ABCDE reverse tcp:9090 tcp:9090
```

**Làm một lần cho tất cả các máy đang cắm** (không cần gõ mã từng máy):

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices | Select-String "`tdevice$" | ForEach-Object { $id = ($_ -split "`t")[0]; & $adb -s $id reverse tcp:9090 tcp:9090; "Đã nối: $id" }
```

Kiểm tra một máy đã được nối chưa:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" -s emulator-5554 reverse --list
```

Phải thấy dòng có `tcp:9090 tcp:9090`.

---

## 4. Chơi

1. Mở app trên từng máy.
2. Mỗi máy đăng nhập **một tài khoản khác nhau** (chưa có thì bấm tab **ĐĂNG KÝ** để tạo).
3. Vào **NGƯỜI VS NGƯỜI**, thấy người kia trong danh sách với nút **MỜI** là đã kết nối thành công.

---

## 5. Khi nào phải chạy lại adb reverse

Lệnh `adb reverse` mất tác dụng khi:

- tắt / mở lại máy ảo,
- rút cáp điện thoại hoặc điện thoại khởi động lại,
- khởi động lại laptop.

Khi đó chỉ cần chạy lại **bước 3**. Server (bước 1) thì vẫn để chạy bình thường.

---

## 6. Gặp lỗi thì xem ở đây

| Hiện tượng | Nguyên nhân thường gặp | Cách xử lý |
|---|---|---|
| App báo "Không thể kết nối đến máy chủ (127.0.0.1:9090)" | Chưa chạy `adb reverse` cho máy đó, hoặc server chưa chạy | Chạy lại bước 3; xem cửa sổ server còn dòng `Listening ... 9090` không |
| App báo không kết nối được `10.0.2.2:9090` | Chưa đổi `serverHost` ở bước 0 | Đổi thành `"127.0.0.1"`, build và cài lại app |
| `adb` báo "not recognized" | Gõ `adb` trần mà máy chưa thêm vào PATH | Dùng đúng lệnh có đường dẫn đầy đủ như trên |
| `adb devices` không thấy điện thoại | Chưa bật Gỡ lỗi USB, hoặc cáp chỉ sạc | Bật Gỡ lỗi USB, đổi cáp có truyền dữ liệu |
| Server báo cổng 9090 đang được dùng | Còn một server cũ đang chạy | Tắt cửa sổ server cũ rồi chạy lại bước 1 |
| Sảnh hiện "Chưa kết nối Server" giữa chừng | Rút cáp / tắt máy ảo / server tắt | Chạy lại bước 3 (và bước 1 nếu server tắt); app tự kết nối lại |
