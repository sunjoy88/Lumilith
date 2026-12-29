package com.lumilith.camera

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.lumilith.domain.CaptureSettings
import com.lumilith.domain.SlateInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class PreferencesBackupSnapshot(
    val schemaVersion: Int,
    val appVersion: String,
    val updatedAtEpochMs: Long,
    val captureSettings: CaptureSettings?,
    val slate: SlateInfo?,
    val favoriteFilmKeys: Set<String>,
    val recentFilmKeys: List<String>,
    val source: String,
)

sealed interface PreferencesBackupStatus {
    data object Idle : PreferencesBackupStatus
    data object Saving : PreferencesBackupStatus
    data object Restoring : PreferencesBackupStatus
    data class Saved(
        val updatedAtMs: Long,
        val favoriteCount: Int,
        val location: String = PreferencesBackupRepository.RELATIVE_PATH_LABEL,
    ) : PreferencesBackupStatus
    data class Restored(val updatedAtMs: Long, val favoriteCount: Int, val source: String) : PreferencesBackupStatus
    data class NeedsPermission(val message: String) : PreferencesBackupStatus
    data class NotFound(val message: String) : PreferencesBackupStatus
    data class Error(val message: String) : PreferencesBackupStatus
}

sealed interface BackupReadResult {
    data class Found(val snapshot: PreferencesBackupSnapshot) : BackupReadResult
    data class NeedsPermission(val message: String) : BackupReadResult
    data class NotFound(val message: String) : BackupReadResult
    data class Error(val message: String) : BackupReadResult
}

private sealed interface WriteResult {
    data class Success(val location: String) : WriteResult
    data class Failure(val reason: String, val needsPermission: Boolean = false) : WriteResult
}

/**
 * Mirrors user preferences, slate info, and favorite/recent film stocks to
 * `Documents/Lumilith/Preferences/lumilith_preferences.json` (or a user-selected
 * SAF folder) so user setups survive app upgrades and reinstalls.
 */
@Singleton
class PreferencesBackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsStore: SettingsStore,
) {
    private val prefs by lazy {
        context.getSharedPreferences(BACKUP_PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _status = MutableStateFlow<PreferencesBackupStatus>(PreferencesBackupStatus.Idle)
    val status: StateFlow<PreferencesBackupStatus> = _status.asStateFlow()

    private val _backupFolderLabel = MutableStateFlow(loadPersistedFolderLabel())
    val backupFolderLabel: StateFlow<String?> = _backupFolderLabel.asStateFlow()

    fun setStatus(next: PreferencesBackupStatus) {
        _status.value = next
    }

    fun effectiveLocationLabel(): String {
        val custom = _backupFolderLabel.value
        return if (custom.isNullOrBlank()) RELATIVE_PATH_LABEL else "$custom/$BACKUP_FILE_NAME"
    }

    fun setBackupFolderUri(uri: Uri): String {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val label = formatTreeLabel(uri)
        prefs.edit()
            .putString(KEY_TREE_URI, uri.toString())
            .putString(KEY_TREE_LABEL, label)
            .apply()
        _backupFolderLabel.value = label
        return label
    }

    fun clearBackupFolder() {
        val existing = loadPersistedFolderUri()
        if (existing != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.releasePersistableUriPermission(existing, flags)
            }
        }
        prefs.edit()
            .remove(KEY_TREE_URI)
            .remove(KEY_TREE_LABEL)
            .apply()
        _backupFolderLabel.value = null
    }

    private fun loadPersistedFolderUri(): Uri? {
        val raw = prefs.getString(KEY_TREE_URI, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { Uri.parse(raw) }.getOrNull()
    }

    private fun loadPersistedFolderLabel(): String? {
        return prefs.getString(KEY_TREE_LABEL, null)?.takeIf { it.isNotBlank() }
    }

    private fun formatTreeLabel(uri: Uri): String {
        val raw = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: uri.lastPathSegment
            ?: "Custom folder"
        return raw
            .removePrefix("primary:")
            .trim('/')
            .ifBlank { "Custom folder" }
    }

    fun saveBackup(
        appVersion: String,
        settings: CaptureSettings,
        slate: SlateInfo,
        favoriteKeys: Set<String>,
        recentKeys: List<String>,
    ): PreferencesBackupStatus {
        _status.value = PreferencesBackupStatus.Saving
        val nowMs = System.currentTimeMillis()
        val payload = buildJson(
            appVersion = appVersion,
            updatedAtMs = nowMs,
            settings = settings,
            slate = slate,
            favoriteKeys = favoriteKeys,
            recentKeys = recentKeys,
        ).toString(2)

        val bytes = payload.toByteArray(Charsets.UTF_8)

        // 1. Persisted user-selected SAF folder takes top priority.
        var safFailure: WriteResult.Failure? = null
        val customTreeUri = loadPersistedFolderUri()
        if (customTreeUri != null) {
            when (val safRes = writeViaSafTree(customTreeUri, bytes)) {
                is WriteResult.Success -> {
                    val ok = PreferencesBackupStatus.Saved(
                        updatedAtMs = nowMs,
                        favoriteCount = favoriteKeys.size,
                        location = safRes.location,
                    )
                    _status.value = ok
                    return ok
                }
                is WriteResult.Failure -> safFailure = safRes
            }
        }

        // 2. Scoped-storage-compliant MediaStore write under Documents/Lumilith/Preferences/.
        val msResult = writeViaMediaStore(bytes)
        if (msResult is WriteResult.Success) {
            val ok = PreferencesBackupStatus.Saved(
                updatedAtMs = nowMs,
                favoriteCount = favoriteKeys.size,
                location = msResult.location,
            )
            _status.value = ok
            return ok
        }

        // 3. Direct File fallback (succeeds on legacy/permissive environments).
        val directResult = writeViaDirectFile(bytes)
        val next = when (directResult) {
            is WriteResult.Success -> PreferencesBackupStatus.Saved(
                updatedAtMs = nowMs,
                favoriteCount = favoriteKeys.size,
                location = directResult.location,
            )
            is WriteResult.Failure -> {
                val primary = safFailure ?: (msResult as WriteResult.Failure)
                if (primary.needsPermission) {
                    PreferencesBackupStatus.NeedsPermission(primary.reason)
                } else {
                    PreferencesBackupStatus.Error(primary.reason)
                }
            }
        }
        _status.value = next
        return next
    }

    fun readBackup(): BackupReadResult {
        _status.value = PreferencesBackupStatus.Restoring
        val customTreeUri = loadPersistedFolderUri()
        val safAttempt = customTreeUri?.let { readViaSafTree(it) }
        val result = when {
            safAttempt is BackupReadResult.Found -> safAttempt
            else -> when (val ms = readViaMediaStore(RELATIVE_PATH)) {
                is BackupReadResult.Found -> ms
                is BackupReadResult.NeedsPermission -> {
                    when (val direct = readViaDirectFile(directBackupFile())) {
                        is BackupReadResult.Found -> direct
                        else -> ms
                    }
                }
                is BackupReadResult.NotFound, is BackupReadResult.Error -> {
                    when (val direct = readViaDirectFile(directBackupFile())) {
                        is BackupReadResult.Found -> direct
                        is BackupReadResult.NeedsPermission -> direct
                        else -> when (val legacyDocsMs = readViaMediaStore(LEGACY_DOCS_RELATIVE_PATH, LEGACY_BACKUP_FILE_NAME)) {
                            is BackupReadResult.Found -> legacyDocsMs
                            else -> when (val legacyDocsDirect = readViaDirectFile(legacyDocsBackupFile())) {
                                is BackupReadResult.Found -> legacyDocsDirect
                                else -> when (val legacyDcimMs = readViaMediaStore(LEGACY_DCIM_RELATIVE_PATH, LEGACY_BACKUP_FILE_NAME)) {
                                    is BackupReadResult.Found -> legacyDcimMs
                                    else -> when (val legacyDcimDirect = readViaDirectFile(legacyDcimBackupFile())) {
                                        is BackupReadResult.Found -> legacyDcimDirect
                                        else -> safAttempt ?: ms
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        when (result) {
            is BackupReadResult.Found -> _status.value = PreferencesBackupStatus.Restored(
                updatedAtMs = result.snapshot.updatedAtEpochMs,
                favoriteCount = result.snapshot.favoriteFilmKeys.size,
                source = result.snapshot.source,
            )
            is BackupReadResult.NeedsPermission -> _status.value = PreferencesBackupStatus.NeedsPermission(result.message)
            is BackupReadResult.NotFound -> _status.value = PreferencesBackupStatus.NotFound(result.message)
            is BackupReadResult.Error -> _status.value = PreferencesBackupStatus.Error(result.message)
        }
        return result
    }

    fun readFromUri(uri: Uri): BackupReadResult {
        _status.value = PreferencesBackupStatus.Restoring
        val result = try {
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return BackupReadResult.Error("Could not open selected config file.").also {
                _status.value = PreferencesBackupStatus.Error(it.message)
            }
            val parsed = parseBackupJson(text, source = "Selected file")
                ?: return BackupReadResult.Error("Invalid Lumilith preferences JSON file.").also {
                    _status.value = PreferencesBackupStatus.Error(it.message)
                }
            BackupReadResult.Found(parsed)
        } catch (se: SecurityException) {
            BackupReadResult.NeedsPermission("Storage permission denied for the selected config file.")
        } catch (t: Throwable) {
            BackupReadResult.Error("Restore failed: ${t.javaClass.simpleName}: ${t.message ?: "unknown error"}")
        }
        when (result) {
            is BackupReadResult.Found -> _status.value = PreferencesBackupStatus.Restored(
                updatedAtMs = result.snapshot.updatedAtEpochMs,
                favoriteCount = result.snapshot.favoriteFilmKeys.size,
                source = result.snapshot.source,
            )
            is BackupReadResult.NeedsPermission -> _status.value = PreferencesBackupStatus.NeedsPermission(result.message)
            is BackupReadResult.NotFound -> _status.value = PreferencesBackupStatus.NotFound(result.message)
            is BackupReadResult.Error -> _status.value = PreferencesBackupStatus.Error(result.message)
        }
        return result
    }

    private fun buildJson(
        appVersion: String,
        updatedAtMs: Long,
        settings: CaptureSettings,
        slate: SlateInfo,
        favoriteKeys: Set<String>,
        recentKeys: List<String>,
    ): JSONObject = JSONObject().apply {
        put("schemaVersion", SCHEMA_VERSION)
        put("appVersion", appVersion)
        put("updatedAtEpochMs", updatedAtMs)
        put("captureSettings", settingsStore.exportSettingsJson(settings))
        put("slate", JSONObject().apply {
            put("roll", slate.roll)
            put("scene", slate.scene)
            put("take", slate.take)
        })
        put("favoriteFilmKeys", JSONArray(favoriteKeys.toList()))
        put("recentFilmKeys", JSONArray(recentKeys))
    }

    private fun parseBackupJson(rawText: String, source: String): PreferencesBackupSnapshot? = runCatching {
        val root = JSONObject(rawText)
        val settingsObj = root.optJSONObject("captureSettings")
        val slateObj = root.optJSONObject("slate")
        val defaults = SlateInfo()
        val parsedSettings = settingsObj?.let { settingsStore.parseSettingsJson(it) }
        val parsedSlate = slateObj?.let {
            SlateInfo(
                roll = it.optString("roll", defaults.roll).ifBlank { defaults.roll },
                scene = it.optString("scene", defaults.scene).ifBlank { defaults.scene },
                take = it.optInt("take", defaults.take),
            )
        }
        val favArr = root.optJSONArray("favoriteFilmKeys")
        val favs = buildSet {
            if (favArr != null) {
                for (i in 0 until favArr.length()) {
                    val key = favArr.optString(i).trim()
                    if (key.isNotEmpty()) add(key)
                }
            }
        }
        val recArr = root.optJSONArray("recentFilmKeys")
        val recents = buildList {
            if (recArr != null) {
                for (i in 0 until recArr.length()) {
                    val key = recArr.optString(i).trim()
                    if (key.isNotEmpty()) add(key)
                }
            }
        }
        PreferencesBackupSnapshot(
            schemaVersion = root.optInt("schemaVersion", SCHEMA_VERSION),
            appVersion = root.optString("appVersion", "unknown"),
            updatedAtEpochMs = root.optLong("updatedAtEpochMs", System.currentTimeMillis()),
            captureSettings = parsedSettings,
            slate = parsedSlate,
            favoriteFilmKeys = favs,
            recentFilmKeys = recents,
            source = source,
        )
    }.getOrNull()

    private fun writeViaSafTree(treeUri: Uri, bytes: ByteArray): WriteResult {
        val resolver = context.contentResolver
        val label = "${formatTreeLabel(treeUri)}/$BACKUP_FILE_NAME"
        return try {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val existingDocUri = findSafChildUri(treeUri, treeDocId, BACKUP_FILE_NAME)
            val targetDocUri = existingDocUri ?: run {
                createSafDocument(parentDocUri, "application/json")
                    ?: createSafDocument(parentDocUri, "text/plain")
                    ?: return WriteResult.Failure(
                        reason = "Could not create $BACKUP_FILE_NAME in selected folder (${formatTreeLabel(treeUri)}).",
                    )
            }
            val stream = runCatching { resolver.openOutputStream(targetDocUri, "wt") }.getOrNull()
                ?: resolver.openOutputStream(targetDocUri, "w")
                ?: return WriteResult.Failure(
                    reason = "Could not open $label for writing.",
                )
            stream.use { out ->
                out.write(bytes)
                out.flush()
            }
            WriteResult.Success(label)
        } catch (se: SecurityException) {
            WriteResult.Failure(
                reason = "Folder permission expired for $label. Tap Choose Folder to re-select.",
                needsPermission = true,
            )
        } catch (t: Throwable) {
            WriteResult.Failure(
                reason = "Selected folder write failed (${t.javaClass.simpleName}: ${t.message ?: "unknown error"}).",
            )
        }
    }

    private fun createSafDocument(parentDocUri: Uri, mimeType: String): Uri? = runCatching {
        DocumentsContract.createDocument(context.contentResolver, parentDocUri, mimeType, BACKUP_FILE_NAME)
    }.getOrNull()

    private fun findSafChildUri(treeUri: Uri, parentDocId: String, fileName: String): Uri? = runCatching {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (idIdx < 0 || nameIdx < 0) return null
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIdx) == fileName) {
                    val docId = cursor.getString(idIdx)
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
            null
        }
    }.getOrNull()

    private fun readViaSafTree(treeUri: Uri): BackupReadResult {
        val label = "${formatTreeLabel(treeUri)}/$BACKUP_FILE_NAME"
        return try {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val docUri = findSafChildUri(treeUri, treeDocId, BACKUP_FILE_NAME)
                ?: return BackupReadResult.NotFound("No backup found in $label")
            val text = context.contentResolver.openInputStream(docUri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return BackupReadResult.NeedsPermission(
                "Permission needed to read $label. Tap Choose Folder to grant access.",
            )
            val parsed = parseBackupJson(text, source = label)
                ?: return BackupReadResult.Error("Backup file in $label could not be parsed.")
            BackupReadResult.Found(parsed)
        } catch (_: SecurityException) {
            BackupReadResult.NeedsPermission(
                "Folder permission expired for $label. Tap Choose Folder to re-select.",
            )
        } catch (t: Throwable) {
            BackupReadResult.Error("Could not read $label: ${t.javaClass.simpleName}: ${t.message ?: "unknown error"}")
        }
    }

    private fun mediaStoreCollection(): Uri {
        return MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }

    private fun writeViaMediaStore(bytes: ByteArray): WriteResult {
        val resolver = context.contentResolver
        val collection = mediaStoreCollection()
        val candidateNames = arrayOf(BACKUP_FILE_NAME, FALLBACK_BACKUP_FILE_NAME)

        var lastInsertError: Throwable? = null
        var unownedBlocker = false

        for (fileName in candidateNames) {
            var insertedNew = false
            var targetUri: Uri? = findMediaStoreUri(RELATIVE_PATH, fileName, ownedOnly = true)

            if (targetUri == null) {
                val unownedExists = findMediaStoreUri(RELATIVE_PATH, fileName, ownedOnly = false) != null
                if (unownedExists) {
                    unownedBlocker = true
                    continue
                }
                val mimeCandidates = arrayOf("application/json", "text/plain")
                for (mime in mimeCandidates) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mime)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, RELATIVE_PATH)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                    }
                    try {
                        val inserted = resolver.insert(collection, values)
                        if (inserted != null) {
                            targetUri = inserted
                            insertedNew = true
                            break
                        }
                    } catch (t: Throwable) {
                        lastInsertError = t
                    }
                }
            }

            if (targetUri == null) continue

            try {
                val outStream = runCatching { resolver.openOutputStream(targetUri, "wt") }.getOrNull()
                    ?: resolver.openOutputStream(targetUri, "w")
                    ?: throw IllegalStateException("openOutputStream returned null")
                outStream.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                if (insertedNew && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                    resolver.update(targetUri, done, null, null)
                }
                return WriteResult.Success("$RELATIVE_PATH$fileName")
            } catch (se: SecurityException) {
                if (insertedNew) {
                    runCatching { resolver.delete(targetUri, null, null) }
                }
                unownedBlocker = true
                lastInsertError = se
            } catch (t: Throwable) {
                if (insertedNew) {
                    runCatching { resolver.delete(targetUri, null, null) }
                }
                lastInsertError = t
            }
        }

        if (unownedBlocker) {
            return WriteResult.Failure(
                reason = "Scoped storage blocked overwrite in $RELATIVE_PATH. Android Auto Backup still protects your settings; tap Choose Folder if you want a custom external mirror.",
                needsPermission = true,
            )
        }
        val detail = lastInsertError?.let { "${it.javaClass.simpleName}: ${it.message ?: "insert rejected"}" }
            ?: "MediaStore returned null URI for $RELATIVE_PATH_LABEL"
        return WriteResult.Failure(reason = "MediaStore write blocked ($detail). Tap Choose Folder to pick a writable directory.")
    }

    private fun findMediaStoreUri(
        relativePath: String,
        fileName: String = BACKUP_FILE_NAME,
        ownedOnly: Boolean = false,
    ): Uri? = runCatching {
        val resolver = context.contentResolver
        val collection = mediaStoreCollection()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.RELATIVE_PATH,
            MediaStore.MediaColumns.DATE_MODIFIED,
        )
        val selectionParts = mutableListOf(
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
            "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
            "${MediaStore.MediaColumns.IS_TRASHED} = 0",
            "${MediaStore.MediaColumns.IS_PENDING} = 0",
        )
        val argsList = mutableListOf(fileName, "$relativePath%")
        if (ownedOnly) {
            selectionParts += "${MediaStore.MediaColumns.OWNER_PACKAGE_NAME} = ?"
            argsList += context.packageName
        }
        resolver.query(
            collection,
            projection,
            selectionParts.joinToString(" AND "),
            argsList.toTypedArray(),
            "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                ContentUris.withAppendedId(collection, id)
            } else {
                null
            }
        }
    }.getOrNull()

    private fun readViaMediaStore(relativePath: String, fileName: String = BACKUP_FILE_NAME): BackupReadResult {
        val namesToTry = if (fileName == BACKUP_FILE_NAME) {
            listOf(BACKUP_FILE_NAME, FALLBACK_BACKUP_FILE_NAME)
        } else {
            listOf(fileName)
        }
        var sawUnownedSecurity = false
        var lastError: BackupReadResult? = null
        var bestSnapshot: PreferencesBackupSnapshot? = null

        for (candidate in namesToTry) {
            val label = "$relativePath$candidate"
            val uris = listOfNotNull(
                findMediaStoreUri(relativePath, candidate, ownedOnly = true),
                findMediaStoreUri(relativePath, candidate, ownedOnly = false),
            ).distinct()
            for (uri in uris) {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }
                    if (text == null) {
                        sawUnownedSecurity = true
                        continue
                    }
                    val parsed = parseBackupJson(text, source = label)
                    if (parsed != null) {
                        if (bestSnapshot == null || parsed.updatedAtEpochMs > bestSnapshot.updatedAtEpochMs) {
                            bestSnapshot = parsed
                        }
                    } else if (lastError == null) {
                        lastError = BackupReadResult.Error("Backup file in $label could not be parsed.")
                    }
                } catch (_: SecurityException) {
                    sawUnownedSecurity = true
                } catch (t: Throwable) {
                    lastError = BackupReadResult.Error(
                        "Could not read $label: ${t.javaClass.simpleName}: ${t.message ?: "unknown error"}",
                    )
                }
            }
        }

        if (bestSnapshot != null) return BackupReadResult.Found(bestSnapshot)
        if (sawUnownedSecurity) {
            return BackupReadResult.NeedsPermission(
                "Android scoped storage blocked automatic read after reinstall. Tap Restore / Retry to select $fileName.",
            )
        }
        return lastError ?: BackupReadResult.NotFound("No config found in $relativePath$fileName")
    }

    private fun directBackupFile(): File {
        val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val dir = File(docs, "Lumilith/Preferences")
        return File(dir, BACKUP_FILE_NAME)
    }

    private fun legacyDocsBackupFile(): File {
        val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val dir = File(docs, "Halide/Preferences")
        return File(dir, LEGACY_BACKUP_FILE_NAME)
    }

    private fun legacyDcimBackupFile(): File {
        val dcim = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
        val dir = File(dcim, "Halide/Preferences")
        return File(dir, LEGACY_BACKUP_FILE_NAME)
    }

    private fun writeViaDirectFile(bytes: ByteArray): WriteResult = try {
        val file = directBackupFile()
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        WriteResult.Success(RELATIVE_PATH_LABEL)
    } catch (se: SecurityException) {
        WriteResult.Failure(
            reason = "Direct file write denied (SecurityException: ${se.message ?: "scoped storage"}).",
            needsPermission = true,
        )
    } catch (t: Throwable) {
        WriteResult.Failure(
            reason = "Direct file write failed (${t.javaClass.simpleName}: ${t.message ?: "unknown error"}).",
        )
    }

    private fun readViaDirectFile(file: File): BackupReadResult = try {
        if (!file.exists()) {
            BackupReadResult.NotFound("No config found in $RELATIVE_PATH_LABEL")
        } else if (!file.canRead()) {
            BackupReadResult.NeedsPermission(
                "Permission needed to read ${file.path}. Tap Restore / Retry to select the file.",
            )
        } else {
            val parsed = parseBackupJson(file.readText(Charsets.UTF_8), source = RELATIVE_PATH_LABEL)
                ?: return BackupReadResult.Error("Backup file could not be parsed.")
            BackupReadResult.Found(parsed)
        }
    } catch (_: SecurityException) {
        BackupReadResult.NeedsPermission(
            "Permission needed to read $RELATIVE_PATH_LABEL. Tap Restore / Retry to select the file.",
        )
    } catch (t: Throwable) {
        BackupReadResult.Error("Could not read $RELATIVE_PATH_LABEL: ${t.javaClass.simpleName}: ${t.message ?: "unknown error"}")
    }

    companion object {
        const val SCHEMA_VERSION = 1
        const val BACKUP_FILE_NAME = "lumilith_preferences.json"
        private const val FALLBACK_BACKUP_FILE_NAME = "lumilith_preferences_latest.json"
        const val RELATIVE_PATH = "Documents/Lumilith/Preferences/"
        const val RELATIVE_PATH_LABEL = "Documents/Lumilith/Preferences/$BACKUP_FILE_NAME"
        private const val BACKUP_PREFS_NAME = "lumilith_backup_prefs"
        private const val KEY_TREE_URI = "backup_tree_uri"
        private const val KEY_TREE_LABEL = "backup_tree_label"
        private const val LEGACY_BACKUP_FILE_NAME = "halide_preferences.json"
        private const val LEGACY_DOCS_RELATIVE_PATH = "Documents/Halide/Preferences/"
        private const val LEGACY_DCIM_RELATIVE_PATH = "DCIM/Halide/Preferences/"

        fun formatTimestamp(epochMs: Long): String {
            if (epochMs <= 0L) return ""
            return runCatching {
                SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(epochMs))
            }.getOrDefault("")
        }
    }
}
