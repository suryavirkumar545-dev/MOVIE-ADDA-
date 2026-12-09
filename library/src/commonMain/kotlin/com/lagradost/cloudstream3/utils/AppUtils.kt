package com.lagradost.cloudstream3.utils

import com.fasterxml.jackson.module.kotlin.readValue
import com.lagradost.cloudstream3.json
import com.lagradost.cloudstream3.mapper
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializerOrNull
import kotlin.reflect.KClass
import kotlin.reflect.typeOf

object AppUtils {
    @OptIn(InternalSerializationApi::class)
    fun Any.toJson(): String {
        if (this is String) return this
        return toJsonLiteral()
    }

    @OptIn(InternalSerializationApi::class)
    fun Any.toJsonLiteral(): String {
        @Suppress("UNCHECKED_CAST")
        val serializer = try {
            this::class.serializerOrNull() as? KSerializer<Any>
        } catch (_: Throwable) {
            null
        }
        return if (serializer != null) {
            try {
                json.encodeToString(serializer, this)
            } catch (_: Throwable) {
                mapper.writeValueAsString(this)
            }
        } else {
            mapper.writeValueAsString(this)
        }
    }

    @OptIn(InternalSerializationApi::class)
    fun <T : Any> parseJson(value: String, klass: KClass<T>): T {
        val serializer = try {
            klass.serializerOrNull()
        } catch (_: Throwable) {
            null
        }
        if (serializer != null) {
            try {
                return json.decodeFromString(serializer, value)
            } catch (_: Throwable) {
                // Fall back to Jackson for legacy/mixed formats
            }
        }
        return mapper.readValue(value, klass.java)
    }

    inline fun <reified T> parseJson(value: String): T {
        @Suppress("UNCHECKED_CAST")
        val serializer = try {
            json.serializersModule.serializerOrNull(typeOf<T>()) as? KSerializer<T>
        } catch (_: Throwable) {
            null
        }
        if (serializer != null) {
            try {
                return json.decodeFromString(serializer, value)
            } catch (_: Throwable) {
                // Fall back to Jackson for legacy/mixed formats
            }
        }
        return mapper.readValue(value)
    }

    inline fun <reified T> tryParseJson(value: String?): T? {
        if (value == null) return null
        return try {
            parseJson<T>(value)
        } catch (_: Throwable) {
            null
        }
    }
}
