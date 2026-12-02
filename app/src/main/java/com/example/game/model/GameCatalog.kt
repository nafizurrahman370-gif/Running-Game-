package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class GameMode(val title: String, val subtitle: String, val badge: String) {
    ENDLESS("Endless Run", "Sprint infinitely & set your record", "CLASSIC"),
    CITY_TOUR("City Tour", "Complete district stages & missions", "STAGES"),
    DAILY_CHALLENGE("Daily Challenge", "Seeded high-speed run with 2x XP", "DAILY"),
    TIME_TRIAL("Time Trial", "60-second turbo coin & speed blitz", "60s BLITZ")
}

enum class GraphicsQuality(val label: String, val drawDistance: Float, val maxParticles: Int, val enableShadows: Boolean, val detailLevel: Int) {
    LOW("Low (Battery Saver)", 95f, 24, false, 1),
    MEDIUM("Medium (Balanced)", 135f, 48, true, 2),
    HIGH("High (Ultra 60 FPS)", 175f, 80, true, 3)
}

enum class PowerUpType(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String,
    val baseDurationSec: Float,
    val upgradeDurationStep: Float,
    val accentHex: Long,
    val rgb: FloatArray
) {
    MAGNET(
        id = "magnet",
        title = "Coin Magnet",
        shortLabel = "MAGNET",
        description = "Pulls all coins across every lane directly to you.",
        baseDurationSec = 9f,
        upgradeDurationStep = 2.5f,
        accentHex = 0xFFFF2E93,
        rgb = floatArrayOf(1.0f, 0.18f, 0.58f)
    ),
    JETPACK(
        id = "jetpack",
        title = "Aero Jetpack",
        shortLabel = "JETPACK",
        description = "Launch above all obstacles through sky coin ribbons.",
        baseDurationSec = 7.5f,
        upgradeDurationStep = 2.0f,
        accentHex = 0xFFFF6D00,
        rgb = floatArrayOf(1.0f, 0.43f, 0.0f)
    ),
    SUPER_SNEAKERS(
        id = "sneakers",
        title = "Super Sneakers",
        shortLabel = "JUMP+",
        description = "Supercharged leaps straight onto train roofs.",
        baseDurationSec = 10f,
        upgradeDurationStep = 2.5f,
        accentHex = 0xFF2EE59D,
        rgb = floatArrayOf(0.18f, 0.90f, 0.62f)
    ),
    HOVERBOARD(
        id = "hoverboard",
        title = "Hoverboard",
        shortLabel = "BOARD",
        description = "Double-tap to surf & survive a direct obstacle crash.",
        baseDurationSec = 16f,
        upgradeDurationStep = 3.0f,
        accentHex = 0xFF00E5FF,
        rgb = floatArrayOf(0.0f, 0.90f, 1.0f)
    ),
    MULTIPLIER(
        id = "multiplier",
        title = "2x Multiplier",
        shortLabel = "2X SCORE",
        description = "Doubles your active score multiplier on the fly.",
        baseDurationSec = 11f,
        upgradeDurationStep = 2.5f,
        accentHex = 0xFFFFCA28,
        rgb = floatArrayOf(1.0f, 0.79f, 0.16f)
    ),
    SHIELD(
        id = "shield",
        title = "Pulse Shield",
        shortLabel = "SHIELD",
        description = "Energy barrier that shatters one obstacle on impact.",
        baseDurationSec = 14f,
        upgradeDurationStep = 3.0f,
        accentHex = 0xFF7C4DFF,
        rgb = floatArrayOf(0.49f, 0.30f, 1.0f)
    );

    fun durationForLevel(level: Int): Float = baseDurationSec + (level.coerceIn(1, 5) - 1) * upgradeDurationStep

    fun upgradeCost(currentLevel: Int): Int = when (currentLevel) {
        1 -> 600
        2 -> 1400
        3 -> 2800
        4 -> 5000
        else -> 0
    }
}

enum class HoverboardPerk(val label: String) {
    CLASSIC("Balanced Surf"),
    SPEED_BOOST("+15% Speed Boost"),
    SUPER_JUMP("Built-in High Jump"),
    DOUBLE_COINS("2x Coins While Surfing"),
    LONG_DURATION("+5s Surf Time"),
    HYPER_COMBO("Speed + High Jump")
}

data class HoverboardSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val price: Int,
    val perk: HoverboardPerk,
    val primaryRgb: FloatArray,
    val trimRgb: FloatArray,
    val accentColor: Color
)

enum class HeadgearStyle {
    VISOR_CAP, HEADPHONES, MECH_VISOR, BEANIE, CONDUCTOR_CAP, SNOW_GOGGLES, SHINOBI_MASK, AERO_HELMET
}

data class CharacterOutfit(
    val id: String,
    val name: String,
    val price: Int,
    val jacketRgb: FloatArray,
    val pantsRgb: FloatArray,
    val accentRgb: FloatArray,
    val shoeRgb: FloatArray,
    val accentColor: Color
)

data class CharacterSpec(
    val id: String,
    val name: String,
    val role: String,
    val bio: String,
    val price: Int,
    val skinRgb: FloatArray,
    val hairRgb: FloatArray,
    val headgear: HeadgearStyle,
    val bonusLabel: String,
    val outfits: List<CharacterOutfit>
)

enum class DistrictStyle {
    METRO_CITY, RAILWAY_STATION, UNDERGROUND_TUNNEL, COLORFUL_STREETS, BRIDGES_ROOFTOPS, NIGHT_CITY, SNOWY_WINTER
}

data class DistrictSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val style: DistrictStyle,
    val unlockCost: Int,
    val skyTopRgb: FloatArray,
    val skyHorizonRgb: FloatArray,
    val fogRgb: FloatArray,
    val groundRgb: FloatArray,
    val trackBedRgb: FloatArray,
    val buildingPrimaryRgb: FloatArray,
    val buildingSecondaryRgb: FloatArray,
    val accentRgb: FloatArray,
    val accentColor: Color,
    val hasSnow: Boolean = false,
    val isTunnelZone: Boolean = false,
    val isNight: Boolean = false,
    val isBridge: Boolean = false
)

enum class TourGoalType(val unitLabel: String) {
    DISTANCE("m"),
    COINS("coins"),
    SCORE("pts"),
    DODGES("obstacles")
}

data class CityTourStage(
    val stageNumber: Int,
    val title: String,
    val districtId: String,
    val goalType: TourGoalType,
    val targetValue: Int,
    val rewardCoins: Int,
    val rewardXp: Int
)

data class StoreOffer(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val priceLabel: String,
    val coinsGranted: Int,
    val keysGranted: Int,
    val boardsGranted: Int,
    val accentColor: Color,
    val isRewardedAd: Boolean = false
)

object GameCatalog {

    val districts: List<DistrictSpec> = listOf(
        DistrictSpec(
            id = "metro_central",
            name = "Metro Central",
            subtitle = "Sunlit modern skyline & commuter tracks",
            style = DistrictStyle.METRO_CITY,
            unlockCost = 0,
            skyTopRgb = floatArrayOf(0.14f, 0.56f, 0.96f),
            skyHorizonRgb = floatArrayOf(0.60f, 0.86f, 1.0f),
            fogRgb = floatArrayOf(0.56f, 0.82f, 0.98f),
            groundRgb = floatArrayOf(0.27f, 0.30f, 0.36f),
            trackBedRgb = floatArrayOf(0.38f, 0.35f, 0.32f),
            buildingPrimaryRgb = floatArrayOf(0.16f, 0.72f, 0.84f),
            buildingSecondaryRgb = floatArrayOf(0.98f, 0.45f, 0.32f),
            accentRgb = floatArrayOf(1.0f, 0.82f, 0.20f),
            accentColor = Color(0xFF00E5FF)
        ),
        DistrictSpec(
            id = "grand_junction",
            name = "Grand Junction",
            subtitle = "Golden-hour railway station & express platforms",
            style = DistrictStyle.RAILWAY_STATION,
            unlockCost = 1000,
            skyTopRgb = floatArrayOf(0.28f, 0.32f, 0.68f),
            skyHorizonRgb = floatArrayOf(1.0f, 0.64f, 0.36f),
            fogRgb = floatArrayOf(0.96f, 0.66f, 0.42f),
            groundRgb = floatArrayOf(0.32f, 0.28f, 0.30f),
            trackBedRgb = floatArrayOf(0.45f, 0.34f, 0.28f),
            buildingPrimaryRgb = floatArrayOf(0.86f, 0.46f, 0.28f),
            buildingSecondaryRgb = floatArrayOf(0.26f, 0.44f, 0.66f),
            accentRgb = floatArrayOf(1.0f, 0.78f, 0.24f),
            accentColor = Color(0xFFFF9800)
        ),
        DistrictSpec(
            id = "neon_underpass",
            name = "Neon Underpass",
            subtitle = "Vaulted underground tunnels & glowing strip lights",
            style = DistrictStyle.UNDERGROUND_TUNNEL,
            unlockCost = 2200,
            skyTopRgb = floatArrayOf(0.06f, 0.08f, 0.18f),
            skyHorizonRgb = floatArrayOf(0.14f, 0.12f, 0.30f),
            fogRgb = floatArrayOf(0.11f, 0.11f, 0.24f),
            groundRgb = floatArrayOf(0.18f, 0.20f, 0.28f),
            trackBedRgb = floatArrayOf(0.22f, 0.22f, 0.28f),
            buildingPrimaryRgb = floatArrayOf(0.18f, 0.24f, 0.42f),
            buildingSecondaryRgb = floatArrayOf(0.46f, 0.16f, 0.64f),
            accentRgb = floatArrayOf(0.0f, 0.94f, 1.0f),
            accentColor = Color(0xFF7C4DFF),
            isTunnelZone = true,
            isNight = true
        ),
        DistrictSpec(
            id = "carnival_mile",
            name = "Carnival Mile",
            subtitle = "Colorful city streets, festive banners & traffic",
            style = DistrictStyle.COLORFUL_STREETS,
            unlockCost = 3500,
            skyTopRgb = floatArrayOf(0.09f, 0.68f, 0.88f),
            skyHorizonRgb = floatArrayOf(0.98f, 0.88f, 0.62f),
            fogRgb = floatArrayOf(0.88f, 0.86f, 0.74f),
            groundRgb = floatArrayOf(0.24f, 0.27f, 0.33f),
            trackBedRgb = floatArrayOf(0.32f, 0.34f, 0.40f),
            buildingPrimaryRgb = floatArrayOf(1.0f, 0.34f, 0.48f),
            buildingSecondaryRgb = floatArrayOf(0.18f, 0.84f, 0.62f),
            accentRgb = floatArrayOf(1.0f, 0.86f, 0.18f),
            accentColor = Color(0xFFFF4081)
        ),
        DistrictSpec(
            id = "skyline_crossing",
            name = "Skyline Crossing",
            subtitle = "High-altitude suspension bridges & city rooftops",
            style = DistrictStyle.BRIDGES_ROOFTOPS,
            unlockCost = 5000,
            skyTopRgb = floatArrayOf(0.12f, 0.44f, 0.88f),
            skyHorizonRgb = floatArrayOf(0.70f, 0.90f, 1.0f),
            fogRgb = floatArrayOf(0.66f, 0.86f, 0.98f),
            groundRgb = floatArrayOf(0.30f, 0.35f, 0.42f),
            trackBedRgb = floatArrayOf(0.42f, 0.46f, 0.52f),
            buildingPrimaryRgb = floatArrayOf(0.94f, 0.32f, 0.24f),
            buildingSecondaryRgb = floatArrayOf(0.24f, 0.56f, 0.88f),
            accentRgb = floatArrayOf(0.22f, 0.94f, 0.72f),
            accentColor = Color(0xFF2EE59D),
            isBridge = true
        ),
        DistrictSpec(
            id = "midnight_loop",
            name = "Midnight Loop",
            subtitle = "Neon-drenched nighttime metropolis & glowing rails",
            style = DistrictStyle.NIGHT_CITY,
            unlockCost = 7000,
            skyTopRgb = floatArrayOf(0.04f, 0.06f, 0.16f),
            skyHorizonRgb = floatArrayOf(0.16f, 0.14f, 0.36f),
            fogRgb = floatArrayOf(0.10f, 0.11f, 0.28f),
            groundRgb = floatArrayOf(0.14f, 0.16f, 0.24f),
            trackBedRgb = floatArrayOf(0.19f, 0.20f, 0.28f),
            buildingPrimaryRgb = floatArrayOf(0.14f, 0.20f, 0.38f),
            buildingSecondaryRgb = floatArrayOf(0.26f, 0.16f, 0.44f),
            accentRgb = floatArrayOf(1.0f, 0.20f, 0.62f),
            accentColor = Color(0xFFFF2E93),
            isNight = true
        ),
        DistrictSpec(
            id = "frostpeak_line",
            name = "Frostpeak Line",
            subtitle = "Snowy winter expressway, evergreens & snowfall",
            style = DistrictStyle.SNOWY_WINTER,
            unlockCost = 9000,
            skyTopRgb = floatArrayOf(0.32f, 0.62f, 0.90f),
            skyHorizonRgb = floatArrayOf(0.84f, 0.94f, 1.0f),
            fogRgb = floatArrayOf(0.82f, 0.91f, 0.98f),
            groundRgb = floatArrayOf(0.86f, 0.92f, 0.98f),
            trackBedRgb = floatArrayOf(0.64f, 0.72f, 0.82f),
            buildingPrimaryRgb = floatArrayOf(0.42f, 0.68f, 0.90f),
            buildingSecondaryRgb = floatArrayOf(0.88f, 0.32f, 0.38f),
            accentRgb = floatArrayOf(0.0f, 0.88f, 1.0f),
            accentColor = Color(0xFF80D8FF),
            hasSnow = true
        )
    )

    val characters: List<CharacterSpec> = listOf(
        CharacterSpec(
            id = "kai",
            name = "Kai",
            role = "Street Freerunner",
            bio = "Nimble urban sprinter built for rapid lane carving across busy commuter rails.",
            price = 0,
            skinRgb = floatArrayOf(0.95f, 0.77f, 0.64f),
            hairRgb = floatArrayOf(0.14f, 0.16f, 0.22f),
            headgear = HeadgearStyle.VISOR_CAP,
            bonusLabel = "Balanced Runner",
            outfits = listOf(
                CharacterOutfit("kai_classic", "Street Classic", 0, floatArrayOf(0.0f, 0.80f, 0.96f), floatArrayOf(0.16f, 0.22f, 0.38f), floatArrayOf(1.0f, 0.80f, 0.18f), floatArrayOf(1.0f, 0.35f, 0.22f), Color(0xFF00E5FF)),
                CharacterOutfit("kai_neon", "Neon Pulse", 1200, floatArrayOf(0.96f, 0.18f, 0.56f), floatArrayOf(0.12f, 0.14f, 0.24f), floatArrayOf(0.18f, 0.96f, 0.74f), floatArrayOf(0.18f, 0.96f, 0.74f), Color(0xFFFF2E93)),
                CharacterOutfit("kai_gold", "Cyber Gold", 2800, floatArrayOf(1.0f, 0.78f, 0.16f), floatArrayOf(0.14f, 0.14f, 0.18f), floatArrayOf(1.0f, 1.0f, 1.0f), floatArrayOf(1.0f, 0.78f, 0.16f), Color(0xFFFFCA28))
            )
        ),
        CharacterSpec(
            id = "maya",
            name = "Maya",
            role = "Track Skater",
            bio = "Rhythm-driven beat skater who glides effortlessly between rooftops and trains.",
            price = 1500,
            skinRgb = floatArrayOf(0.84f, 0.62f, 0.48f),
            hairRgb = floatArrayOf(0.24f, 0.12f, 0.28f),
            headgear = HeadgearStyle.HEADPHONES,
            bonusLabel = "+5% Coin Bonus",
            outfits = listOf(
                CharacterOutfit("maya_sunset", "Sunset Pop", 0, floatArrayOf(1.0f, 0.36f, 0.26f), floatArrayOf(0.18f, 0.24f, 0.46f), floatArrayOf(1.0f, 0.86f, 0.24f), floatArrayOf(0.98f, 0.98f, 1.0f), Color(0xFFFF5A36)),
                CharacterOutfit("maya_mint", "Mint Wave", 1600, floatArrayOf(0.18f, 0.90f, 0.64f), floatArrayOf(0.15f, 0.18f, 0.28f), floatArrayOf(1.0f, 0.36f, 0.66f), floatArrayOf(0.18f, 0.90f, 0.64f), Color(0xFF2EE59D))
            )
        ),
        CharacterSpec(
            id = "bolt",
            name = "Bolt",
            role = "Courier Bot",
            bio = "High-torque autonomous metro courier tuned for pinpoint precision hops.",
            price = 3000,
            skinRgb = floatArrayOf(0.84f, 0.90f, 0.96f),
            hairRgb = floatArrayOf(0.0f, 0.90f, 1.0f),
            headgear = HeadgearStyle.MECH_VISOR,
            bonusLabel = "+1s Magnet Duration",
            outfits = listOf(
                CharacterOutfit("bolt_prime", "Factory Prime", 0, floatArrayOf(0.88f, 0.92f, 0.98f), floatArrayOf(0.24f, 0.32f, 0.44f), floatArrayOf(0.0f, 0.92f, 1.0f), floatArrayOf(1.0f, 0.56f, 0.14f), Color(0xFF00E5FF)),
                CharacterOutfit("bolt_carbon", "Stealth Carbon", 2200, floatArrayOf(0.18f, 0.20f, 0.26f), floatArrayOf(0.10f, 0.12f, 0.16f), floatArrayOf(0.24f, 1.0f, 0.48f), floatArrayOf(0.24f, 1.0f, 0.48f), Color(0xFF2EE59D))
            )
        ),
        CharacterSpec(
            id = "zara",
            name = "Zara",
            role = "Street Artist",
            bio = "Bold muralist painting streaks of neon color across every station wall.",
            price = 5000,
            skinRgb = floatArrayOf(0.62f, 0.42f, 0.32f),
            hairRgb = floatArrayOf(0.12f, 0.10f, 0.16f),
            headgear = HeadgearStyle.BEANIE,
            bonusLabel = "+10% Score Boost",
            outfits = listOf(
                CharacterOutfit("zara_punk", "Spray Punk", 0, floatArrayOf(0.56f, 0.24f, 0.96f), floatArrayOf(0.16f, 0.18f, 0.26f), floatArrayOf(1.0f, 0.24f, 0.62f), floatArrayOf(1.0f, 0.84f, 0.20f), Color(0xFF7C4DFF)),
                CharacterOutfit("zara_prism", "Prism Glow", 2600, floatArrayOf(0.0f, 0.86f, 0.92f), floatArrayOf(0.28f, 0.14f, 0.46f), floatArrayOf(1.0f, 0.84f, 0.22f), floatArrayOf(1.0f, 0.24f, 0.62f), Color(0xFFFF2E93))
            )
        ),
        CharacterSpec(
            id = "rex",
            name = "Rex",
            role = "Express Captain",
            bio = "Veteran transit ace who knows every switchyard shortcut in the city.",
            price = 7500,
            skinRgb = floatArrayOf(0.92f, 0.74f, 0.60f),
            hairRgb = floatArrayOf(0.42f, 0.34f, 0.26f),
            headgear = HeadgearStyle.CONDUCTOR_CAP,
            bonusLabel = "+15% XP Gain",
            outfits = listOf(
                CharacterOutfit("rex_express", "Grand Express", 0, floatArrayOf(0.16f, 0.28f, 0.64f), floatArrayOf(0.12f, 0.16f, 0.28f), floatArrayOf(1.0f, 0.78f, 0.20f), floatArrayOf(0.24f, 0.18f, 0.14f), Color(0xFFFFCA28)),
                CharacterOutfit("rex_midnight", "Midnight Rail", 3000, floatArrayOf(0.68f, 0.14f, 0.24f), floatArrayOf(0.14f, 0.14f, 0.18f), floatArrayOf(1.0f, 0.82f, 0.26f), floatArrayOf(0.14f, 0.14f, 0.18f), Color(0xFFFF5A36))
            )
        ),
        CharacterSpec(
            id = "nora",
            name = "Nora",
            role = "Alpine Glider",
            bio = "Frostpeak speed-runner equipped for icy rails and crisp aerial leaps.",
            price = 10000,
            skinRgb = floatArrayOf(0.96f, 0.82f, 0.74f),
            hairRgb = floatArrayOf(0.92f, 0.76f, 0.40f),
            headgear = HeadgearStyle.SNOW_GOGGLES,
            bonusLabel = "+2s Shield Duration",
            outfits = listOf(
                CharacterOutfit("nora_frost", "Frostpeak Pro", 0, floatArrayOf(0.92f, 0.96f, 1.0f), floatArrayOf(0.16f, 0.44f, 0.76f), floatArrayOf(0.0f, 0.86f, 1.0f), floatArrayOf(0.14f, 0.30f, 0.56f), Color(0xFF80D8FF)),
                CharacterOutfit("nora_aurora", "Aurora Berry", 3600, floatArrayOf(0.90f, 0.20f, 0.52f), floatArrayOf(0.18f, 0.16f, 0.34f), floatArrayOf(0.24f, 0.96f, 0.78f), floatArrayOf(0.96f, 0.96f, 1.0f), Color(0xFFFF2E93))
            )
        ),
        CharacterSpec(
            id = "sora",
            name = "Sora",
            role = "Rooftop Ninja",
            bio = "Silent skyline acrobat who chains double-jumps and slides with zero hesitation.",
            price = 15000,
            skinRgb = floatArrayOf(0.94f, 0.79f, 0.66f),
            hairRgb = floatArrayOf(0.10f, 0.12f, 0.18f),
            headgear = HeadgearStyle.SHINOBI_MASK,
            bonusLabel = "Faster Lane Snap",
            outfits = listOf(
                CharacterOutfit("sora_crimson", "Crimson Shadow", 0, floatArrayOf(0.84f, 0.14f, 0.24f), floatArrayOf(0.12f, 0.14f, 0.20f), floatArrayOf(1.0f, 0.76f, 0.18f), floatArrayOf(0.16f, 0.18f, 0.22f), Color(0xFFFF3B5C)),
                CharacterOutfit("sora_jade", "Jade Wind", 4500, floatArrayOf(0.12f, 0.74f, 0.54f), floatArrayOf(0.10f, 0.18f, 0.20f), floatArrayOf(0.92f, 0.96f, 1.0f), floatArrayOf(0.12f, 0.74f, 0.54f), Color(0xFF2EE59D))
            )
        ),
        CharacterSpec(
            id = "nova",
            name = "Nova",
            role = "Starlight Racer",
            bio = "Championship hover-circuit legend decked out in iridescent aero armor.",
            price = 22000,
            skinRgb = floatArrayOf(0.90f, 0.72f, 0.60f),
            hairRgb = floatArrayOf(1.0f, 0.82f, 0.26f),
            headgear = HeadgearStyle.AERO_HELMET,
            bonusLabel = "+20% Score & Coins",
            outfits = listOf(
                CharacterOutfit("nova_solar", "Solar Flare", 0, floatArrayOf(1.0f, 0.76f, 0.14f), floatArrayOf(0.24f, 0.14f, 0.44f), floatArrayOf(1.0f, 0.22f, 0.58f), floatArrayOf(1.0f, 0.76f, 0.14f), Color(0xFFFFCA28)),
                CharacterOutfit("nova_galaxy", "Galaxy Drift", 6000, floatArrayOf(0.46f, 0.22f, 0.96f), floatArrayOf(0.10f, 0.14f, 0.28f), floatArrayOf(0.0f, 0.96f, 1.0f), floatArrayOf(0.0f, 0.96f, 1.0f), Color(0xFF00E5FF))
            )
        )
    )

    val hoverboards: List<HoverboardSpec> = listOf(
        HoverboardSpec("aero_board", "Aero Board", "Reliable everyday rail surfer", 0, HoverboardPerk.CLASSIC, floatArrayOf(0.0f, 0.86f, 1.0f), floatArrayOf(1.0f, 0.80f, 0.18f), Color(0xFF00E5FF)),
        HoverboardSpec("volt_cruiser", "Volt Cruiser", "Overclocked plasma thrusters", 1800, HoverboardPerk.SPEED_BOOST, floatArrayOf(1.0f, 0.42f, 0.12f), floatArrayOf(1.0f, 0.92f, 0.24f), Color(0xFFFF5A36)),
        HoverboardSpec("spring_deck", "Spring Deck", "Hydraulic launch pads built in", 3500, HoverboardPerk.SUPER_JUMP, floatArrayOf(0.18f, 0.92f, 0.58f), floatArrayOf(0.96f, 0.98f, 1.0f), Color(0xFF2EE59D)),
        HoverboardSpec("gold_magnet", "Midas Glider", "Turns every coin into double gold", 6000, HoverboardPerk.DOUBLE_COINS, floatArrayOf(1.0f, 0.78f, 0.14f), floatArrayOf(1.0f, 0.96f, 0.65f), Color(0xFFFFCA28)),
        HoverboardSpec("frost_blade", "Frost Blade", "Cryo-cooled extended glide core", 9000, HoverboardPerk.LONG_DURATION, floatArrayOf(0.50f, 0.86f, 1.0f), floatArrayOf(0.28f, 0.44f, 0.98f), Color(0xFF80D8FF)),
        HoverboardSpec("hyper_nova", "Hyper Nova", "Peak speed plus sky-high hops", 14000, HoverboardPerk.HYPER_COMBO, floatArrayOf(0.76f, 0.24f, 1.0f), floatArrayOf(1.0f, 0.22f, 0.62f), Color(0xFFFF2E93))
    )

    val cityTourStages: List<CityTourStage> = listOf(
        CityTourStage(1, "Morning Commute", "metro_central", TourGoalType.DISTANCE, 350, 400, 120),
        CityTourStage(2, "Downtown Gold Rush", "metro_central", TourGoalType.COINS, 45, 550, 150),
        CityTourStage(3, "Platform Express", "grand_junction", TourGoalType.DISTANCE, 550, 700, 180),
        CityTourStage(4, "Switchyard Weave", "grand_junction", TourGoalType.DODGES, 18, 850, 210),
        CityTourStage(5, "Underground Pulse", "neon_underpass", TourGoalType.DISTANCE, 700, 1000, 250),
        CityTourStage(6, "Tunnel Treasure", "neon_underpass", TourGoalType.COINS, 80, 1150, 280),
        CityTourStage(7, "Parade Sprint", "carnival_mile", TourGoalType.SCORE, 12000, 1300, 320),
        CityTourStage(8, "Traffic Dodge Pro", "carnival_mile", TourGoalType.DODGES, 28, 1500, 360),
        CityTourStage(9, "Bridge Run", "skyline_crossing", TourGoalType.DISTANCE, 950, 1750, 420),
        CityTourStage(10, "Skyline Score", "skyline_crossing", TourGoalType.SCORE, 22000, 2000, 480),
        CityTourStage(11, "Neon Midnight", "midnight_loop", TourGoalType.DISTANCE, 1200, 2400, 550),
        CityTourStage(12, "Night Collector", "midnight_loop", TourGoalType.COINS, 130, 2800, 620),
        CityTourStage(13, "Blizzard Dash", "frostpeak_line", TourGoalType.DISTANCE, 1500, 3400, 750),
        CityTourStage(14, "Metro Grand Master", "frostpeak_line", TourGoalType.SCORE, 40000, 5000, 1000)
    )

    val storeOffers: List<StoreOffer> = listOf(
        StoreOffer(
            id = "reward_ad_coins",
            title = "Sponsored Coin Drop",
            subtitle = "Optional rewarded bonus (AdMob-ready slot)",
            badge = "FREE BONUS",
            priceLabel = "WATCH REWARD",
            coinsGranted = 500,
            keysGranted = 1,
            boardsGranted = 1,
            accentColor = Color(0xFF2EE59D),
            isRewardedAd = true
        ),
        StoreOffer(
            id = "pack_starter",
            title = "Metro Starter Pack",
            subtitle = "3,500 Coins + 5 Revive Keys + 5 Boards",
            badge = "BEST VALUE",
            priceLabel = "$1.99 (Demo)",
            coinsGranted = 3500,
            keysGranted = 5,
            boardsGranted = 5,
            accentColor = Color(0xFF00E5FF)
        ),
        StoreOffer(
            id = "pack_vault",
            title = "Express Coin Vault",
            subtitle = "12,000 Coins + 10 Revive Keys",
            badge = "POPULAR",
            priceLabel = "$4.99 (Demo)",
            coinsGranted = 12000,
            keysGranted = 10,
            boardsGranted = 0,
            accentColor = Color(0xFFFFCA28)
        ),
        StoreOffer(
            id = "pack_mega",
            title = "Metropolis Mega Bundle",
            subtitle = "30,000 Coins + 25 Keys + 15 Hoverboards",
            badge = "MEGA",
            priceLabel = "$9.99 (Demo)",
            coinsGranted = 30000,
            keysGranted = 25,
            boardsGranted = 15,
            accentColor = Color(0xFFFF2E93)
        )
    )

    val dailyRewardSchedule: List<Pair<String, Int>> = listOf(
        "Day 1" to 400,
        "Day 2" to 750,
        "Day 3" to 1200,
        "Day 4" to 1800,
        "Day 5" to 2500,
        "Day 6" to 3500,
        "Day 7" to 6000
    )

    fun districtById(id: String): DistrictSpec = districts.firstOrNull { it.id == id } ?: districts.first()
    fun characterById(id: String): CharacterSpec = characters.firstOrNull { it.id == id } ?: characters.first()
    fun hoverboardById(id: String): HoverboardSpec = hoverboards.firstOrNull { it.id == id } ?: hoverboards.first()
}
