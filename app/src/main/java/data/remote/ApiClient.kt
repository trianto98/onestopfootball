
package com.example.onestopfootball.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory

object ApiClient {

    // ========================================
    // API FOOTBALL CLIENT
    // ========================================

    private val footballRetrofit = Retrofit.Builder()
        .baseUrl("https://v3.football.api-sports.io/")
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()

    val footballService: FootballApiService =
        footballRetrofit.create(
            FootballApiService::class.java
        )

    // ========================================
    // BBC NEWS RSS CLIENT
    // ========================================

    private val newsRetrofit = Retrofit.Builder()
        .baseUrl("https://feeds.bbci.co.uk/sport/")
        .addConverterFactory(
            ScalarsConverterFactory.create()
        )
        .build()

    val newsService: FootballNewsService =
        newsRetrofit.create(
            FootballNewsService::class.java
        )
}
