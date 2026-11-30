package com.example.onestopfootball.ui.matches

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.onestopfootball.data.matches.ApiFootballRepository
import com.example.onestopfootball.data.matches.FootballMatch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MatchesScreen(repository: ApiFootballRepository) {
    var selectedTab by rememberSaveable { mutableStateOf("LIVE") }
    var matches by remember { mutableStateOf<List<FootballMatch>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lastUpdated by remember { mutableStateOf<String?>(null) }
    var lastRequestAt by rememberSaveable { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()

    suspend fun loadMatches() {
        val now = System.currentTimeMillis()
        val elapsed = now - lastRequestAt
        if (lastRequestAt > 0L && elapsed < 60_000L) {
            val remaining = ((60_000L - elapsed) / 1000L) + 1
            errorMessage = "Please wait $remaining seconds before making another request."
            return
        }

        isLoading = true
        errorMessage = null
        lastRequestAt = now
        try {
            matches = if (selectedTab == "LIVE") {
                repository.fetchLiveMatches()
            } else {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                repository.fetchMatchesForDate(today)
            }
            lastUpdated = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "Unable to load match data."
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(selectedTab) {
        loadMatches()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Match Center",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Live scores and today's fixtures",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == "LIVE",
                    onClick = { selectedTab = "LIVE" },
                    label = { Text("Live") }
                )
                FilterChip(
                    selected = selectedTab == "TODAY",
                    onClick = { selectedTab = "TODAY" },
                    label = { Text("Today") }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedTab == "LIVE") "Live Matches" else "Today's Matches",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { scope.launch { loadMatches() } },
                    enabled = !isLoading
                ) {
                    Text("Refresh")
                }
            }
        }

        if (lastUpdated != null && !isLoading) {
            item {
                Text(
                    text = "Last updated: $lastUpdated (WIB)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isLoading) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("Loading match data...")
                }
            }
        }

        if (errorMessage != null && !isLoading) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = errorMessage ?: "Unable to load matches.",
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { scope.launch { loadMatches() } }) {
                            Text("Try Again")
                        }
                    }
                }
            }
        }

        if (!isLoading && errorMessage == null && matches.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            text = if (selectedTab == "LIVE") "No live matches right now." else "No fixtures found for today.",
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Try the Today tab or refresh later.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(matches, key = { it.fixtureId }) { match ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = match.leagueName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (match.isLive) "● LIVE" else match.statusText,
                            color = if (match.isLive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = match.homeTeam,
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = match.scoreText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = match.awayTeam,
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = match.kickoffTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Text(
                text = "Live-score availability and update frequency depend on competition coverage and API plan. Refresh is manual to preserve the free daily request quota.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}
