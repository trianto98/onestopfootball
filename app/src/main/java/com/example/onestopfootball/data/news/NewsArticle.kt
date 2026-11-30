package com.example.onestopfootball.data.news

data class NewsArticle(
    val title: String,
    val publisher: String,
    val publishedAt: String,
    val articleUrl: String,
    // RSS thumbnail when provided by the publisher/feed.
    val imageUrl: String? = null
)
