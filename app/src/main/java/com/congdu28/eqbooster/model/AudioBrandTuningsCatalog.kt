package com.congdu28.eqbooster.model

/**
 * Loudness-matched (near zero-mean) signature EQ curves for 14 iconic audio brands.
 * Band centers (Hz): 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k.
 * Balancing boosts with complementary cuts preserves headroom and makes each brand's
 * tonal signature clearly distinct without inflating overall volume or triggering limiter pumping.
 */
object AudioBrandTuningsCatalog {
    val all: List<AudioBrandTuning> = listOf(
        AudioBrandTuning(
            id = "none",
            brandName = "Nguyên Bản",
            signatureTitle = "Không giả lập hãng",
            description = "Giữ nguyên đường cong theo dòng điện thoại và chế độ Boost đang chọn.",
            bandOffsetsDb = List(EQ_BAND_COUNT) { 0f },
            suggestedVirtualizer = 0
        ),
        AudioBrandTuning(
            id = "bose",
            brandName = "Bose",
            signatureTitle = "Ấm áp & Dễ nghe",
            description = "Chất âm đặc trưng Bose: trầm ấm mượt 62–125Hz, dịu nhẹ dải 4–8kHz để nghe lâu không mệt tai.",
            bandOffsetsDb = listOf(1.5f, 2.4f, 1.6f, 0.4f, 0.0f, -0.2f, -0.3f, -1.0f, -0.6f, 0.2f),
            suggestedVirtualizer = 140
        ),
        AudioBrandTuning(
            id = "harman_kardon",
            brandName = "Harman Kardon",
            signatureTitle = "Chuẩn Studio Cân Bằng",
            description = "Đường cong Harman Target chuẩn: sub-bass sâu gọn, cắt sạch vùng ù 250–500Hz, vocal trung thực.",
            bandOffsetsDb = listOf(2.4f, 2.0f, 0.5f, -1.2f, -0.8f, 0.0f, 1.2f, 1.8f, 0.8f, -0.5f),
            suggestedVirtualizer = 100
        ),
        AudioBrandTuning(
            id = "jbl",
            brandName = "JBL",
            signatureTitle = "Bass Nảy & Sôi Động",
            description = "Chất âm JBL Signature: đánh căng ở 62–125Hz, dọn sạch 500Hz và bật sáng treble cho Pop/EDM.",
            bandOffsetsDb = listOf(1.5f, 3.6f, 2.8f, 0.2f, -1.5f, -0.6f, 0.8f, 1.6f, 1.8f, 0.8f),
            suggestedVirtualizer = 200
        ),
        AudioBrandTuning(
            id = "sony_clear",
            brandName = "Sony ClearAudio+",
            signatureTitle = "Trong Trẻo & Tách Nhạc Cụ",
            description = "Âm thanh sáng sạch kiểu Sony: gọn dải trầm-trung, tách bạch vocal và nhạc cụ ở 2–16kHz.",
            bandOffsetsDb = listOf(0.4f, 1.2f, 0.2f, -1.0f, -1.2f, 0.3f, 1.8f, 2.4f, 2.6f, 1.8f),
            suggestedVirtualizer = 240
        ),
        AudioBrandTuning(
            id = "sony_xbass",
            brandName = "Sony Extra Bass",
            signatureTitle = "Siêu Trầm Uy Lực",
            description = "Đẩy sâu uy lực dải 31–125Hz kiểu Sony XB, đồng thời cắt 500Hz–1kHz để tiếng hát không bị đục.",
            bandOffsetsDb = listOf(4.2f, 4.6f, 2.6f, -0.5f, -1.8f, -0.8f, 0.5f, 1.2f, 1.4f, 0.5f),
            suggestedVirtualizer = 150
        ),
        AudioBrandTuning(
            id = "marshall",
            brandName = "Marshall",
            signatureTitle = "Rock & Guitar Gai Góc",
            description = "Nhấn mid-bass ấm dày và upper-mid 2–4kHz tạo lực đánh trống & guitar điện sống động.",
            bandOffsetsDb = listOf(0.5f, 1.8f, 2.2f, 1.0f, -0.4f, 0.8f, 2.2f, 2.4f, 0.6f, -0.4f),
            suggestedVirtualizer = 140
        ),
        AudioBrandTuning(
            id = "focal",
            brandName = "Focal",
            signatureTitle = "Hi-Fi Pháp Siêu Chi Tiết",
            description = "Bass nhanh kiểm soát chặt, mở rộng độ phân giải dải cao 4–16kHz chuẩn loa audiophile Focal.",
            bandOffsetsDb = listOf(-0.2f, 0.6f, 0.0f, -0.8f, -0.4f, 0.5f, 1.6f, 2.4f, 2.8f, 2.0f),
            suggestedVirtualizer = 200
        ),
        AudioBrandTuning(
            id = "sennheiser",
            brandName = "Sennheiser",
            signatureTitle = "Mộc Mạc & Giàu Nhạc Tính",
            description = "Trung âm giàu cảm xúc chuẩn Sennheiser HD, dải 4–8kHz mượt dịu không chói gắt.",
            bandOffsetsDb = listOf(0.2f, 0.8f, 0.4f, 0.2f, 0.6f, 1.2f, 1.4f, -0.4f, -0.8f, 0.4f),
            suggestedVirtualizer = 180
        ),
        AudioBrandTuning(
            id = "bang_olufsen",
            brandName = "Bang & Olufsen",
            signatureTitle = "B&O Sang Trọng & Thoáng Đãng",
            description = "Âm trường thoáng kiểu Đan Mạch: trầm tinh tế, giọng hát rõ nét và treble tơi mịn.",
            bandOffsetsDb = listOf(0.8f, 1.2f, 0.2f, -0.8f, -0.2f, 0.6f, 1.0f, 1.4f, 2.0f, 1.6f),
            suggestedVirtualizer = 280
        ),
        AudioBrandTuning(
            id = "bowers_wilkins",
            brandName = "Bowers & Wilkins",
            signatureTitle = "B&W Sân Khấu Sống Động",
            description = "Nhấn nhẹ sub-bass và air-treble 8–16kHz tạo độ lung linh và chiều sâu sân khấu trực tiếp.",
            bandOffsetsDb = listOf(1.4f, 1.8f, 0.3f, -1.0f, -0.8f, 0.2f, 1.2f, 1.8f, 2.8f, 2.2f),
            suggestedVirtualizer = 240
        ),
        AudioBrandTuning(
            id = "devialet",
            brandName = "Devialet",
            signatureTitle = "Sub-Bass Sâu & Sạch Tuyệt Đối",
            description = "Mô phỏng công nghệ SAM của Devialet: xuống cực sâu 31–62Hz, cắt sạch 250–500Hz không ù.",
            bandOffsetsDb = listOf(4.8f, 3.2f, 0.8f, -1.5f, -1.2f, -0.2f, 1.0f, 1.6f, 1.8f, 1.0f),
            suggestedVirtualizer = 180
        ),
        AudioBrandTuning(
            id = "beats",
            brandName = "Beats",
            signatureTitle = "Hip-Hop & Bass Nặng Đô",
            description = "Đường cong chữ V đậm chất Hip-Hop: bass dày uy lực, hạ trung âm để nổi beat và hi-hat.",
            bandOffsetsDb = listOf(3.2f, 4.0f, 2.4f, -0.4f, -2.4f, -1.6f, 0.8f, 2.0f, 2.2f, 1.2f),
            suggestedVirtualizer = 150
        ),
        AudioBrandTuning(
            id = "klipsch",
            brandName = "Klipsch",
            signatureTitle = "Sống Động Kiểu Loa Kèn",
            description = "Âm thanh giàu động lực kiểu loa kèn: dải trung-cao 2–4kHz nhạy bén, xem phim và nhạc live cực đã.",
            bandOffsetsDb = listOf(1.0f, 2.0f, 0.8f, -0.8f, -0.5f, 0.8f, 2.4f, 2.8f, 1.6f, 0.6f),
            suggestedVirtualizer = 240
        )
    )

    fun findById(id: String): AudioBrandTuning {
        return all.firstOrNull { it.id == id } ?: all.first()
    }
}
