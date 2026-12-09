package com.nikhilsi.gitavani.data

import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.util.LruCache
import com.nikhilsi.gitavani.model.Chapter
import com.nikhilsi.gitavani.model.ChantData
import com.nikhilsi.gitavani.model.Commentary
import com.nikhilsi.gitavani.model.GitaData
import com.nikhilsi.gitavani.model.Verse
import com.nikhilsi.gitavani.model.VerseWords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream

/** A verse's commentaries as the verse screen sees them while its chapter's file loads. */
sealed interface CommentaryState {
    data object Loading : CommentaryState
    data object Failed : CommentaryState
    data class Ready(val commentaries: List<Commentary>) : CommentaryState
}

/**
 * The verse data, from the assets the build writes (docs/android-1.2-spec.md 5): gita_core.json at launch,
 * and each chapter's commentaries from commentary/<n>.json when a verse in it first shows.
 */
class GitaDataService {
    var chapters: List<Chapter> = emptyList()
        private set
    var verses: List<Verse> = emptyList()
        private set
    var isLoaded: Boolean = false
        private set
    var loadError: String? = null
        private set

    private var verseById: Map<String, Verse> = emptyMap()
    private var versesByChapter: Map<Int, List<Verse>> = emptyMap()
    private var chapterByNumber: Map<Int, Chapter> = emptyMap()
    private var wordsByVerse: Map<String, VerseWords> = emptyMap()

    private lateinit var appContext: Context

    /** At most three chapters' commentaries stay in memory; the rest load again when needed. */
    private val commentaryCache = LruCache<Int, Map<String, List<Commentary>>>(3)

    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun loadData(context: Context) {
        appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            val started = SystemClock.elapsedRealtime()
            try {
                // Read as a stream: one 36 MB string ran a 48 MB heap out of memory.
                val data = context.assets.open("gita_core.json").use { json.decodeFromStream<GitaData>(it) }

                chapters = data.chapters
                verses = data.verses

                verseById = verses.associateBy { it.id }
                versesByChapter = verses.groupBy { it.chapter }
                chapterByNumber = chapters.associateBy { it.chapterNumber }

                // Word by word meanings are optional: the reader works without them.
                wordsByVerse = try {
                    context.assets.open("chant_data.json").use { json.decodeFromStream<ChantData>(it).verses }
                } catch (e: Exception) {
                    Log.w(TAG, "Word by word data not loaded: ${e.message}")
                    emptyMap()
                }

                isLoaded = true
                Log.i(TAG, "Data ready in ${SystemClock.elapsedRealtime() - started} ms: ${chapters.size} chapters, ${verses.size} verses")
            } catch (e: Exception) {
                loadError = "Failed to load Gita data: ${e.message}"
                Log.e(TAG, loadError!!, e)
            } catch (e: OutOfMemoryError) {
                // Show the error screen rather than crash (spec 5.6).
                loadError = "Failed to load Gita data: this device ran out of memory."
                Log.e(TAG, loadError!!, e)
            }
        }
    }

    fun versesForChapter(chapterNumber: Int): List<Verse> =
        versesByChapter[chapterNumber] ?: emptyList()

    fun verse(id: String): Verse? = verseById[id]

    fun chapter(number: Int): Chapter? = chapterByNumber[number]

    fun words(verseId: String): VerseWords? = wordsByVerse[verseId]

    /** The verse's commentaries, loading its chapter's file off the main thread the first time. */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun commentaries(verse: Verse): CommentaryState {
        commentaryCache.get(verse.chapter)?.let { return CommentaryState.Ready(it[verse.id].orEmpty()) }
        return withContext(Dispatchers.IO) {
            try {
                val chapter: Map<String, List<Commentary>> = appContext.assets
                    .open("commentary/${verse.chapter}.json")
                    .use { json.decodeFromStream(it) }
                commentaryCache.put(verse.chapter, chapter)
                CommentaryState.Ready(chapter[verse.id].orEmpty())
            } catch (e: Exception) {
                Log.e(TAG, "Commentary for chapter ${verse.chapter} not loaded", e)
                CommentaryState.Failed
            } catch (e: OutOfMemoryError) {
                Log.e(TAG, "Commentary for chapter ${verse.chapter} ran out of memory", e)
                commentaryCache.evictAll()
                CommentaryState.Failed
            }
        }
    }

    /** Called when the system asks the app to give memory back. */
    fun releaseCommentaries() = commentaryCache.evictAll()

    private companion object {
        const val TAG = "GitaDataService"
    }
}
