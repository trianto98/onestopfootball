package com.example.onestopfootball.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.Html

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import coil.compose.AsyncImage

import com.example.onestopfootball.BuildConfig
import com.example.onestopfootball.data.remote.ApiClient
import com.example.onestopfootball.data.remote.FixtureApiResponse
import com.example.onestopfootball.data.remote.FixtureItem
import com.example.onestopfootball.data.remote.FootballNewsItem
import com.example.onestopfootball.data.remote.parseFootballNews

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ============================================
// LEAGUE CONFIGURATION
// ============================================

private data class LeagueOption(
    val id: Int,
    val name: String
)

private val AVAILABLE_LEAGUES = listOf(
    LeagueOption(39, "Premier League"),
    LeagueOption(135, "Serie A"),
    LeagueOption(140, "La Liga"),
    LeagueOption(78, "Bundesliga"),
    LeagueOption(88, "Eredivisie"),
    LeagueOption(94, "Liga Portugal"),
    LeagueOption(2, "Champions League"),
    LeagueOption(3, "Europa League"),
    LeagueOption(848, "Conference League")
)

private val ALL_LEAGUE_IDS =
    AVAILABLE_LEAGUES.map { it.id }.toSet()

// ============================================
// DATE CONFIGURATION
// ============================================

private data class DateOption(
    val label: String,
    val offset: Int
)

private val DATE_OPTIONS = listOf(
    DateOption("Yesterday", -1),
    DateOption("Today", 0),
    DateOption("Tomorrow", 1)
)

private fun getDateForOffset(offset: Int): String {

    val jakartaTimeZone =
        TimeZone.getTimeZone("Asia/Jakarta")

    val calendar = Calendar.getInstance(
        jakartaTimeZone,
        Locale.US
    )

    calendar.add(Calendar.DAY_OF_YEAR, offset)

    val formatter = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.US
    )

    formatter.timeZone = jakartaTimeZone

    return formatter.format(calendar.time)
}

// ============================================
// HOME SCREEN
// ============================================

@Composable
fun ApiHomeScreen(
    onFixtureClick: (Int) -> Unit = {}
) {

    // All fixtures received from API
    var fixtures by remember {
        mutableStateOf<List<FixtureItem>>(emptyList())
    }

    // Loading state
    var loading by remember {
        mutableStateOf(true)
    }

    // API error
    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    // Refresh counter
    var reload by remember {
        mutableStateOf(0)
    }

    // Selected date: default Today
    var selectedDayOffset by remember {
        mutableStateOf(0)
    }

    // Selected leagues: default All
    var selectedLeagueIds by remember {
        mutableStateOf(ALL_LEAGUE_IDS)
    }

    // Calculate selected date
    val selectedDate = remember(selectedDayOffset) {
        getDateForOffset(selectedDayOffset)
    }

    // Filter matches locally based on selected competitions
    val filteredFixtures = remember(
        fixtures,
        selectedLeagueIds
    ) {

        fixtures.filter { fixture ->

            fixture.league?.id?.let { leagueId ->

                leagueId in selectedLeagueIds

            } ?: false
        }
    }

    // ========================================
    // FETCH FOOTBALL DATA
    // ========================================

    LaunchedEffect(reload, selectedDayOffset) {

        loading = true
        errorMessage = null
        fixtures = emptyList()

        val apiKey = BuildConfig.API_FOOTBALL_KEY

        if (apiKey.isBlank()) {

            loading = false

            errorMessage =
                "API key belum diatur di local.properties"

        } else {

            ApiClient.footballService.getFixtures(
                apiKey = apiKey,
                date = selectedDate,
                timezone = "Asia/Jakarta"
            ).enqueue(object : Callback<FixtureApiResponse> {

                // =================================
                // API RESPONSE
                // =================================

                override fun onResponse(
                    call: Call<FixtureApiResponse>,
                    response: Response<FixtureApiResponse>
                ) {

                    loading = false

                    if (!response.isSuccessful) {

                        errorMessage =
                            "API Error: HTTP ${response.code()} - ${response.message()}"

                        return
                    }

                    val result = response.body()

                    if (result == null) {

                        errorMessage =
                            "Data pertandingan kosong."

                        return
                    }

                    // Check API errors
                    if (!result.errors.isNullOrEmpty()) {

                        errorMessage =
                            result.errors.values.joinToString(", ") {
                                it.toString()
                            }

                        return
                    }

                    // Save all fixtures for selected date.
                    // Competition filtering happens locally.
                    fixtures = result.response
                        .sortedBy {
                            it.fixture?.date.orEmpty()
                        }
                }

                // =================================
                // CONNECTION FAILURE
                // =================================

                override fun onFailure(
                    call: Call<FixtureApiResponse>,
                    t: Throwable
                ) {

                    loading = false

                    errorMessage =
                        "Gagal mengambil pertandingan: " +
                                (t.localizedMessage ?: "Unknown error")
                }
            })
        }
    }

    // ========================================
    // HOME UI
    // ========================================

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // ====================================
        // HEADER
        // ====================================

        item {

            Column {

                Text(
                    text = "ONE STOP FOOTBALL",
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(
                    text = "Your ultimate football companion",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // ====================================
        // DATE FILTER
        // ====================================

        item {

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    text = "Match Date",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    DATE_OPTIONS.forEach { option ->

                        FilterChip(
                            selected = selectedDayOffset == option.offset,

                            onClick = {
                                selectedDayOffset = option.offset
                            },

                            label = {
                                Text(option.label)
                            }
                        )
                    }
                }

                Text(
                    text = "Date: $selectedDate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ====================================
        // COMPETITION FILTER
        // ====================================

        item {

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(
                        text = "Competitions",
                        style = MaterialTheme.typography.titleMedium
                    )

                    TextButton(
                        onClick = {
                            selectedLeagueIds = ALL_LEAGUE_IDS
                        }
                    ) {

                        Text("Select All")
                    }
                }

                // Horizontally scrollable league filters
                Row(
                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    // All competitions
                    FilterChip(
                        selected = selectedLeagueIds.size ==
                                ALL_LEAGUE_IDS.size,

                        onClick = {
                            selectedLeagueIds = ALL_LEAGUE_IDS
                        },

                        label = {
                            Text("All")
                        }
                    )

                    // Individual competitions
                    AVAILABLE_LEAGUES.forEach { league ->

                        FilterChip(
                            selected = league.id in selectedLeagueIds,

                            onClick = {

                                selectedLeagueIds =
                                    if (league.id in selectedLeagueIds) {

                                        selectedLeagueIds - league.id

                                    } else {

                                        selectedLeagueIds + league.id
                                    }
                            },

                            label = {
                                Text(league.name)
                            }
                        )
                    }
                }

                Text(
                    text = "${selectedLeagueIds.size} of ${AVAILABLE_LEAGUES.size} competitions selected",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ====================================
        // MATCH HEADER
        // ====================================

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = "Today's Matches".replace(
                        "Today's",
                        DATE_OPTIONS.firstOrNull {
                            it.offset == selectedDayOffset
                        }?.label ?: "Matches"
                    ),
                    style = MaterialTheme.typography.titleLarge
                )

                TextButton(
                    onClick = {
                        reload++
                    }
                ) {

                    Text("Refresh")
                }
            }
        }

        // ====================================
        // LOADING STATE
        // ====================================

        if (loading) {

            item {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {

                    CircularProgressIndicator()
                }
            }
        }

        // ====================================
        // ERROR STATE
        // ====================================

        else if (errorMessage != null) {

            item {

                InfoMessage(
                    message = errorMessage ?: "Unknown error"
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

        // ====================================
        // NO LEAGUE SELECTED
        // ====================================

        else if (selectedLeagueIds.isEmpty()) {

            item {

                InfoMessage(
                    message = "Silakan pilih minimal satu kompetisi."
                )
            }
        }

        // ====================================
        // NO MATCHES
        // ====================================

        else if (filteredFixtures.isEmpty()) {

            item {

                InfoMessage(
                    message = "Tidak ada pertandingan dari kompetisi yang dipilih pada tanggal $selectedDate."
                )
            }
        }

        // ====================================
        // DISPLAY MATCHES
        // ====================================

        else {

            items(
                items = filteredFixtures,
                key = { fixture ->
                    fixture.fixture?.id ?: fixture.hashCode()
                }
            ) { fixture ->

                FixtureCard(
                    fixture = fixture,
                    onClick = {
                        fixture.fixture?.id?.let { fixtureId ->
                            onFixtureClick(fixtureId)
                        }
                    }
                )
            }
        }

        // ====================================
        // NEWS HEADER
        // ====================================

        item {

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Text(
                text = "Latest Football News",
                style = MaterialTheme.typography.titleLarge
            )
        }

        // ====================================
        // NEWS FEED
        // ====================================

        item {

            NewsFeedSection(
                title = "",
                limit = 5,
                scrollable = false
            )
        }
    }
}

// ============================================
// TEAM LOGO
// ============================================

@Composable
fun TeamLogo(
    logoUrl: String?,
    teamName: String
) {

    var imageFailed by remember(logoUrl) {
        mutableStateOf(false)
    }

    if (logoUrl.isNullOrBlank() || imageFailed) {

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = "⚽",
                style = MaterialTheme.typography.titleMedium
            )
        }

    } else {

        AsyncImage(
            model = logoUrl,
            contentDescription = "$teamName logo",
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Fit,
            onError = {
                imageFailed = true
            }
        )
    }
}

// ============================================
// FIXTURE CARD WITH TEAM LOGOS
// ============================================

@Composable
fun FixtureCard(
    fixture: FixtureItem,
    onClick: () -> Unit = {}
) {

    val homeTeam =
        fixture.teams?.home?.name ?: "Home"

    val awayTeam =
        fixture.teams?.away?.name ?: "Away"

    val homeLogo =
        fixture.teams?.home?.logo

    val awayLogo =
        fixture.teams?.away?.logo

    val homeGoals =
        fixture.goals?.home

    val awayGoals =
        fixture.goals?.away

    val score = if (
        homeGoals != null && awayGoals != null
    ) {

        "$homeGoals - $awayGoals"

    } else {

        "VS"
    }

    val status =
        fixture.fixture?.status?.short ?: "NS"

    val date =
        formatFixtureDate(fixture.fixture?.date)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // LEAGUE NAME
            Text(
                text = fixture.league?.name ?: "Football League",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // HOME AND AWAY
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                // HOME TEAM
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    TeamLogo(
                        logoUrl = homeLogo,
                        teamName = homeTeam
                    )

                    Spacer(
                        modifier = Modifier.width(6.dp)
                    )

                    Text(
                        text = homeTeam,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2
                    )
                }

                // SCORE
                Text(
                    text = score,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                // AWAY TEAM
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = awayTeam,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.End,
                        maxLines = 2
                    )

                    Spacer(
                        modifier = Modifier.width(6.dp)
                    )

                    TeamLogo(
                        logoUrl = awayLogo,
                        teamName = awayTeam
                    )
                }
            }

            // DATE AND STATUS
            Text(
                text = "$date | $status",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

// ============================================
// NEWS FEED SECTION
// ============================================

@Composable
fun NewsFeedSection(
    title: String,
    limit: Int,
    scrollable: Boolean
) {

    val context = LocalContext.current

    var articles by remember {
        mutableStateOf<List<FootballNewsItem>>(emptyList())
    }

    var loading by remember {
        mutableStateOf(true)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var reload by remember {
        mutableStateOf(0)
    }

    LaunchedEffect(reload) {

        loading = true
        errorMessage = null
        articles = emptyList()

        ApiClient.newsService.getFootballNews()
            .enqueue(object : Callback<String> {

                // NEWS RESPONSE
                override fun onResponse(
                    call: Call<String>,
                    response: Response<String>
                ) {

                    loading = false

                    if (!response.isSuccessful) {

                        errorMessage =
                            "News Error: HTTP ${response.code()}"

                        return
                    }

                    val xml = response.body()

                    if (xml.isNullOrBlank()) {

                        errorMessage =
                            "RSS tidak memberikan data."

                        return
                    }

                    try {

                        articles = parseFootballNews(xml)

                        if (articles.isEmpty()) {

                            errorMessage =
                                "Belum ada berita yang tersedia."
                        }

                    } catch (e: Exception) {

                        errorMessage =
                            "Gagal membaca RSS: ${e.localizedMessage
                                ?: "Unknown error"}"
                    }
                }

                // CONNECTION FAILURE
                override fun onFailure(
                    call: Call<String>,
                    t: Throwable
                ) {

                    loading = false

                    errorMessage =
                        "Gagal mengambil berita: " +
                                (t.localizedMessage ?: "Unknown error")
                }
            })
    }

    val contentModifier = if (scrollable) {

        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())

    } else {

        Modifier.fillMaxWidth()
    }

    Column(
        modifier = contentModifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        if (title.isNotBlank()) {

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // LOADING
        if (loading) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {

                CircularProgressIndicator()
            }
        }

        // ERROR
        else if (errorMessage != null) {

            InfoMessage(
                message = errorMessage ?: "Unknown error"
            )

            TextButton(
                onClick = {
                    reload++
                }
            ) {

                Text("Try Again")
            }
        }

        // NEWS LIST
        else {

            articles.take(limit).forEach { article ->

                NewsCard(
                    article = article,
                    onClick = {

                        runCatching {

                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(article.link)
                            )

                            context.startActivity(intent)
                        }
                    }
                )
            }

            if (articles.size > limit) {

                Text(
                    text = "Showing $limit latest articles",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

// ============================================
// NEWS CARD
// ============================================


@Composable
fun NewsCard(
    article: FootballNewsItem,
    onClick: () -> Unit
) {

    // Convert HTML description into readable text
    val description = Html.fromHtml(
        article.description,
        Html.FROM_HTML_MODE_LEGACY
    ).toString().trim()

    // Check image loading
    var imageFailed by remember(article.imageUrl) {
        mutableStateOf(false)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            },
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {

        Column {

            // =================================
            // BBC NEWS IMAGE
            // =================================

            if (
                !article.imageUrl.isNullOrBlank() &&
                !imageFailed
            ) {

                AsyncImage(
                    model = article.imageUrl,

                    contentDescription =
                        article.imageAlt ?: article.title,

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),

                    contentScale = ContentScale.Crop,

                    onError = {
                        imageFailed = true
                    }
                )

            } else {

                // Fallback image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        text = "⚽ BBC Football News",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // =================================
            // NEWS CONTENT
            // =================================

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                // NEWS TITLE
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    maxLines = 3
                )

                // NEWS DESCRIPTION
                if (description.isNotBlank()) {

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3
                    )
                }

                // SOURCE AND DATE
                Text(
                    text = "Source: BBC Sport • ${article.pubDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                // READ MORE
                Text(
                    text = "Read More →",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
        }
    }
}


// ============================================
// NEWS SCREEN
// ============================================

@Composable
fun ApiNewsScreen() {

    NewsFeedSection(
        title = "Latest Football News",
        limit = 30,
        scrollable = true
    )
}

// ============================================
// INFO MESSAGE
// ============================================

@Composable
fun InfoMessage(message: String) {

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {

        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// ============================================
// DATE FORMATTER FOR FIXTURES
// ============================================

fun formatFixtureDate(dateString: String?): String {

    if (dateString.isNullOrBlank()) {
        return "Date unavailable"
    }

    return try {

        val inputFormat = SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            Locale.US
        )

        val date = inputFormat.parse(dateString)

        val outputFormat = SimpleDateFormat(
            "dd MMM yyyy, HH:mm",
            Locale("id", "ID")
        )

        outputFormat.timeZone =
            TimeZone.getTimeZone("Asia/Jakarta")

        outputFormat.format(
            date ?: return dateString
        )

    } catch (e: Exception) {

        dateString
    }
}
