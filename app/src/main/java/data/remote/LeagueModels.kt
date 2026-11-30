
package com.example.onestopfootball.data.remote

// ============================================
// STANDINGS RESPONSE
// ============================================

data class LeagueStandingsApiResponse(
    val errors: Any? = null,
    val response: List<LeagueStandingsResponse> = emptyList()
)

data class LeagueStandingsResponse(
    val league: LeagueStandingsInfo? = null
)

data class LeagueStandingsInfo(
    val id: Int? = null,
    val name: String? = null,
    val logo: String? = null,
    val season: Int? = null,

    // Supports multiple groups in cup competitions
    val standings: List<List<LeagueStanding>> = emptyList()
)

// ============================================
// TEAM STANDINGS
// ============================================

data class LeagueStanding(
    val rank: Int? = null,
    val team: LeagueStandingTeam? = null,
    val points: Int? = null,
    val goalsDiff: Int? = null,
    val group: String? = null,
    val form: String? = null,
    val description: String? = null,
    val all: LeagueRecord? = null
)

data class LeagueStandingTeam(
    val id: Int? = null,
    val name: String? = null,
    val logo: String? = null
)

data class LeagueRecord(
    val played: Int? = null,
    val win: Int? = null,
    val draw: Int? = null,
    val lose: Int? = null
)

// ============================================
// TOP PLAYERS RESPONSE
// ============================================

data class TopPlayersApiResponse(
    val errors: Any? = null,
    val response: List<LeagueTopPlayer> = emptyList()
)

data class LeagueTopPlayer(
    val player: LeaguePlayerInfo? = null,
    val statistics: List<LeaguePlayerStats> = emptyList()
)

// ============================================
// PLAYER INFORMATION
// ============================================

data class LeaguePlayerInfo(
    val id: Int? = null,
    val name: String? = null,
    val photo: String? = null,
    val nationality: String? = null
)

// ============================================
// PLAYER SEASON STATISTICS
// ============================================

data class LeaguePlayerStats(
    val team: LeaguePlayerTeam? = null,
    val games: LeaguePlayerGames? = null,
    val goals: LeaguePlayerGoals? = null
)

data class LeaguePlayerTeam(
    val id: Int? = null,
    val name: String? = null,
    val logo: String? = null
)

data class LeaguePlayerGames(
    val appearences: Int? = null,
    val appearances: Int? = null,
    val minutes: Int? = null,
    val position: String? = null
)

data class LeaguePlayerGoals(
    val total: Int? = null,
    val assists: Int? = null
)
