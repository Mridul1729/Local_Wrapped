package com.localwrapped.app.service

import kotlinx.coroutines.flow.MutableStateFlow

data class NowTrack(val title: String, val artist: String, val playing: Boolean)

/** What's playing right now, published by the listener service for the Home screen. */
object NowPlaying {
    val state = MutableStateFlow<NowTrack?>(null)
}
