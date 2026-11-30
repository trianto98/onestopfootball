
package com.example.onestopfootball.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.example.onestopfootball.BuildConfig
import com.example.onestopfootball.data.remote.*

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

// ============================================
// MATCH DETAIL SCREEN
// ============================================

@Composable
fun MatchDetailScreen(
    fixtureId: Int,
    onBack: () -> Unit
) {

    // Fixture information
    var fixture by remember(fixtureId) {
        mutableStateOf<FixtureItem?>(null)
    }

    // Lineup information
    var lineups by remember(fixtureId) {
        mutableStateOf<List<FixtureLineup>>(emptyList())
    }

    // Events information
    var events by remember(fixtureId) {
        mutableStateOf<List<MatchEvent>>(emptyList())
    }

    // Statistics information
    var statistics by remember(fixtureId) {
        mutableStateOf<List<FixtureTeamStatistics>>(emptyList())
    }

    // Loading states
    var fixtureLoading by remember(fixtureId) {
        mutableStateOf(true)
    }

    var lineupLoading by remember(fixtureId) {
        mutableStateOf(true)
    }

    var eventsLoading by remember(fixtureId) {
        mutableStateOf(true)
    }

    var statisticsLoading by remember(fixtureId) {
        mutableStateOf(true)
    }

    // Error messages
    var fixtureError by remember(fixtureId) {
        mutableStateOf<String?>(null)
    }

    var lineupError by remember(fixtureId) {
        mutableStateOf<String?>(null)
    }

    var eventsError by remember(fixtureId) {
        mutableStateOf<String?>(null)
    }

    var statisticsError by remember(fixtureId) {
        mutableStateOf<String?>(null)
    }

    // Selected tab
    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    // Refresh counter
    var reload by remember(fixtureId) {
        mutableIntStateOf(0)
    }

    // ========================================
    // FETCH MATCH DATA
    // ========================================

    LaunchedEffect(fixtureId, reload) {

        fixtureLoading = true
        lineupLoading = true
        eventsLoading = true
        statisticsLoading = true

        fixtureError = null
        lineupError = null
        eventsError = null
        statisticsError = null

        fixture = null
        lineups = emptyList()
        events = emptyList()
        statistics = emptyList()

        val apiKey = BuildConfig.API_FOOTBALL_KEY

        if (apiKey.isBlank()) {

            fixtureLoading = false
            lineupLoading = false
            eventsLoading = false
            statisticsLoading = false

            fixtureError = "API key belum diatur."

            lineupError = "API key belum diatur."
            eventsError = "API key belum diatur."
            statisticsError = "API key belum diatur."

            return@LaunchedEffect
        }

        // =====================================
        // 1. FIXTURE DETAIL
        // =====================================

        ApiClient.footballService.getFixtureById(
            apiKey = apiKey,
            fixtureId = fixtureId
        ).enqueue(object : Callback<FixtureApiResponse> {

            override fun onResponse(
                call: Call<FixtureApiResponse>,
                response: Response<FixtureApiResponse>
            ) {

                fixtureLoading = false

                if (!response.isSuccessful) {

                    fixtureError =
                        "Fixture error: HTTP ${response.code()}"

                    return
                }

                val result = response.body()

                if (result == null) {

                    fixtureError = "Fixture data tidak tersedia."

                    return
                }

                if (!result.errors.isNullOrEmpty()) {

                    fixtureError =
                        result.errors.values.joinToString(", ") {
                            it.toString()
                        }

                    return
                }

                fixture = result.response.firstOrNull()

                if (fixture == null) {
                    fixtureError = "Pertandingan tidak ditemukan."
                }
            }

            override fun onFailure(
                call: Call<FixtureApiResponse>,
                t: Throwable
            ) {

                fixtureLoading = false

                fixtureError =
                    t.localizedMessage ?: "Gagal mengambil fixture."
            }
        })

        // =====================================
        // 2. STARTING LINEUP
        // =====================================

        ApiClient.footballService.getLineups(
            apiKey = apiKey,
            fixtureId = fixtureId
        ).enqueue(object : Callback<LineupsApiResponse> {

            override fun onResponse(
                call: Call<LineupsApiResponse>,
                response: Response<LineupsApiResponse>
            ) {

                lineupLoading = false

                if (!response.isSuccessful) {

                    lineupError =
                        "Lineup error: HTTP ${response.code()}"

                    return
                }

                val result = response.body()

                if (result == null) {

                    lineupError = "Lineup belum tersedia."

                    return
                }

                if (!result.errors.isNullOrEmpty()) {

                    lineupError =
                        result.errors.values.joinToString(", ") {
                            it.toString()
                        }

                    return
                }

                lineups = result.response
            }

            override fun onFailure(
                call: Call<LineupsApiResponse>,
                t: Throwable
            ) {

                lineupLoading = false

                lineupError =
                    t.localizedMessage ?: "Gagal mengambil lineup."
            }
        })

        // =====================================
        // 3. MATCH EVENTS
        // =====================================

        ApiClient.footballService.getEvents(
            apiKey = apiKey,
            fixtureId = fixtureId
        ).enqueue(object : Callback<EventsApiResponse> {

            override fun onResponse(
                call: Call<EventsApiResponse>,
                response: Response<EventsApiResponse>
            ) {

                eventsLoading = false

                if (!response.isSuccessful) {

                    eventsError =
                        "Events error: HTTP ${response.code()}"

                    return
                }

                val result = response.body()

                if (result == null) {

                    events = emptyList()
                    return
                }

                if (!result.errors.isNullOrEmpty()) {

                    eventsError =
                        result.errors.values.joinToString(", ") {
                            it.toString()
                        }

                    return
                }

                events = result.response.sortedWith(
                    compareBy<MatchEvent> {
                        it.time?.elapsed ?: Int.MAX_VALUE
                    }.thenBy {
                        it.time?.extra ?: 0
                    }
                )
            }

            override fun onFailure(
                call: Call<EventsApiResponse>,
                t: Throwable
            ) {

                eventsLoading = false

                eventsError =
                    t.localizedMessage ?: "Gagal mengambil events."
            }
        })

        // =====================================
        // 4. MATCH STATISTICS
        // =====================================

        ApiClient.footballService.getStatistics(
            apiKey = apiKey,
            fixtureId = fixtureId
        ).enqueue(object : Callback<StatisticsApiResponse> {

            override fun onResponse(
                call: Call<StatisticsApiResponse>,
                response: Response<StatisticsApiResponse>
            ) {

                statisticsLoading = false

                if (!response.isSuccessful) {

                    statisticsError =
                        "Statistics error: HTTP ${response.code()}"

                    return
                }

                val result = response.body()

                if (result == null) {

                    statistics = emptyList()
                    return
                }

                if (!result.errors.isNullOrEmpty()) {

                    statisticsError =
                        result.errors.values.joinToString(", ") {
                            it.toString()
                        }

                    return
                }

                statistics = result.response
            }

            override fun onFailure(
                call: Call<StatisticsApiResponse>,
                t: Throwable
            ) {

                statisticsLoading = false

                statisticsError =
                    t.localizedMessage ?: "Gagal mengambil statistics."
            }
        })
    }

    // ========================================
    // MATCH DETAIL UI
    // ========================================

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        // TOP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            TextButton(
                onClick = onBack
            ) {

                Text("← Back")
            }

            Text(
                text = "MATCH CENTER",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            TextButton(
                onClick = {
                    reload++
                }
            ) {

                Text("Refresh")
            }
        }

        // FIXTURE LOADING
        if (fixtureLoading) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {

                CircularProgressIndicator()
            }
        }

        // FIXTURE ERROR
        else if (fixture == null) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        text = fixtureError
                            ?: "Pertandingan tidak ditemukan."
                    )

                    TextButton(
                        onClick = {
                            reload++
                        }
                    ) {

                        Text("Try Again")
                    }
                }
            }
        }

        // MATCH CONTENT
        else {

            val match = fixture!!

            MatchSummaryCard(match)

            // DETAIL TABS
            val tabs = listOf(
                "Events",
                "Lineups",
                "Statistics"
            )

            ScrollableTabRow(
                selectedTabIndex = selectedTab
            ) {

                tabs.forEachIndexed { index, title ->

                    Tab(
                        selected = selectedTab == index,

                        onClick = {
                            selectedTab = index
                        },

                        text = {
                            Text(title)
                        }
                    )
                }
            }

            // SELECTED TAB CONTENT
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {

                when (selectedTab) {

                    0 -> MatchEventsContent(
                        events = events,
                        loading = eventsLoading,
                        error = eventsError
                    )

                    1 -> MatchLineupsContent(
                        lineups = lineups,
                        loading = lineupLoading,
                        error = lineupError
                    )

                    2 -> MatchStatisticsContent(
                        fixture = match,
                        statistics = statistics,
                        loading = statisticsLoading,
                        error = statisticsError
                    )
                }
            }
        }
    }
}

// ============================================
// MATCH SUMMARY CARD
// ============================================

@Composable
fun MatchSummaryCard(
    fixture: FixtureItem
) {

    val homeName =
        fixture.teams?.home?.name ?: "Home"

    val awayName =
        fixture.teams?.away?.name ?: "Away"

    val homeLogo =
        fixture.teams?.home?.logo

    val awayLogo =
        fixture.teams?.away?.logo

    val homeGoals = fixture.goals?.home
    val awayGoals = fixture.goals?.away

    val score = if (
        homeGoals != null && awayGoals != null
    ) {

        "$homeGoals - $awayGoals"

    } else {

        "VS"
    }

    val status =
        fixture.fixture?.status?.short ?: "NS"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = fixture.league?.name
                    ?: "Football Match",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    TeamLogo(
                        logoUrl = homeLogo,
                        teamName = homeName
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text = homeName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        text = score,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    TeamLogo(
                        logoUrl = awayLogo,
                        teamName = awayName
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text = awayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = formatFixtureDate(
                    fixture.fixture?.date
                ),
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

// ============================================
// MATCH EVENTS CONTENT
// ============================================

@Composable
fun MatchEventsContent(
    events: List<MatchEvent>,
    loading: Boolean,
    error: String?
) {

    if (loading) {

        LoadingContent()

    } else if (error != null) {

        InfoMessage(error)

    } else if (events.isEmpty()) {

        EmptyMatchMessage(
            message = "Belum ada event pertandingan yang tersedia."
        )

    } else {

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            item {

                Text(
                    text = "Match Timeline",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(events) { event ->

                MatchEventCard(event)
            }
        }
    }
}

// ============================================
// EVENT CARD
// ============================================

@Composable
fun MatchEventCard(
    event: MatchEvent
) {

    val eventIcon = when {

        event.type.equals(
            "Goal",
            ignoreCase = true
        ) -> "⚽"

        event.type.equals(
            "Card",
            ignoreCase = true
        ) && event.detail?.contains(
            "yellow",
            ignoreCase = true
        ) == true -> "🟨"

        event.type.equals(
            "Card",
            ignoreCase = true
        ) -> "🟥"

        event.type.equals(
            "subst",
            ignoreCase = true
        ) -> "🔄"

        event.type.equals(
            "Var",
            ignoreCase = true
        ) -> "📺"

        else -> "•"
    }

    val minute = buildString {

        append(event.time?.elapsed ?: "?")

        if (event.time?.extra != null) {

            append("+${event.time.extra}")
        }

        append("'")
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = minute,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(48.dp)
            )

            Text(
                text = eventIcon,
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(
                modifier = Modifier.width(12.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {

                Text(
                    text = event.player?.name
                        ?: event.detail
                        ?: "Match Event",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "${event.type ?: "Event"} - ${event.detail ?: "No detail"}",
                    style = MaterialTheme.typography.bodySmall
                )

                if (
                    event.type.equals(
                        "Goal",
                        ignoreCase = true
                    ) && !event.assist?.name.isNullOrBlank()
                ) {

                    Text(
                        text = "Assist: ${event.assist?.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = event.team?.name ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                if (!event.comments.isNullOrBlank()) {

                    Text(
                        text = event.comments,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

// ============================================
// MATCH LINEUPS CONTENT
// ============================================

@Composable
fun MatchLineupsContent(
    lineups: List<FixtureLineup>,
    loading: Boolean,
    error: String?
) {

    if (loading) {

        LoadingContent()

    } else if (error != null) {

        InfoMessage(error)

    } else if (lineups.isEmpty()) {

        EmptyMatchMessage(
            message = "Starting lineup belum tersedia untuk pertandingan ini."
        )

    } else {

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item {

                Text(
                    text = "Starting Lineups",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(lineups) { lineup ->

                LineupTeamCard(lineup)
            }
        }
    }
}

// ============================================
// LINEUP TEAM CARD
// ============================================

@Composable
fun LineupTeamCard(
    lineup: FixtureLineup
) {

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // TEAM HEADER
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                TeamLogo(
                    logoUrl = lineup.team?.logo,
                    teamName = lineup.team?.name ?: "Team"
                )

                Spacer(
                    modifier = Modifier.width(10.dp)
                )

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        text = lineup.team?.name ?: "Unknown Team",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Formation: ${lineup.formation ?: "N/A"}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (!lineup.coach?.name.isNullOrBlank()) {

                Text(
                    text = "Coach: ${lineup.coach?.name}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            HorizontalDivider()

            Text(
                text = "Starting XI",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            lineup.startXI.forEach { item ->

                item.player?.let { player ->

                    LineupPlayerRow(player)
                }
            }

            HorizontalDivider()

            Text(
                text = "Substitutes",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (lineup.substitutes.isEmpty()) {

                Text(
                    text = "Substitute data unavailable.",
                    style = MaterialTheme.typography.bodySmall
                )

            } else {

                lineup.substitutes.forEach { item ->

                    item.player?.let { player ->

                        LineupPlayerRow(player)
                    }
                }
            }
        }
    }
}

// ============================================
// LINEUP PLAYER ROW
// ============================================

@Composable
fun LineupPlayerRow(
    player: LineupPlayer
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            text = player.number?.toString() ?: "-",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(30.dp)
        )

        Text(
            text = player.name ?: "Unknown Player",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = player.pos ?: "-",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// ============================================
// MATCH STATISTICS CONTENT
// ============================================

@Composable
fun MatchStatisticsContent(
    fixture: FixtureItem,
    statistics: List<FixtureTeamStatistics>,
    loading: Boolean,
    error: String?
) {

    if (loading) {

        LoadingContent()

    } else if (error != null) {

        InfoMessage(error)

    } else if (statistics.isEmpty()) {

        EmptyMatchMessage(
            message = "Statistik pertandingan belum tersedia."
        )

    } else {

        val homeId = fixture.teams?.home?.id
        val awayId = fixture.teams?.away?.id

        val homeStatistics =
            statistics.firstOrNull {
                it.team?.id == homeId
            } ?: statistics.getOrNull(0)

        val awayStatistics =
            statistics.firstOrNull {
                it.team?.id == awayId
            } ?: statistics.getOrNull(1)

        val statisticTypes = listOf(
            "Ball Possession",
            "Total Shots",
            "Shots on Goal",
            "Shots off Goal",
            "Shots insidebox",
            "Shots outsidebox",
            "Blocked Shots",
            "Corner Kicks",
            "Fouls",
            "Offsides",
            "Yellow Cards",
            "Red Cards",
            "Goalkeeper Saves",
            "Total passes",
            "Passes accurate",
            "Passes %"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {

                Text(
                    text = "Match Statistics",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            item {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(
                        text = homeStatistics?.team?.name ?: "Home"
                    )

                    Text(
                        text = awayStatistics?.team?.name ?: "Away"
                    )
                }
            }

            items(statisticTypes) { type ->

                val homeValue =
                    homeStatistics?.statistics
                        ?.firstOrNull {
                            it.type.equals(type, ignoreCase = true)
                        }?.value?.toString() ?: "-"

                val awayValue =
                    awayStatistics?.statistics
                        ?.firstOrNull {
                            it.type.equals(type, ignoreCase = true)
                        }?.value?.toString() ?: "-"

                StatisticRow(
                    title = type,
                    homeValue = homeValue,
                    awayValue = awayValue
                )
            }
        }
    }
}

// ============================================
// STATISTIC ROW
// ============================================

@Composable
fun StatisticRow(
    title: String,
    homeValue: String,
    awayValue: String
) {

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = homeValue,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = awayValue,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ============================================
// LOADING CONTENT
// ============================================

@Composable
fun LoadingContent() {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {

        CircularProgressIndicator()
    }
}

// ============================================
// EMPTY MATCH MESSAGE
// ============================================

@Composable
fun EmptyMatchMessage(
    message: String
) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
