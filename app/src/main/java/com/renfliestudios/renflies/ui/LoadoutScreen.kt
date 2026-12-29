package com.renfliestudios.renflies.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renfliestudios.renflies.R
import com.renfliestudios.renflies.data.BattlePass
import com.renfliestudios.renflies.data.Cosmetics
import com.renfliestudios.renflies.data.ProgressStore
import com.renfliestudios.renflies.game.Difficulty
import com.renfliestudios.renflies.game.DifficultyManager
import com.renfliestudios.renflies.game.PowerUpType
import com.renfliestudios.renflies.ui.theme.AccentCyan
import com.renfliestudios.renflies.ui.theme.AccentGreen
import com.renfliestudios.renflies.ui.theme.AccentPurple
import com.renfliestudios.renflies.ui.theme.AccentRed
import com.renfliestudios.renflies.ui.theme.AccentYellow
import com.renfliestudios.renflies.ui.theme.ComicPaper
import com.renfliestudios.renflies.ui.theme.InkBlack
import com.renfliestudios.renflies.ui.theme.PanelBlue

/**
 * Pre-game loadout & difficulty selection styled as a comic gear sheet,
 * showing the reworked power-up balance notes and currently worn cosmetic.
 */
@Composable
fun LoadoutScreen(
    progressStore: ProgressStore,
    onStartRun: (Map<PowerUpType, Int>) -> Unit,
    onBack: () -> Unit
) {
    var selectedDifficulty by remember { mutableStateOf(DifficultyManager.current) }
    var equipped by remember { mutableStateOf(setOf<PowerUpType>()) }
    val bpLevel = BattlePass.levelForXp(progressStore.totalXp)
    val equippedSkin = Cosmetics.resolveEquippedSkin(progressStore.equippedSkinId, bpLevel)
    val equippedEmote = Cosmetics.resolveEquippedEmote(progressStore.equippedEmoteId, bpLevel)

    fun ownedCount(type: PowerUpType): Int = when (type) {
        PowerUpType.SHIELD -> progressStore.ownedShields
        PowerUpType.SPEED_BOOST -> progressStore.ownedSpeedBoosts
        PowerUpType.BERSERKER -> progressStore.ownedBerserkers
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ComicSkyBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    ComicPanel(
                        containerColor = AccentCyan,
                        borderWidth = 3.dp,
                        shadowOffset = 4.dp,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "LOADOUT",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = InkBlack
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Wearing ${equippedSkin.displayName}" +
                            if (equippedEmote != null) " · ${equippedEmote.callout}" else "",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComicPaper
                    )
                }
                ComicBirdPreview(
                    skin = equippedSkin,
                    flapPhase = 0.5f,
                    modifier = Modifier.size(68.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text("DIFFICULTY", fontSize = 14.sp, fontWeight = FontWeight.Black, color = AccentYellow)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Difficulty.values().forEach { d ->
                    val selected = selectedDifficulty == d
                    ComicActionButton(
                        text = "${d.displayName}\n♥ ${d.livesLabel}",
                        onClick = { selectedDifficulty = d },
                        containerColor = if (selected) AccentYellow else PanelBlue,
                        contentColor = if (selected) InkBlack else ComicPaper,
                        fontSize = 10.sp,
                        cornerRadius = 10.dp,
                        shadowOffset = 3.dp,
                        padding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (selectedDifficulty.hasInfiniteLives) {
                    "EASY: Infinite lives · Respawn past hit tubes"
                } else {
                    "${selectedDifficulty.displayName}: ${selectedDifficulty.startingLives} " +
                        (if (selectedDifficulty.startingLives == 1) "life" else "lives") +
                        " max · Extra Life hearts spawn (capped at ${selectedDifficulty.maxLives})"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ComicPaper
            )

            Spacer(Modifier.height(18.dp))
            Text(
                "REWORKED POWER-UPS (SINGLE-USE CHARGES)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = AccentYellow
            )
            Spacer(Modifier.height(8.dp))
            PowerUpType.values().forEach { type ->
                PowerUpLoadoutRow(
                    type = type,
                    owned = ownedCount(type),
                    isEquipped = type in equipped,
                    onToggle = {
                        equipped = if (type in equipped) equipped - type else equipped + type
                    }
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(16.dp))
            ComicActionButton(
                text = "START RUN",
                onClick = {
                    DifficultyManager.current = selectedDifficulty
                    for (type in equipped) {
                        when (type) {
                            PowerUpType.SHIELD -> progressStore.ownedShields -= 1
                            PowerUpType.SPEED_BOOST -> progressStore.ownedSpeedBoosts -= 1
                            PowerUpType.BERSERKER -> progressStore.ownedBerserkers -= 1
                        }
                    }
                    progressStore.save()
                    onStartRun(equipped.associateWith { 1 })
                },
                containerColor = AccentYellow,
                contentColor = InkBlack,
                fontSize = 20.sp,
                shadowOffset = 5.dp,
                padding = PaddingValues(vertical = 15.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            ComicActionButton(
                text = "BACK",
                onClick = onBack,
                containerColor = PanelBlue,
                contentColor = ComicPaper,
                fontSize = 15.sp,
                shadowOffset = 4.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PowerUpLoadoutRow(
    type: PowerUpType,
    owned: Int,
    isEquipped: Boolean,
    onToggle: () -> Unit
) {
    val accent = when (type) {
        PowerUpType.SHIELD -> AccentCyan
        PowerUpType.SPEED_BOOST -> AccentYellow
        PowerUpType.BERSERKER -> AccentRed
    }
    ComicPanel(
        containerColor = PanelBlue.copy(alpha = 0.94f),
        borderColor = if (isEquipped) AccentGreen else InkBlack,
        borderWidth = 3.dp,
        shadowOffset = 4.dp,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = type.iconRes()),
                contentDescription = null,
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(type.displayName, fontSize = 14.sp, fontWeight = FontWeight.Black, color = accent)
                Text(type.shortDescription, fontSize = 10.sp, color = ComicPaper)
                Text(
                    text = if (owned > 0) "Owned: $owned" else "Locked — earn via Battle Pass",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (owned > 0) AccentGreen else Color(0xFF94A3B8)
                )
            }
            Spacer(Modifier.size(8.dp))
            ComicActionButton(
                text = if (isEquipped) "READY" else "EQUIP",
                onClick = onToggle,
                enabled = owned > 0,
                containerColor = if (isEquipped) AccentGreen else AccentPurple,
                contentColor = InkBlack,
                fontSize = 11.sp,
                shadowOffset = 2.dp,
                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}

private fun PowerUpType.iconRes(): Int = when (this) {
    PowerUpType.SHIELD -> R.drawable.ic_shield
    PowerUpType.SPEED_BOOST -> R.drawable.ic_speed
    PowerUpType.BERSERKER -> R.drawable.ic_berserker
}