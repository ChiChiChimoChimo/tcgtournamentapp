package com.example.buscapelea.api

import android.content.Context
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.util.concurrent.TimeUnit

/**
 * Lightweight SSE client that connects to /tournament/events and calls [onUpdate]
 * whenever the server sends a "tournament-update" event.
 * Call [start] to connect, [stop] to disconnect.
 */
class SseClient(
    private val context: Context,
    private val onUpdate: () -> Unit
) {
    private var eventSource: EventSource? = null

    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)   // unlimited — required for SSE
        .build()

    fun start() {
        if (eventSource != null) return
        val baseUrl = context.getSharedPreferences("loginPrefs", Context.MODE_PRIVATE)
            .getString("api_base_url", ApiClient.DEFAULT_BASE_URL) ?: ApiClient.DEFAULT_BASE_URL

        val url = "${baseUrl.trimEnd('/')}/tournament/events"
        val request = Request.Builder().url(url).build()

        eventSource = EventSources.createFactory(client)
            .newEventSource(request, object : EventSourceListener() {
                override fun onEvent(
                    eventSource: EventSource,
                    id: String?,
                    type: String?,
                    data: String
                ) {
                    if (type == "tournament-update") {
                        Log.d("SseClient", "tournament-update received")
                        onUpdate()
                    }
                }

                override fun onFailure(
                    eventSource: EventSource,
                    t: Throwable?,
                    response: Response?
                ) {
                    Log.w("SseClient", "SSE connection lost: ${t?.message}")
                    this@SseClient.eventSource = null
                }

                override fun onClosed(eventSource: EventSource) {
                    this@SseClient.eventSource = null
                }
            })
    }

    fun stop() {
        eventSource?.cancel()
        eventSource = null
    }
}
