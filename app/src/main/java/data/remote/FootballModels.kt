
package com.example.onestopfootball.data.remote

// ============================================
// MAIN API RESPONSE
// ============================================

data class FixtureApiResponse(
    val errors: Map<String, Any>? = null,
    val response: List<FixtureItem> = emptyList()
)

// ============================================
// FIXTURE INFORMATION
// ============================================

data class FixtureItem(
    val fixture: FixtureDetails? = null,
    val league: LeagueDetails? = null,
    val teams: TeamsDetails? = null,
    val goals: GoalsDetails? = null
)

// ============================================
// MATCH DETAILS
// ============================================

data class FixtureDetails(
    val id: Int? = null,
    val date: String? = null,
    val status: FixtureStatus? = null
)

data class FixtureStatus(
    val short: String? = null
)

// ============================================
// LEAGUE INFORMATION
// ============================================

data class LeagueDetails(
    val id: Int? = null,
    val name: String? = null,
    val logo: String? = null
)

// ============================================
// TEAM INFORMATION
// ============================================

data class TeamsDetails(
    val home: TeamDetails? = null,
    val away: TeamDetails? = null
)

data class TeamDetails(
    val id: Int? = null,
    val name: String? = null,
    val logo: String? = null
)

// ============================================
// MATCH SCORE
// ============================================

data class GoalsDetails(
    val home: Int? = null,
    val away: Int? = null
)
