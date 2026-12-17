package com.mcbug087.metingplayer.data.remote

import com.mcbug087.metingplayer.domain.model.AppError
import com.mcbug087.metingplayer.domain.model.ErrorKind
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class ApiFailureException(val appError: AppError) : Exception(appError.message)

/**
 * 网络错误统一分类，映射为可直接展示的中文文案。
 */
object NetworkErrorClassifier {
    fun fromThrowable(t: Throwable): AppError {
        if (t is ApiFailureException) return t.appError
        return when (t) {
            is SocketTimeoutException -> AppError(
                kind = ErrorKind.TIMEOUT,
                message = "连接超时，请检查网络或 API 地址是否可访问",
                cause = t,
            )
            is UnknownHostException, is ConnectException, is NoRouteToHostException -> AppError(
                kind = ErrorKind.OFFLINE,
                message = "无法连接服务器，请检查网络或 API 地址",
                cause = t,
            )
            is SSLException -> AppError(
                kind = ErrorKind.NETWORK,
                message = "HTTPS 证书校验失败。自签证书不被信任，请改用受信任证书",
                cause = t,
            )
            is HttpException -> fromHttpCode(t.code())
            is IOException -> AppError(
                kind = ErrorKind.NETWORK,
                message = "网络异常：${t.message ?: "连接中断"}",
                cause = t,
            )
            else -> AppError(
                kind = ErrorKind.UNKNOWN,
                message = "发生未知错误：${t.message ?: t.javaClass.simpleName}",
                cause = t,
            )
        }
    }

    fun fromHttpCode(code: Int): AppError = when (code) {
        401, 403 -> AppError(ErrorKind.AUTH_FAILED, "服务端拒绝访问（HTTP $code），请检查 AUTH secret")
        404 -> AppError(ErrorKind.HTTP, "接口不存在（HTTP 404），请检查 API 地址")
        in 500..599 -> AppError(ErrorKind.SERVER_ERROR, "服务端错误（HTTP $code），请稍后重试")
        else -> AppError(ErrorKind.HTTP, "请求失败（HTTP $code）")
    }

    fun fromBusinessError(message: String): AppError {
        val normalized = message.trim()
        val kind = when {
            normalized.contains("song", ignoreCase = true) -> ErrorKind.UNKNOWN_SONG
            normalized.contains("playlist", ignoreCase = true) -> ErrorKind.UNKNOWN_PLAYLIST
            normalized.contains("type", ignoreCase = true) -> ErrorKind.UNKNOWN_TYPE
            else -> ErrorKind.SERVER_ERROR
        }
        val text = when (kind) {
            ErrorKind.UNKNOWN_SONG -> "该平台没有找到这首歌（unknown song）"
            ErrorKind.UNKNOWN_PLAYLIST -> "歌单不存在或不可用（unknown playlist id）"
            ErrorKind.UNKNOWN_TYPE -> "服务端不支持该请求类型（unknown type）"
            else -> "服务端返回错误：$normalized"
        }
        return AppError(kind, text)
    }
}
