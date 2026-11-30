
package com.example.onestopfootball.data.remote

import android.util.Xml

import org.xmlpull.v1.XmlPullParser

import java.io.StringReader

// ============================================
// FOOTBALL NEWS MODEL
// ============================================

data class FootballNewsItem(
    val title: String,
    val link: String,
    val description: String,
    val pubDate: String,
    val imageUrl: String? = null,
    val imageAlt: String? = null
)

// ============================================
// RSS PARSER
// ============================================

fun parseFootballNews(
    xml: String
): List<FootballNewsItem> {

    val newsList = mutableListOf<FootballNewsItem>()

    val parser = Xml.newPullParser()

    parser.setFeature(
        XmlPullParser.FEATURE_PROCESS_NAMESPACES,
        true
    )

    parser.setInput(StringReader(xml))

    val mediaNamespace =
        "http://search.yahoo.com/mrss/"

    var insideItem = false

    var title = ""
    var link = ""
    var description = ""
    var pubDate = ""

    var imageUrl: String? = null
    var imageAlt: String? = null

    var eventType = parser.eventType

    while (eventType != XmlPullParser.END_DOCUMENT) {

        when (eventType) {

            // =================================
            // START TAG
            // =================================

            XmlPullParser.START_TAG -> {

                val rawName = parser.name.orEmpty()

                val tagName =
                    rawName.substringAfter(":")

                val isMediaTag =
                    parser.namespace == mediaNamespace ||
                            rawName.startsWith("media:")

                when (tagName) {

                    // START NEWS ITEM
                    "item" -> {

                        insideItem = true

                        title = ""
                        link = ""
                        description = ""
                        pubDate = ""

                        imageUrl = null
                        imageAlt = null
                    }

                    // NEWS TITLE
                    "title" -> {

                        if (insideItem) {

                            val value = parser.nextText()

                            if (isMediaTag) {

                                imageAlt = value

                            } else {

                                title = value
                            }
                        }
                    }

                    // NEWS LINK
                    "link" -> {

                        if (insideItem && !isMediaTag) {

                            link = parser.nextText()
                        }
                    }

                    // NEWS DESCRIPTION
                    "description" -> {

                        if (insideItem) {

                            val value = parser.nextText()

                            if (isMediaTag) {

                                imageAlt = value

                            } else {

                                description = value
                            }
                        }
                    }

                    // PUBLICATION DATE
                    "pubDate" -> {

                        if (insideItem && !isMediaTag) {

                            pubDate = parser.nextText()
                        }
                    }

                    // =================================
                    // BBC MEDIA THUMBNAIL
                    // =================================

                    "thumbnail" -> {

                        if (insideItem && isMediaTag) {

                            val thumbnailUrl =
                                parser.getAttributeValue(
                                    null,
                                    "url"
                                ) ?: parser.getAttributeValue(
                                    mediaNamespace,
                                    "url"
                                )

                            if (!thumbnailUrl.isNullOrBlank()) {

                                imageUrl = thumbnailUrl
                            }
                        }
                    }

                    // BBC MEDIA CONTENT
                    "content" -> {

                        if (insideItem && isMediaTag) {

                            val contentUrl =
                                parser.getAttributeValue(
                                    null,
                                    "url"
                                )

                            val medium =
                                parser.getAttributeValue(
                                    null,
                                    "medium"
                                )

                            if (
                                imageUrl.isNullOrBlank() &&
                                medium == "image" &&
                                !contentUrl.isNullOrBlank()
                            ) {

                                imageUrl = contentUrl
                            }
                        }
                    }

                    // IMAGE ENCLOSURE FALLBACK
                    "enclosure" -> {

                        if (insideItem) {

                            val type =
                                parser.getAttributeValue(
                                    null,
                                    "type"
                                )

                            val url =
                                parser.getAttributeValue(
                                    null,
                                    "url"
                                )

                            if (
                                imageUrl.isNullOrBlank() &&
                                type?.startsWith("image/") == true
                            ) {

                                imageUrl = url
                            }
                        }
                    }
                }
            }

            // =================================
            // END TAG
            // =================================

            XmlPullParser.END_TAG -> {

                val tagName =
                    parser.name.orEmpty().substringAfter(":")

                if (tagName == "item" && insideItem) {

                    if (
                        title.isNotBlank() &&
                        link.isNotBlank()
                    ) {

                        newsList.add(
                            FootballNewsItem(
                                title = title.trim(),
                                link = link.trim(),
                                description = description.trim(),
                                pubDate = pubDate.trim(),
                                imageUrl = imageUrl,
                                imageAlt = imageAlt ?: title
                            )
                        )
                    }

                    insideItem = false
                }
            }
        }

        eventType = parser.next()
    }

    return newsList
}
