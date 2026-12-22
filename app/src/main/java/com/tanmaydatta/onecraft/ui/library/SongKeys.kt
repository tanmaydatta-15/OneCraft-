package com.tanmaydatta.onecraft.ui.library

import com.tanmaydatta.onecraft.data.model.Song

fun songKeys(songs: List<Song>): List<String> =
    songs.mapIndexed { idx, s -> "${s.videoId}#$idx" }
