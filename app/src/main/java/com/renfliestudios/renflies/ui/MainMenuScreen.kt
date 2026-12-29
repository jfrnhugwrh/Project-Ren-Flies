package com.renfliestudios.renflies.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renfliestudios.renflies.R
import com.renfliestudios.renflies.data.BattlePass
import com.renfliestudios.renflies.data.Cosmetics
import com.renfliestudios.renflies.data.ProgressStore
import com.renfliestudios.renflies.ui.theme.AccentCyan
import com.renfliestudios.renflies.ui.theme.AccentGreen
import com.renfliestudios.renflies.ui.theme.AccentPurple
import com.renfliestudios.renflies.ui.theme.AccentRed
import com.renfliestudios.renflies.ui.theme.AccentYellow
import com.renfliestudios.renflies.ui.theme.ComicPaper
import com.renfliestudios.renflies.ui.theme.InkBlack
import com.renfliestudios.renflies.ui.theme.PanelBlue
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    progressStore: ProgressStore,
    onPlay: () -> Unit,
    onPractice: () -> Unit,
    onLeaderboard: () -> Unit,
    onBattlePass: () -> Unit
) {
    var soundOn by remember { mutableStateOf(progressStore.soundEnabled) }
    val bp = BattlePass.progressFor(progressStore.totalXp)
    val equippedSkin = Cosmetics.resolveEquippedSkin(progressStore.equippedSkinId, bp.level)
    val equippedEmote = Cosmetics.resolveEquippedEmote(progressStore.equippedEmoteId, bp.level)

    val bobTransition = rememberInfiniteTransition(label = "menuBob")
    val phase by bobTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Restart),
        label = "flapPhase"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        ComicSkyBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ComicBirdPreview(
                skin = equippedSkin,
                flapPhase = phase * 2f,
                modifier = Modifier
                    .size(136.dp)
                    .offset(y = (sin(phase) * 6f).dp)
            )

            // Comic title plaque with hard offset shadow.
            ComicPanel(
                containerColor = AccentYellow,
                borderWidth = 4.dp,
                shadowOffset = 6.dp,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "REN FLIES",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = InkBlack,
                    letterSpacing = 1.5.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "FLAP · DODGE · BLAST THE SKY WARDEN",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = ComicPaper,
                letterSpacing = 0.8.sp
            )

            Spacer(Modifier.height(18.dp))
            ComicPanel(
                containerColor = PanelBlue.copy(alpha = 0.92f),
                borderWidth = 3.dp,
                shadowOffset = 4.dp,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "BEST SCORE: ${progressStore.bestScore}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = AccentYellow
                    )
                    Text(
                        text = "Pass Level ${bp.level} · ${progressStore.totalXp} XP · Runs ${progressStore.gamesPlayed} · KOs ${progressStore.bossesDefeated}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AccentCyan,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Wearing: ${equippedSkin.displayName}" +
                            if (equippedEmote != null) " · ${equippedEmote.displayName}" else "",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ComicPaper
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            ComicActionButton(
                text = "PLAY",
                onClick = onPlay,
                containerColor = AccentYellow,
                contentColor = InkBlack,
                fontSize = 24.sp,
                cornerRadius = 16.dp,
                shadowOffset = 6.dp,
                borderWidth = 4.dp,
                padding = PaddingValues(vertical = 15.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            ComicActionButton(
                text = "PRACTICE MODE",
                onClick = onPractice,
                containerColor = AccentGreen,
                contentColor = InkBlack,
                fontSize = 15.sp,
                cornerRadius = 14.dp,
                shadowOffset = 4.dp,
                borderWidth = 3.dp,
                padding = PaddingValues(vertical = 11.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ComicActionButton(
                    text = "LEADERBOARD",
                    onClick = onLeaderboard,
                    containerColor = AccentCyan,
                    contentColor = InkBlack,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                ComicActionButton(
                    text = "BATTLE PASS",
                    onClick = onBattlePass,
                    containerColor = AccentPurple,
                    contentColor = InkBlack,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ComicActionButton(
                    text = if (soundOn) "SOUND: ON" else "SOUND: OFF",
                    onClick = {
                        soundOn = !soundOn
                        progressStore.soundEnabled = soundOn
                        progressStore.save()
                    },
                    containerColor = if (soundOn) AccentGreen else AccentRed,
                    contentColor = if (soundOn) InkBlack else Color.White,
                    fontSize = 12.sp,
                    padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_trophy),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Local Arcade",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ComicPaper
                )
            }
        }
    }
}
