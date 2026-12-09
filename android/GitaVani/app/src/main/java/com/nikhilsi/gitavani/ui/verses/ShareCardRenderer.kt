package com.nikhilsi.gitavani.ui.verses

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.graphics.PathParser
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.model.Language
import com.nikhilsi.gitavani.model.Translation
import com.nikhilsi.gitavani.model.Verse
import com.nikhilsi.gitavani.theme.AppTheme
import java.io.File

/**
 * The share card (PT 2.6): iOS's 480-point card drawn at 3x, so 1,440 px wide, on the current theme. Font sizes are
 * fixed. Call it off the main thread.
 */
object ShareCardRenderer {
    private const val SCALE = 3f
    private const val WIDTH = (480 * SCALE).toInt()
    private const val PADDING = 32 * SCALE
    private const val SPACING = 20 * SCALE

    /**
     * Above this the text is shared instead (SR 19): some translators' texts run to 35,000 characters, which would
     * make a bitmap of about 200 MB.
     */
    const val MAX_HEIGHT = 8000

    /** Material's "book" icon, a 24-unit path, for the branding line (iOS uses book.fill). */
    private const val BOOK_PATH = "M18,2H6c-1.1,0 -2,0.9 -2,2v16c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V4c0,-1.1 -0.9,-2 -2,-2zM6,4h5v8l-2.5,-1.5L6,12V4z"

    /**
     * The share's translation: the default language, not the verse screen's local switch; the author by the
     * verse-screen rule (PT 2.12); the raw text.
     */
    fun translation(verse: Verse, defaultLanguage: String, preferredHindi: String, preferredEnglish: String): Translation? {
        val hindi = defaultLanguage == "hindi"
        val inLanguage = verse.translations.filter { it.language == if (hindi) Language.HINDI else Language.ENGLISH }
        val author = ReadingLogic.verseScreenAuthor(
            inLanguage.map { it.author }, if (hindi) "hindi" else "english", if (hindi) preferredHindi else preferredEnglish
        )
        return inLanguage.firstOrNull { it.author == author } ?: inLanguage.firstOrNull()
    }

    /** iOS's text format, shared only when the image can't be made. */
    fun text(verse: Verse, translation: Translation?, showTransliteration: Boolean): String = buildString {
        append("Bhagavad Gita, Chapter ${verse.chapter}, Verse ${verse.verse}\n\n")
        append(verse.slok).append("\n")
        if (showTransliteration) append("\n").append(verse.transliteration).append("\n")
        if (translation != null) append("\n\"${translation.text}\"\n${translation.author}\n")
        append("\nShared via GitaVani")
    }

    /** The card, or null when it would be taller than [MAX_HEIGHT] or memory runs out. */
    fun render(verse: Verse, translation: Translation?, showTransliteration: Boolean, theme: AppTheme): Bitmap? {
        val contentWidth = (WIDTH - 2 * PADDING).toInt()
        val serifMedium = if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.SERIF, 500, false) else Typeface.SERIF

        fun paint(size: Float, color: Int, typeface: Typeface? = null) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size * SCALE
            this.color = color
            typeface?.let { this.typeface = it }
        }
        fun block(text: String, paint: TextPaint, lineSpacing: Float = 0f): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(lineSpacing * SCALE, 1f)
                .setIncludePad(false)
                .build()

        val primary = theme.primaryTextColor.toArgb()
        val secondary = theme.secondaryTextColor.toArgb()
        val accent = theme.accentColor.toArgb()

        // Everything above the branding line, top to bottom: a text block, or a number for the rule's height.
        val items = buildList<Any> {
            add(block("Bhagavad Gita", paint(14f, secondary, serifMedium)))
            add(block("Chapter ${verse.chapter}, Verse ${verse.verse}", paint(12f, accent)))
            add(block(verse.slok, paint(18f, primary), 6f))
            if (showTransliteration) {
                add(block(verse.transliteration, paint(13f, secondary, Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)), 3f))
            }
            add(1 * SCALE)
            if (translation != null) {
                add(block(translation.text, paint(15f, primary), 4f))
                add(block(translation.author, paint(11f, secondary)))
            }
        }
        val brandPaint = paint(11f, accent, serifMedium)
        val brandFont = brandPaint.fontMetrics
        val brandHeight = brandFont.descent - brandFont.ascent
        val height = PADDING + items.sumOf { (if (it is StaticLayout) it.height.toFloat() else it as Float).toDouble() }.toFloat() +
            SPACING * items.size + 8 * SCALE + brandHeight + PADDING
        if (height > MAX_HEIGHT) return null

        return try {
            val bitmap = Bitmap.createBitmap(WIDTH, height.toInt(), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(theme.backgroundColor.toArgb())
            var y = PADDING
            for (item in items) {
                if (item is StaticLayout) {
                    canvas.save()
                    canvas.translate(PADDING, y)
                    item.draw(canvas)
                    canvas.restore()
                    y += item.height
                } else {
                    // The rule: 60 by 1 points, accent at 30%.
                    val ruleWidth = 60 * SCALE
                    canvas.drawRect(
                        (WIDTH - ruleWidth) / 2, y, (WIDTH + ruleWidth) / 2, y + item as Float,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.accentColor.copy(alpha = 0.3f).toArgb() }
                    )
                    y += item
                }
                y += SPACING
            }
            // Branding: the book icon and "GitaVani", centered together, 8 points lower.
            y += 8 * SCALE
            val iconSize = 10 * SCALE
            val gap = 4 * SCALE
            val word = "GitaVani"
            val left = (WIDTH - (iconSize + gap + brandPaint.measureText(word))) / 2
            val book = PathParser.createPathFromPathData(BOOK_PATH).apply {
                transform(Matrix().apply {
                    setScale(iconSize / 24f, iconSize / 24f)
                    postTranslate(left, y + (brandHeight - iconSize) / 2)
                })
            }
            canvas.drawPath(book, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            canvas.drawText(word, left + iconSize + gap, y - brandFont.ascent, brandPaint)
            bitmap
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    /**
     * Saves the card under a new name each time, so an app that caches by address never shows an older card (CR 19).
     * Cards older than an hour are deleted; newer ones stay, since an upload or a nearby share may still be reading
     * one. Null when it can't be written.
     */
    fun save(context: Context, bitmap: Bitmap, verseId: String): Uri? = try {
        val folder = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val hourAgo = System.currentTimeMillis() - 60 * 60 * 1000L
        folder.listFiles()?.filter { it.lastModified() < hourAgo }?.forEach { it.delete() }
        val file = File(folder, "gitavani_${verseId}_${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }
}
