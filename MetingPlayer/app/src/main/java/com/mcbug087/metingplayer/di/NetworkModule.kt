package com.mcbug087.metingplayer.di

import android.content.Context
import android.util.Log
import coil.ImageLoader
import com.mcbug087.metingplayer.BuildConfig
import com.mcbug087.metingplayer.data.remote.ApiConfigProvider
import com.mcbug087.metingplayer.data.remote.AuthSigningInterceptor
import com.mcbug087.metingplayer.data.remote.MetingService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private val authPattern = Regex("auth=[^&\\s\"]+")

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor { message ->
            Log.d("MetingHttp", message.replace(authPattern, "auth=***"))
        }.apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

    @Provides
    @Singleton
    @NoRedirectClient
    fun provideNoRedirectClient(
        configProvider: ApiConfigProvider,
        logging: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(AuthSigningInterceptor(configProvider))
        .addInterceptor(logging)
        .build()

    @Provides
    @Singleton
    @DownloadClient
    fun provideDownloadClient(@NoRedirectClient base: OkHttpClient): OkHttpClient =
        base.newBuilder()
            .followRedirects(true)
            .followSslRedirects(true)
            .callTimeout(0, TimeUnit.MILLISECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    fun provideService(@DownloadClient client: OkHttpClient): MetingService =
        Retrofit.Builder()
            .baseUrl("https://meting.invalid/")
            .client(client)
            .build()
            .create(MetingService::class.java)

    @Provides
    @Singleton
    fun provideImageLoader(
        @ApplicationContext context: Context,
        @DownloadClient client: OkHttpClient,
    ): ImageLoader = ImageLoader.Builder(context)
        .okHttpClient(client)
        .crossfade(true)
        .build()
}
