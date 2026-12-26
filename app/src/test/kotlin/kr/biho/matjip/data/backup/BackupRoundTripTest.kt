package kr.biho.matjip.data.backup

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kr.biho.matjip.data.Category
import kr.biho.matjip.data.Record
import kr.biho.matjip.data.db.RecordDao
import kr.biho.matjip.data.db.RecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupRoundTripTest {
    @get:Rule val tmp = TemporaryFolder()

    private class FakeDao(val rows: MutableList<RecordEntity> = mutableListOf(), var failInsertAfter: Int = Int.MAX_VALUE) : RecordDao {
        override fun observeAll(): Flow<List<RecordEntity>> = flowOf(rows)
        override suspend fun getAll() = rows.toList()
        override suspend fun getById(id: String) = rows.firstOrNull { it.id == id }
        override fun observeById(id: String): Flow<RecordEntity?> = flowOf(rows.firstOrNull { it.id == id })
        override suspend fun insert(entity: RecordEntity) { if (rows.size >= failInsertAfter) throw IOException("disk full"); rows += entity }
        override suspend fun update(entity: RecordEntity) {}
        override suspend fun deleteById(id: String) = if (rows.removeIf { it.id == id }) 1 else 0
        override suspend fun count() = rows.size
        override suspend fun countCreatedAfter(sinceEpochMillis: Long) = rows.count { it.createdAt > sinceEpochMillis }
        override suspend fun getAllPhotoFiles() = rows.map { it.photoFile }
    }

    private val jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4, 5)
    private fun rec(id: String, visit: LocalDate? = LocalDate.of(2026, 12, 1), created: Long = 1000) = Record(
        id, "$id.jpg", "식당$id", "홍대", "파스타", Category.WESTERN, id.hashCode() % 2 == 0, visit, Instant.ofEpochMilli(created), Instant.ofEpochMilli(created + 5),
    )
    private fun photosWith(vararg ids: String): File { val d = tmp.newFolder(); ids.forEach { File(d, "$it.jpg").writeBytes(jpegBytes) }; return d }
    private suspend fun zipOf(records: List<Record>, photos: File, at: Instant = Instant.ofEpochMilli(5_000)): Pair<ByteArray, BackupSummary> {
        val out = ByteArrayOutputStream()
        val s = BackupWriter.write(out, records, { File(photos, it.photoFile) }, at)
        return out.toByteArray() to s
    }

    @Test fun roundTrip_restoresSameRecordsAndPhotos() = runTest {
        val records = listOf(rec("a"), rec("b", visit = null, created = 2000))
        val photos = photosWith("a", "b")
        val (bytes, summary) = zipOf(records, photos)
        assertEquals(BackupSummary(2, 2, 0), summary)
        assertTrue(BackupWriter.verify({ ByteArrayInputStream(bytes) }, summary))

        val work = tmp.newFolder(); BackupReader.extract(ByteArrayInputStream(bytes), work)
        val v = BackupReader.validate(work)
        assertEquals(2, v.records.size); assertEquals(5_000L, v.manifest.createdAt)

        val dao = FakeDao(); val target = tmp.newFolder()
        val r = BackupImporter(dao, target, { "$it.jpg" }).import(v)
        assertEquals(ImportResult(2, 0), r)
        assertEquals(records.sortedBy { it.id }, dao.rows.map { it.toRecord() }.sortedBy { it.id })
        assertTrue(File(target, "a.jpg").readBytes().contentEquals(jpegBytes)); assertTrue(File(target, "b.jpg").isFile)
    }

    @Test fun missingPhotoRecordIsBackedUpWithoutPhotoAndRestoredAsPlaceholder() = runTest {
        val records = listOf(rec("a"), rec("gone"))
        val (bytes, summary) = zipOf(records, photosWith("a"))
        assertEquals(BackupSummary(2, 1, 1), summary)
        assertTrue(BackupWriter.verify({ ByteArrayInputStream(bytes) }, summary))
        val work = tmp.newFolder(); BackupReader.extract(ByteArrayInputStream(bytes), work)
        val v = BackupReader.validate(work)
        assertNull(v.records.first { it.id == "gone" }.photoFile)
        val dao = FakeDao(); val target = tmp.newFolder()
        assertEquals(ImportResult(2, 0), BackupImporter(dao, target, { "$it.jpg" }).import(v))
        assertEquals("gone.jpg", dao.rows.first { it.id == "gone" }.photoFile)
        assertFalse("사진 없는 기록은 사진 파일 없이 되살아난다(자리표시)", File(target, "gone.jpg").exists())
    }

    @Test fun existingRecordsAreSkippedAndNeverChanged() = runTest {
        val phone = rec("a").copy(menu = "폰에서 고친 메뉴")
        val (bytes, _) = zipOf(listOf(rec("a"), rec("b")), photosWith("a", "b"))
        val work = tmp.newFolder(); BackupReader.extract(ByteArrayInputStream(bytes), work)
        val dao = FakeDao(mutableListOf(RecordEntity.fromRecord(phone)))
        val r = BackupImporter(dao, tmp.newFolder(), { "$it.jpg" }).import(BackupReader.validate(work))
        assertEquals(ImportResult(1, 1), r)
        assertEquals("폰에서 고친 메뉴", dao.rows.first { it.id == "a" }.menu)
    }

    @Test fun corruptZipIsRejected() = runTest {
        val work = tmp.newFolder()
        try { BackupReader.extract(ByteArrayInputStream("this is not a zip".toByteArray()), work); fail() } catch (e: BackupError.NotABackup) {}
        // zip이지만 manifest가 없다
        val bytes = ByteArrayOutputStream().also { ZipOutputStream(it).use { z -> z.putNextEntry(ZipEntry("hello.txt")); z.write(1); z.closeEntry() } }.toByteArray()
        val work2 = tmp.newFolder(); BackupReader.extract(ByteArrayInputStream(bytes), work2)
        try { BackupReader.validate(work2); fail() } catch (e: BackupError.NotABackup) {}
    }

    @Test fun newerFormatVersionIsRejected() = runTest {
        val work = tmp.newFolder()
        File(work, BackupFormat.MANIFEST).writeText("""{"formatVersion":${BackupFormat.FORMAT_VERSION + 1},"createdAt":1,"recordCount":0}""")
        File(work, BackupFormat.RECORDS).writeText("[]")
        try { BackupReader.validate(work); fail() } catch (e: BackupError.NewerVersion) { assertEquals(BackupFormat.FORMAT_VERSION + 1, e.version) }
    }

    @Test fun pathOutsideTempDirIsRejected() = runTest {
        val bytes = ByteArrayOutputStream().also { ZipOutputStream(it).use { z ->
            z.putNextEntry(ZipEntry(BackupFormat.MANIFEST)); z.write("{}".toByteArray()); z.closeEntry()
            z.putNextEntry(ZipEntry("../escape.txt")); z.write(1); z.closeEntry()
        } }.toByteArray()
        val parent = tmp.newFolder(); val work = File(parent, "work")
        try { BackupReader.extract(ByteArrayInputStream(bytes), work); fail() } catch (e: BackupError.NotABackup) {}
        assertFalse(File(parent, "escape.txt").exists())
    }

    @Test fun brokenPhotoStopsEverythingAndNamesTheFile() = runTest {
        val photos = photosWith("a"); File(photos, "b.jpg").writeBytes(byteArrayOf(0, 0, 0))   // 깨진 사진
        val (bytes, _) = zipOf(listOf(rec("a"), rec("b")), photos)
        val work = tmp.newFolder(); BackupReader.extract(ByteArrayInputStream(bytes), work)
        try { BackupReader.validate(work); fail() } catch (e: BackupError.BrokenPhoto) { assertEquals("b.jpg", e.fileName) }
    }

    @Test fun verifyFailsWhenCountsDiffer() = runTest {
        val (bytes, summary) = zipOf(listOf(rec("a")), photosWith("a"))
        assertFalse(BackupWriter.verify({ ByteArrayInputStream(bytes) }, summary.copy(recordCount = 2)))
        assertFalse(BackupWriter.verify({ ByteArrayInputStream(bytes.copyOf(bytes.size / 2)) }, summary))
    }

    @Test fun storageFailureDuringImportKeepsAddedRecordsAndNoHalfRecord() = runTest {
        val (bytes, _) = zipOf(listOf(rec("a"), rec("b"), rec("c")), photosWith("a", "b", "c"))
        val work = tmp.newFolder(); BackupReader.extract(ByteArrayInputStream(bytes), work)
        val dao = FakeDao(failInsertAfter = 1); val target = tmp.newFolder()
        val r = BackupImporter(dao, target, { "$it.jpg" }).import(BackupReader.validate(work))
        assertTrue(r.stoppedByStorage); assertEquals(1, r.added)
        assertEquals(1, dao.rows.size)
        assertEquals("기록 없이 사진만 남지 않는다", 1, target.listFiles()!!.size)
    }

    @Test fun fileNameUsesDate() = assertEquals("맛집백업_2026-12-26.zip", BackupFormat.fileName(LocalDate.of(2026, 12, 26)))
}
