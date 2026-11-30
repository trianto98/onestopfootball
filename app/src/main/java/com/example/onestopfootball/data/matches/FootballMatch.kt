package com.example.onestopfootball.data.matches

data class FootballMatch(
    val fixtureId: Int,
    val leagueName: String,
    val leagueLogo: String?,
    val homeTeam: String,
    val homeLogo: String?,
    val awayTeam: String,
    val awayLogo: String?,
    val homeGoals: Int?,
    val awayGoals: Int?,
    val statusShort: String,
    val statusLong: String,
    val elapsedMinutes: Int?,
    val kickoffTime: String
) {
    val isLive: Boolean
        get() = statusShort in setOf("1H", "2H", "HT", "ET", "BT", "P", "LIVE")

    val scoreText: String
        get() = "${homeGoals ?: "-"} : ${awayGoals ?: "-"}"

    val statusText: String
        get() = if (isLive && elapsedMinutes != null) {
            "${statusLong} • ${elapsedMinutes}'"
        } else {
            statusLong
        }
}
