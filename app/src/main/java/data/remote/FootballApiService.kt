package com.example.onestopfootball.data.remote

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

// ============================================
// FOOTBALL API SERVICE
// ============================================

interface FootballApiService {

    // ========================================
    // FIXTURES BY DATE
    // ========================================

    @GET("fixtures")
    fun getFixtures(
        @Header("x-apisports-key") apiKey: String,
        @Query("date") date: String,
        @Query("timezone") timezone: String
    ): Call<FixtureApiResponse>

    // ========================================
    // FIXTURE DETAIL
    // ========================================

    @GET("fixtures")
    fun getFixtureById(
        @Header("x-apisports-key") apiKey: String,
        @Query("id") fixtureId: Int
    ): Call<FixtureApiResponse>

    // ========================================
    // LINEUPS
    // ========================================

    @GET("fixtures/lineups")
    fun getLineups(
        @Header("x-apisports-key") apiKey: String,
        @Query("fixture") fixtureId: Int
    ): Call<LineupsApiResponse>

    // ========================================
    // EVENTS
    // ========================================

    @GET("fixtures/events")
    fun getEvents(
        @Header("x-apisports-key") apiKey: String,
        @Query("fixture") fixtureId: Int
    ): Call<EventsApiResponse>

    // ========================================
    // FIXTURE STATISTICS
    // ========================================

    @GET("fixtures/statistics")
    fun getStatistics(
        @Header("x-apisports-key") apiKey: String,
        @Query("fixture") fixtureId: Int
    ): Call<StatisticsApiResponse>

    // ========================================
    // LEAGUE STANDINGS
    // ========================================

    @GET("standings")
    fun getStandings(
        @Header("x-apisports-key") apiKey: String,
        @Query("league") leagueId: Int,
        @Query("season") season: Int
    ): Call<LeagueStandingsApiResponse>

    // ========================================
    // TOP SCORERS
    // ========================================

    @GET("players/topscorers")
    fun getTopScorers(
        @Header("x-apisports-key") apiKey: String,
        @Query("league") leagueId: Int,
        @Query("season") season: Int
    ): Call<TopPlayersApiResponse>

    // ========================================
    // TOP ASSISTS
    // ========================================

    @GET("players/topassists")
    fun getTopAssists(
        @Header("x-apisports-key") apiKey: String,
        @Query("league") leagueId: Int,
        @Query("season") season: Int
    ): Call<TopPlayersApiResponse>

    // ========================================
    // FAVORITE TEAM - LAST 5 MATCHES
    // Season is omitted intentionally. The API endpoint supports
    // filtering by team + last without a season parameter.
    // ========================================

    @GET("fixtures")
    fun getLastTeamFixtures(
        @Header("x-apisports-key") apiKey: String,
        @Query("team") teamId: Int,
        @Query("last") last: Int,
        @Query("timezone") timezone: String
    ): Call<FixtureApiResponse>

    // ========================================
    // FAVORITE TEAM - NEXT 5 MATCHES
    // Season is omitted intentionally. The API endpoint supports
    // filtering by team + next without a season parameter.
    // ========================================

    @GET("fixtures")
    fun getNextTeamFixtures(
        @Header("x-apisports-key") apiKey: String,
        @Query("team") teamId: Int,
        @Query("next") next: Int,
        @Query("timezone") timezone: String
    ): Call<FixtureApiResponse>
}

// ============================================
// BBC FOOTBALL NEWS RSS SERVICE
// ============================================

interface FootballNewsService {

    @GET("football/rss.xml")
    fun getFootballNews(): Call<String>
}
