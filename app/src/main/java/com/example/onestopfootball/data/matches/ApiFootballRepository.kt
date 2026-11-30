package com.example.onestopfootball.data.matches

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class ApiFootballRepository(
    private val apiKey: String
) {

    suspend fun fetchLiveMatches(): List<FootballMatch> =
        fetchFixtures("live=all&timezone=Asia%2FJakarta")

    suspend fun fetchMatchesForDate(date: String): List<FootballMatch> {
        val encodedDate = URLEncoder.encode(date, StandardCharsets.UTF_8.name())
        return fetchFixtures("date=$encodedDate&timezone=Asia%2FJakarta")
    }

    private suspend fun fetchFixtures(query: String): List<FootballMatch> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                throw IllegalStateException(
                    "API key is missing. Add API_FOOTBALL_KEY to your local.properties file."
                )
            }

            val connection = (URL("https://v3.football.api-sports.io/fixtures?$query")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("x-apisports-key", apiKey)
                setRequestProperty("Accept", "application/json")
            }

            try {
                val responseCode = connection.responseCode
                val responseText = if (responseCode in 200..299) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } else {
                    connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                }

                if (responseCode !in 200..299) {
                    throw IOException("Football API returned HTTP $responseCode: ${responseText.take(240)}")
                }

                parseResponse(responseText)
            } finally {
                connection.disconnect()
            }
        }

    private fun parseResponse(jsonText: String): List<FootballMatch> {
        val root = JSONObject(jsonText)
        val errorsObject = root.optJSONObject("errors")
        val errorsArray = root.optJSONArray("errors")
        val errorMessage = when {
            errorsObject != null && errorsObject.length() > 0 -> errorsObject.toString()
            errorsArray != null && errorsArray.length() > 0 -> errorsArray.toString()
            else -> ""
        }
        if (errorMessage.isNotBlank()) {
            throw IOException("Football API error: $errorMessage")
        }

        val response = root.optJSONArray("response") ?: return emptyList()
        val matches = mutableListOf<FootballMatch>()

        for (index in 0 until response.length()) {
            val item = response.optJSONObject(index) ?: continue
            val fixture = item.optJSONObject("fixture") ?: continue
            val league = item.optJSONObject("league") ?: JSONObject()
            val teams = item.optJSONObject("teams") ?: JSONObject()
            val home = teams.optJSONObject("home") ?: JSONObject()
            val away = teams.optJSONObject("away") ?: JSONObject()
            val goals = item.optJSONObject("goals") ?: JSONObject()
            val status = fixture.optJSONObject("status") ?: JSONObject()

            matches.add(
                FootballMatch(
                    fixtureId = fixture.optInt("id"),
                    leagueName = league.optString("name", "Football"),
                    leagueLogo = league.optString("logo").takeIf { it.isNotBlank() },
                    homeTeam = home.optString("name", "Home Team"),
                    homeLogo = home.optString("logo").takeIf { it.isNotBlank() },
                    awayTeam = away.optString("name", "Away Team"),
                    awayLogo = away.optString("logo").takeIf { it.isNotBlank() },
                    homeGoals = if (goals.isNull("home")) null else goals.optInt("home"),
                    awayGoals = if (goals.isNull("away")) null else goals.optInt("away"),
                    statusShort = status.optString("short", "NS"),
                    statusLong = status.optString("long", "Not Started"),
                    elapsedMinutes = if (status.isNull("elapsed")) null else status.optInt("elapsed"),
                    kickoffTime = fixture.optString("date", "")
                )
            )
        }

        return matches
    }
}
