# Cờ Caro (Gomoku) cho máy đọc sách e-ink

Ứng dụng cờ caro / gomoku Android, tối ưu cho máy đọc sách màn hình e-ink như
**Likebook Mars** (Android 8.0, màn 7.8 inch).

## Đặc điểm tối ưu cho e-ink
- Giao diện **đen trắng tương phản cao**, nền trắng, nét đen.
- Quân cờ vẽ bằng **ký hiệu X và O** (không dùng màu, không dùng tô xám) nên luôn phân biệt rõ trên màn e-ink.
- **Không có animation** (tránh bóng mờ / ghosting của e-ink).
- Ô bàn cờ lớn, nút bấm to, chữ to — dễ chạm trên màn 7.8 inch.
- Đánh dấu nước đi cuối bằng khung vuông, có các điểm sao định hướng như bàn cờ thật.
- APK nhỏ gọn, **không dùng thư viện ngoài** (chỉ framework Android), chạy nhẹ.

## Tính năng
- Đấu với **Máy** (3 mức: Dễ / Vừa / Khó) hoặc **2 người** trên cùng máy.
- Chọn ai đi trước (người hoặc máy).
- Cỡ bàn cờ: 13×13, 15×15, 19×19.
- Tùy chọn **luật "chặn 2 đầu"** (đủ 5 quân nhưng bị chặn 2 đầu thì không thắng) — kiểu caro Việt Nam.
- Đi lại (undo), ván mới. Cài đặt được lưu lại.
- Máy "suy nghĩ" ở luồng nền nên giao diện không bị treo.

## Yêu cầu
- Android 8.0 (API 26) trở lên.

## Cách lấy file APK để cài

### Cách 1 — Tải APK do GitHub Actions build sẵn (khuyên dùng)
1. Vào tab **Actions** của repo trên GitHub.
2. Mở lần chạy mới nhất của workflow **Build APK**.
3. Tải artifact **`caro-debug-apk`** → giải nén được `app-debug.apk`.
4. Chép file `app-debug.apk` vào máy Likebook Mars và mở để cài
   (cần bật *Cài đặt từ nguồn không xác định / Unknown sources*).

### Cách 2 — Tự build trên máy có Android SDK
```bash
./gradlew assembleDebug
# File APK: app/build/outputs/apk/debug/app-debug.apk
```

## Cách chơi
- Chạm vào giao điểm trên bàn cờ để đặt quân.
- Ai tạo được **5 quân liên tiếp** (ngang / dọc / chéo) trước sẽ thắng.
- Nút **Tùy chọn** để đổi chế độ, độ khó, cỡ bàn cờ, luật chơi.

## Cấu trúc mã nguồn
- `GameLogic.java` — luật cờ, kiểm tra thắng/hòa, undo.
- `Ai.java` — AI heuristic + tìm kiếm alpha-beta theo độ khó.
- `GomokuView.java` — vẽ bàn cờ và xử lý chạm (tối ưu e-ink).
- `MainActivity.java` — giao diện, luồng ván cờ, tùy chọn.
