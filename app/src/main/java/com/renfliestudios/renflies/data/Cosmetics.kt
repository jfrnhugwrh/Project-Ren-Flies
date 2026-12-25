package com.renfliestudios.renflies.data

/**
 * Pure-Kotlin catalog of wearable Battle Pass cosmetics (bird skins and
 * in-game comic emotes). Contains no Android dependencies so unit tests can
 * verify unlock levels and equipping rules directly.
 */
enum class BirdAccessory {
    NONE,
    HEADBAND,
    VISOR,
    CROWN,
    LIGHTNING_STRIPE,
    FLAME_CREST,
    AVIATOR_GOGGLES,
    LEGEND_HALO
}

data class BirdSkin(
    val id: String,
    val displayName: String,
    val unlockLevel: Int,
    val bodyHex: Long,
    val bodyShadowHex: Long,
    val bodyHighlightHex: Long,
    val wingHex: Long,
    val wingShadowHex: Long,
    val beakHex: Long,
    val accentHex: Long,
    val accessory: BirdAccessory = BirdAccessory.NONE
)

data class BirdEmote(
    val id: String,
    val displayName: String,
    val unlockLevel: Int,
    val callout: String,
    val bubbleHex: Long,
    val textHex: Long,
    val accentHex: Long
)

object Cosmetics {

    const val DEFAULT_SKIN_ID = "classic"
    const val NO_EMOTE_ID = ""

    val SKINS: List<BirdSkin> = listOf(
        BirdSkin(
            id = "classic",
            displayName = "Classic Bird Skin",
            unlockLevel = 1,
            bodyHex = 0xFFFFD43B,
            bodyShadowHex = 0xFFE69F00,
            bodyHighlightHex = 0xFFFFF3B0,
            wingHex = 0xFFFF7A21,
            wingShadowHex = 0xFFC94B0A,
            beakHex = 0xFFFF5C28,
            accentHex = 0xFFFFFFFF,
            accessory = BirdAccessory.NONE
        ),
        BirdSkin(
            id = "crimson",
            displayName = "Crimson Bird Skin",
            unlockLevel = 4,
            bodyHex = 0xFFE53935,
            bodyShadowHex = 0xFF9B1515,
            bodyHighlightHex = 0xFFFF8A80,
            wingHex = 0xFF7B1113,
            wingShadowHex = 0xFF420608,
            beakHex = 0xFFFFC107,
            accentHex = 0xFFFFD54F,
            accessory = BirdAccessory.HEADBAND
        ),
        BirdSkin(
            id = "midnight",
            displayName = "Midnight Bird Skin",
            unlockLevel = 7,
            bodyHex = 0xFF283593,
            bodyShadowHex = 0xFF13194F,
            bodyHighlightHex = 0xFF5C6BC0,
            wingHex = 0xFF1A237E,
            wingShadowHex = 0xFF0A0F33,
            beakHex = 0xFF4FC3F7,
            accentHex = 0xFF00E5FF,
            accessory = BirdAccessory.VISOR
        ),
        BirdSkin(
            id = "golden",
            displayName = "Golden Bird Skin",
            unlockLevel = 10,
            bodyHex = 0xFFFFC400,
            bodyShadowHex = 0xFFB8860B,
            bodyHighlightHex = 0xFFFFF59D,
            wingHex = 0xFFFFA000,
            wingShadowHex = 0xFF9C5700,
            beakHex = 0xFFFF6D00,
            accentHex = 0xFFFF1744,
            accessory = BirdAccessory.CROWN
        ),
        BirdSkin(
            id = "neon",
            displayName = "Neon Bird Skin",
            unlockLevel = 13,
            bodyHex = 0xFF00E676,
            bodyShadowHex = 0xFF008B46,
            bodyHighlightHex = 0xFFB9F6CA,
            wingHex = 0xFF00B8D4,
            wingShadowHex = 0xFF006978,
            beakHex = 0xFFFFEA00,
            accentHex = 0xFFFFEA00,
            accessory = BirdAccessory.LIGHTNING_STRIPE
        ),
        BirdSkin(
            id = "phoenix",
            displayName = "Phoenix Bird Skin",
            unlockLevel = 16,
            bodyHex = 0xFFFF6D00,
            bodyShadowHex = 0xFFB71C1C,
            bodyHighlightHex = 0xFFFFE082,
            wingHex = 0xFFFF3D00,
            wingShadowHex = 0xFF8E0000,
            beakHex = 0xFFFFD600,
            accentHex = 0xFFFFEA00,
            accessory = BirdAccessory.FLAME_CREST
        ),
        BirdSkin(
            id = "platinum",
            displayName = "Platinum Bird Skin",
            unlockLevel = 19,
            bodyHex = 0xFFCFD8DC,
            bodyShadowHex = 0xFF78909C,
            bodyHighlightHex = 0xFFFFFFFF,
            wingHex = 0xFF90CAF9,
            wingShadowHex = 0xFF426B8A,
            beakHex = 0xFFFFA726,
            accentHex = 0xFF40C4FF,
            accessory = BirdAccessory.AVIATOR_GOGGLES
        ),
        BirdSkin(
            id = "legend",
            displayName = "Legend Badge Skin",
            unlockLevel = 20,
            bodyHex = 0xFF212136,
            bodyShadowHex = 0xFF0C0C18,
            bodyHighlightHex = 0xFF4A4A75,
            wingHex = 0xFFAA00FF,
            wingShadowHex = 0xFF4A148C,
            beakHex = 0xFFFFD740,
            accentHex = 0xFFFFD740,
            accessory = BirdAccessory.LEGEND_HALO
        )
    )

    val EMOTES: List<BirdEmote> = listOf(
        BirdEmote(
            id = "wave",
            displayName = "Wave Emote",
            unlockLevel = 2,
            callout = "HI!",
            bubbleHex = 0xFFFFF8E1,
            textHex = 0xFF11131C,
            accentHex = 0xFF4FC3F7
        ),
        BirdEmote(
            id = "flap",
            displayName = "Flap Emote",
            unlockLevel = 5,
            callout = "WHOOSH!",
            bubbleHex = 0xFFE3F2FD,
            textHex = 0xFF0D47A1,
            accentHex = 0xFF00E5FF
        ),
        BirdEmote(
            id = "spin",
            displayName = "Spin Emote",
            unlockLevel = 8,
            callout = "ZOOM!",
            bubbleHex = 0xFFF3E5F5,
            textHex = 0xFF4A148C,
            accentHex = 0xFFEA80FC
        ),
        BirdEmote(
            id = "taunt",
            displayName = "Taunt Emote",
            unlockLevel = 11,
            callout = "HA!",
            bubbleHex = 0xFFFFEBEE,
            textHex = 0xFFB71C1C,
            accentHex = 0xFFFF5252
        ),
        BirdEmote(
            id = "victory",
            displayName = "Victory Emote",
            unlockLevel = 14,
            callout = "GG!",
            bubbleHex = 0xFFFFFDE7,
            textHex = 0xFFE65100,
            accentHex = 0xFFFFD600
        ),
        BirdEmote(
            id = "flex",
            displayName = "Flex Emote",
            unlockLevel = 17,
            callout = "POW!",
            bubbleHex = 0xFFE8F5E9,
            textHex = 0xFF1B5E20,
            accentHex = 0xFF69F0AE
        )
    )

    fun skinById(id: String): BirdSkin =
        SKINS.firstOrNull { it.id == id } ?: SKINS.first()

    fun emoteById(id: String): BirdEmote? =
        if (id.isBlank()) null else EMOTES.firstOrNull { it.id == id }

    /** Returns the equipped skin if unlocked at [currentLevel], else Classic. */
    fun resolveEquippedSkin(id: String, currentLevel: Int): BirdSkin {
        val candidate = skinById(id)
        return if (currentLevel >= candidate.unlockLevel) candidate else SKINS.first()
    }

    /** Returns the equipped emote if unlocked at [currentLevel], else null. */
    fun resolveEquippedEmote(id: String, currentLevel: Int): BirdEmote? {
        val candidate = emoteById(id) ?: return null
        return if (currentLevel >= candidate.unlockLevel) candidate else null
    }
}
