package com.aktawind.monnoel.feature.years.book

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.aktawind.monnoel.core.common.MediaPaths
import com.aktawind.monnoel.core.domain.gifts.formatEuro
import com.aktawind.monnoel.core.domain.journal.YearBook
import com.aktawind.monnoel.core.ui.longDateFormat
import com.aktawind.monnoel.feature.years.R
import java.io.OutputStream

/**
 * Le livre d'un Noël en PDF (format A4) : le bilan, le journal, les cadeaux offerts par
 * personne, les calendriers, les repas, les traditions, les bricolages et les inspirations,
 * avec leurs photos. Fait sur la tablette, sans Internet.
 */
object YearBookPdf {
    /** Où l'on dessine les pages : un document PDF, ou des images (aperçu, tests). */
    interface PageSink {
        fun startPage(number: Int, width: Int, height: Int): Canvas

        fun finishPage()
    }

    /** Écrit le livre en PDF dans [out]. */
    fun write(context: Context, book: YearBook, out: OutputStream) {
        val doc = PdfDocument()
        var page: PdfDocument.Page? = null
        render(
            context,
            book,
            object : PageSink {
                override fun startPage(number: Int, width: Int, height: Int): Canvas {
                    val p = doc.startPage(PdfDocument.PageInfo.Builder(width, height, number).create())
                    page = p
                    return p.canvas
                }

                override fun finishPage() {
                    page?.let(doc::finishPage)
                }
            },
        )
        doc.writeTo(out)
        doc.close()
    }

    /** Dessine les pages du livre dans [sink]. */
    fun render(context: Context, book: YearBook, sink: PageSink) {
        val writer = PdfWriter(context, sink)
        val year = book.edition.year
        writer.title(context.getString(R.string.book_title, year))
        writer.gap(6f)

        // Le bilan.
        writer.section(context.getString(R.string.book_summary_title, year))
        val s = book.summary
        val p = book.previous
        val lines = listOf(
            Triple(s.gifts, p?.gifts, R.string.book_stat_gifts),
            Triple(s.calendars, p?.calendars, R.string.book_stat_calendars),
            Triple(s.meals, p?.meals, R.string.book_stat_meals),
            Triple(s.traditions, p?.traditions, R.string.book_stat_traditions),
            Triple(s.crafts, p?.crafts, R.string.book_stat_crafts),
            Triple(s.moments, p?.moments, R.string.book_stat_moments),
        ).filter { it.first > 0 || (it.second ?: 0) > 0 }
        lines.forEach { (now, before, label) ->
            val previous = before?.let { "  (${p?.year} : $it)" }.orEmpty()
            writer.text("• $now ${context.getString(label)}$previous")
        }
        if (s.spentCents > 0) {
            val previous = p?.let { "  (${it.year} : ${formatEuro(it.spentCents)})" }.orEmpty()
            writer.text("• ${formatEuro(s.spentCents)} ${context.getString(R.string.book_stat_spent)}$previous")
        }

        if (book.journal.isNotEmpty()) {
            writer.section(context.getString(R.string.book_journal))
            book.journal.forEach { entry ->
                val header = listOfNotNull(if (entry.starred) "★" else null, entry.date?.format(longDateFormat)).joinToString("  ")
                if (header.isNotBlank()) writer.text(header, size = 10f, color = HAZEL, bold = true)
                if (entry.text.isNotBlank()) writer.text(entry.text)
                writer.photos(entry.photoPaths.take(3), 150f)
                writer.gap(8f)
            }
        }
        if (book.gifts.isNotEmpty()) {
            writer.section(context.getString(R.string.book_gifts))
            book.gifts.forEach { (name, gifts) ->
                writer.text(name.ifBlank { context.getString(R.string.book_someone) }, bold = true)
                gifts.forEach { g -> writer.photoLine(g.photoPath, g.title) }
                writer.gap(4f)
            }
        }
        if (book.calendars.isNotEmpty()) {
            writer.section(context.getString(R.string.book_calendars))
            book.calendars.forEach { c ->
                val detail = if (c.calendar.isReadyMade) {
                    context.getString(R.string.book_calendar_ready_made)
                } else {
                    context.getString(R.string.book_calendar_boxes, c.calendar.boxCount)
                }
                writer.photoLine(c.calendar.coverPhotoPath, "${c.calendar.name} · $detail")
            }
        }
        if (book.meals.isNotEmpty()) {
            writer.section(context.getString(R.string.book_meals))
            book.meals.forEach { m ->
                writer.text(listOfNotNull(m.meal.name, m.meal.date?.format(longDateFormat)).joinToString(" · "), bold = true)
                if (m.dishes.isNotEmpty()) writer.text(m.dishes.joinToString(" · ") { it.name }, color = HAZEL)
                if (m.meal.guests.isNotEmpty()) {
                    writer.text(
                        context.getString(R.string.book_meal_guests, m.meal.guests.joinToString(", ")),
                        color = HAZEL,
                    )
                }
                writer.gap(4f)
            }
        }
        if (book.productions.isNotEmpty()) {
            writer.section(context.getString(R.string.book_productions))
            book.productions.forEach { p ->
                val title = if (p.quantity > 1) "${p.recipeName} × ${p.quantity}" else p.recipeName
                writer.photoLine(
                    p.photoPath ?: p.recipePhotoPath,
                    title + p.destination.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                )
            }
        }
        if (book.traditions.isNotEmpty()) {
            writer.section(context.getString(R.string.book_traditions))
            book.traditions.forEach { t ->
                val note = t.year.memoryNote.takeIf { it.isNotBlank() }?.let { " — « $it »" }.orEmpty()
                writer.photoLine(t.year.memoryPhotoPath ?: t.tradition.photoPath, t.tradition.name + note, size = 70f)
            }
        }
        if (book.crafts.isNotEmpty()) {
            writer.section(context.getString(R.string.book_crafts))
            book.crafts.forEach { c -> writer.photoLine(c.year.resultPhotoPath ?: c.craft.photoPath, c.craft.title, size = 70f) }
        }
        if (book.inspirations.isNotEmpty()) {
            writer.section(context.getString(R.string.book_inspirations))
            writer.text(book.inspirations.joinToString(" · ") { it.title })
        }
        writer.finish()
    }

    private val FIR = Color.rgb(0x1F, 0x4D, 0x3A)
    private val GOLD = Color.rgb(0xC9, 0xA7, 0x5C)
    private val INK = Color.rgb(0x2B, 0x22, 0x1C)
    private val HAZEL = Color.rgb(0x7B, 0x5B, 0x43)

    /** Mise en page très simple : on écrit de haut en bas, une nouvelle page quand la place manque. */
    private class PdfWriter(private val context: Context, private val sink: PageSink) {
        private var pageNumber = 0
        private lateinit var canvas: Canvas
        private var y = 0f

        init {
            newPage()
        }

        private fun newPage() {
            if (pageNumber > 0) sink.finishPage()
            pageNumber++
            canvas = sink.startPage(pageNumber, WIDTH, HEIGHT)
            canvas.drawColor(Color.rgb(0xFB, 0xF6, 0xEC))
            y = MARGIN
        }

        private fun ensure(height: Float) {
            if (y + height > HEIGHT - MARGIN) newPage()
        }

        fun gap(h: Float) {
            y += h
        }

        fun title(text: String) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FIR
                textSize = 28f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            draw(text, paint, Layout.Alignment.ALIGN_CENTER)
            val line = Paint().apply { color = GOLD }
            canvas.drawRect(WIDTH / 2f - 60f, y + 4f, WIDTH / 2f + 60f, y + 6f, line)
            y += 14f
        }

        fun section(text: String) {
            ensure(60f)
            y += 14f
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FIR
                textSize = 16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            draw(text, paint)
            canvas.drawRect(MARGIN, y + 2f, WIDTH - MARGIN, y + 3f, Paint().apply { color = GOLD })
            y += 10f
        }

        fun text(text: String, size: Float = 11f, color: Int = INK, bold: Boolean = false) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            draw(text, paint)
            y += 3f
        }

        private fun draw(
            text: String,
            paint: TextPaint,
            alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            left: Float = MARGIN,
        ) {
            val width = (WIDTH - MARGIN - left).toInt()
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width).setAlignment(alignment).build()
            ensure(layout.height.toFloat())
            canvas.save()
            canvas.translate(left, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height
        }

        /** Une petite photo (ou rien) suivie d'un texte. */
        fun photoLine(path: String?, text: String, size: Float = 40f) {
            val bitmap = path?.let { load(it, size.toInt() * 2) }
            if (bitmap == null) {
                text("• $text")
                return
            }
            ensure(size + 6f)
            drawBitmap(bitmap, RectF(MARGIN, y, MARGIN + size, y + size))
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 11f
            }
            val start = y
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, (WIDTH - 2 * MARGIN - size - 10f).toInt()).build()
            canvas.save()
            canvas.translate(MARGIN + size + 10f, start + (size - layout.height).coerceAtLeast(0f) / 2)
            layout.draw(canvas)
            canvas.restore()
            y = start + maxOf(size, layout.height.toFloat()) + 6f
        }

        /** Une rangée de photos de même hauteur. */
        fun photos(paths: List<String>, height: Float) {
            val bitmaps = paths.mapNotNull { load(it, height.toInt() * 2) }
            if (bitmaps.isEmpty()) return
            ensure(height + 6f)
            var x = MARGIN
            bitmaps.forEach { b ->
                val w = (height * b.width / b.height).coerceAtMost((WIDTH - 2 * MARGIN - 8f * (bitmaps.size - 1)) / bitmaps.size)
                drawBitmap(b, RectF(x, y, x + w, y + height))
                x += w + 8f
            }
            y += height + 6f
        }

        private fun drawBitmap(bitmap: Bitmap, target: RectF) {
            // Recadrage centré pour remplir la zone sans déformer la photo.
            val ratio = target.width() / target.height()
            val srcW: Int
            val srcH: Int
            if (bitmap.width.toFloat() / bitmap.height > ratio) {
                srcH = bitmap.height
                srcW = (bitmap.height * ratio).toInt()
            } else {
                srcW = bitmap.width
                srcH = (bitmap.width / ratio).toInt()
            }
            val left = (bitmap.width - srcW) / 2
            val top = (bitmap.height - srcH) / 2
            canvas.drawBitmap(bitmap, Rect(left, top, left + srcW, top + srcH), target, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        private fun load(path: String, maxSize: Int): Bitmap? = runCatching {
            val file = MediaPaths.resolve(context.filesDir, path)
            if (!file.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxSize && bounds.outHeight / (sample * 2) >= maxSize) sample *= 2
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()

        fun finish() {
            sink.finishPage()
        }

        companion object {
            const val WIDTH = 595
            const val HEIGHT = 842
            const val MARGIN = 40f
        }
    }
}
