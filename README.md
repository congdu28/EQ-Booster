# EQ Booster (Android)

Ứng dụng chỉnh Equalizer 10 dải tần và tăng âm thanh **toàn hệ thống Android** (áp dụng cho YouTube, Spotify, TikTok, Zing MP3, Game...), siêu nhẹ và tối ưu riêng theo từng hãng/dòng điện thoại.

## Tính năng chính
- **Nhận diện máy & Cấu hình theo hãng/dòng điện thoại:** Tự nhận diện `Build.MANUFACTURER` / `Build.MODEL` để gợi ý đường cong bù âm cho Samsung, Xiaomi/Redmi/POCO, OPPO, Vivo/iQOO, Realme, HONOR/Huawei, Sony, Google Pixel/OnePlus/ASUS, kèm các bộ giả lập chất âm (Sony ClearAudio+, JBL Bass, Harman Target, Dolby/AKG, HTC BoomSound).
- **Dual-Engine DSP an toàn:** Ưu tiên `DynamicsProcessing` 10-band (`31Hz–16kHz`) + nén đa băng + **Limiter chống rè bảo vệ loa** trên Android 9+, tự động lùi về `Equalizer + BassBoost + LoudnessEnhancer` trên ROM đặc thù.
- **10 chế độ Boost nhanh:** Cân Bằng Chuẩn, Tăng Âm An Toàn, Mega Bass, Giọng Hát & Podcast, Game FPS / Bước Chân, Xem Phim 3D, EDM / Vinahouse, Acoustic & Bolero, Ban Đêm Dịu Tai, Tùy Chỉnh Thủ Công.
- **Nhấn giữ So sánh A/B:** Giữ nút so sánh để nghe ngay âm thanh gốc trước/sau khi boost.
- **Tự đổi theo đầu ra & Chia sẻ Preset:** Tự lưu riêng cấu hình cho Loa ngoài, Tai nghe dây, Bluetooth, USB DAC; xuất/nhập mã `EQB1:...` gửi cho bạn bè.

## Cài đặt cho bạn bè
1. Vào mục **Releases** trên GitHub và tải file `EQ-Booster-vX.Y.apk`.
2. Cài đặt file APK trên điện thoại Android 8.0 trở lên.
3. Trên **Xiaomi / OPPO / Vivo**, nếu đang nghe mà EQ bị tắt ngầm, vào **Cài Đặt** trong app → **Mở Cài Đặt Tiết Kiệm Pin** → chọn **Không hạn chế**.

## Phát hành phiên bản mới (tự tăng `1.0` → `1.1` → `1.2`)
Phiên bản được quản lý tập trung tại `version.properties` và tự động build + tạo GitHub Release mỗi khi đẩy tag `v*`.

Chạy script PowerShell:
```powershell
.\scripts\bump-version.ps1 -Push
```
Hoặc chỉ định version cụ thể:
```powershell
.\scripts\bump-version.ps1 -Version 1.1 -Push
```
GitHub Actions sẽ tự chạy unit test, build `app-release.apk` (đã ký cùng keystore cố định để cập nhật đè không cần gỡ bản cũ), và đăng lên tab **Releases** với tên `EQ-Booster-v1.1.apk`.
