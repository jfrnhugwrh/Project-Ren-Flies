package com.renfliestudios.renflies.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renfliestudios.renflies.data.Leaderboard
import com.renfliestudios.renflies.ui.theme.AccentCyan
import com.renfliestudios.renflies.ui.theme.AccentOrange
import com.renfliestudios.renflies.ui.theme.AccentYellow
import com.renfliestudios.renflies.ui.theme.ComicPaper
import com.renfliestudios.renflies.ui.theme.InkBlack
import com.renfliestudios.renflies.ui.theme.PanelBlue

/**
 * Local mock leaderboard screen restyled with comic cards and podium accents.
 */
@Composable
fun LeaderboardScreen(bestScore: Int, onBack: () -> Unit) {
    val entries = Leaderboard.entries(playerBestScore = bestScore)

    Box(modifier = Modifier.fillMaxSize()) {
        ComicSkyBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ComicPanel(
                    containerColor = AccentYellow,
                    borderWidth = 3.dp,
                    shadowOffset = 4.dp,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "LEADERBOARD",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = InkBlack
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Local mock rankings on this device",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ComicPaper,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(entries) { index, entry ->
                    val rankColor = when (index) {
                        0 -> AccentYellow
                        1 -> Color(0xFFCFD8DC)
                        2 -> AccentOrange
                        else -> Color(0xFF94A3B8)
                    }
                    ComicPanel(
                        containerColor = if (entry.isPlayer) Color(0xFF164E63) else PanelBlue.copy(alpha = 0.94f),
                        borderColor = if (entry.isPlayer) AccentCyan else InkBlack,
                        borderWidth = 2.5.dp,
                        shadowOffset = 3.dp,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${index + 1}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = rankColor,
                                modifier = Modifier.width(44.dp)
                            )
                            Text(
                                text = entry.name + if (entry.isPlayer) " (YOU)" else "",
                                fontSize = 15.sp,
                                fontWeight = if (entry.isPlayer) FontWeight.Black else FontWeight.Bold,
                                color = if (entry.isPlayer) AccentCyan else ComicPaper,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = entry.score.toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = AccentYellow
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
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
}
