package com.nikhilsi.gitavani.model

import kotlinx.serialization.Serializable

/** One verse. Its commentaries load one chapter at a time, apart from the verses (GitaDataService.commentaries). */
@Serializable
data class Verse(
    val id: String,
    val chapter: Int,
    val verse: Int,
    val slok: String,
    val transliteration: String,
    val translations: List<Translation>
)

