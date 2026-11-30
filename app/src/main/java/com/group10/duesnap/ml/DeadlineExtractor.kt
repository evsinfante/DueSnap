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

/** ML Kit Text Recognition (OCR) and Entity Extraction (dates). */
class DeadlineExtractor(context: Context) : Closeable {

    private val appContext = context.applicationContext

    private val entityExtractor = EntityExtraction.getClient(
        EntityExtractorOptions.Builder(EntityExtractorOptions.ENGLISH).build()
    )

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /** Downloads the date model once (needs internet). */
    suspend fun prepareModel() {
        entityExtractor.downloadModelIfNeeded().await()
    }

    suspend fun recognizeText(imageUri: Uri): String {
        val image = withContext(Dispatchers.IO) { InputImage.fromFilePath(appContext, imageUri) }
        return textRecognizer.process(image).await().text
    }

    suspend fun findDeadlines(text: String): List<DeadlineCandidate> {
        if (text.isBlank()) return emptyList()
        prepareModel()

        val params = EntityExtractionParams.Builder(text)
            .setEntityTypesFilter(setOf(Entity.TYPE_DATE_TIME))
            // So dates without a year get the right year
            .setReferenceTime(System.currentTimeMillis())
            .setReferenceTimeZone(TimeZone.getDefault())
            .build()

        val annotations = entityExtractor.annotate(params).await()

        val matches = annotations.mapNotNull { annotation ->
            val dateTime = annotation.entities
                .firstOrNull { it.type == Entity.TYPE_DATE_TIME }
                ?.asDateTimeEntity()
                ?: return@mapNotNull null

            // Skip vague dates like "October"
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
