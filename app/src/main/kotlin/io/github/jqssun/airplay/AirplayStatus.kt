package io.github.jqssun.airplay

import org.json.JSONObject

/** Snapshot of the receiver state shared with TvBoxSettings via StatusProvider. */
object AirplayStatus {
    @Volatile var running = false
    @Volatile var connections = 0
    @Volatile var serverName = ""
    @Volatile var title = ""
    @Volatile var artist = ""
    @Volatile var album = ""
    @Volatile var playing = false
    @Volatile var audioOnly = false
    @Volatile var mirroring = false
    @Volatile var videoPlayback = false
    @Volatile var port = 7000

    fun toJson(fallbackName: String = serverName): String = JSONObject().apply {
        put("installed", true)
        put("running", running)
        put("connections", connections)
        put("serverName", serverName.ifBlank { fallbackName })
        put("title", title)
        put("artist", artist)
        put("album", album)
        put("playing", playing)
        put("audioOnly", audioOnly)
        put("mirroring", mirroring)
        put("videoPlayback", videoPlayback)
        put("port", port)
    }.toString()

    fun resetSession() {
        running = false
        connections = 0
        title = ""
        artist = ""
        album = ""
        playing = false
        audioOnly = false
        mirroring = false
        videoPlayback = false
    }
}
