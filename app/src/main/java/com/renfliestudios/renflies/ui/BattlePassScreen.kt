package com.renfliestudios.renflies.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renfliestudios.renflies.R
import com.renfliestudios.renflies.data.BattlePass
import com.renfliestudios.renflies.data.Cosmetics
import com.renfliestudios.renflies.data.ProgressStore
import com.renfliestudios.renflies.data.ProgressUpdater
import com.renfliestudios.renflies.ui.theme.AccentCyan
import com.renfliestudios.renflies.ui.theme.AccentGreen
import com.renfliestudios.renflies.ui.theme.AccentOrange
import com.renfliestudios.renflies.ui.theme.AccentPurple
import com.renfliestudios.renflies.ui.theme.AccentRed
import com.renfliestudios.renflies.ui.theme.AccentYellow
import com.renfliestudios.renflies.ui.theme.ComicPaper
import com.renfliestudios.renflies.ui.theme.InkBlack
import com.renfliestudios.renflies.ui.theme.PanelBlue
import com.renfliestudios.renflies.ui.theme.PanelSlate

/**
 * Local mock Battle Pass screen with:
 *  - wearable Skins & Emotes equippable right from unlocked tiers,
 *  - live preview of your equipped comic bird & emote,
 *  - safe Reset to Level 1 button with confirmation dialog.
 */
@Composable
fun BattlePassScreen(progressStore: ProgressStore, onBack: () -> Unit) {
    // Bumped whenever the player equips a cosmetic or resets the Battle Pass.
    var revision by remember { mutableIntStateOf(0) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val totalXp = remember(revision) { progressStore.totalXp }
    val progress = remember(totalXp) { BattlePass.progressFor(totalXp) }
    val equippedSkin = remember(revision, progress.level) {
        Cosmetics.resolveEquippedSkin(progressStore.equippedSkinId, progress.level)
    }
    val equippedEmote = remember(revision, progress.level) {
        Cosmetics.resolveEquippedEmote(progressStore.equippedEmoteId, progress.level)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ComicSkyBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ComicPanel(
                    containerColor = AccentPurple,
                    borderWidth = 3.dp,
                    shadowOffset = 4.dp,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "BATTLE PASS",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = InkBlack
                    )
                }
                ComicActionButton(
                    text = "RESET LVL 1",
                    onClick = { showResetConfirm = true },
                    containerColor = AccentRed,
                    contentColor = Color.White,
                    fontSize = 11.sp,
                    shadowOffset = 3.dp,
                    padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Local mock pass · earn XP by playing · equip unlocked skins & emotes",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ComicPaper
            )
            Spacer(Modifier.height(10.dp))

            // Level progress + live equipped cosmetic preview card.
            ComicPanel(
                containerColor = PanelBlue.copy(alpha = 0.94f),
                borderWidth = 3.dp,
                shadowOffset = 4.dp,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ComicBirdPreview(
                        skin = equippedSkin,
                        flapPhase = 0.4f,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "LVL ${progress.level}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = AccentYellow
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "$totalXp XP total",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ComicPaper
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(InkBlack)
                                .border(2.dp, InkBlack, RoundedCornerShape(6.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.fraction.coerceIn(0f, 1f))
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AccentYellow)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (progress.isMaxLevel) "MAX LEVEL REACHED!"
                            else "${progress.xpIntoLevel} / ${progress.xpForNextLevel} XP to Level ${progress.level + 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentCyan
                        )
                        Text(
                            text = "Skin: ${equippedSkin.displayName}" +
                                if (equippedEmote != null) " · Emote: ${equippedEmote.callout}" else " · Emote: None",
                            fontSize = 10.sp,
                            color = ComicPaper
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(BattlePass.LEVELS) { level ->
                    val unlocked = progress.level >= level.level
                    val skinPreview = if (level.reward.type == BattlePass.RewardType.SKIN) {
                        level.reward.cosmeticId?.let { Cosmetics.skinById(it) }
                    } else null
                    val emoteItem = if (level.reward.type == BattlePass.RewardType.EMOTE) {
                        level.reward.cosmeticId?.let { Cosmetics.emoteById(it) }
                    } else null

                    val isEquipped = when {
                        skinPreview != null -> equippedSkin.id == skinPreview.id
                        emoteItem != null -> equippedEmote?.id == emoteItem.id
                        else -> false
                    }

                    val cardBg = when {
                        isEquipped -> Color(0xFF1F4D3A)
                        unlocked -> PanelSlate
                        else -> PanelBlue.copy(alpha = 0.85f)
                    }

                    ComicPanel(
                        containerColor = cardBg,
                        borderColor = if (isEquipped) AccentGreen else InkBlack,
                        borderWidth = if (isEquipped) 3.dp else 2.5.dp,
                        shadowOffset = 3.dp,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (skinPreview != null) {
                                ComicBirdPreview(
                                    skin = skinPreview,
                                    flapPhase = 0.2f,
                                    modifier = Modifier.size(44.dp)
                                )
                            } else {
                                RewardIconBox(level.reward, unlocked)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LVL ${level.level} · ${level.reward.name}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = when {
                                        isEquipped -> AccentGreen
                                        unlocked -> AccentYellow
                                        else -> Color(0xFF94A3B8)
                                    }
                                )
                                val subtitle = when {
                                    emoteItem != null -> "${level.xpRequired} XP · Emote (${emoteItem.callout})"
                                    skinPreview != null -> "${level.xpRequired} XP · Wearable Skin"
                                    else -> "${level.xpRequired} XP · Single-Use Charge"
                                }
                                Text(
                                    text = subtitle,
                                    fontSize = 11.sp,
                                    color = if (unlocked) ComicPaper else Color(0xFF7B8BA6)
                                )
                            }
                            when {
                                skinPreview != null && unlocked -> {
                                    ComicActionButton(
                                        text = if (isEquipped) "WEARING" else "WEAR",
                                        onClick = {
                                            ProgressUpdater.equipSkin(progressStore, skinPreview.id)
                                            revision++
                                        },
                                        containerColor = if (isEquipped) AccentGreen else AccentYellow,
                                        contentColor = InkBlack,
                                        fontSize = 10.sp,
                                        shadowOffset = 2.dp,
                                        padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                emoteItem != null && unlocked -> {
                                    ComicActionButton(
                                        text = if (isEquipped) "EQUIPPED" else "EQUIP",
                                        onClick = {
                                            val next = if (isEquipped) Cosmetics.NO_EMOTE_ID else emoteItem.id
                                            ProgressUpdater.equipEmote(progressStore, next)
                                            revision++
                                        },
                                        containerColor = if (isEquipped) AccentGreen else AccentCyan,
                                        contentColor = InkBlack,
                                        fontSize = 10.sp,
                                        shadowOffset = 2.dp,
                                        padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                !unlocked -> {
                                    Text(
                                        text = "LOCKED",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = AccentOrange.copy(alpha = 0.7f)
                                    )
                                }
                                else -> {
                                    Text(
                                        text = "CLAIMED",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = AccentGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            ComicActionButton(
                text = "BACK",
                onClick = onBack,
                containerColor = AccentYellow,
                contentColor = InkBlack,
                fontSize = 16.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = PanelBlue,
            titleContentColor = AccentYellow,
            textContentColor = ComicPaper,
            title = {
                Text("RESET BATTLE PASS?", fontWeight = FontWeight.Black)
            },
            text = {
                Text(
                    "This resets your local Battle Pass back to Level 1 (0 XP), clears pass consumables, and switches back to the Classic Bird Skin. Your best score and lifetime run stats stay safe."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ProgressUpdater.resetBattlePass(progressStore)
                        showResetConfirm = false
                        revision++
                    }
                ) {
                    Text("RESET TO LVL 1", color = AccentRed, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("CANCEL", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun RewardIconBox(reward: BattlePass.Reward, unlocked: Boolean) {
    val resId = when (reward.iconType) {
        BattlePass.RewardIcon.BIRD -> R.drawable.ic_bird
        BattlePass.RewardIcon.EMOTE -> R.drawable.ic_pass
        BattlePass.RewardIcon.SHIELD -> R.drawable.ic_shield
        BattlePass.RewardIcon.SPEED -> R.drawable.ic_speed
        BattlePass.RewardIcon.BERSERKER -> R.drawable.ic_berserker
        BattlePass.RewardIcon.BADGE -> R.drawable.ic_pass
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(InkBlack.copy(alpha = 0.5f))
            .border(2.dp, InkBlack, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            modifier = Modifier.size(26.dp),
            alpha = if (unlocked) 1f else 0.4f
        )
    }
}
