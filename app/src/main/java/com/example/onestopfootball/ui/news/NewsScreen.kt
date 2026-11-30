package com.example.onestopfootball.ui.news

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.onestopfootball.data.news.GoogleNewsRssRepository
import com.example.onestopfootball.data.news.NewsArticle
import kotlinx.coroutines.launch

private data class NewsCategory(val label: String, val query: String)

@Composable
fun NewsScreen(repository: GoogleNewsRssRepository) {
    val categories = listOf(
        NewsCategory("Football", "football"),
        NewsCategory("Premier League", "Premier League football"),
        NewsCategory("La Liga", "La Liga football"),
        NewsCategory("Champions League", "UEFA Champions League football"),
        NewsCategory("Indonesia", "sepak bola Indonesia")
    )

    var selectedCategory by rememberSaveable { mutableStateOf("Football") }
    var articles by remember { mutableStateOf<List<NewsArticle>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val query = categories.first { it.label == selectedCategory }.query

    suspend fun loadNews() {
        isLoading = true
        errorMessage = null
        articles = emptyList()
        try {
            articles = repository.fetchFootballNews(query)
            if (articles.isEmpty()) {
                errorMessage = "No news articles were found for this category."
            }
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "Unable to load football news."
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(selectedCategory) {
        loadNews()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Football News",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Latest headlines from Google News RSS",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category.label,
                        onClick = { selectedCategory = category.label },
                        label = { Text(category.label) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Latest Headlines",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { scope.launch { loadNews() } },
                    enabled = !isLoading
                ) {
                    Text("Refresh")
                }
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
                    Text("Loading football news...")
                }
            }
        }

        if (errorMessage != null && !isLoading) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = errorMessage ?: "Unable to load news.",
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { scope.launch { loadNews() } }) {
                            Text("Try Again")
                        }
                    }
                }
            }
        }

        items(articles) { article ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(article.articleUrl))
                        )
                    } catch (_: Exception) {
                        errorMessage = "No browser app is available to open this article."
                    }
                }
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${article.publisher}  •  ${article.publishedAt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Read original article ↗",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Text(
                text = "News titles and publisher attribution are provided by Google News RSS. Full articles remain on the original publisher websites.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}
