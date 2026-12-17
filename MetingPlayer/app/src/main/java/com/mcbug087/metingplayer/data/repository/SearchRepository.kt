package com.mcbug087.metingplayer.data.repository

import com.mcbug087.metingplayer.data.local.SearchHistoryDao
import com.mcbug087.metingplayer.data.local.SearchHistoryEntity
import com.mcbug087.metingplayer.data.remote.ApiResult
import com.mcbug087.metingplayer.data.remote.MetingApi
import com.mcbug087.metingplayer.domain.model.Platform
import com.mcbug087.metingplayer.domain.model.SearchHistoryEntry
import com.mcbug087.metingplayer.domain.model.SearchPage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepository @Inject constructor(
    private val api: MetingApi,
    private val historyDao: SearchHistoryDao,
) {
    val history: Flow<List<SearchHistoryEntry>> = historyDao.observe(30).map { entities ->
        entities.map {
            SearchHistoryEntry(
                keyword = it.keyword,
                platform = Platform.fromApiValue(it.platform) ?: Platform.NETEASE,
                searchedAt = it.searchedAt,
            )
        }
    }

    suspend fun search(
        keyword: String,
        platform: Platform,
        page: Int,
        limit: Int = 30,
        searchType: Int = 1,
    ): ApiResult<SearchPage> {
        val result = api.search(platform, keyword, page, limit, searchType)
        if (result is ApiResult.Success && page == 1 && keyword.isNotBlank()) {
            recordHistory(keyword, platform)
        }
        return result
    }

    suspend fun recordHistory(keyword: String, platform: Platform) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        historyDao.insert(
            SearchHistoryEntity(
                keyword = trimmed,
                platform = platform.apiValue,
                searchedAt = System.currentTimeMillis(),
            ),
        )
        historyDao.trim(30)
    }

    suspend fun deleteHistory(keyword: String, platform: Platform) =
        historyDao.delete(keyword, platform.apiValue)

    suspend fun clearHistory() = historyDao.clear()
}
