package com.example.onestopfootball.ui.favorite

import android.text.Html

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.onestopfootball.BuildConfig
import com.example.onestopfootball.data.auth.AuthRepository
import com.example.onestopfootball.data.auth.AuthResult
import com.example.onestopfootball.data.local.UserEntity
import com.example.onestopfootball.data.remote.FootballNewsItem
import com.example.onestopfootball.data.remote.parseFootballNews
import com.example.onestopfootball.ui.screens.NewsCard
import com.example.onestopfootball.ui.screens.FixtureCard
import com.example.onestopfootball.data.remote.LeagueCache
import com.example.onestopfootball.data.remote.LeagueRequestGate
import androidx.compose.ui.platform.LocalContext
import com.example.onestopfootball.data.remote.ApiClient
import com.example.onestopfootball.data.remote.FixtureItem
import com.example.onestopfootball.data.remote.FixtureApiResponse
import com.example.onestopfootball.data.remote.LeagueStanding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private data class FavoriteClub(
    val teamId: Int,
    val teamName: String,
    val teamLogo: String,
    val leagueId: Int,
    val leagueName: String
)

/**
 * Initial club selection list. These clubs belong to the four leagues
 * already used in the current League Center implementation.
 */
private val FAVORITE_CLUBS = listOf(
    FavoriteClub(42, "Arsenal", "https://media.api-sports.io/football/teams/42.png", 39, "Premier League"),
    FavoriteClub(50, "Manchester City", "https://media.api-sports.io/football/teams/50.png", 39, "Premier League"),
    FavoriteClub(40, "Liverpool", "https://media.api-sports.io/football/teams/40.png", 39, "Premier League"),
    FavoriteClub(33, "Manchester United", "https://media.api-sports.io/football/teams/33.png", 39, "Premier League"),
    FavoriteClub(49, "Chelsea", "https://media.api-sports.io/football/teams/49.png", 39, "Premier League"),
    FavoriteClub(47, "Tottenham Hotspur", "https://media.api-sports.io/football/teams/47.png", 39, "Premier League"),
    FavoriteClub(541, "Real Madrid", "https://media.api-sports.io/football/teams/541.png", 140, "La Liga"),
    FavoriteClub(529, "Barcelona", "https://media.api-sports.io/football/teams/529.png", 140, "La Liga"),
    FavoriteClub(530, "Atletico Madrid", "https://media.api-sports.io/football/teams/530.png", 140, "La Liga"),
    FavoriteClub(505, "Inter Milan", "https://media.api-sports.io/football/teams/505.png", 135, "Serie A"),
    FavoriteClub(489, "AC Milan", "https://media.api-sports.io/football/teams/489.png", 135, "Serie A"),
    FavoriteClub(496, "Juventus", "https://media.api-sports.io/football/teams/496.png", 135, "Serie A"),
    FavoriteClub(492, "Napoli", "https://media.api-sports.io/football/teams/492.png", 135, "Serie A"),
    FavoriteClub(157, "Bayern Munich", "https://media.api-sports.io/football/teams/157.png", 78, "Bundesliga"),
    FavoriteClub(165, "Borussia Dortmund", "https://media.api-sports.io/football/teams/165.png", 78, "Bundesliga"),
    FavoriteClub(168, "Bayer Leverkusen", "https://media.api-sports.io/football/teams/168.png", 78, "Bundesliga")
)

private val AVATARS = listOf("⚽", "🦁", "🐯", "🦅", "🐺", "🦊", "🐼", "🐉", "🐻", "🦈")

@Composable
fun FavoriteScreen(
    user: UserEntity,
    authRepository: AuthRepository,
    onUserUpdated: (UserEntity) -> Unit,
    onLogout: () -> Unit,
    onFixtureClick: (Int) -> Unit
) {
    var isEditingSetup by remember(user.id) { mutableStateOf(false) }
    val needsSetup = user.favoriteTeamId == null || user.avatarId.isNullOrBlank()

    if (needsSetup || isEditingSetup) {
        FavoriteSetupScreen(
            user = user,
            authRepository = authRepository,
            canCancel = !needsSetup,
            onSaved = { updatedUser ->
                onUserUpdated(updatedUser)
                isEditingSetup = false
            },
            onCancel = { isEditingSetup = false }
        )
    } else {
        FavoriteDashboardScreen(
            user = user,
            onEdit = { isEditingSetup = true },
            onLogout = onLogout,
            onFixtureClick = onFixtureClick
        )
    }
}

@Composable
private fun FavoriteSetupScreen(
    user: UserEntity,
    authRepository: AuthRepository,
    canCancel: Boolean,
    onSaved: (UserEntity) -> Unit,
    onCancel: () -> Unit
) {
    var selectedClub by remember(user.id, user.favoriteTeamId) {
        mutableStateOf(FAVORITE_CLUBS.firstOrNull { it.teamId == user.favoriteTeamId })
    }
    var selectedAvatar by remember(user.id, user.avatarId) {
        mutableStateOf(user.avatarId.orEmpty())
    }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            text = if (canCancel) "Edit your football profile" else "Make One Stop Football yours",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Choose your favorite club and avatar. Your Favorite page will show news, results, and standings related to your club.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "1. Choose your favorite club",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FAVORITE_CLUBS.groupBy { it.leagueName }.forEach { (leagueName, clubs) ->
                item(key = "league-$leagueName") {
                    Text(
                        text = leagueName,
                        modifier = Modifier.padding(top = 6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(items = clubs, key = { it.teamId }) { club ->
                    val selected = selectedClub?.teamId == club.teamId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedClub = club
                                errorMessage = null
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = if (selected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = club.teamLogo,
                                contentDescription = club.teamName,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = club.teamName,
                                modifier = Modifier.weight(1f),
                                fontWeight = FontWeight.Medium
                            )
                            if (selected) {
                                Text(
                                    text = "✓",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "2. Choose your avatar",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            AVATARS.forEach { avatar ->
                val selected = selectedAvatar == avatar
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable {
                            selectedAvatar = avatar
                            errorMessage = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = avatar, fontSize = 26.sp)
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canCancel) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    enabled = !isSaving
                ) {
                    Text("Cancel")
                }
            }

            Button(
                onClick = {
                    val club = selectedClub
                    when {
                        club == null -> errorMessage = "Please select your favorite club."
                        selectedAvatar.isBlank() -> errorMessage = "Please select an avatar."
                        else -> {
                            isSaving = true
                            errorMessage = null
                            coroutineScope.launch {
                                when (
                                    val result = authRepository.saveFavoriteSetup(
                                        userId = user.id,
                                        teamId = club.teamId,
                                        teamName = club.teamName,
                                        teamLogo = club.teamLogo,
                                        leagueId = club.leagueId,
                                        leagueName = club.leagueName,
                                        avatarId = selectedAvatar
                                    )
                                ) {
                                    is AuthResult.Success -> onSaved(result.user)
                                    is AuthResult.Failure -> errorMessage = result.message
                                }
                                isSaving = false
                            }
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Save and continue")
                }
            }
        }
    }
}

@Composable
private fun FavoriteDashboardScreen(
    user: UserEntity,
    onEdit: () -> Unit,
    onLogout: () -> Unit,
    onFixtureClick: (Int) -> Unit
) {
    var selectedTab by rememberSaveable(user.id) { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(text = user.avatarId.orEmpty(), fontSize = 25.sp)
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hello, ${user.username}!",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your club: ${user.favoriteTeamName.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(onClick = onEdit) {
                Text("Edit")
            }
            TextButton(onClick = onLogout) {
                Text("Logout")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = user.favoriteTeamLogo,
                contentDescription = user.favoriteTeamName,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = user.favoriteTeamName.orEmpty(),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = user.favoriteLeagueName.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            listOf("News", "Results", "Standings").forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> FavoriteNewsTab(
                teamId = user.favoriteTeamId ?: 0,
                teamName = user.favoriteTeamName.orEmpty()
            )
            1 -> FavoriteMatchesTab(
                teamId = user.favoriteTeamId ?: 0,
                onFixtureClick = onFixtureClick
            )
            else -> FavoriteStandingsTab(
                leagueId = user.favoriteLeagueId ?: 0,
                leagueName = user.favoriteLeagueName.orEmpty(),
                favoriteTeamId = user.favoriteTeamId ?: 0
            )
        }
    }
}

@Composable
private fun FavoriteNewsTab(
    teamId: Int,
    teamName: String
) {
    var articles by remember(teamId, teamName) {
        mutableStateOf<List<FootballNewsItem>>(emptyList())
    }
    var isLoading by remember(teamId, teamName) {
        mutableStateOf(true)
    }
    var errorMessage by remember(teamId, teamName) {
        mutableStateOf<String?>(null)
    }

    val uriHandler = LocalUriHandler.current

    LaunchedEffect(teamId, teamName) {
        isLoading = true
        errorMessage = null
        articles = emptyList()

        try {
            if (teamId <= 0 || teamName.isBlank()) {
                throw IllegalStateException("Favorite club is not configured.")
            }

            // Same BBC RSS endpoint used by the main News tab.
            val xml = withContext(Dispatchers.IO) {
                val response = ApiClient.newsService
                    .getFootballNews()
                    .execute()

                if (!response.isSuccessful) {
                    throw IllegalStateException("BBC News HTTP ${response.code()}")
                }

                response.body()
                    ?: throw IllegalStateException("BBC RSS returned empty data.")
            }

            val allArticles = withContext(Dispatchers.Default) {
                parseFootballNews(xml)
            }

            val keywords = favoriteClubNewsKeywords(teamId, teamName)

            articles = allArticles.filter { article ->
                val plainDescription = Html.fromHtml(
                    article.description,
                    Html.FROM_HTML_MODE_LEGACY
                ).toString()

                val searchableText = normalizeFavoriteNewsText(
                    "${article.title} $plainDescription"
                )

                keywords.any { keyword ->
                    searchableText.contains(normalizeFavoriteNewsText(keyword))
                }
            }
        } catch (exception: Exception) {
            errorMessage = exception.localizedMessage
                ?: "Could not load favorite club news."
        } finally {
            isLoading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "News about $teamName",
            modifier = Modifier.padding(
                start = 16.dp,
                top = 14.dp,
                bottom = 8.dp
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        when {
            isLoading -> LoadingMessage("Loading $teamName news...")
            errorMessage != null -> CenterMessage(errorMessage.orEmpty())
            articles.isEmpty() -> CenterMessage(
                "No recent BBC Sport articles mentioning $teamName were found."
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = articles,
                        key = { article -> article.link }
                    ) { article ->
                        NewsCard(
                            article = article,
                            onClick = {
                                runCatching {
                                    uriHandler.openUri(article.link)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun favoriteClubNewsKeywords(
    teamId: Int,
    teamName: String
): List<String> {
    val aliases = when (teamId) {
        42 -> listOf("Arsenal", "Gunners")
        50 -> listOf("Manchester City", "Man City")
        40 -> listOf("Liverpool")
        33 -> listOf("Manchester United", "Man United", "Man Utd")
        49 -> listOf("Chelsea")
        47 -> listOf("Tottenham Hotspur", "Tottenham", "Spurs")
        541 -> listOf("Real Madrid")
        529 -> listOf("Barcelona")
        530 -> listOf("Atletico Madrid", "Atletico", "Atletico Madrid")
        505 -> listOf("Inter Milan", "Inter")
        489 -> listOf("AC Milan")
        496 -> listOf("Juventus")
        492 -> listOf("Napoli")
        157 -> listOf("Bayern Munich", "Bayern")
        165 -> listOf("Borussia Dortmund", "Dortmund")
        168 -> listOf("Bayer Leverkusen", "Leverkusen")
        else -> listOf(teamName)
    }

    return (aliases + teamName)
        .filter { it.isNotBlank() }
        .distinct()
}

private fun normalizeFavoriteNewsText(value: String): String {
    return Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("<[^>]*>"), " ")
        .trim()
}

@Composable
private fun FavoriteMatchesTab(
    teamId: Int,
    onFixtureClick: (Int) -> Unit
) {
    var recentMatches by remember(teamId) {
        mutableStateOf<List<FixtureItem>>(emptyList())
    }
    var upcomingMatches by remember(teamId) {
        mutableStateOf<List<FixtureItem>>(emptyList())
    }
    var isLoading by remember(teamId) { mutableStateOf(true) }
    var recentError by remember(teamId) { mutableStateOf<String?>(null) }
    var upcomingError by remember(teamId) { mutableStateOf<String?>(null) }

    val apiKey = BuildConfig.API_FOOTBALL_KEY

    LaunchedEffect(teamId, apiKey) {
        isLoading = true
        recentMatches = emptyList()
        upcomingMatches = emptyList()
        recentError = null
        upcomingError = null

        if (teamId <= 0) {
            recentError = "Favorite club is not configured."
            upcomingError = "Favorite club is not configured."
            isLoading = false
            return@LaunchedEffect
        }

        if (apiKey.isBlank()) {
            recentError = "API-Football key is missing from local.properties."
            upcomingError = "API-Football key is missing from local.properties."
            isLoading = false
            return@LaunchedEffect
        }

        // Season is intentionally omitted. The Fixtures endpoint supports
        // team + last/next without a season filter. This avoids forcing the
        // current calendar year as a season parameter.
        val results = withContext(Dispatchers.IO) {
            val recentResult = runCatching {
                val response = ApiClient.footballService
                    .getLastTeamFixtures(
                        apiKey = apiKey,
                        teamId = teamId,
                        last = 5,
                        timezone = "Asia/Jakarta"
                    )
                    .execute()

                extractFavoriteFixtures(
                    response = response,
                    sectionName = "Recent matches"
                )
            }

            val upcomingResult = runCatching {
                val response = ApiClient.footballService
                    .getNextTeamFixtures(
                        apiKey = apiKey,
                        teamId = teamId,
                        next = 5,
                        timezone = "Asia/Jakarta"
                    )
                    .execute()

                extractFavoriteFixtures(
                    response = response,
                    sectionName = "Upcoming matches"
                )
            }

            Pair(recentResult, upcomingResult)
        }

        recentMatches = results.first
            .getOrNull()
            .orEmpty()
            .sortedByDescending { it.fixture?.date.orEmpty() }
            .take(5)

        upcomingMatches = results.second
            .getOrNull()
            .orEmpty()
            .sortedBy { it.fixture?.date.orEmpty() }
            .take(5)

        recentError = results.first.exceptionOrNull()?.let {
            it.localizedMessage ?: "Could not load recent matches."
        }

        upcomingError = results.second.exceptionOrNull()?.let {
            it.localizedMessage ?: "Could not load upcoming matches."
        }

        isLoading = false
    }

    if (isLoading) {
        LoadingMessage("Loading the last 5 and next 5 matches...")
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Last 5 Matches",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (recentError != null) {
            item {
                Text(
                    text = recentError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else if (recentMatches.isEmpty()) {
            item {
                Text(
                    text = "No previous matches were returned by the API.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(
                items = recentMatches,
                key = { it.fixture?.id ?: it.hashCode() }
            ) { match ->
                FixtureCard(
                    fixture = match,
                    onClick = {
                        match.fixture?.id?.let(onFixtureClick)
                    }
                )
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            Text(
                text = "Next 5 Matches",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (upcomingError != null) {
            item {
                Text(
                    text = upcomingError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else if (upcomingMatches.isEmpty()) {
            item {
                Text(
                    text = "No upcoming matches were returned by the API.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(
                items = upcomingMatches,
                key = { it.fixture?.id ?: it.hashCode() }
            ) { match ->
                FixtureCard(
                    fixture = match,
                    onClick = {
                        match.fixture?.id?.let(onFixtureClick)
                    }
                )
            }
        }
    }
}

private fun extractFavoriteFixtures(
    response: retrofit2.Response<FixtureApiResponse>,
    sectionName: String
): List<FixtureItem> {
    if (!response.isSuccessful) {
        throw IllegalStateException(
            "$sectionName API HTTP ${response.code()} ${response.message()}"
        )
    }

    val body = response.body()
        ?: throw IllegalStateException("$sectionName API returned an empty response.")

    if (!body.errors.isNullOrEmpty()) {
        val details = body.errors.values.joinToString(", ") { it.toString() }
        throw IllegalStateException("$sectionName API error: $details")
    }

    return body.response
}

@Composable
private fun FavoriteMatchCard(
    match: FixtureItem,
    onFixtureClick: (Int) -> Unit
) {
    val home = match.teams?.home
    val away = match.teams?.away
    val hasScore = match.goals?.home != null || match.goals?.away != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                match.fixture?.id?.let(onFixtureClick)
            }
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = formatMatchDate(match.fixture?.date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamLogoImage(
                    teamId = home?.id,
                    imageUrl = home?.logo,
                    teamName = home?.name,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = home?.name ?: "Home",
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasScore) {
                        "${match.goals?.home ?: "-"} : ${match.goals?.away ?: "-"}"
                    } else {
                        "VS"
                    },
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = away?.name ?: "Away",
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
                Spacer(Modifier.width(6.dp))
                TeamLogoImage(
                    teamId = away?.id,
                    imageUrl = away?.logo,
                    teamName = away?.name,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
private fun FavoriteStandingsTab(
    leagueId: Int,
    leagueName: String,
    favoriteTeamId: Int
) {
    val context = LocalContext.current.applicationContext

    var standings by remember(leagueId) {
        mutableStateOf<List<LeagueStanding>>(emptyList())
    }
    var isLoading by remember(leagueId) { mutableStateOf(true) }
    var errorMessage by remember(leagueId) { mutableStateOf<String?>(null) }
    var cacheMessage by remember(leagueId) { mutableStateOf<String?>(null) }

    val apiKey = BuildConfig.API_FOOTBALL_KEY

    // League Center currently defaults to season 2024.
    // Keep Favorite Standings aligned with that default season.
    val season = 2024

    LaunchedEffect(leagueId, season) {
        isLoading = true
        errorMessage = null
        cacheMessage = null

        if (leagueId <= 0) {
            errorMessage = "Favorite league is not configured."
            isLoading = false
            return@LaunchedEffect
        }

        if (apiKey.isBlank()) {
            errorMessage = "API-Football key is missing from local.properties."
            isLoading = false
            return@LaunchedEffect
        }

        val cached = LeagueCache.getStandings(
            context = context,
            leagueId = leagueId,
            season = season
        )

        standings = cached?.data
            ?.flatten()
            ?.sortedBy { it.rank ?: Int.MAX_VALUE }
            .orEmpty()

        if (cached != null) {
            cacheMessage = "Cached data • ${formatMatchDateTime(cached.savedAt)}"
        }

        if (
            cached != null &&
            cached.isFresh(LeagueCache.STANDINGS_TTL_MS)
        ) {
            isLoading = false
            return@LaunchedEffect
        }

        try {
            LeagueRequestGate.waitTurn()

            val response = withContext(Dispatchers.IO) {
                ApiClient.footballService
                    .getStandings(
                        apiKey = apiKey,
                        leagueId = leagueId,
                        season = season
                    )
                    .execute()
            }

            if (!response.isSuccessful) {
                throw IllegalStateException("Standings API HTTP ${response.code()}")
            }

            val body = response.body()
                ?: throw IllegalStateException("Standings response is empty.")

            val apiErrors = body.errors
            if (apiErrors != null && apiErrors.toString() != "{}" &&
                apiErrors.toString().isNotBlank()
            ) {
                throw IllegalStateException("API-Football error: $apiErrors")
            }

            val groupedStandings = body.response
                .firstOrNull()
                ?.league
                ?.standings
                .orEmpty()

            if (groupedStandings.isEmpty()) {
                throw IllegalStateException("Standings are not available for this season.")
            }

            LeagueCache.saveStandings(
                context = context,
                leagueId = leagueId,
                season = season,
                data = groupedStandings
            )

            standings = groupedStandings
                .flatten()
                .sortedBy { it.rank ?: Int.MAX_VALUE }

            cacheMessage = "Standings updated and cached"
        } catch (exception: Exception) {
            if (cached == null) {
                errorMessage = exception.localizedMessage
                    ?: "Could not load league standings."
            } else {
                cacheMessage = "Update failed • Showing saved standings"
            }
        } finally {
            isLoading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 6.dp
            )
        ) {
            Text(
                text = "$leagueName Standings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Season $season/${(season + 1).toString().takeLast(2)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            cacheMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            isLoading && standings.isEmpty() ->
                LoadingMessage("Loading $leagueName standings...")

            errorMessage != null && standings.isEmpty() ->
                CenterMessage(errorMessage.orEmpty())

            standings.isEmpty() ->
                CenterMessage("Standings are not available right now.")

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = 4.dp
                    )
                ) {
                    items(
                        items = standings,
                        key = { "${it.team?.id}-${it.rank}" }
                    ) { standing ->
                        val isFavoriteTeam =
                            standing.team?.id == favoriteTeamId

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isFavoriteTeam) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = (standing.rank ?: 0).toString(),
                                    modifier = Modifier.width(26.dp),
                                    fontWeight = FontWeight.Bold
                                )

                                TeamLogoImage(
                                    teamId = standing.team?.id,
                                    imageUrl = standing.team?.logo,
                                    teamName = standing.team?.name,
                                    modifier = Modifier.size(32.dp)
                                )

                                Spacer(Modifier.width(8.dp))

                                Text(
                                    text = standing.team?.name ?: "Unknown",
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (isFavoriteTeam) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = "${standing.points ?: 0} pts",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMatchDateTime(timestamp: Long): String {
    return try {
        java.text.SimpleDateFormat(
            "dd MMM, HH:mm",
            Locale("id", "ID")
        ).format(java.util.Date(timestamp))
    } catch (_: Exception) {
        "recently"
    }
}

@Composable
private fun TeamLogoImage(
    teamId: Int?,
    imageUrl: String?,
    teamName: String?,
    modifier: Modifier = Modifier
) {
    val resolvedUrl = imageUrl?.takeIf { it.startsWith("http") }
        ?: teamId?.takeIf { it > 0 }
            ?.let { "https://media.api-sports.io/football/teams/$it.png" }

    SubcomposeAsyncImage(
        model = resolvedUrl,
        contentDescription = teamName,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        loading = { TeamLogoFallback(teamName) },
        error = { TeamLogoFallback(teamName) }
    )
}

@Composable
private fun TeamLogoFallback(teamName: String?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = teamName?.firstOrNull()?.uppercase() ?: "⚽",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LoadingMessage(message: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(12.dp))
        Text(message)
    }
}

@Composable
private fun CenterMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun currentSeason(): Int {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
    val year = calendar.get(Calendar.YEAR)
    return if (calendar.get(Calendar.MONTH) >= Calendar.JULY) year else year - 1
}

private fun formatMatchDate(value: String?): String {
    if (value.isNullOrBlank()) return "Date not available"

    return try {
        val parsed = OffsetDateTime.parse(value)
        val formatter = DateTimeFormatter.ofPattern(
            "EEE, dd MMM • HH:mm",
            Locale("id", "ID")
        )
        parsed.atZoneSameInstant(ZoneId.of("Asia/Jakarta")).format(formatter)
    } catch (_: Exception) {
        value
    }
}
