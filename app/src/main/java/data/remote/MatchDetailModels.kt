
package com.example.onestopfootball.data.remote

// ============================================
// LINEUPS RESPONSE
// ============================================

data class LineupsApiResponse(
    val errors: Map<String, Any>? = null,
    val response: List<FixtureLineup> = emptyList()
)

data class FixtureLineup(
    val team: MatchTeamInfo? = null,
    val coach: MatchCoach? = null,
    val formation: String? = null,
    val startXI: List<LineupPlayerWrapper> = emptyList(),
    val substitutes: List<LineupPlayerWrapper> = emptyList()
)

data class LineupPlayerWrapper(
    val player: LineupPlayer? = null
)

data class LineupPlayer(
    val id: Int? = null,
    val name: String? = null,
    val number: Int? = null,
    val pos: String? = null,
    val grid: String? = null
)

// ============================================
// TEAM INFORMATION
// ============================================

data class MatchTeamInfo(
    val id: Int? = null,
    val name: String? = null,
    val logo: String? = null
)

data class MatchCoach(
    val id: Int? = null,
    val name: String? = null,
    val photo: String? = null
)

// ============================================
// EVENTS RESPONSE
// ============================================

data class EventsApiResponse(
    val errors: Map<String, Any>? = null,
    val response: List<MatchEvent> = emptyList()
)

data class MatchEvent(
    val time: MatchEventTime? = null,
    val team: MatchTeamInfo? = null,
    val player: MatchEventPlayer? = null,
    val assist: MatchEventPlayer? = null,
    val type: String? = null,
    val detail: String? = null,
    val comments: String? = null
)

data class MatchEventTime(
    val elapsed: Int? = null,
    val extra: Int? = null
)

data class MatchEventPlayer(
    val id: Int? = null,
    val name: String? = null
)

// ============================================
// STATISTICS RESPONSE
// ============================================

data class StatisticsApiResponse(
    val errors: Map<String, Any>? = null,
    val response: List<FixtureTeamStatistics> = emptyList()
)

data class FixtureTeamStatistics(
    val team: MatchTeamInfo? = null,
    val statistics: List<FixtureStatistic> = emptyList()
)

data class FixtureStatistic(
    val type: String? = null,
    val value: Any? = null
)
