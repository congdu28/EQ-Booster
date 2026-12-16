# EQ Booster (Android)

Ứng dụng chỉnh Equalizer 10 dải tần và tăng âm thanh **toàn hệ thống Android** (áp dụng cho YouTube, Spotify, TikTok, Zing MP3, Game...), siêu nhẹ và tối ưu riêng theo từng hãng/dòng điện thoại.

## Tính năng chính
- **Phím tắt Quick Settings trên thanh thông báo:** Bật/tắt EQ Booster tức thì ngay trên thanh thông báo Android (hỗ trợ thêm nhanh 1 chạm trên Android 13+).
- **Khuếch đại Bass, Treble, Âm vòm & Bảo vệ chống vỡ tiếng:** Thanh kéo độc lập cho Pre-Amp, Loudness, Bass, Treble và Vòm 3D; tích hợp Limiter chặn đỉnh clipping và chống rè 31Hz cho loa ngoài, tự tránh trùng lặp Hybrid/Global Mix.
- **Cập nhật trực tiếp trong app:** Tự kiểm tra bản phát hành mới từ GitHub Releases, thông báo khi có bản mới, tải APK kèm tiến trình trực tiếp và cài đặt ngay trong ứng dụng.
- **Giao diện phong cách Apple iOS + Theme Sáng / Tối / Theo hệ thống:** Bố cục chuẩn design system (Large Header, Grouped Cards, Hairline Dividers, Segmented Control), hỗ trợ tự đổi màu theo hệ thống hoặc chọn thủ công Sáng/Tối.
- **Tối ưu phần cứng theo Chipset & Quét DSP hệ thống:** Tự nhận diện chip xử lý (**Qualcomm Snapdragon Hexagon DSP**, **MediaTek**, **Samsung Exynos**, **Google Tensor**...), đọc khả năng DAC thực tế (Sample Rate / Bit Depth / Hi-Res) để căn chỉnh khung xử lý `DynamicsProcessing`, đồng thời quét `AudioEffect.queryEffects()` để phát hiện xung đột với Dolby Atmos / Dirac / SoundAlive.
- **Tuning Hãng Âm Thanh Nổi Tiếng (14 hãng):** Tùy chọn chất âm đặc trưng của **Bose, Harman Kardon, JBL, Sony ClearAudio+, Sony Extra Bass, Marshall, Focal, Sennheiser, Bang & Olufsen, Bowers & Wilkins, Devialet, Beats, Klipsch** kèm thanh kéo độ đậm `0%–100%`.
- **Nhận diện máy & Tai nghe AutoEQ:** Tự nhận diện `Build.MANUFACTURER` / `Build.MODEL` để gợi ý đường cong bù âm cho Samsung, Xiaomi/Redmi/POCO, OPPO, Vivo/iQOO, Realme, HONOR/Huawei, Sony, Google Pixel/OnePlus/ASUS + 10 mẫu tai nghe AutoEQ phổ biến (AirPods Pro 2, Sony XM5, Galaxy Buds, JBL, Bose, Marshall, IEM...).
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
