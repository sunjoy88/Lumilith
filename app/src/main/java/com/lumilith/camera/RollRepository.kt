package com.lumilith.camera

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.lumilith.domain.GalleryItem
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Outcome of removing gallery items from disk and MediaStore.
 */
sealed interface GalleryDeleteResult {
    data object Deleted : GalleryDeleteResult
    data class NeedsPermission(
        val intentSender: IntentSender,
        val pendingUris: List<Uri>,
    ) : GalleryDeleteResult
    data class Failed(val message: String) : GalleryDeleteResult
}

/**
 * Manages the in-app gallery index for captured photos (published directly to MediaStore
 * `DCIM/Lumilith`) alongside optional paired DNG stills. Retains read-only fallback scanning
 * for legacy `DCIM/Halide` media so existing shots stay accessible after the rebrand.
 */
@Singleton
class RollRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val indexFile = File(context.filesDir, "gallery_index.json")

    private val _galleryItems = MutableStateFlow(loadGalleryItems())
    val galleryItems: StateFlow<List<GalleryItem>> = _galleryItems.asStateFlow()

    fun dngStillsDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DCIM) ?: context.filesDir
        return File(base, "Lumilith-RAW").apply { mkdirs() }
    }

    fun tempWorkDir(): File = File(context.cacheDir, "still_work").apply { mkdirs() }

    /**
     * Save a freshly captured still frame, honoring JPEG / RAW / RAW+JPG output selection.
     * Uses compact `LUM_P_YYMMDDHHmmss` filenames and publishes to MediaStore `DCIM/Lumilith`.
     */
    fun recordCapturedPhoto(
        tempJpegFile: File,
        dngFile: File?,
        stockKey: String,
        stockName: String,
        width: Int,
        height: Int,
        timestampMs: Long,
        publishJpeg: Boolean = true,
        publishDng: Boolean = false,
    ): GalleryItem? {
        val stem = uniqueMediaStoreStem(LumilithFileNaming.photoStem(timestampMs))
        val displayName = if (publishJpeg) {
            "$stem.jpg"
        } else {
            dngFile?.name ?: "$stem.dng"
        }

        val jpegUri = if (publishJpeg) publishJpegToMediaStore(tempJpegFile, displayName) else null
        val dngExists = dngFile?.takeIf { it.exists() }
        val dngUri = if (publishDng && dngExists != null) {
            publishFileToMediaStore(
                sourceFile = dngExists,
                displayName = dngExists.name,
                mimeType = "image/x-adobe-dng",
            )
        } else {
            null
        }

        val fallbackFile = if (!publishJpeg || jpegUri == null) {
            val previewName = if (publishJpeg) displayName else "${stem}_preview.jpg"
            File(dngStillsDir(), previewName).also { tempJpegFile.copyTo(it, overwrite = true) }
        } else {
            null
        }
        tempJpegFile.delete()

        val primaryUri = when {
            jpegUri != null -> jpegUri.toString()
            dngUri != null -> dngUri.toString()
            fallbackFile != null -> Uri.fromFile(fallbackFile).toString()
            else -> ""
        }

        val item = GalleryItem(
            id = "photo_${timestampMs}",
            uri = primaryUri,
            filePath = fallbackFile?.absolutePath,
            dngPath = dngExists?.absolutePath,
            displayName = displayName,
            stockKey = stockKey,
            stockName = stockName,
            width = width,
            height = height,
            timestampMs = timestampMs,
            isVideo = false,
        )

        val newList = (listOf(item) + _galleryItems.value.filterNot { it.id == item.id })
            .sortedByDescending { it.timestampMs }
        _galleryItems.value = newList
        saveGalleryItems(newList)
        return item
    }

    /**
     * Scans `DCIM/Lumilith` (and legacy `DCIM/Halide` read-only fallback) in MediaStore.Images.Media
     * and merges any shots not yet in the local index without losing film-stock metadata.
     */
    fun syncFromMediaStore() {
        val current = _galleryItems.value
        val byUri = current.filter { it.uri.isNotBlank() }.associateBy { it.uri }.toMutableMap()
        val byName = current.filter { it.displayName.isNotBlank() }.associateBy { it.displayName.lowercase() }.toMutableMap()
        val byDngName = current.mapNotNull { item ->
            item.dngPath?.let { File(it).name.lowercase() }?.let { it to item }
        }.toMap().toMutableMap()

        val recovered = mutableListOf<GalleryItem>()
        runCatching {
            val resolver = context.contentResolver
            val projection = buildList {
                add(MediaStore.Images.Media._ID)
                add(MediaStore.Images.Media.DISPLAY_NAME)
                add(MediaStore.Images.Media.MIME_TYPE)
                add(MediaStore.Images.Media.WIDTH)
                add(MediaStore.Images.Media.HEIGHT)
                add(MediaStore.Images.Media.DATE_TAKEN)
                add(MediaStore.Images.Media.DATE_ADDED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Images.Media.RELATIVE_PATH)
                } else {
                    add(MediaStore.Images.Media.DATA)
                }
            }.toTypedArray()

            val selection: String
            val selectionArgs: Array<String>
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                selection = "(${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?)"
                selectionArgs = arrayOf(
                    "${Environment.DIRECTORY_DCIM}/Lumilith%",
                    "${Environment.DIRECTORY_DCIM}/$LEGACY_DCIM_FOLDER%",
                )
            } else {
                selection = "(${MediaStore.Images.Media.DATA} LIKE ? OR ${MediaStore.Images.Media.DATA} LIKE ?)"
                selectionArgs = arrayOf(
                    "%/${Environment.DIRECTORY_DCIM}/Lumilith/%",
                    "%/${Environment.DIRECTORY_DCIM}/$LEGACY_DCIM_FOLDER/%",
                )
            }

            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
                val wCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
                val hCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
                val takenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                val addedCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)

                val knownStockNames = current.associate { it.stockKey.lowercase() to it.stockName }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol) ?: continue
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                    val lower = displayName.lowercase()
                    val isDng = lower.endsWith(".dng") || mime.contains("dng", ignoreCase = true)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id,
                    ).toString()

                    if (contentUri in byUri || lower in byName) continue
                    if (isDng && lower in byDngName) continue

                    val parsedMeta = parseMediaStoreFilename(displayName, knownStockNames)
                    val dateTaken = if (takenCol >= 0 && !cursor.isNull(takenCol)) cursor.getLong(takenCol) else 0L
                    val dateAddedMs = if (addedCol >= 0 && !cursor.isNull(addedCol)) cursor.getLong(addedCol) * 1000L else 0L
                    val ts = parsedMeta.timestampMs ?: dateTaken.takeIf { it > 0L } ?: dateAddedMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                    val width = if (wCol >= 0 && !cursor.isNull(wCol)) cursor.getInt(wCol) else 0
                    val height = if (hCol >= 0 && !cursor.isNull(hCol)) cursor.getInt(hCol) else 0

                    val item = GalleryItem(
                        id = "ms_${id}",
                        uri = contentUri,
                        filePath = null,
                        dngPath = null,
                        displayName = displayName,
                        stockKey = parsedMeta.stockKey,
                        stockName = parsedMeta.stockName,
                        width = width,
                        height = height,
                        timestampMs = ts,
                        isVideo = false,
                    )
                    byUri[contentUri] = item
                    byName[lower] = item
                    recovered.add(item)
                }
            }
        }

        if (recovered.isNotEmpty()) {
            val jpgTimestamps = recovered.filterNot { it.displayName.lowercase().endsWith(".dng") }
                .map { it.timestampMs }
                .toSet()
            val dedupedRecovered = recovered.filterNot { item ->
                item.displayName.lowercase().endsWith(".dng") && item.timestampMs in jpgTimestamps
            }
            val existingIds = current.map { it.id }.toSet()
            val merged = (current + dedupedRecovered.filterNot { it.id in existingIds })
                .sortedByDescending { it.timestampMs }
            _galleryItems.value = merged
            saveGalleryItems(merged)
        }
    }

    private data class ParsedFilenameMeta(
        val stockKey: String,
        val stockName: String,
        val timestampMs: Long?,
    )

    private fun parseMediaStoreFilename(
        displayName: String,
        knownStockNames: Map<String, String>,
    ): ParsedFilenameMeta {
        // Primary Lumilith format: LUM_P_YYMMDDHHmmss.jpg / LUM_V_YYMMDDHHmmss.mp4
        val lumTs = LumilithFileNaming.parseTimestampFromName(displayName)
        if (lumTs != null) {
            return ParsedFilenameMeta(
                stockKey = "lumilith",
                stockName = "Lumilith",
                timestampMs = lumTs,
            )
        }

        val stem = displayName.substringBeforeLast('.')
        // Intentional legacy filename parser for pre-rebrand archives (MFILM_<STOCK>_<TS>)
        val legacyPrefixes = listOf("MFILM_", "LUM_LEGACY_LUM_")
        val matchedPrefix = legacyPrefixes.firstOrNull { stem.startsWith(it, ignoreCase = true) }
        if (matchedPrefix != null) {
            val parts = stem.substring(matchedPrefix.length).split('_').filter { it.isNotBlank() }
            val tsToken = parts.firstOrNull { it.length >= 12 && it.all(Char::isDigit) }?.toLongOrNull()
            val stockToken = parts.firstOrNull { it.any(Char::isLetter) }?.lowercase() ?: "portra400"
            val readableName = knownStockNames[stockToken]
                ?: stockToken.replace('-', ' ').replaceFirstChar { it.uppercase() }
            return ParsedFilenameMeta(
                stockKey = stockToken,
                stockName = readableName,
                timestampMs = tsToken,
            )
        }
        return ParsedFilenameMeta(
            stockKey = "lumilith",
            stockName = "Lumilith Archive",
            timestampMs = null,
        )
    }

    /**
     * Deletes local/companion files immediately and attempts to delete all associated MediaStore
     * entries (`content://` primary URI + paired `.dng` / `.jpg` sidecars). Returns any unowned
     * MediaStore URIs that still exist and require Android 11+ `createDeleteRequest` confirmation.
     */
    fun deleteItemFilesAndOwnedUris(item: GalleryItem): List<Uri> {
        val candidateUris = LinkedHashSet<Uri>()
        if (item.uri.startsWith("content://")) {
            runCatching { Uri.parse(item.uri) }.getOrNull()?.let { candidateUris.add(it) }
        }
        findCompanionMediaStoreUris(item).forEach { candidateUris.add(it) }

        val needsSystemConfirm = mutableListOf<Uri>()
        for (uri in candidateUris) {
            if (!tryDeleteMediaStoreUri(uri)) {
                if (mediaStoreUriExists(uri)) {
                    needsSystemConfirm.add(uri)
                }
            }
        }

        // Only remove local private sidecars/index entry right now if no system confirmation is pending.
        if (needsSystemConfirm.isEmpty()) {
            deleteLocalSidecars(item)
            removeIndexEntries(setOf(item.id))
        }
        return needsSystemConfirm
    }

    /** Finalizes deletion of local private files and the gallery index once system delete succeeds. */
    fun finalizeDeletedItems(items: List<GalleryItem>) {
        if (items.isEmpty()) return
        items.forEach { deleteLocalSidecars(it) }
        removeIndexEntries(items.mapTo(HashSet()) { it.id })
    }

    /** Deletes a single photo item (convenience wrapper). */
    fun deleteItem(item: GalleryItem): GalleryDeleteResult {
        val pending = deleteItemFilesAndOwnedUris(item)
        if (pending.isEmpty()) return GalleryDeleteResult.Deleted
        val sender = createDeleteRequestSender(pending)
        return if (sender != null) {
            GalleryDeleteResult.NeedsPermission(sender, pending)
        } else {
            GalleryDeleteResult.Failed("Permission required to delete ${item.displayName}")
        }
    }

    /** Builds a batched Android 11+ MediaStore deletion confirmation IntentSender for unowned URIs. */
    fun createDeleteRequestSender(uris: List<Uri>): IntentSender? {
        if (uris.isEmpty()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
            }.getOrNull()
        }
        // API 29 fallback via RecoverableSecurityException on the first URI
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            return try {
                context.contentResolver.delete(uris.first(), null, null)
                null
            } catch (rse: RecoverableSecurityException) {
                rse.userAction.actionIntent.intentSender
            } catch (_: SecurityException) {
                null
            }
        }
        return null
    }

    private fun tryDeleteMediaStoreUri(uri: Uri): Boolean {
        return try {
            val rows = context.contentResolver.delete(uri, null, null)
            rows > 0 || !mediaStoreUriExists(uri)
        } catch (_: SecurityException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    private fun mediaStoreUriExists(uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns._ID),
                null,
                null,
                null,
            )?.use { it.moveToFirst() } == true
        }.getOrDefault(false)
    }

    private fun findCompanionMediaStoreUris(item: GalleryItem): List<Uri> {
        val names = LinkedHashSet<String>()
        if (item.displayName.isNotBlank()) {
            names.add(item.displayName)
            val stem = item.displayName.substringBeforeLast('.')
            if (stem.isNotBlank()) {
                names.add("$stem.dng")
                names.add("$stem.jpg")
                names.add("${stem}_preview.jpg")
            }
        }
        item.dngPath?.let { names.add(File(it).name) }
        if (names.isEmpty()) return emptyList()

        val found = mutableListOf<Uri>()
        runCatching {
            val placeholders = names.joinToString(",") { "?" }
            val selection = "${MediaStore.Images.Media.DISPLAY_NAME} IN ($placeholders)"
            val args = names.toTypedArray()
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID),
                selection,
                args,
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    found.add(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id))
                }
            }
        }
        return found
    }

    private fun deleteLocalSidecars(item: GalleryItem) {
        if (item.uri.startsWith("file://")) {
            runCatching { Uri.parse(item.uri).path?.let { File(it).delete() } }
        }
        item.filePath?.let { path ->
            runCatching {
                val f = File(path)
                f.delete()
                val stem = f.nameWithoutExtension
                File(f.parentFile, "${stem}_preview.jpg").delete()
            }
        }
        item.dngPath?.let { path ->
            runCatching {
                val dng = File(path)
                dng.delete()
                val stem = dng.nameWithoutExtension
                File(dng.parentFile, "${stem}_preview.jpg").delete()
            }
        }
    }

    private fun removeIndexEntries(ids: Set<String>) {
        if (ids.isEmpty()) return
        val filtered = _galleryItems.value.filterNot { it.id in ids }
        _galleryItems.value = filtered
        saveGalleryItems(filtered)
    }

    /**
     * Exports a captured still's companion RAW `.dng` (when present) or ensures the JPEG is
     * published to `DCIM/Lumilith` in MediaStore. Returns a user-facing status label on success.
     */
    fun exportStillToDcimLumilith(item: GalleryItem): String? {
        val dngFile = item.dngPath?.let(::File)?.takeIf { it.exists() }
        if (dngFile != null) {
            val dngUri = publishFileToMediaStore(
                sourceFile = dngFile,
                displayName = dngFile.name,
                mimeType = "image/x-adobe-dng",
            )
            if (dngUri != null) {
                return "Exported ${dngFile.name} to DCIM/Lumilith"
            }
        }
        val uriExists = item.uri.startsWith("content://") && runCatching {
            context.contentResolver.openFileDescriptor(Uri.parse(item.uri), "r")?.use { true } == true
        }.getOrDefault(false)
        if (uriExists) {
            return "${item.displayName} is already in DCIM/Lumilith"
        }
        val localFile = item.filePath?.let(::File)?.takeIf { it.exists() } ?: return null
        val published = publishJpegToMediaStore(localFile, item.displayName) ?: return null
        val updated = _galleryItems.value.map {
            if (it.id == item.id) it.copy(uri = published.toString()) else it
        }
        _galleryItems.value = updated
        saveGalleryItems(updated)
        return "Exported ${item.displayName} to DCIM/Lumilith"
    }

    private fun uniqueMediaStoreStem(baseStem: String): String {
        val existingStems = _galleryItems.value.mapTo(HashSet()) { it.displayName.substringBeforeLast('.').lowercase() }
        var candidate = baseStem
        var idx = 2
        while (candidate.lowercase() in existingStems) {
            candidate = "${baseStem}_$idx"
            idx++
        }
        return candidate
    }

    private fun publishJpegToMediaStore(sourceFile: File, displayName: String): Uri? =
        publishFileToMediaStore(sourceFile, displayName, "image/jpeg")

    private fun publishFileToMediaStore(
        sourceFile: File,
        displayName: String,
        mimeType: String,
    ): Uri? {
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/Lumilith")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                } ?: error("openOutputStream returned null")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            uri
        }.getOrNull()
    }

    private fun loadGalleryItems(): List<GalleryItem> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        GalleryItem(
                            id = o.getString("id"),
                            uri = o.optString("uri", ""),
                            filePath = o.optString("filePath").ifBlank { null },
                            dngPath = o.optString("dngPath").ifBlank { null },
                            displayName = o.optString("displayName", ""),
                            stockKey = o.optString("stockKey", "portra400"),
                            stockName = o.optString("stockName", "Portra 400"),
                            width = o.optInt("width", 0),
                            height = o.optInt("height", 0),
                            timestampMs = o.optLong("timestampMs", 0L),
                            isVideo = o.optBoolean("isVideo", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveGalleryItems(items: List<GalleryItem>) {
        runCatching {
            val arr = JSONArray()
            items.take(300).forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("uri", item.uri)
                        put("filePath", item.filePath ?: JSONObject.NULL)
                        put("dngPath", item.dngPath ?: JSONObject.NULL)
                        put("displayName", item.displayName)
                        put("stockKey", item.stockKey)
                        put("stockName", item.stockName)
                        put("width", item.width)
                        put("height", item.height)
                        put("timestampMs", item.timestampMs)
                        put("isVideo", item.isVideo)
                    },
                )
            }
            indexFile.writeText(arr.toString(2))
        }
    }

    companion object {
        // Intentional read-only fallback for pre-rebrand user captures.
        private const val LEGACY_DCIM_FOLDER = "Halide"
    }
}
