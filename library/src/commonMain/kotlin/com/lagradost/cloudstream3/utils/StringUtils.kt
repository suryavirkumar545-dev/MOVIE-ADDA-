package com.lagradost.cloudstream3.utils

import io.ktor.http.decodeURLPart
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPath

object StringUtils {
    fun String.encodeUri(): String = this.encodeURLPath()

    fun String.decodeUri(): String = this.decodeURLPart()

    fun String.encodeUrl(): String = this.encodeURLParameter()

    fun String.decodeUrl(): String = this.decodeURLQueryComponent(plusIsSpace = true)
}
