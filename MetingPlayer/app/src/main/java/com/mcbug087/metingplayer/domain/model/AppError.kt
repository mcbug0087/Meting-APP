package com.mcbug087.metingplayer.domain.model

enum class ErrorKind {
    INVALID_URL,
    OFFLINE,
    TIMEOUT,
    NETWORK,
    HTTP,
    SERVER_ERROR,
    AUTH_FAILED,
    UNKNOWN_SONG,
    UNKNOWN_PLAYLIST,
    UNKNOWN_TYPE,
    EMPTY_RESPONSE,
    PARSE_ERROR,
    NO_PLAYABLE_SOURCE,
    NO_COPYRIGHT,
    LOW_QUALITY,
    UNKNOWN,
}

data class AppError(
    val kind: ErrorKind,
    val message: String,
    val cause: Throwable? = null,
) {
    val isOffline: Boolean
        get() = kind == ErrorKind.OFFLINE
}
