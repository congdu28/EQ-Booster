package com.congdu28.eqbooster.model

object BoostModesCatalog {
    val all: List<BoostMode> = listOf(
        BoostMode(
            id = "balanced",
            title = "Cân Bằng Chuẩn",
            subtitle = "Âm thanh tự nhiên, sạch và rõ nét",
            bandOffsetsDb = listOf(0.5f, 1.0f, 0.5f, 0.0f, 0.0f, 0.0f, 0.5f, 1.0f, 1.0f, 0.5f),
            suggestedBassStrength = 150,
            suggestedLoudnessMb = 100,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "safe_loud",
            title = "Tăng Âm An Toàn",
            subtitle = "To hơn rõ rệt, chống rè bảo vệ loa",
            bandOffsetsDb = listOf(-1.5f, 0.5f, 2.0f, 2.5f, 1.5f, 1.5f, 2.5f, 2.0f, 1.5f, 0.5f),
            suggestedBassStrength = 200,
            suggestedLoudnessMb = 650,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "mega_bass",
            title = "Mega Bass",
            subtitle = "Trầm sâu chắc nảy, lực đánh mạnh",
            bandOffsetsDb = listOf(5.0f, 6.0f, 4.0f, 1.5f, -0.5f, 0.0f, 0.5f, 1.5f, 2.0f, 1.0f),
            suggestedBassStrength = 750,
            suggestedLoudnessMb = 250,
            suggestedVirtualizerStrength = 100
        ),
        BoostMode(
            id = "vocal_clear",
            title = "Giọng Hát & Podcast",
            subtitle = "Giọng nói nổi bật, dễ nghe khi học/gọi",
            bandOffsetsDb = listOf(-3.0f, -2.0f, -0.5f, 1.0f, 2.5f, 3.5f, 4.0f, 2.5f, 1.0f, 0.0f),
            suggestedBassStrength = 0,
            suggestedLoudnessMb = 300,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "fps_gaming",
            title = "Game FPS / Bước Chân",
            subtitle = "Nghe rõ tiếng bước chân & hướng súng",
            bandOffsetsDb = listOf(-2.0f, -1.0f, 0.0f, 0.5f, 1.0f, 2.5f, 4.5f, 5.0f, 3.5f, 2.0f),
            suggestedBassStrength = 100,
            suggestedLoudnessMb = 400,
            suggestedVirtualizerStrength = 450
        ),
        BoostMode(
            id = "cinema_3d",
            title = "Xem Phim 3D",
            subtitle = "Hiệu ứng vòm rộng, thoại rõ, nổ đã tai",
            bandOffsetsDb = listOf(3.0f, 3.5f, 2.0f, 0.0f, 0.5f, 1.5f, 2.5f, 2.0f, 2.5f, 2.0f),
            suggestedBassStrength = 450,
            suggestedLoudnessMb = 350,
            suggestedVirtualizerStrength = 600
        ),
        BoostMode(
            id = "edm_vinahouse",
            title = "EDM / Vinahouse",
            subtitle = "Chữ V sôi động, drop căng, treble sáng",
            bandOffsetsDb = listOf(4.5f, 5.5f, 3.0f, 0.0f, -1.5f, -1.0f, 1.0f, 3.0f, 4.0f, 3.0f),
            suggestedBassStrength = 700,
            suggestedLoudnessMb = 350,
            suggestedVirtualizerStrength = 250
        ),
        BoostMode(
            id = "acoustic_bolero",
            title = "Acoustic & Bolero",
            subtitle = "Ấm áp, mộc mạc, giữ tiếng guitar & ca sĩ",
            bandOffsetsDb = listOf(1.0f, 2.0f, 2.0f, 1.5f, 0.5f, 1.5f, 2.5f, 2.0f, 2.5f, 1.5f),
            suggestedBassStrength = 250,
            suggestedLoudnessMb = 150,
            suggestedVirtualizerStrength = 200
        ),
        BoostMode(
            id = "night_soft",
            title = "Ban Đêm Dịu Tai",
            subtitle = "Giảm chói và sub-bass ù khi nghe nhỏ",
            bandOffsetsDb = listOf(-2.5f, 0.5f, 1.5f, 1.0f, 0.5f, 0.5f, 0.0f, -1.5f, -2.5f, -3.0f),
            suggestedBassStrength = 100,
            suggestedLoudnessMb = 200,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "custom_pro",
            title = "Tùy Chỉnh Thủ Công",
            subtitle = "Giữ nguyên 10 thanh kéo của bạn ở EQ Pro",
            bandOffsetsDb = List(EQ_BAND_COUNT) { 0f },
            suggestedBassStrength = 0,
            suggestedLoudnessMb = 0,
            suggestedVirtualizerStrength = 0
        )
    )

    fun findById(id: String): BoostMode {
        return all.firstOrNull { it.id == id } ?: all.first()
    }
}
