# Lịch sử phiên bản EQ Booster

## v2.7
- **Chuẩn hóa 14 chất âm hãng loa & 10 chế độ Boost:** Cân bằng âm lượng (loudness-matched) sát đặc trưng thực tế từng hãng (Bose, Harman Kardon, JBL, Sony, Sennheiser, Focal, Devialet...), tự áp độ rộng âm trường khi đổi hãng và reset đúng Treble khi chuyển chế độ Boost.
- **Chống bão hòa & bảo vệ loa thông minh:** Bổ sung nén mềm Soft-Knee chống cắt phẳng `+15 dB`, sửa lỗi cộng trùng Pre-Amp, tự giảm chồng lặp `SIGNATURE` và phân cấp bảo vệ loa ngoài theo phần cứng (**Mono / Stereo / SmartPA**).
- **Nhận diện Driver âm thanh & Audio HAL đa hãng:** Quét sâu Qualcomm Aqstic/WSA SmartPA, MediaTek Aurisys/BesLoudness, Samsung SoundAlive/Cirrus, Xiaomi MiSound/Dirac, OPLUS OReality, Vivo Hi-Fi DAC, Huawei Histen, Sony DSEE, ASUS AudioWizard cùng loạt SoC mới 2025–2026.
- **Tối ưu DSP theo đúng Driver hãng:** Tự căn khung xử lý theo độ trễ thực tế, điều chỉnh tỷ lệ nén MBC & headroom chống bơm/rè trên BesLoudness/OEM DSP, gợi ý chuyển **Hybrid** khi máy có Hardware Audio Offload và giữ sạch dải động cho **USB DAC Hi-Res**.
- **Tự động AutoEQ Bluetooth/USB & mở rộng thiết bị:** Tự khớp cấu hình AutoEQ cho AirPods, Sony XM, Galaxy Buds, JBL, Bose, Marshall, Sennheiser, Soundcore, USB DAC; bổ sung Nothing, Motorola, Nubia/RedMagic, Tecno/Infinix và sửa lỗi nhận nhầm mã máy Xiaomi/OPPO.

## v2.6
- **Tăng cường bảo mật & ẩn thông tin mã nguồn:** Ẩn toàn bộ liên kết máy chủ mã nguồn khỏi giao diện, thông báo lỗi và siêu dữ liệu đóng gói (`vcsInfo = false`, giải mã động endpoint).
- **Xác thực chữ ký APK khi cập nhật:** Tự động kiểm tra gói tải về đúng `applicationId` và khớp chứng chỉ SHA-256 trước khi cho phép cài đặt, đồng thời chặn chuyển hướng ngoài tên miền tin cậy.
- **Chống trích xuất dữ liệu & làm rối mã R8 chặt hơn:** Tắt sao lưu ADB (`allowBackup="false"`), chặn hoàn toàn HTTP không mã hóa (`networkSecurityConfig`), bỏ log debug và gom gói lớp R8.

## v2.5
- **Tự phục hồi DSP (DSP Self-Healing):** Tự động phát hiện khi ROM hoặc cuộc gọi/quay video thu hồi quyền `AudioEffect` và tự gắn lại bộ xử lý âm thanh ngay khi phát nhạc lại mà không cần bật tắt thủ công.
- **Ngủ thông minh tiết kiệm pin (Smart Audio Idle):** Tự hạ tải DSP sau 90 giây không phát nhạc và bật lại tức thì khi mở YouTube, Spotify, TikTok hoặc Game (có công tắc tùy chỉnh trong Cài đặt).
- **Nhớ cấu hình riêng từng thiết bị Bluetooth / USB-DAC:** Tự động lưu và chuyển đổi chất âm, Pre-Amp, EQ riêng theo từng tên tai nghe/loa Bluetooth hoặc USB-DAC (có mục quản lý/xóa thiết bị đã nhớ trong Cài đặt).
- **Nén đa băng MBC 3 vùng (Multi-Band Compressor):** Tối ưu độ dày dải Trầm – Trung – Cao trên Android 9+ với công tắc bật/tắt trực tiếp ngay trong tab Boost.
- **Changelog động trong Popup cập nhật:** Hiển thị chính xác nội dung thay đổi của từng bản phát hành mới.

## v2.4
- **Tự kiểm tra cập nhật khi vào app:** Kiểm tra bản mới tự động mỗi lần mở hoặc quay lại ứng dụng và bật popup tải cài đặt trực tiếp.
- **Mặc định Global Mix:** Cài đặt mới mặc định bắt âm thanh toàn hệ thống (`Global Mix`) ngay từ lần đầu sử dụng.
- **Thẻ Đề xuất thiết lập ổn định (3 mục):** Hỗ trợ mở nhanh tắt EQ gốc, bật Tự khởi chạy (Auto-Start) và tắt hạn chế tiết kiệm pin kèm kiểm tra trạng thái thực tế.

## v2.3
- **Icon mũi tên vector sắc nét:** Nâng cấp toàn bộ mũi tên xổ xuống bằng vector mượt mà, cân hàng.
- **Gọn tiêu đề app:** Hiển thị gọn `EQ Booster` cùng chế độ bắt âm thanh hiện tại bên dưới.
- **Cải thiện độ tương phản & 8 theme màu:** Tối ưu phân tách thẻ ở chế độ Tối và bổ sung các bảng màu Xanh Đêm, Tím Studio, Lục Bảo, Hổ Phách, Hồng Phấn.

## v2.2
- **Lưới 2 dòng mở rộng trực tiếp:** Đổi chọn Chất âm hãng loa và Chế độ Boost nhanh sang dạng lưới 2 cột × 2 dòng, chạm để mở rộng/thu gọn tại chỗ.
- **Tab Thiết bị chuẩn iOS Grouped:** Thiết kế đồng bộ danh sách cấu hình liền khối kèm tìm kiếm và bộ lọc hãng gọn gàng.
