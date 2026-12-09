package com.lagradost.cloudstream3.plugins

import com.lagradost.api.Log
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.utils.ExtractorApi
import com.lagradost.cloudstream3.utils.extractorApis
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val PLUGIN_TAG = "PluginInstance"

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class CloudstreamPlugin

abstract class BasePlugin {
    var __filename: String? = null

    var filename: String?
        get() = __filename
        set(value) {
            __filename = value
        }

    open fun load() {}

    open fun beforeUnload() {}

    fun registerMainAPI(element: MainAPI) {
        Log.i(PLUGIN_TAG, "Adding ${element.name} (${element.mainUrl}) MainAPI")
        element.sourcePlugin = this.__filename
        APIHolder.allProviders.add(element)
        APIHolder.addPluginMapping(element)
    }

    fun registerExtractorAPI(element: ExtractorApi) {
        Log.i(PLUGIN_TAG, "Adding ${element.name} (${element.mainUrl}) ExtractorApi")
        element.sourcePlugin = this.__filename
        extractorApis.add(element)
    }

    @Serializable
    class Manifest {
        @SerialName("name")
        var name: String? = null

        @SerialName("pluginClassName")
        var pluginClassName: String? = null

        @SerialName("version")
        var version: Int? = null

        @SerialName("requiresResources")
        var requiresResources: Boolean = false
    }
}
