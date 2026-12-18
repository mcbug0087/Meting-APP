package com.mcbug087.metingplayer.data.remote

import com.mcbug087.metingplayer.domain.model.UserSettings
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 为拦截器 / 播放器提供最新的 API 配置快照。
 * DataStore 是唯一数据源，SettingsRepository 会在收集到变化时同步到这里。
 */
@Singleton
class ApiConfigProvider @Inject constructor() {
    @Volatile
    private var settings: UserSettings = UserSettings()

    fun update(value: UserSettings) {
        settings = value
    }

    fun current(): UserSettings = settings
}
