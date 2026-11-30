package com.example.onestopfootball.data.news

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class GoogleNewsRssRepository {

    suspend fun fetchFootballNews(query: String): List<NewsArticle> =
        withContext(Dispatchers.IO) {
            val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            val isIndonesianQuery = query.contains("sepak", ignoreCase = true) ||
                    query.contains("Indonesia", ignoreCase = true)
            val localeParameters = if (isIndonesianQuery) {
                "hl=id&gl=ID&ceid=ID:id"
            } else {
                "hl=en-US&gl=US&ceid=US:en"
            }
            val feedUrl = "https://news.google.com/rss/search?q=$encodedQuery&$localeParameters"
            val connection = (URL(feedUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "OneStopFootball/1.0 (Android)")
                setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
            }

            try {
                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    throw IOException("News service returned HTTP $responseCode")
                }
                connection.inputStream.use { input -> parseFeed(input) }
            } finally {
                connection.disconnect()
            }
        }

    private fun parseFeed(input: InputStream): List<NewsArticle> {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(input, "UTF-8")
        }

        val articles = mutableListOf<NewsArticle>()
        var insideItem = false
        var title = ""
        var link = ""
        var publisher = ""
        var publishedAt = ""
        var imageUrl: String? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfterLast(':').lowercase()

                    when (tag) {
                        "item" -> {
                            insideItem = true
                            title = ""
                            link = ""
                            publisher = ""
                            publishedAt = ""
                            imageUrl = null
                        }

                        "title" -> if (insideItem) {
                            title = parser.nextText().trim()
                        }

                        "link" -> if (insideItem) {
                            link = parser.nextText().trim()
                        }

                        "source" -> if (insideItem) {
                            publisher = parser.nextText().trim()
                        }

                        "pubdate" -> if (insideItem) {
                            publishedAt = parser.nextText().trim()
                        }

                        // Common RSS image fields: media:thumbnail, media:content,
                        // and enclosure. The URL is optional in many feeds.
                        "thumbnail", "content", "enclosure" -> if (insideItem && imageUrl.isNullOrBlank()) {
                            val candidate = parser.getAttributeValue(null, "url")
                                ?: parser.getAttributeValue(null, "href")
                            val mimeType = parser.getAttributeValue(null, "type")
                            if (!candidate.isNullOrBlank() &&
                                (mimeType.isNullOrBlank() || mimeType.startsWith("image/", ignoreCase = true))
                            ) {
                                imageUrl = normalizeUrl(candidate)
                            }
                        }

                        // Google News commonly embeds a publisher thumbnail inside
                        // the escaped HTML of the <description> element.
                        "description" -> if (insideItem) {
                            val description = parser.nextText()
                            if (imageUrl.isNullOrBlank()) {
                                imageUrl = extractImageUrl(description)
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (parser.name.substringAfterLast(':').equals("item", ignoreCase = true) && insideItem) {
                        if (title.isNotBlank() && link.startsWith("http")) {
                            articles.add(
                                NewsArticle(
                                    title = title,
                                    publisher = publisher.ifBlank { "Google News" },
                                    publishedAt = publishedAt,
                                    articleUrl = link,
                                    imageUrl = imageUrl
                                )
                            )
                        }
                        insideItem = false
                    }
                }
            }
            event = parser.next()
        }

        return articles.distinctBy { it.articleUrl }.take(30)
    }

    private fun extractImageUrl(html: String): String? {
        val patterns = listOf(
            Regex("""(?is)<img\b[^>]*?src\s*=\s*[\"']([^\"']+)[\"']"""),
            Regex("""(?is)<img\b[^>]*?src\s*=\s*([^\s>]+)""")
        )
        val match = patterns.firstNotNullOfOrNull { it.find(html) } ?: return null
        return normalizeUrl(match.groupValues.getOrNull(1))
    }

    private fun normalizeUrl(value: String?): String? {
        val cleaned = value
            ?.trim()
            ?.replace("&amp;", "&")
            ?.trim('"', '\'')
            ?: return null
        return cleaned.takeIf { it.startsWith("https://") || it.startsWith("http://") }
    }
}
