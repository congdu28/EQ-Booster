package com.congdu28.eqbooster.model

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
            description = "Chất âm đặc trưng Bose: sub-bass êm sâu, mid mượt mà dễ nghe lâu không mệt tai.",
            bandOffsetsDb = listOf(2.5f, 3.5f, 2.5f, 1.0f, 0.5f, 0.0f, 0.5f, -0.5f, 1.0f, 0.5f),
            suggestedVirtualizer = 150
        ),
        AudioBrandTuning(
            id = "harman_kardon",
            brandName = "Harman Kardon",
            signatureTitle = "Chuẩn Studio Cân Bằng",
            description = "Đường cong Harman Target danh tiếng: trầm gọn có chiều sâu, giọng hát trung thực.",
            bandOffsetsDb = listOf(2.0f, 3.0f, 1.5f, -0.5f, -0.8f, 0.0f, 1.2f, 2.0f, 1.5f, 0.5f),
            suggestedVirtualizer = 100
        ),
        AudioBrandTuning(
            id = "jbl",
            brandName = "JBL",
            signatureTitle = "Bass Nảy & Sôi Động",
            description = "Chất âm JBL Signature: đánh mạnh ở 62-125Hz, giàu năng lượng cho Pop/EDM.",
            bandOffsetsDb = listOf(2.5f, 4.8f, 4.2f, 1.5f, -1.0f, 0.0f, 1.2f, 2.0f, 2.5f, 1.5f),
            suggestedVirtualizer = 200
        ),
        AudioBrandTuning(
            id = "sony_clear",
            brandName = "Sony ClearAudio+",
            signatureTitle = "Trong Trẻo & Tách Nhạc Cụ",
            description = "Âm thanh sáng sạch, dải cao tơi mịn, nổi bật chi tiết nhạc cụ và giọng ca.",
            bandOffsetsDb = listOf(1.2f, 2.5f, 1.5f, 0.0f, -0.8f, 0.5f, 2.2f, 2.8f, 3.2f, 2.5f),
            suggestedVirtualizer = 250
        ),
        AudioBrandTuning(
            id = "sony_xbass",
            brandName = "Sony Extra Bass",
            signatureTitle = "Siêu Trầm Uy Lực",
            description = "Đẩy cực mạnh dải 31-125Hz kiểu loa/tai nghe Sony XB, vẫn giữ độ rõ tiếng hát.",
            bandOffsetsDb = listOf(5.5f, 6.0f, 4.0f, 1.0f, -1.0f, 0.0f, 1.0f, 1.8f, 2.0f, 1.0f),
            suggestedVirtualizer = 150
        ),
        AudioBrandTuning(
            id = "marshall",
            brandName = "Marshall",
            signatureTitle = "Rock & Guitar Gai Góc",
            description = "Nhấn mid-low ấm dày và upper-mid 2-4kHz cho tiếng guitar, trống cực kỳ sống động.",
            bandOffsetsDb = listOf(1.5f, 3.0f, 3.2f, 2.0f, 0.5f, 1.2f, 2.8f, 3.2f, 2.0f, 0.8f),
            suggestedVirtualizer = 150
        ),
        AudioBrandTuning(
            id = "focal",
            brandName = "Focal",
            signatureTitle = "Hi-Fi Pháp Siêu Chi Tiết",
            description = "Âm trường rộng, độ động cao, kiểm soát bass chặt chẽ và treble sắc nét chuẩn audiophile.",
            bandOffsetsDb = listOf(0.5f, 1.5f, 0.8f, -0.5f, 0.0f, 0.8f, 2.0f, 3.0f, 3.5f, 2.8f),
            suggestedVirtualizer = 200
        ),
        AudioBrandTuning(
            id = "sennheiser",
            brandName = "Sennheiser",
            signatureTitle = "Mộc Mạc & Giàu Nhạc Tính",
            description = "Tái tạo trung âm tự nhiên kiểu Sennheiser HD, dải bass vừa vặn và không gian thoáng.",
            bandOffsetsDb = listOf(0.8f, 1.8f, 1.2f, 0.5f, 0.5f, 1.0f, 1.8f, 1.5f, 2.2f, 1.5f),
            suggestedVirtualizer = 200
        ),
        AudioBrandTuning(
            id = "bang_olufsen",
            brandName = "Bang & Olufsen",
            signatureTitle = "B&O Sang Trọng & Thoáng Đãng",
            description = "Âm thanh cân bằng tinh tế kiểu Đan Mạch: không gian rộng, giọng hát sáng dịu nhẹ.",
            bandOffsetsDb = listOf(1.5f, 2.2f, 1.0f, -0.3f, 0.2f, 0.8f, 1.5f, 2.2f, 2.8f, 2.2f),
            suggestedVirtualizer = 300
        ),
        AudioBrandTuning(
            id = "bowers_wilkins",
            brandName = "Bowers & Wilkins",
            signatureTitle = "B&W Sân Khấu Sống Động",
            description = "Nhấn nhẹ low-bass và air-treble 8-16kHz tạo độ lung linh sân khấu trực tiếp.",
            bandOffsetsDb = listOf(2.2f, 2.8f, 1.2f, -0.5f, -0.2f, 0.5f, 1.8f, 2.5f, 3.5f, 3.0f),
            suggestedVirtualizer = 250
        ),
        AudioBrandTuning(
            id = "devialet",
            brandName = "Devialet",
            signatureTitle = "Sub-Bass Sâu & Sạch Tuyệt Đối",
            description = "Mô phỏng công nghệ SAM của Devialet: đánh sâu xuống 31Hz cực căng nhưng sạch sẽ.",
            bandOffsetsDb = listOf(5.8f, 4.5f, 2.0f, -0.5f, -0.5f, 0.2f, 1.5f, 2.2f, 2.5f, 2.0f),
            suggestedVirtualizer = 200
        ),
        AudioBrandTuning(
            id = "beats",
            brandName = "Beats",
            signatureTitle = "Hip-Hop & Bass Nặng Đô",
            description = "Chữ V đậm chất đường phố: bass dày uy lực, treble nổi bật cho Rap/Hip-Hop.",
            bandOffsetsDb = listOf(4.5f, 5.5f, 3.8f, 1.0f, -1.5f, -0.8f, 1.2f, 2.5f, 3.0f, 2.0f),
            suggestedVirtualizer = 150
        ),
        AudioBrandTuning(
            id = "klipsch",
            brandName = "Klipsch",
            signatureTitle = "Sống Động Kiểu Loa Kèn",
            description = "Âm thanh giàu năng lượng, dải trung-cao nhạy bén, xem phim và nhạc live cực đã.",
            bandOffsetsDb = listOf(2.0f, 3.2f, 2.0f, 0.0f, 0.0f, 1.0f, 2.8f, 3.2f, 2.5f, 1.5f),
            suggestedVirtualizer = 250
        )
    )

    fun findById(id: String): AudioBrandTuning {
        return all.firstOrNull { it.id == id } ?: all.first()
    }
}
