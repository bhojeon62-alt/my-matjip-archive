package kr.biho.matjip.data.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kr.biho.matjip.data.Record
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext

data class BackupSummary(val recordCount: Int, val photoCount: Int, val missingPhotoCount: Int)

/** 백업 zip을 쓰고(UC-15 5단계), 다시 열어 수를 맞춰 본다(6단계). */
object BackupWriter {
    /**
     * [records]는 시작 시점에 고정한 목록이다. 사진 파일이 없는 기록은 photoFile = null로 넣고 사진은 넣지 않는다.
     * 진행률은 기록 1개를 넣을 때마다 알린다.
     */
    suspend fun write(
        out: OutputStream,
        records: List<Record>,
        photoFileOf: (Record) -> File,
        createdAt: Instant,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): BackupSummary = withContext(Dispatchers.IO) {
        var photos = 0; var missing = 0
        val entries = records.map { r -> val f = photoFileOf(r); if (f.isFile && f.length() > 0) r to f else { missing++; r to null } }
        ZipOutputStream(out.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(BackupFormat.MANIFEST))
            zip.write(BackupFormat.json.encodeToString(BackupManifest.serializer(), BackupManifest(BackupFormat.FORMAT_VERSION, createdAt.toEpochMilli(), records.size)).toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry(BackupFormat.RECORDS))
            zip.write(BackupFormat.json.encodeToString(ListSerializer(BackupRecord.serializer()), entries.map { (r, f) -> BackupRecord.from(r, f != null) }).toByteArray())
            zip.closeEntry()
            entries.forEachIndexed { i, (r, f) ->
                coroutineContext.ensureActive()
                if (f != null) {
                    zip.putNextEntry(ZipEntry(BackupFormat.PHOTOS_DIR + r.photoFile))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry(); photos++
                }
                onProgress(i + 1, records.size)
            }
        }
        BackupSummary(records.size, photos, missing)
    }

    /** 다 쓴 파일을 다시 열어 기록 수·사진 수를 센다. 맞지 않으면 실패로 본다(UC-15 6단계). */
    suspend fun verify(open: () -> InputStream, expected: BackupSummary): Boolean = withContext(Dispatchers.IO) {
        var manifest: BackupManifest? = null; var recordCount = -1; var photoCount = 0
        try {
            ZipInputStream(open().buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    when {
                        e.name == BackupFormat.MANIFEST -> manifest = BackupFormat.json.decodeFromString(BackupManifest.serializer(), zip.readBytes().decodeToString())
                        e.name == BackupFormat.RECORDS -> recordCount = BackupFormat.json.decodeFromString(ListSerializer(BackupRecord.serializer()), zip.readBytes().decodeToString()).size
                        e.name.startsWith(BackupFormat.PHOTOS_DIR) && !e.isDirectory -> photoCount++
                    }
                    zip.closeEntry()
                }
            }
        } catch (e: IOException) { return@withContext false } catch (e: Exception) { return@withContext false }
        manifest?.recordCount == expected.recordCount && recordCount == expected.recordCount && photoCount == expected.photoCount
    }
}
