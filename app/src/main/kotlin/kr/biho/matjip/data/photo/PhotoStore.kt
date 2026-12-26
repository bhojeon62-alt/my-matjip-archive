package kr.biho.matjip.data.photo

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.UUID

/**
 * 사진 파일 저장소(TRD.md 3장 '사진').
 *  - 임시 폴더: 사진 선택 창에서 받은 원본 사본. 앱을 켤 때 비운다(UC-18).
 *  - photos 폴더: 줄인 사진 "기록번호.jpg". 삭제는 기록을 먼저 지운 뒤에 한다.
 * 사진첩 원본은 읽기만 하고 고치거나 지우지 않는다. 위치 정보는 읽지 않는다.
 */
class PhotoStore(filesDir: File) : PhotoSaver {
    val tempDir: File = File(filesDir, "temp")
    val photosDir: File = File(filesDir, "photos")

    /** 사진 선택 창에서 받은 사진을 임시 폴더에 복사한다. 실패하면 IOException(화면: "사진을 불러오지 못했어요"). */
    suspend fun copyToTemp(resolver: ContentResolver, uri: Uri): File = withContext(Dispatchers.IO) {
        tempDir.mkdirs()
        val target = File(tempDir, "${UUID.randomUUID()}.img")
        val input = resolver.openInputStream(uri) ?: throw IOException("사진을 열 수 없음: $uri")
        input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
        if (target.length() == 0L) {
            target.delete()
            throw IOException("빈 파일: $uri")
        }
        target
    }

    /** 사진으로 해석되는 파일인지(손상·사진 아닌 파일 거르기, UC-03 예외 "이 사진을 열 수 없어요"). */
    suspend fun isDecodable(file: File): Boolean = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        bounds.outWidth > 0 && bounds.outHeight > 0
    }

    /** isDecodable의 블로킹 판. 이미 IO 스레드인 곳(백업 서비스)에서 쓴다. */
    fun isDecodableBlocking(file: File): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    /** 임시 파일 하나를 지운다(작성 취소, 저장 완료 뒤). */
    fun deleteTemp(file: File) { runCatching { file.delete() } }

    /** 촬영일. 없거나 읽을 수 없으면 null(오늘 날짜로 대신하지 않는다). */
    suspend fun readTakenDate(file: File): LocalDate? = withContext(Dispatchers.IO) {
        runCatching {
            val exif = ExifInterface(file)
            ExifDates.parse(exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
                ?: ExifDates.parse(exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED))
                ?: ExifDates.parse(exif.getAttribute(ExifInterface.TAG_DATETIME))
        }.getOrNull()
    }

    /**
     * 임시 사진을 긴 쪽 2048, JPEG 85로 줄이고 EXIF 방향만큼 돌려 photos/기록번호.jpg 로 저장한다.
     * 줄인 파일에는 EXIF(촬영일·위치)가 남지 않는다. 실패하면 IOException을 던지고 반쯤 쓴 파일은 남기지 않는다.
     */
    override suspend fun saveResized(source: File, recordId: String): File = withContext(Dispatchers.IO) {
        photosDir.mkdirs()
        val rotation = runCatching { ImageRules.rotationDegrees(
            ExifInterface(source).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        ) }.getOrDefault(0)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("사진을 해석할 수 없음: ${source.name}")

        val opts = BitmapFactory.Options().apply {
            inSampleSize = ImageRules.sampleSize(bounds.outWidth, bounds.outHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(source.path, opts) ?: throw IOException("사진을 해석할 수 없음: ${source.name}")
        val (w, h) = ImageRules.targetSize(decoded.width, decoded.height)
        val scaled = if (w != decoded.width || h != decoded.height) {
            Bitmap.createScaledBitmap(decoded, w, h, true).also { if (it !== decoded) decoded.recycle() }
        } else decoded
        val oriented = if (rotation != 0) {
            val m = Matrix().apply { postRotate(rotation.toFloat()) }
            Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, m, true).also { if (it !== scaled) scaled.recycle() }
        } else scaled

        val target = photoFile(fileNameFor(recordId))
        val partial = File(photosDir, "${target.name}.part")
        try {
            partial.outputStream().use { out ->
                if (!oriented.compress(Bitmap.CompressFormat.JPEG, ImageRules.JPEG_QUALITY, out)) throw IOException("JPEG 저장 실패")
            }
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
        } catch (e: Exception) {
            partial.delete(); target.delete()
            throw e
        } finally {
            oriented.recycle()
        }
        target
    }

    override fun fileNameFor(recordId: String): String = "$recordId.jpg"
    fun photoFile(name: String): File = File(photosDir, name)
    fun exists(name: String): Boolean = photoFile(name).isFile

    /** 기록을 먼저 지운 뒤 부른다. 실패해도 예외를 내지 않는다(UC-18이 다음에 치운다). */
    override fun delete(name: String): Boolean = runCatching { photoFile(name).delete() }.getOrDefault(false)

    /** 지금 photos 폴더에 있는 파일 이름. 정리는 이 '시작 시점 목록'만 대상으로 한다(UC-18). */
    fun listPhotoFiles(): List<String> = photosDir.listFiles()?.filter { it.isFile }?.map { it.name } ?: emptyList()

    fun clearTemp() {
        tempDir.listFiles()?.forEach { runCatching { it.delete() } }
    }
}
