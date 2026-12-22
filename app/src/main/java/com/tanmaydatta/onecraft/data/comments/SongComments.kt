package com.tanmaydatta.onecraft.data.comments

import androidx.compose.runtime.Immutable

object SongComments {
    @Immutable
    data class Comment(
        val id: String = "",
        val author: String = "",
        val avatarUrl: String? = null,
        val text: String = "",
        val published: String = "",
        val likesShown: String = "",
        val liked: Boolean = false,
        val byCreator: Boolean = false,
        val isReply: Boolean = false,
        val replies: String? = null,
        val repliesToken: String? = null,
        val replyParams: String? = null,
        val likeAction: String? = null,
        val unlikeAction: String? = null,
        val deleteAction: String? = null,
    ) {
        fun likesShown(@Suppress("UNUSED_PARAMETER") likedNow: Boolean): String = likesShown
    }

    @Immutable
    data class Thread(
        val fromVideo: Boolean = false,
        val first: String? = null,
    )

    @Immutable
    data class Page(
        val comments: List<Comment> = emptyList(),
        val next: String? = null,
        val createParams: String? = null,
        val replyParams: String? = null,
    )

    suspend fun open(@Suppress("UNUSED_PARAMETER") videoId: String): Thread? = Thread()
    suspend fun page(@Suppress("UNUSED_PARAMETER") token: String): Page? = Page()
    suspend fun act(
        @Suppress("UNUSED_PARAMETER") token: String,
        @Suppress("UNUSED_PARAMETER") extra: Any? = null,
    ): Result<Unit> = Result.success(Unit)
    suspend fun reply(
        @Suppress("UNUSED_PARAMETER") params: String,
        @Suppress("UNUSED_PARAMETER") text: String,
    ): Result<Comment> = Result.success(Comment(text = text, isReply = true))
    suspend fun post(
        @Suppress("UNUSED_PARAMETER") params: String,
        @Suppress("UNUSED_PARAMETER") text: String,
    ): Result<Comment> = Result.success(Comment(text = text))
    suspend fun fromVideo(@Suppress("UNUSED_PARAMETER") videoId: String, @Suppress("UNUSED_PARAMETER") token: String? = null): Page = Page()
    suspend fun replies(@Suppress("UNUSED_PARAMETER") token: String): Page = Page()
    suspend fun add(@Suppress("UNUSED_PARAMETER") params: String, @Suppress("UNUSED_PARAMETER") text: String): Comment? = null
}
