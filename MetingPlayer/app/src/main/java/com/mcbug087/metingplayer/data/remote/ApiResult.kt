package com.mcbug087.metingplayer.data.remote

import com.mcbug087.metingplayer.domain.model.AppError

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val error: AppError) : ApiResult<Nothing>

    companion object {
        fun <T> success(value: T): ApiResult<T> = Success(value)
        fun <T> failure(error: AppError): ApiResult<T> = Failure(error)
    }
}

fun <T> ApiResult<T>.dataOrNull(): T? = (this as? ApiResult.Success)?.data

fun <T> ApiResult<T>.errorOrNull(): AppError? = (this as? ApiResult.Failure)?.error
