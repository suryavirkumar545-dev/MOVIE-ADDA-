package com.lagradost.cloudstream3.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.mozilla.javascript.Context
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.ScriptableObject
import org.mozilla.javascript.Undefined
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class JsContext(
    var maxExecutionTime: Duration = 5.seconds,
    var maxInstructions: Long = 1_000_000L,
    private val scope: CoroutineScope
) {
    private val variables = mutableMapOf<String, Any?>()

    operator fun get(name: String): Any? = variables[name]

    operator fun set(name: String, value: Any?) {
        variables[name] = value
    }

    suspend fun eval(script: String): Any? = withContext(workerDispatcher) {
        val rhino = Context.enter()
        try {
            rhino.isInterpretedMode = true
            val jsScope: Scriptable = rhino.initStandardObjects()
            for ((k, v) in variables) {
                ScriptableObject.putProperty(jsScope, k, Context.javaToJS(v, jsScope))
            }
            val result = rhino.evaluateString(jsScope, script, "JsContext", 1, null)
            for (id in jsScope.ids) {
                val key = id.toString()
                variables[key] = jsScope.get(key, jsScope)
            }
            if (result is Undefined) null else result
        } finally {
            Context.exit()
        }
    }
}

fun jsValueToString(value: Any?): String {
    return when (value) {
        null, is Undefined -> ""
        else -> Context.toString(value)
    }
}

suspend fun <T> newJsContext(block: suspend JsContext.() -> T = { @Suppress("UNCHECKED_CAST") (Unit as T) }): T {
    return coroutineScope {
        val ctx = JsContext(scope = this)
        ctx.block()
    }
}

suspend fun evalJs(
    script: String,
    returnVar: String? = null,
    maxExecutionTime: Duration = 5.seconds,
    maxInstructions: Long = 1_000_000L
): Any? = withContext(workerDispatcher) {
    val rhino = Context.enter()
    try {
        rhino.isInterpretedMode = true
        val jsScope: Scriptable = rhino.initStandardObjects()
        val result = rhino.evaluateString(jsScope, script, "evalJs", 1, null)
        val out = if (returnVar != null) {
            jsScope.get(returnVar, jsScope)
        } else {
            result
        }
        if (out is Undefined || out === Scriptable.NOT_FOUND) null else out
    } finally {
        Context.exit()
    }
}
