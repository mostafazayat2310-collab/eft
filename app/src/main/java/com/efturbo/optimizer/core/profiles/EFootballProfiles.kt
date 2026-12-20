package com.efturbo.optimizer.core.profiles

enum class ProfileId(val key: String) {
    COMPETITIVE("competitive"),
    BALANCED("balanced"),
    ULTRA("ultra"),
    COOL_MATCH("cool_match");

    companion object {
        fun fromKey(key: String): ProfileId =
            entries.firstOrNull { it.key == key } ?: COMPETITIVE
    }
}

data class GameProfile(
    val id: ProfileId,
    val titleAr: String,
    val subtitleAr: String,
    val gameMode: String,         // performance | standard | battery
    val targetFps: Int,           // 60
    val downscaleFactor: Float,   // 0.75f .. 1.0f
    val refreshRateHz: Int,       // 60 | 120
    val animationScale: Float,    // 0.0f | 0.5f | 1.0f
    val killBackground: Boolean,
    val cpuGovernor: String       // used only if Root mode enabled
)

object EFootballProfiles {
    const val EFOOTBALL_PACKAGE = "jp.konami.pesam"

    val all: List<GameProfile> = listOf(
        GameProfile(
            id = ProfileId.COMPETITIVE,
            titleAr = "تنافسي أونلاين",
            subtitleAr = "أعلى استقرار للفريمات وأقل دروب",
            gameMode = "performance",
            targetFps = 60,
            downscaleFactor = 0.85f,
            refreshRateHz = 60,
            animationScale = 0.5f,
            killBackground = true,
            cpuGovernor = "performance"
        ),
        GameProfile(
            id = ProfileId.BALANCED,
            titleAr = "متوازن 60Hz",
            subtitleAr = "وضوح ممتاز مع حرارة معتدلة",
            gameMode = "performance",
            targetFps = 60,
            downscaleFactor = 0.90f,
            refreshRateHz = 60,
            animationScale = 0.5f,
            killBackground = true,
            cpuGovernor = "schedutil"
        ),
        GameProfile(
            id = ProfileId.ULTRA,
            titleAr = "جودة عالية",
            subtitleAr = "دقة كاملة 100% وسلاسة شاشة 120Hz",
            gameMode = "performance",
            targetFps = 60,
            downscaleFactor = 1.00f,
            refreshRateHz = 120,
            animationScale = 1.0f,
            killBackground = false,
            cpuGovernor = "schedutil"
        ),
        GameProfile(
            id = ProfileId.COOL_MATCH,
            titleAr = "توفير حرارة",
            subtitleAr = "للمباريات الطويلة ومنع الـ Throttling",
            gameMode = "battery",
            targetFps = 60,
            downscaleFactor = 0.75f,
            refreshRateHz = 60,
            animationScale = 0.0f,
            killBackground = true,
            cpuGovernor = "schedutil"
        )
    )

    fun byId(id: ProfileId): GameProfile =
        all.firstOrNull { it.id == id } ?: all.first()
}
