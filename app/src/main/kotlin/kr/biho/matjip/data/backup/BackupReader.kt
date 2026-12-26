package kr.biho.matjip.data.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/** 불러오기를 멈추는 이유(UC-16 예외표). 문구는 화면이 IA.md 표에서 고른다. */
sealed class BackupError : Exception() {
    /** zip이 아니거나 manifest/records가 없거나 읽히지 않거나, 임시 폴더 밖을 가리키는 경로가 있다. */
    data object NotABackup : BackupError() { private fun readResolve(): Any = NotABackup }
    /** 백업 형식 버전이 앱보다 새 버전이다. */
    data class NewerVersion(val version: Int) : BackupError()
    /** '사진 없음' 표시가 없는 기록의 사진이 없거나 깨져 있다. */
    data class BrokenPhoto(val fileName: String) : BackupError()
}

data class ValidatedBackup(val manifest: BackupManifest, val records: List<BackupRecord>, val dir: File) {
    fun photoFile(r: BackupRecord): File? = r.photoFile?.let { File(dir, BackupFormat.PHOTOS_DIR + it) }
}

object BackupReader {
    /** JPEG 머리말(FF D8)로 '열리는 사진'을 가늠한다. 폰의 BitmapFactory 없이도 시험할 수 있다. */
    fun looksLikeJpeg(file: File): Boolean = file.isFile && file.length() > 2 && file.inputStream().use { val b = ByteArray(2); it.read(b) == 2 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() }

    /**
     * zip을 [dir]에 푼다(UC-16 5단계). [dir] 밖을 가리키는 경로가 하나라도 있으면 그 자리에서 멈추고 NotABackup.
     * zip 형식이 아니면 NotABackup.
     */
    suspend fun extract(input: InputStream, dir: File) = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val root = dir.canonicalFile
        var entries = 0
        try {
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    entries++
                    val target = File(dir, e.name).canonicalFile
                    if (target != root && !target.path.startsWith(root.path + File.separator)) throw BackupError.NotABackup
                    if (e.isDirectory) target.mkdirs() else {
                        target.parentFile?.mkdirs()
                        target.outputStream().use { zip.copyTo(it) }
                    }
                    zip.closeEntry()
                }
            }
        } catch (e: BackupError) { throw e } catch (e: java.util.zip.ZipException) { throw BackupError.NotABackup } catch (e: IOException) { throw e }
        if (entries == 0) throw BackupError.NotABackup
    }

    /**
     * 풀린 폴더를 검사한다(UC-16 6단계): manifest → 버전 → records → 사진.
     * 오래된 형식 버전은 여기서 지금 형식으로 바꿔 읽는다(지금은 1 하나뿐).
     */
    fun validate(dir: File, photoOk: (File) -> Boolean = ::looksLikeJpeg): ValidatedBackup {
        val manifestFile = File(dir, BackupFormat.MANIFEST)
        if (!manifestFile.isFile) throw BackupError.NotABackup
        val manifest = runCatching { BackupFormat.json.decodeFromString(BackupManifest.serializer(), manifestFile.readText()) }.getOrElse { throw BackupError.NotABackup }
        if (manifest.formatVersion > BackupFormat.FORMAT_VERSION) throw BackupError.NewerVersion(manifest.formatVersion)
        val recordsFile = File(dir, BackupFormat.RECORDS)
        if (!recordsFile.isFile) throw BackupError.NotABackup
        val records = runCatching { BackupFormat.json.decodeFromString(ListSerializer(BackupRecord.serializer()), recordsFile.readText()) }.getOrElse { throw BackupError.NotABackup }
        for (r in records) {
            val name = r.photoFile ?: continue
            if (name.contains('/') || name.contains('\\')) throw BackupError.NotABackup
            val f = File(dir, BackupFormat.PHOTOS_DIR + name)
            if (!photoOk(f)) throw BackupError.BrokenPhoto(name)
        }
        return ValidatedBackup(manifest, records, dir)
    }
}
