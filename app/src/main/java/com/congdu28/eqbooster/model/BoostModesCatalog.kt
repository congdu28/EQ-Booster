package com.congdu28.eqbooster.model

object BoostModesCatalog {
    val all: List<BoostMode> = listOf(
        BoostMode(
            id = "balanced",
            title = "Cân Bằng Chuẩn",
            subtitle = "Âm thanh tự nhiên, sạch và rõ nét",
            bandOffsetsDb = listOf(0.2f, 0.6f, 0.3f, 0.0f, 0.0f, 0.0f, 0.3f, 0.5f, 0.6f, 0.3f),
            suggestedBassStrength = 100,
            suggestedTrebleStrength = 50,
            suggestedLoudnessMb = 50,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "safe_loud",
            title = "Tăng Âm An Toàn",
            subtitle = "To hơn rõ rệt, chống rè bảo vệ loa",
            bandOffsetsDb = listOf(-2.0f, 0.0f, 1.5f, 2.0f, 1.4f, 1.4f, 2.2f, 1.8f, 1.0f, 0.0f),
            suggestedBassStrength = 150,
            suggestedTrebleStrength = 100,
            suggestedLoudnessMb = 550,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "mega_bass",
            title = "Mega Bass",
            subtitle = "Trầm sâu chắc nảy, lực đánh mạnh",
            bandOffsetsDb = listOf(3.8f, 4.5f, 2.8f, 0.5f, -1.2f, -0.6f, 0.2f, 1.0f, 1.2f, 0.5f),
            suggestedBassStrength = 650,
            suggestedTrebleStrength = 100,
            suggestedLoudnessMb = 200,
            suggestedVirtualizerStrength = 100
        ),
        BoostMode(
            id = "vocal_clear",
            title = "Giọng Hát & Podcast",
            subtitle = "Giọng nói nổi bật, dễ nghe khi học/gọi",
            bandOffsetsDb = listOf(-3.2f, -2.2f, -0.8f, 0.8f, 2.2f, 3.2f, 3.5f, 2.0f, 0.5f, -0.5f),
            suggestedBassStrength = 0,
            suggestedTrebleStrength = 0,
            suggestedLoudnessMb = 250,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "fps_gaming",
            title = "Game FPS / Bước Chân",
            subtitle = "Nghe rõ tiếng bước chân & hướng súng",
            bandOffsetsDb = listOf(-2.5f, -1.5f, -0.5f, 0.0f, 0.8f, 2.2f, 4.0f, 4.5f, 3.0f, 1.5f),
            suggestedBassStrength = 50,
            suggestedTrebleStrength = 250,
            suggestedLoudnessMb = 350,
            suggestedVirtualizerStrength = 450
        ),
        BoostMode(
            id = "cinema_3d",
            title = "Xem Phim 3D",
            subtitle = "Hiệu ứng vòm rộng, thoại rõ, nổ đã tai",
            bandOffsetsDb = listOf(2.5f, 2.8f, 1.2f, -0.6f, 0.2f, 1.4f, 2.2f, 1.6f, 1.8f, 1.4f),
            suggestedBassStrength = 350,
            suggestedTrebleStrength = 150,
            suggestedLoudnessMb = 300,
            suggestedVirtualizerStrength = 550
        ),
        BoostMode(
            id = "edm_vinahouse",
            title = "EDM / Vinahouse",
            subtitle = "Chữ V sôi động, drop căng, treble sáng",
            bandOffsetsDb = listOf(3.5f, 4.2f, 2.0f, -0.8f, -2.0f, -1.2f, 0.8f, 2.4f, 3.2f, 2.2f),
            suggestedBassStrength = 550,
            suggestedTrebleStrength = 350,
            suggestedLoudnessMb = 300,
            suggestedVirtualizerStrength = 220
        ),
        BoostMode(
            id = "acoustic_bolero",
            title = "Acoustic & Bolero",
            subtitle = "Ấm áp, mộc mạc, giữ tiếng guitar & ca sĩ",
            bandOffsetsDb = listOf(0.5f, 1.4f, 1.2f, 0.6f, 0.2f, 1.2f, 2.0f, 1.4f, 1.8f, 1.0f),
            suggestedBassStrength = 180,
            suggestedTrebleStrength = 150,
            suggestedLoudnessMb = 100,
            suggestedVirtualizerStrength = 180
        ),
        BoostMode(
            id = "night_soft",
            title = "Ban Đêm Dịu Tai",
            subtitle = "Giảm chói và sub-bass ù khi nghe nhỏ",
            bandOffsetsDb = listOf(-3.0f, 0.0f, 1.2f, 0.8f, 0.4f, 0.4f, -0.3f, -1.8f, -2.8f, -3.5f),
            suggestedBassStrength = 50,
            suggestedTrebleStrength = 0,
            suggestedLoudnessMb = 150,
            suggestedVirtualizerStrength = 0
        ),
        BoostMode(
            id = "custom_pro",
            title = "Tùy Chỉnh Thủ Công",
            subtitle = "Giữ nguyên 10 thanh kéo của bạn ở EQ Pro",
            bandOffsetsDb = List(EQ_BAND_COUNT) { 0f },
            suggestedBassStrength = 0,
            suggestedTrebleStrength = 0,
            suggestedLoudnessMb = 0,
            suggestedVirtualizerStrength = 0
        )
    )

    fun findById(id: String): BoostMode {
        return all.firstOrNull { it.id == id } ?: all.first()
    }
}
