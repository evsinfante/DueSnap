package com.group10.duesnap.ml

import android.content.Context
import android.net.Uri
import com.google.mlkit.nl.entityextraction.DateTimeEntity
import com.google.mlkit.nl.entityextraction.Entity
import com.google.mlkit.nl.entityextraction.EntityExtraction
import com.google.mlkit.nl.entityextraction.EntityExtractionParams
import com.google.mlkit.nl.entityextraction.EntityExtractorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.group10.duesnap.data.DeadlineCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.util.TimeZone

/**
 * Wraps the two Google ML Kit APIs the app uses:
 *  1. Text Recognition (OCR)  -> reads text from a photo
 *  2. Entity Extraction       -> finds dates inside that text
 *
 * ML Kit returns Tasks; `.await()` (kotlinx-coroutines-play-services)
 * turns them into suspend calls so we can use coroutines everywhere.
 */
class DeadlineExtractor(context: Context) : Closeable {

    private val appContext = context.applicationContext

    private val entityExtractor = EntityExtraction.getClient(
        EntityExtractorOptions.Builder(EntityExtractorOptions.ENGLISH).build()
    )

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /** Downloads the entity-extraction model the first time (needs internet once). */
    suspend fun prepareModel() {
        entityExtractor.downloadModelIfNeeded().await()
    }

    /** OCR: image -> plain text. */
    suspend fun recognizeText(imageUri: Uri): String {
        val image = withContext(Dispatchers.IO) { InputImage.fromFilePath(appContext, imageUri) }
        return textRecognizer.process(image).await().text
    }

    /** Text -> list of deadline candidates (one per date found). */
    suspend fun findDeadlines(text: String): List<DeadlineCandidate> {
        if (text.isBlank()) return emptyList()
        prepareModel()

        val params = EntityExtractionParams.Builder(text)
            .setEntityTypesFilter(setOf(Entity.TYPE_DATE_TIME))
            // Reference time lets "Oct 3" (no year) resolve to the right year
            .setReferenceTime(System.currentTimeMillis())
            .setReferenceTimeZone(TimeZone.getDefault())
            .build()

        val annotations = entityExtractor.annotate(params).await()

        val matches = annotations.mapNotNull { annotation ->
            val dateTime = annotation.entities
                .firstOrNull { it.type == Entity.TYPE_DATE_TIME }
                ?.asDateTimeEntity()
                ?: return@mapNotNull null

            // Skip vague dates like "2026" or "October" (year/month/week granularity)
            val granularity = dateTime.dateTimeGranularity
            if (granularity < DateTimeEntity.GRANULARITY_DAY) return@mapNotNull null

            DateMatch(
                start = annotation.start,
                end = annotation.end,
                text = annotation.annotatedText,
                timestampMillis = dateTime.timestampMillis,
                hasTime = granularity > DateTimeEntity.GRANULARITY_DAY
            )
        }

        return withContext(Dispatchers.Default) { DeadlineParser.parse(text, matches) }
    }

    override fun close() {
        entityExtractor.close()
        textRecognizer.close()
    }
}
