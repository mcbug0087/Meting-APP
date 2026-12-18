package com.mcbug087.metingplayer.di

import android.content.Context
import androidx.room.Room
import com.mcbug087.metingplayer.data.local.DownloadTaskDao
import com.mcbug087.metingplayer.data.local.FavoriteDao
import com.mcbug087.metingplayer.data.local.MetingDatabase
import com.mcbug087.metingplayer.data.local.PlayHistoryDao
import com.mcbug087.metingplayer.data.local.PlaylistDao
import com.mcbug087.metingplayer.data.local.SearchHistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MetingDatabase =
        Room.databaseBuilder(context, MetingDatabase::class.java, "meting.db").build()

    @Provides
    fun provideSearchHistoryDao(db: MetingDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides
    fun provideFavoriteDao(db: MetingDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun providePlayHistoryDao(db: MetingDatabase): PlayHistoryDao = db.playHistoryDao()

    @Provides
    fun providePlaylistDao(db: MetingDatabase): PlaylistDao = db.playlistDao()

    @Provides
    fun provideDownloadTaskDao(db: MetingDatabase): DownloadTaskDao = db.downloadTaskDao()
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): kotlinx.coroutines.CoroutineScope =
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default,
        )
}
