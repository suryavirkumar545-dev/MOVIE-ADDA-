package com.lagradost.cloudstream3.utils.serializers

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer

abstract class NonEmptySerializer<T : Any>(
    tSerializer: KSerializer<T>
) : JsonTransformingSerializer<T>(tSerializer) {
    override fun transformSerialize(element: JsonElement): JsonElement {
        if (element !is JsonObject) return element
        val filtered = element.filterValues { value ->
            when (value) {
                is JsonNull -> false
                is JsonArray -> value.isNotEmpty()
                is JsonObject -> value.isNotEmpty()
                is JsonPrimitive -> !value.isString || value.content.isNotEmpty()
            }
        }
        return JsonObject(filtered)
    }
}

abstract class WriteOnlySerializer<T : Any>(
    tSerializer: KSerializer<T>,
    private val ignoredProperties: Set<String>
) : JsonTransformingSerializer<T>(tSerializer) {
    override fun transformSerialize(element: JsonElement): JsonElement {
        if (element !is JsonObject) return element
        return JsonObject(element.filterKeys { it !in ignoredProperties })
    }
}
