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
import com.aktawind.monnoel.core.ui.emoji
import com.aktawind.monnoel.core.ui.label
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
        // La couverture : le titre, la grande photo, la petite phrase ; le livre commence page 2.
        writer.cover(context.getString(R.string.book_title, year), book.coverPhotoPath, book.edition.coverText)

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
        // Des petites tuiles centrées : le chiffre en grand, puis l'année d'avant en petit.
        val tiles = lines.map { (now, before, label) ->
            Triple(now.toString(), context.getString(label), before?.let { "${p?.year} : $it" })
        } + listOfNotNull(
            if (s.spentCents > 0) {
                Triple(
                    formatEuro(s.spentCents),
                    context.getString(R.string.book_stat_spent),
                    p?.let { "${it.year} : ${formatEuro(it.spentCents)}" },
                )
            } else {
                null
            },
        )
        writer.statTiles(tiles)

        // Notre journal : toujours présent, juste après le bilan, comme dans l'application.
        writer.section(context.getString(R.string.book_journal))
        if (book.journal.isEmpty()) writer.text(context.getString(R.string.book_journal_empty), color = HAZEL)
        book.journal.forEach { entry ->
            val header = listOfNotNull(if (entry.starred) "★" else null, entry.date?.format(longDateFormat)).joinToString("  ")
            if (header.isNotBlank()) writer.text(header, size = 10f, color = HAZEL, bold = true)
            if (entry.text.isNotBlank()) writer.text(entry.text)
            // Les photos du moment, en carrés (jusqu'à 4 par rangée).
            writer.photoGrid(entry.photoPaths.map { it to "" }, size = 240f, captions = false)
            writer.gap(8f)
        }
        if (book.traditions.isNotEmpty()) {
            writer.section(context.getString(R.string.book_traditions))
            writer.photoGrid(book.traditions.map { (it.year.memoryPhotoPath ?: it.tradition.photoPath) to it.tradition.name }, size = 96f)
            book.traditions.filter { it.year.memoryNote.isNotBlank() }.forEach { t ->
                writer.text("✦ ${t.tradition.name} : « ${t.year.memoryNote} »", size = 10f, color = HAZEL)
            }
        }
        if (book.inspirations.isNotEmpty()) {
            writer.section(context.getString(R.string.book_inspirations))
            // Groupées par type : « Films & dessins animés », puis leurs titres.
            book.inspirations.groupBy { it.kind }.toSortedMap().forEach { (kind, list) ->
                writer.emojiText(kind.emoji, context.getString(kind.label), size = 11f, color = FIR, bold = true)
                writer.text(list.joinToString(" · ") { it.title })
                writer.gap(4f)
            }
        }
        if (book.crafts.isNotEmpty()) {
            writer.section(context.getString(R.string.book_crafts))
            writer.photoGrid(book.crafts.map { (it.year.resultPhotoPath ?: it.craft.photoPath) to it.craft.title }, size = 96f)
        }
        if (book.calendars.isNotEmpty()) {
            writer.section(context.getString(R.string.book_calendars))
            // Juste le titre et pour qui.
            writer.twoColumns(
                book.calendars.map { c ->
                    val forWhom = c.forNames.takeIf { it.isNotEmpty() }
                        ?.let { context.getString(R.string.book_calendar_for, it.joinToString(", ")) }
                    c.calendar.coverPhotoPath to listOfNotNull(c.calendar.name, forWhom).joinToString(" · ")
                },
            )
        }
        if (book.productions.isNotEmpty()) {
            writer.section(context.getString(R.string.book_productions))
            // Comme les traditions : une jolie image, le titre en dessous.
            writer.photoGrid(
                book.productions.map { p ->
                    (p.photoPath ?: p.recipePhotoPath) to (if (p.quantity > 1) "${p.recipeName} × ${p.quantity}" else p.recipeName)
                },
                size = 96f,
            )
        }
        if (book.meals.isNotEmpty()) {
            writer.section(context.getString(R.string.book_meals))
            book.meals.forEach { m ->
                writer.emojiText(
                    m.meal.type.emoji,
                    listOfNotNull(m.meal.name, m.meal.date?.format(longDateFormat)).joinToString(" · "),
                    bold = true,
                )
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
        if (book.gifts.isNotEmpty()) {
            writer.section(context.getString(R.string.book_gifts))
            book.gifts.forEach { (name, gifts) ->
                // Le prénom, puis les cadeaux en grandes photos carrées (le titre seulement s'il n'y a pas de photo).
                writer.name(name.ifBlank { context.getString(R.string.book_someone) })
                writer.photoGrid(gifts.map { it.photoPath to it.title }, size = 96f, captions = false)
                writer.gap(6f)
            }
        }
        if (book.received.isNotEmpty()) {
            writer.section(context.getString(R.string.book_received))
            book.received.forEach { (name, gifts) ->
                writer.name(name)
                writer.photoGrid(gifts.map { it.photoPath to context.getString(R.string.book_received_from, it.from) }, size = 96f)
                writer.gap(6f)
            }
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
            // Quelques étoiles dorées ici et là, pour la magie.
            val alpha = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
            STARS.forEach { (x, yy, r) ->
                alpha.alpha = if (r > 5f) 150 else 90
                star(x, yy, r, alpha)
            }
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
            val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
            canvas.drawRect(WIDTH / 2f - 60f, y + 6f, WIDTH / 2f - 14f, y + 7f, gold)
            star(WIDTH / 2f, y + 6.5f, 6f, gold)
            canvas.drawRect(WIDTH / 2f + 14f, y + 6f, WIDTH / 2f + 60f, y + 7f, gold)
            y += 18f
        }

        fun section(text: String) {
            // Jamais un titre seul en bas de page : on garde de la place pour une rangée de photos.
            ensure(170f)
            y += 14f
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = FIR
                textSize = 16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
            star(MARGIN + 6f, y + 10f, 6f, gold)
            draw(text, paint, left = MARGIN + 18f)
            canvas.drawRect(MARGIN, y + 3f, WIDTH - MARGIN, y + 3.8f, gold.apply { alpha = 140 })
            y += 12f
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
        fun photoLine(path: String?, text: String, size: Float = 40f, left: Float = MARGIN, width: Float = WIDTH - 2 * MARGIN) {
            val bitmap = path?.let { load(it, size.toInt() * 2) }
            if (bitmap == null) {
                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = INK
                    textSize = 11f
                }
                val layout = StaticLayout.Builder.obtain("✦ $text", 0, text.length + 2, paint, width.toInt()).build()
                ensure(layout.height.toFloat())
                canvas.save()
                canvas.translate(left, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 4f
                return
            }
            ensure(size + 6f)
            drawBitmap(bitmap, RectF(left, y, left + size, y + size))
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = 11f
            }
            val start = y
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, (width - size - 10f).toInt()).build()
            canvas.save()
            canvas.translate(left + size + 10f, start + (size - layout.height).coerceAtLeast(0f) / 2)
            layout.draw(canvas)
            canvas.restore()
            y = start + maxOf(size, layout.height.toFloat()) + 6f
        }

        /**
         * Une petite icône (emoji) puis un texte. L'emoji est dessiné en image : certains lecteurs
         * PDF n'affichent pas les emojis écrits comme du texte.
         */
        fun emojiText(emoji: String, text: String, size: Float = 11f, color: Int = INK, bold: Boolean = false) {
            val icon = size * 1.5f
            ensure(icon + 4f)
            val scale = 4
            val bitmap = Bitmap.createBitmap((icon * scale).toInt(), (icon * scale).toInt(), Bitmap.Config.ARGB_8888)
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = icon * scale * 0.8f
                textAlign = Paint.Align.CENTER
            }
            val baseline = bitmap.height / 2f - (paint.descent() + paint.ascent()) / 2
            Canvas(bitmap).drawText(emoji, bitmap.width / 2f, baseline, paint)
            canvas.drawBitmap(bitmap, null, RectF(MARGIN, y, MARGIN + icon, y + icon), Paint(Paint.FILTER_BITMAP_FLAG))
            bitmap.recycle()
            val start = y
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            val left = MARGIN + icon + 8f
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, (WIDTH - MARGIN - left).toInt()).build()
            canvas.save()
            canvas.translate(left, start + (icon - layout.height).coerceAtLeast(0f) / 2)
            layout.draw(canvas)
            canvas.restore()
            y = start + maxOf(icon, layout.height.toFloat()) + 3f
        }

        /** Page de couverture, puis une nouvelle page pour la suite. */
        fun cover(title: String, photoPath: String?, text: String) {
            y = 110f
            title(title)
            y += 24f
            val bitmap = photoPath?.let { load(it, 1100) }
            val box = RectF(MARGIN, y, WIDTH - MARGIN, y + 420f)
            if (bitmap != null) {
                canvas.save()
                canvas.clipPath(android.graphics.Path().apply { addRoundRect(box, 16f, 16f, android.graphics.Path.Direction.CW) })
                drawBitmap(bitmap, box)
                canvas.restore()
            } else {
                canvas.drawRoundRect(box, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FIR })
                val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
                star(box.centerX(), box.centerY(), 46f, gold)
                star(box.left + 60f, box.top + 60f, 14f, gold)
                star(box.right - 70f, box.top + 90f, 9f, gold)
                star(box.right - 50f, box.bottom - 50f, 16f, gold)
            }
            y = box.bottom + 30f
            if (text.isNotBlank()) {
                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = INK
                    textSize = 18f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                }
                draw("« $text »", paint, Layout.Alignment.ALIGN_CENTER)
            }
            val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
            listOf(-40f, 0f, 40f).forEach { dx -> star(WIDTH / 2f + dx, y + 30f, if (dx == 0f) 9f else 6f, gold) }
            newPage()
        }

        /** Petite étoile dorée à cinq branches. */
        fun star(cx: Float, cy: Float, radius: Float, paint: Paint) {
            val path = android.graphics.Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) radius else radius * 0.45f
                val angle = -Math.PI / 2 + i * Math.PI / 5
                val x = cx + (r * Math.cos(angle)).toFloat()
                val yy = cy + (r * Math.sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, yy) else path.lineTo(x, yy)
            }
            path.close()
            canvas.drawPath(path, paint)
        }

        /** Le prénom d'une personne, en vert, précédé d'une petite étoile. */
        fun name(text: String) {
            ensure(130f)
            y += 4f
            text("✦ $text", size = 13f, color = FIR, bold = true)
            y += 2f
        }

        /** Tuiles du bilan, centrées : la valeur en grand, le libellé, l'année d'avant. */
        fun statTiles(tiles: List<Triple<String, String, String?>>) {
            if (tiles.isEmpty()) return
            val tileW = 150f
            val tileH = 62f
            val gap = 12f
            val perRow = 3
            tiles.chunked(perRow).forEach { row ->
                ensure(tileH + gap)
                val rowW = row.size * tileW + (row.size - 1) * gap
                var x = (WIDTH - rowW) / 2
                row.forEach { (value, label, before) ->
                    val box = RectF(x, y, x + tileW, y + tileH)
                    canvas.drawRoundRect(box, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0xE8, 0xEF, 0xE6) })
                    centered(value, box.centerX(), y + 22f, 18f, FIR, bold = true)
                    centered(label, box.centerX(), y + 38f, 9.5f, INK)
                    if (before != null) centered(before, box.centerX(), y + 52f, 8.5f, HAZEL)
                    x += tileW + gap
                }
                y += tileH + gap
            }
        }

        private fun centered(text: String, cx: Float, baseline: Float, size: Float, color: Int, bold: Boolean = false) {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            canvas.drawText(text, cx, baseline, paint)
        }

        /**
         * Grille de photos carrées. Sans photo, une tuile crème avec une étoile et le titre ;
         * [captions] ajoute le titre sous chaque photo.
         */
        fun photoGrid(items: List<Pair<String?, String>>, size: Float, captions: Boolean = true) {
            if (items.isEmpty()) return
            val gap = 10f
            val perRow = ((WIDTH - 2 * MARGIN + gap) / (size + gap)).toInt().coerceAtLeast(1)
            val captionH = if (captions) 16f else 0f
            items.chunked(perRow).forEach { row ->
                ensure(size + captionH + gap)
                var x = MARGIN
                row.forEach { (path, title) ->
                    val target = RectF(x, y, x + size, y + size)
                    val bitmap = path?.let { load(it, size.toInt() * 2) }
                    if (bitmap != null) {
                        canvas.save()
                        canvas.clipPath(android.graphics.Path().apply { addRoundRect(target, 8f, 8f, android.graphics.Path.Direction.CW) })
                        drawBitmap(bitmap, target)
                        canvas.restore()
                    } else {
                        canvas.drawRoundRect(target, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0xF1, 0xE8, 0xD4) })
                        star(target.centerX(), y + size * 0.32f, size * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD })
                        if (!captions) {
                            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = INK
                                textSize = 9.5f
                            }
                            val layout = StaticLayout.Builder.obtain(title, 0, title.length, paint, (size - 12f).toInt())
                                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                                .setMaxLines(3)
                                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                                .build()
                            canvas.save()
                            canvas.translate(x + 6f, y + size * 0.5f)
                            layout.draw(canvas)
                            canvas.restore()
                        }
                    }
                    if (captions) {
                        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = HAZEL
                            textSize = 9f
                        }
                        val shown = android.text.TextUtils.ellipsize(title, paint, size, android.text.TextUtils.TruncateAt.END).toString()
                        paint.textAlign = Paint.Align.CENTER
                        canvas.drawText(shown, target.centerX(), y + size + 11f, paint)
                    }
                    x += size + gap
                }
                y += size + captionH + gap
            }
        }

        /** Des lignes (petite photo facultative + texte) réparties sur deux colonnes. */
        fun twoColumns(items: List<Pair<String?, String>>) {
            val colW = (WIDTH - 2 * MARGIN - 20f) / 2
            items.chunked(2).forEach { pair ->
                // La rangée entière sur la même page.
                ensure(48f)
                val start = y
                var bottom = start
                pair.forEachIndexed { i, (path, text) ->
                    y = start
                    photoLine(path, text, left = MARGIN + i * (colW + 20f), width = colW)
                    bottom = maxOf(bottom, y)
                }
                y = bottom
            }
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

            /** Étoiles décoratives dans les marges (x, y, rayon). */
            val STARS = listOf(
                Triple(22f, 24f, 6f),
                Triple(40f, 14f, 3f),
                Triple(572f, 26f, 5f),
                Triple(556f, 12f, 3f),
                Triple(18f, 818f, 4f),
                Triple(577f, 820f, 6f),
                Triple(560f, 834f, 3f),
                Triple(574f, 420f, 3f),
                Triple(20f, 380f, 3f),
            )
        }
    }
}
