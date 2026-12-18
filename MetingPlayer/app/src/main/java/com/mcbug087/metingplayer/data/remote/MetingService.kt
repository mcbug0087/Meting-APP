package com.mcbug087.metingplayer.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Url

interface MetingService {
    @GET
    suspend fun fetch(@Url url: String): ResponseBody
}
