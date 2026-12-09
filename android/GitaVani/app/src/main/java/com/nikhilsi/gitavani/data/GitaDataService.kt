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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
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
    private var wordStartsByVerse: Map<String, List<List<Double>?>> = emptyMap()

    private lateinit var appContext: Context

    /**
     * Cached chapters, sized in bytes against the app's own heap limit: a sixth of it, at most 16 MB. On a phone
     * that gives apps 48 MB that is 8 MB, which holds the three largest chapters by this estimate (18, 2 and 3).
     */
    private val commentaryCache = object : LruCache<Int, Map<String, List<Commentary>>>(
        (Runtime.getRuntime().maxMemory() / 6).coerceAtMost(16L * 1024 * 1024).toInt()
    ) {
        override fun sizeOf(key: Int, value: Map<String, List<Commentary>>): Int =
            value.values.sumOf { list -> list.sumOf { 2 * (it.text.length + it.author.length) + 64 } }
    }

    /** One chapter file parses at a time; a page that asks while it loads waits, then reads the cache. */
    private val commentaryLoad = Mutex()

    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun loadData(context: Context) {
        appContext = context.applicationContext
        withContext(Dispatchers.IO) {
            val started = SystemClock.elapsedRealtime()
            try {
                // Read as a stream: one 36 MB string ran a 48 MB heap out of memory.
                val data = context.assets.open("gita_core.json").use { json.decodeFromStream<GitaData>(it) }
                val words = loadWords(context)
                val wordStarts = loadWordStarts(context)

                // Set everything only once it has all loaded, so a failure leaves nothing half done.
                chapters = data.chapters
                verses = data.verses
                verseById = data.verses.associateBy { it.id }
                versesByChapter = data.verses.groupBy { it.chapter }
                chapterByNumber = data.chapters.associateBy { it.chapterNumber }
                wordsByVerse = words
                wordStartsByVerse = wordStarts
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

    /** Word by word meanings are optional: the reader works without them, even if they run out of memory. */
    @OptIn(ExperimentalSerializationApi::class)
    private fun loadWords(context: Context): Map<String, VerseWords> = try {
        context.assets.open("chant_data.json").use { json.decodeFromStream<ChantData>(it).verses }
    } catch (e: Exception) {
        Log.w(TAG, "Word by word data not loaded: ${e.message}")
        emptyMap()
    } catch (e: OutOfMemoryError) {
        Log.w(TAG, "Word by word data not loaded: out of memory")
        emptyMap()
    }

    /** word_times.json (scripts/build_word_timings.py): each verse's word starts, per line. Optional, like the words. */
    @Serializable private class WordTimes(val verses: Map<String, List<List<Double>?>>)

    @OptIn(ExperimentalSerializationApi::class)
    private fun loadWordStarts(context: Context): Map<String, List<List<Double>?>> = try {
        context.assets.open("word_times.json").use { json.decodeFromStream<WordTimes>(it).verses }
    } catch (e: Exception) {
        Log.w(TAG, "Word times not loaded: ${e.message}")
        emptyMap()
    } catch (e: OutOfMemoryError) {
        Log.w(TAG, "Word times not loaded: out of memory")
        emptyMap()
    }

    /** A verse's timing for word follow (PT 2.1.4): line spans from chant_data, word starts from word_times. */
    class VerseTiming(val lineStarts: List<Double>, val lineEnds: List<Double>, val words: List<List<Double>?>)

    /** Null when either file lacks the verse or their line counts differ, as on iOS. */
    fun timing(verseId: String): VerseTiming? {
        val lines = wordsByVerse[verseId]?.lines ?: return null
        val words = wordStartsByVerse[verseId] ?: return null
        if (words.size != lines.size) return null
        return VerseTiming(
            lineStarts = lines.map { it.audio?.firstOrNull() ?: Double.POSITIVE_INFINITY },
            lineEnds = lines.map { it.audio?.lastOrNull() ?: Double.NEGATIVE_INFINITY },
            words = words,
        )
    }

    fun versesForChapter(chapterNumber: Int): List<Verse> =
        versesByChapter[chapterNumber] ?: emptyList()

    fun verse(id: String): Verse? = verseById[id]

    fun chapter(number: Int): Chapter? = chapterByNumber[number]

    fun words(verseId: String): VerseWords? = wordsByVerse[verseId]

    /** The verse's commentaries if its chapter is already in memory, so the page can show them at once. */
    fun cachedCommentaries(verse: Verse): CommentaryState? =
        commentaryCache.get(verse.chapter)?.let { CommentaryState.Ready(it[verse.id].orEmpty()) }

    /** The verse's commentaries, loading its chapter's file off the main thread the first time. */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun commentaries(verse: Verse): CommentaryState {
        cachedCommentaries(verse)?.let { return it }
        return commentaryLoad.withLock {
            cachedCommentaries(verse) ?: withContext(Dispatchers.IO) {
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
    }

    /** Called when the system asks the app to give memory back. */
    fun releaseCommentaries() = commentaryCache.evictAll()

    private companion object {
        const val TAG = "GitaDataService"
    }
}
