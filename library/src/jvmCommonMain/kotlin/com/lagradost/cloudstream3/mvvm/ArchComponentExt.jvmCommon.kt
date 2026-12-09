package com.lagradost.cloudstream3.mvvm

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

actual fun platformThrowAbleToResource(throwable: Throwable): Resource<Nothing>? {
    return when (throwable) {
        is UnknownHostException -> Resource.Failure(true, "Cannot connect to server, try again later.")
        is SocketTimeoutException -> Resource.Failure(true, "Connection timed out, try again later.")
        is SSLHandshakeException -> Resource.Failure(true, "SSL handshake failed: ${throwable.localizedMessage}")
        else -> null
    }
}
