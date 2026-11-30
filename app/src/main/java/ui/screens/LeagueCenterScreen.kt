
package com.example.onestopfootball.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import coil.compose.AsyncImage

import com.example.onestopfootball.BuildConfig
import com.example.onestopfootball.data.remote.ApiClient
import com.example.onestopfootball.data.remote.LeagueCache
import com.example.onestopfootball.data.remote.LeagueRequestGate
import com.example.onestopfootball.data.remote.LeagueStanding
import com.example.onestopfootball.data.remote.LeagueTopPlayer
import com.example.onestopfootball.data.remote.LeagueStandingsApiResponse
import com.example.onestopfootball.data.remote.TopPlayersApiResponse

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ============================================
// LEAGUE CONFIGURATION
// ============================================

private data class LeagueItem(
    val id: Int,
    val name: String
)

private val LEAGUES = listOf(
    LeagueItem(39, "Premier League"),
    LeagueItem(135, "Serie A"),
    LeagueItem(140, "La Liga"),
    LeagueItem(78, "Bundesliga"),
    LeagueItem(88, "Eredivisie"),
    LeagueItem(94, "Liga Portugal"),
    LeagueItem(2, "Champions League"),
    LeagueItem(3, "Europa League"),
    LeagueItem(848, "Conference League")
)

// ============================================
// MAIN LEAGUE CENTER
// ============================================

@Composable
fun LeagueCenterScreen() {

    val context = LocalContext.current.applicationContext

    // Selected league
    var selectedLeagueId by remember {
        mutableIntStateOf(39)
    }

    // Default season based on available data
    var selectedSeason by remember {
        mutableIntStateOf(2024)
    }

    // Selected tab
    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    // Season dropdown
    var seasonExpanded by remember {
        mutableStateOf(false)
    }

    // Refresh counter
    var reload by remember {
        mutableIntStateOf(0)
    }

    // Force refresh flag
    var forceRefresh by remember {
        mutableStateOf(false)
    }

    // Active request identifier
    var activeRequestKey by remember {
        mutableStateOf("")
    }

    // ========================================
    // STANDINGS STATE
    // ========================================

    var standings by remember {
        mutableStateOf<List<List<LeagueStanding>>>(emptyList())
    }

    var standingsLoading by remember {
        mutableStateOf(false)
    }

    var standingsError by remember {
        mutableStateOf<String?>(null)
    }

    var standingsUpdatedAt by remember {
        mutableStateOf(0L)
    }

    // ========================================
    // TOP SCORERS STATE
    // ========================================

    var topScorers by remember {
        mutableStateOf<List<LeagueTopPlayer>>(emptyList())
    }

    var scorersLoading by remember {
        mutableStateOf(false)
    }

    var scorersError by remember {
        mutableStateOf<String?>(null)
    }

    var scorersUpdatedAt by remember {
        mutableStateOf(0L)
    }

    // ========================================
    // TOP ASSISTS STATE
    // ========================================

    var topAssists by remember {
        mutableStateOf<List<LeagueTopPlayer>>(emptyList())
    }

    var assistsLoading by remember {
        mutableStateOf(false)
    }

    var assistsError by remember {
        mutableStateOf<String?>(null)
    }

    var assistsUpdatedAt by remember {
        mutableStateOf(0L)
    }

    // Cache information
    var dataInfo by remember {
        mutableStateOf<String?>(null)
    }

    val selectedLeague = LEAGUES.firstOrNull {
        it.id == selectedLeagueId
    }

    // ========================================
    // LOAD ACTIVE TAB ONLY
    // ========================================

    LaunchedEffect(
        selectedLeagueId,
        selectedSeason,
        selectedTab,
        reload
    ) {

        val requestKey =
            "$selectedLeagueId-$selectedSeason-$selectedTab-$reload"

        activeRequestKey = requestKey

        val shouldForceRefresh = forceRefresh
        forceRefresh = false

        dataInfo = null

        val apiKey = BuildConfig.API_FOOTBALL_KEY

        if (apiKey.isBlank()) {

            val message = "API key belum diatur."

            when (selectedTab) {

                0 -> {
                    standingsLoading = false
                    standingsError = message
                }

                1 -> {
                    scorersLoading = false
                    scorersError = message
                }

                2 -> {
                    assistsLoading = false
                    assistsError = message
                }
            }

            return@LaunchedEffect
        }

        // =====================================
        // TAB 0: STANDINGS
        // =====================================

        if (selectedTab == 0) {

            val cached = LeagueCache.getStandings(
                context = context,
                leagueId = selectedLeagueId,
                season = selectedSeason
            )

            standings = cached?.data ?: emptyList()

            standingsUpdatedAt = cached?.savedAt ?: 0L

            standingsError = null

            standingsLoading = cached == null

            if (cached != null) {

                dataInfo =
                    "Data cache • Updated ${formatCacheTime(cached.savedAt)}"
            }

            // Use valid cache without API request
            if (
                cached != null &&
                cached.isFresh(LeagueCache.STANDINGS_TTL_MS) &&
                !shouldForceRefresh
            ) {

                standingsLoading = false
                return@LaunchedEffect
            }

            if (cached == null) {
                dataInfo = "Mengambil klasemen dari API..."
            }

            // Wait to respect API request limit
            LeagueRequestGate.waitTurn()

            if (activeRequestKey != requestKey) {
                return@LaunchedEffect
            }

            ApiClient.footballService.getStandings(
                apiKey = apiKey,
                leagueId = selectedLeagueId,
                season = selectedSeason
            ).enqueue(object : Callback<LeagueStandingsApiResponse> {

                override fun onResponse(
                    call: Call<LeagueStandingsApiResponse>,
                    response: Response<LeagueStandingsApiResponse>
                ) {

                    if (activeRequestKey != requestKey) {
                        return
                    }

                    standingsLoading = false

                    if (!response.isSuccessful) {

                        if (cached == null) {

                            standingsError =
                                "Standings HTTP ${response.code()}"

                        } else {

                            dataInfo =
                                "Update gagal. Data cache lama tetap digunakan."
                        }

                        return
                    }

                    val result = response.body()

                    if (result == null) {

                        if (cached == null) {
                            standingsError = "Standings tidak tersedia."
                        } else {
                            dataInfo = "Menggunakan data cache sebelumnya."
                        }

                        return
                    }

                    val apiError = getLeagueApiError(result.errors)

                    if (apiError != null) {

                        if (cached == null) {
                            standingsError = apiError
                        } else {
                            dataInfo =
                                "API gagal memperbarui. Data cache tetap digunakan."
                        }

                        return
                    }

                    val newStandings = result.response
                        .firstOrNull()
                        ?.league
                        ?.standings
                        ?: emptyList()

                    standings = newStandings

                    LeagueCache.saveStandings(
                        context = context,
                        leagueId = selectedLeagueId,
                        season = selectedSeason,
                        data = newStandings
                    )

                    standingsUpdatedAt = System.currentTimeMillis()

                    dataInfo =
                        "Klasemen disimpan di cache • ${formatCacheTime(standingsUpdatedAt)}"
                }

                override fun onFailure(
                    call: Call<LeagueStandingsApiResponse>,
                    t: Throwable
                ) {

                    if (activeRequestKey != requestKey) {
                        return
                    }

                    standingsLoading = false

                    if (cached == null) {

                        standingsError =
                            t.localizedMessage ?: "Gagal mengambil klasemen."

                    } else {

                        dataInfo =
                            "Koneksi gagal. Data cache sebelumnya tetap digunakan."
                    }
                }
            })
        }

        // =====================================
        // TAB 1: TOP SCORERS
        // =====================================

        else if (selectedTab == 1) {

            val cached = LeagueCache.getTopScorers(
                context = context,
                leagueId = selectedLeagueId,
                season = selectedSeason
            )

            topScorers = cached?.data ?: emptyList()

            scorersUpdatedAt = cached?.savedAt ?: 0L

            scorersError = null

            scorersLoading = cached == null

            if (cached != null) {

                dataInfo =
                    "Data cache • Updated ${formatCacheTime(cached.savedAt)}"
            }

            if (
                cached != null &&
                cached.isFresh(LeagueCache.PLAYER_STATS_TTL_MS) &&
                !shouldForceRefresh
            ) {

                scorersLoading = false
                return@LaunchedEffect
            }

            if (cached == null) {
                dataInfo = "Mengambil top scorers dari API..."
            }

            LeagueRequestGate.waitTurn()

            if (activeRequestKey != requestKey) {
                return@LaunchedEffect
            }

            ApiClient.footballService.getTopScorers(
                apiKey = apiKey,
                leagueId = selectedLeagueId,
                season = selectedSeason
            ).enqueue(object : Callback<TopPlayersApiResponse> {

                override fun onResponse(
                    call: Call<TopPlayersApiResponse>,
                    response: Response<TopPlayersApiResponse>
                ) {

                    if (activeRequestKey != requestKey) {
                        return
                    }

                    scorersLoading = false

                    if (!response.isSuccessful) {

                        if (cached == null) {

                            scorersError =
                                "Top Scorers HTTP ${response.code()}"

                        } else {

                            dataInfo =
                                "Update gagal. Data cache lama tetap digunakan."
                        }

                        return
                    }

                    val result = response.body()

                    if (result == null) {

                        if (cached == null) {
                            scorersError = "Top scorers tidak tersedia."
                        }

                        return
                    }

                    val apiError = getLeagueApiError(result.errors)

                    if (apiError != null) {

                        if (cached == null) {
                            scorersError = apiError
                        } else {
                            dataInfo =
                                "API gagal memperbarui. Data cache tetap digunakan."
                        }

                        return
                    }

                    val newPlayers = result.response.sortedByDescending {
                        it.statistics.sumOf { stat ->
                            stat.goals?.total ?: 0
                        }
                    }

                    topScorers = newPlayers

                    LeagueCache.saveTopScorers(
                        context = context,
                        leagueId = selectedLeagueId,
                        season = selectedSeason,
                        data = newPlayers
                    )

                    scorersUpdatedAt = System.currentTimeMillis()

                    dataInfo =
                        "Top scorers disimpan di cache • ${formatCacheTime(scorersUpdatedAt)}"
                }

                override fun onFailure(
                    call: Call<TopPlayersApiResponse>,
                    t: Throwable
                ) {

                    if (activeRequestKey != requestKey) {
                        return
                    }

                    scorersLoading = false

                    if (cached == null) {

                        scorersError =
                            t.localizedMessage ?: "Gagal mengambil top scorers."

                    } else {

                        dataInfo =
                            "Koneksi gagal. Data cache sebelumnya tetap digunakan."
                    }
                }
            })
        }

        // =====================================
        // TAB 2: TOP ASSISTS
        // =====================================

        else if (selectedTab == 2) {

            val cached = LeagueCache.getTopAssists(
                context = context,
                leagueId = selectedLeagueId,
                season = selectedSeason
            )

            topAssists = cached?.data ?: emptyList()

            assistsUpdatedAt = cached?.savedAt ?: 0L

            assistsError = null

            assistsLoading = cached == null

            if (cached != null) {

                dataInfo =
                    "Data cache • Updated ${formatCacheTime(cached.savedAt)}"
            }

            if (
                cached != null &&
                cached.isFresh(LeagueCache.PLAYER_STATS_TTL_MS) &&
                !shouldForceRefresh
            ) {

                assistsLoading = false
                return@LaunchedEffect
            }

            if (cached == null) {
                dataInfo = "Mengambil top assists dari API..."
            }

            LeagueRequestGate.waitTurn()

            if (activeRequestKey != requestKey) {
                return@LaunchedEffect
            }

            ApiClient.footballService.getTopAssists(
                apiKey = apiKey,
                leagueId = selectedLeagueId,
                season = selectedSeason
            ).enqueue(object : Callback<TopPlayersApiResponse> {

                override fun onResponse(
                    call: Call<TopPlayersApiResponse>,
                    response: Response<TopPlayersApiResponse>
                ) {

                    if (activeRequestKey != requestKey) {
                        return
                    }

                    assistsLoading = false

                    if (!response.isSuccessful) {

                        if (cached == null) {

                            assistsError =
                                "Top Assists HTTP ${response.code()}"

                        } else {

                            dataInfo =
                                "Update gagal. Data cache lama tetap digunakan."
                        }

                        return
                    }

                    val result = response.body()

                    if (result == null) {

                        if (cached == null) {
                            assistsError = "Top assists tidak tersedia."
                        }

                        return
                    }

                    val apiError = getLeagueApiError(result.errors)

                    if (apiError != null) {

                        if (cached == null) {
                            assistsError = apiError
                        } else {
                            dataInfo =
                                "API gagal memperbarui. Data cache tetap digunakan."
                        }

                        return
                    }

                    val newPlayers = result.response.sortedByDescending {
                        it.statistics.sumOf { stat ->
                            stat.goals?.assists ?: 0
                        }
                    }

                    topAssists = newPlayers

                    LeagueCache.saveTopAssists(
                        context = context,
                        leagueId = selectedLeagueId,
                        season = selectedSeason,
                        data = newPlayers
                    )

                    assistsUpdatedAt = System.currentTimeMillis()

                    dataInfo =
                        "Top assists disimpan di cache • ${formatCacheTime(assistsUpdatedAt)}"
                }

                override fun onFailure(
                    call: Call<TopPlayersApiResponse>,
                    t: Throwable
                ) {

                    if (activeRequestKey != requestKey) {
                        return
                    }

                    assistsLoading = false

                    if (cached == null) {

                        assistsError =
                            t.localizedMessage ?: "Gagal mengambil top assists."

                    } else {

                        dataInfo =
                            "Koneksi gagal. Data cache sebelumnya tetap digunakan."
                    }
                }
            })
        }
    }

    // ========================================
    // LEAGUE CENTER UI
    // ========================================

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        // HEADER
        Column(
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 8.dp
            )
        ) {

            Text(
                text = "Football Leagues",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Standings, top scorers and assists",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // =====================================
        // LEAGUE SELECTOR
        // =====================================

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            LEAGUES.forEach { league ->

                FilterChip(
                    selected = selectedLeagueId == league.id,

                    onClick = {
                        selectedLeagueId = league.id
                    },

                    label = {
                        Text(league.name)
                    }
                )
            }
        }

        // =====================================
        // SEASON SELECTOR
        // =====================================

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Column {

                Text(
                    text = selectedLeague?.name ?: "League",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Season $selectedSeason/${(selectedSeason + 1).toString().takeLast(2)}",
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box {

                    OutlinedButton(
                        onClick = {
                            seasonExpanded = true
                        }
                    ) {

                        Text("Change Season")
                    }

                    DropdownMenu(
                        expanded = seasonExpanded,
                        onDismissRequest = {
                            seasonExpanded = false
                        }
                    ) {

                        listOf(2024, 2025, 2026).forEach { season ->

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "$season/${(season + 1).toString().takeLast(2)}"
                                    )
                                },

                                onClick = {

                                    selectedSeason = season
                                    seasonExpanded = false
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        forceRefresh = true
                        reload++
                    }
                ) {

                    Text("↻")
                }
            }
        }

        // =====================================
        // DATA TABS
        // =====================================

        TabRow(
            selectedTabIndex = selectedTab
        ) {

            listOf(
                "Standings",
                "Top Scorers",
                "Top Assists"
            ).forEachIndexed { index, title ->

                Tab(
                    selected = selectedTab == index,

                    onClick = {
                        selectedTab = index
                    },

                    text = {
                        Text(
                            text = title,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        // =====================================
        // CACHE INFORMATION
        // =====================================

        if (!dataInfo.isNullOrBlank()) {

            Text(
                text = dataInfo ?: "",
                modifier = Modifier.padding(
                    horizontal = 16.dp,
                    vertical = 6.dp
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // =====================================
        // TAB CONTENT
        // =====================================

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {

            when (selectedTab) {

                0 -> StandingsTab(
                    standings = standings,
                    loading = standingsLoading,
                    error = standingsError
                )

                1 -> TopPlayersTab(
                    players = topScorers,
                    loading = scorersLoading,
                    error = scorersError,
                    assistsMode = false
                )

                2 -> TopPlayersTab(
                    players = topAssists,
                    loading = assistsLoading,
                    error = assistsError,
                    assistsMode = true
                )
            }
        }
    }
}

// ============================================
// STANDINGS TAB
// ============================================

@Composable
private fun StandingsTab(
    standings: List<List<LeagueStanding>>,
    loading: Boolean,
    error: String?
) {

    when {

        loading -> LeagueLoading()

        error != null -> LeagueMessage(error)

        standings.isEmpty() -> LeagueMessage(
            "Klasemen belum tersedia untuk kompetisi dan musim ini."
        )

        else -> {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                standings.forEachIndexed { index, group ->

                    val groupName = group.firstOrNull()
                        ?.group
                        ?.takeIf { it.isNotBlank() }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {

                        Text(
                            text = groupName
                                ?: if (standings.size > 1) {
                                    "Group ${index + 1}"
                                } else {
                                    "League Table"
                                },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {

                            Column(
                                modifier = Modifier.padding(8.dp)
                            ) {

                                Column(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .width(440.dp)
                                ) {

                                    StandingTableHeader()

                                    HorizontalDivider()

                                    group.forEach { team ->

                                        StandingTableRow(team)

                                        HorizontalDivider(
                                            color = MaterialTheme
                                                .colorScheme
                                                .surfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// STANDINGS TABLE HEADER
// ============================================

@Composable
private fun StandingTableHeader() {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        TableCell("#", 28.dp, true)
        TableCell("Team", 142.dp, true)
        TableCell("P", 36.dp, true)
        TableCell("W", 32.dp, true)
        TableCell("D", 32.dp, true)
        TableCell("L", 32.dp, true)
        TableCell("GD", 40.dp, true)
        TableCell("Pts", 44.dp, true)
    }
}

// ============================================
// STANDING TABLE ROW
// ============================================

@Composable
private fun StandingTableRow(
    standing: LeagueStanding
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        TableCell(
            standing.rank?.toString() ?: "-",
            28.dp
        )

        Row(
            modifier = Modifier.width(142.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            AsyncImage(
                model = standing.team?.logo,
                contentDescription = "Team logo",
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(
                modifier = Modifier.width(6.dp)
            )

            Text(
                text = standing.team?.name ?: "Unknown",
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                fontWeight = FontWeight.Medium
            )
        }

        TableCell(
            standing.all?.played?.toString() ?: "-",
            36.dp
        )

        TableCell(
            standing.all?.win?.toString() ?: "-",
            32.dp
        )

        TableCell(
            standing.all?.draw?.toString() ?: "-",
            32.dp
        )

        TableCell(
            standing.all?.lose?.toString() ?: "-",
            32.dp
        )

        TableCell(
            standing.goalsDiff?.toString() ?: "-",
            40.dp
        )

        TableCell(
            standing.points?.toString() ?: "-",
            44.dp,
            true
        )
    }
}

// ============================================
// TABLE CELL
// ============================================

@Composable
private fun TableCell(
    value: String,
    width: Dp,
    bold: Boolean = false
) {

    Text(
        text = value,
        modifier = Modifier.width(width),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (bold) {
            FontWeight.Bold
        } else {
            FontWeight.Normal
        }
    )
}

// ============================================
// TOP PLAYERS TAB
// ============================================

@Composable
private fun TopPlayersTab(
    players: List<LeagueTopPlayer>,
    loading: Boolean,
    error: String?,
    assistsMode: Boolean
) {

    when {

        loading -> LeagueLoading()

        error != null -> LeagueMessage(error)

        players.isEmpty() -> LeagueMessage(
            if (assistsMode) {
                "Data top assist belum tersedia."
            } else {
                "Data top scorer belum tersedia."
            }
        )

        else -> {

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                item {

                    Text(
                        text = if (assistsMode) {
                            "Top Assist Players"
                        } else {
                            "Top Goal Scorers"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Top ${players.size} players this season",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                itemsIndexed(players) { index, player ->

                    TopPlayerCard(
                        rank = index + 1,
                        player = player,
                        assistsMode = assistsMode
                    )
                }
            }
        }
    }
}

// ============================================
// TOP PLAYER CARD
// ============================================

@Composable
private fun TopPlayerCard(
    rank: Int,
    player: LeagueTopPlayer,
    assistsMode: Boolean
) {

    val playerName =
        player.player?.name ?: "Unknown Player"

    val photo =
        player.player?.photo

    val stats = player.statistics

    val goals = stats.sumOf {
        it.goals?.total ?: 0
    }

    val assists = stats.sumOf {
        it.goals?.assists ?: 0
    }

    val appearances = stats.sumOf {
        it.games?.appearences
            ?: it.games?.appearances
            ?: 0
    }

    val teams = stats.mapNotNull {
        it.team?.name
    }.distinct()

    val teamName = teams.joinToString(" / ")
        .ifBlank {
            "Unknown Team"
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = rank.toString(),
                modifier = Modifier.width(28.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (!photo.isNullOrBlank()) {

                AsyncImage(
                    model = photo,
                    contentDescription = playerName,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )

            } else {

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Text("⚽")
                }
            }

            Spacer(
                modifier = Modifier.width(10.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {

                Text(
                    text = playerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                Text(
                    text = teamName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )

                Text(
                    text = "$appearances appearances",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = if (assistsMode) {
                        assists.toString()
                    } else {
                        goals.toString()
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = if (assistsMode) {
                        "Assists"
                    } else {
                        "Goals"
                    },
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

// ============================================
// LOADING STATE
// ============================================

@Composable
private fun LeagueLoading() {

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {

        CircularProgressIndicator()
    }
}

// ============================================
// EMPTY OR ERROR MESSAGE
// ============================================

@Composable
private fun LeagueMessage(
    message: String
) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                text = message,
                modifier = Modifier.padding(16.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// ============================================
// API ERROR HANDLER
// ============================================

private fun getLeagueApiError(
    errors: Any?
): String? {

    if (errors == null) {
        return null
    }

    val message = when (errors) {

        is Map<*, *> -> {
            errors.values.joinToString(", ")
        }

        is Iterable<*> -> {
            errors.joinToString(", ")
        }

        else -> {
            errors.toString()
        }
    }

    return message
        .trim()
        .takeIf {
            it.isNotEmpty() &&
                    it != "[]" &&
                    it != "{}"
        }
}

// ============================================
// CACHE DATE FORMAT
// ============================================

private fun formatCacheTime(
    timestamp: Long
): String {

    val formatter = SimpleDateFormat(
        "dd MMM yyyy, HH:mm",
        Locale("id", "ID")
    )

    formatter.timeZone =
        TimeZone.getTimeZone("Asia/Jakarta")

    return formatter.format(Date(timestamp))
}
