import groovy.json.JsonGenerator
import groovy.json.JsonSlurper
import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Splits the repo's data/gita_data.json for the Android app's assets (docs/android-1.2-spec.md 5), so the app
 * doesn't read 36 MB at launch. A phone that gives apps a 48 MB heap ran out of memory doing that.
 *
 * Writes:
 * - gita_core.json: metadata, chapters and verses, without each verse's commentaries (about 5 MB).
 * - commentary/1.json to commentary/18.json: each verse id's commentaries, one file per chapter.
 * - chant_data.json and word_times.json, copied unchanged.
 *
 * It checks its own output and fails the build if anything is off. The iOS app keeps its own copies.
 */
abstract class SplitGitaData : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val gitaData: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val chantData: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val wordTimes: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun split() {
        val out = outputDir.get().asFile
        out.deleteRecursively()
        File(out, "commentary").mkdirs()

        // Groovy escapes Devanagari as \uXXXX by default, which nearly doubles the files.
        val writer = JsonGenerator.Options().disableUnicodeEscaping().build()

        @Suppress("UNCHECKED_CAST")
        val data = JsonSlurper().parse(gitaData.get().asFile, "UTF-8") as Map<String, Any?>
        val chapters = data["chapters"] as List<*>
        @Suppress("UNCHECKED_CAST")
        val verses = data["verses"] as List<Map<String, Any?>>

        val commentariesIn = verses.sumOf { (it["commentaries"] as List<*>).size }
        val core = mapOf(
            "metadata" to data["metadata"],
            "chapters" to chapters,
            "verses" to verses.map { it - "commentaries" },
        )
        File(out, "gita_core.json").writeText(writer.toJson(core), Charsets.UTF_8)

        // Count what is written, not what came in, so a lost or doubled verse fails the build.
        var commentariesOut = 0
        var versesOut = 0
        verses.groupBy { (it["chapter"] as Number).toInt() }.forEach { (chapter, chapterVerses) ->
            val byVerse = LinkedHashMap<String, Any?>()
            chapterVerses.forEach { byVerse[it["id"] as String] = it["commentaries"] }
            versesOut += byVerse.size
            commentariesOut += byVerse.values.sumOf { (it as List<*>).size }
            File(out, "commentary/$chapter.json").writeText(writer.toJson(byVerse), Charsets.UTF_8)
        }

        chantData.get().asFile.copyTo(File(out, "chant_data.json"), overwrite = true)
        wordTimes.get().asFile.copyTo(File(out, "word_times.json"), overwrite = true)

        check(chapters.size == 18, "expected 18 chapters, found ${chapters.size}")
        // Each verse files under a chapter 1 to 18, and each chapter has the verses its entry counts.
        val versesPerChapter = verses.groupingBy { (it["chapter"] as Number).toInt() }.eachCount()
        check(versesPerChapter.keys == (1..18).toSet(), "verses file under chapters ${versesPerChapter.keys.sorted()}")
        chapters.forEach { c ->
            val entry = c as Map<*, *>
            val number = (entry["chapter_number"] as Number).toInt()
            val counted = (entry["verses_count"] as Number).toInt()
            check(versesPerChapter[number] == counted, "chapter $number counts $counted verses, has ${versesPerChapter[number]}")
        }
        check(verses.size == 701, "expected 701 verses, found ${verses.size}")
        val ids = verses.map { it["id"] as String }
        check(ids.toSet().size == ids.size, "verse ids repeat: ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}")
        check(versesOut == verses.size, "verses in ${verses.size}, written to the commentary files $versesOut")
        check(commentariesOut == commentariesIn, "commentaries in $commentariesIn, out $commentariesOut")
        val written = listOf(File(out, "gita_core.json")) + File(out, "commentary").listFiles().orEmpty().sorted()
        check(written.size == 19, "expected a core file and 18 commentary files, found ${written.size}")
        written.forEach { file ->
            check(!file.readText(Charsets.UTF_8).contains("\\u09"), "${file.name} has escaped Devanagari")
        }

        val coreMb = File(out, "gita_core.json").length() / 1e6
        val commentaryMb = written.drop(1).sumOf { it.length() } / 1e6
        logger.lifecycle(
            "splitGitaData: core %.2f MB, commentaries %.2f MB in 18 files, %d verses, %d commentaries"
                .format(coreMb, commentaryMb, verses.size, commentariesOut)
        )
    }

    private fun check(ok: Boolean, problem: String) {
        if (!ok) throw GradleException("splitGitaData: $problem")
    }
}
