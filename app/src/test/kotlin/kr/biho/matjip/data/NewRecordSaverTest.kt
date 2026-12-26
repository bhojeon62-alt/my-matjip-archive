package kr.biho.matjip.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kr.biho.matjip.data.db.RecordDao
import kr.biho.matjip.data.db.RecordEntity
import kr.biho.matjip.data.photo.PhotoSaver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

class NewRecordSaverTest {
    private class FakeDao(var failInsert: Boolean = false) : RecordDao {
        val rows = mutableListOf<RecordEntity>()
        override fun observeAll(): Flow<List<RecordEntity>> = flowOf(rows)
        override suspend fun getAll() = rows.toList()
        override suspend fun getById(id: String) = rows.firstOrNull { it.id == id }
        override fun observeById(id: String): Flow<RecordEntity?> = flowOf(rows.firstOrNull { it.id == id })
        override suspend fun insert(entity: RecordEntity) { if (failInsert) throw IOException("disk full"); rows += entity }
        override suspend fun update(entity: RecordEntity) {}
        override suspend fun deleteById(id: String) = if (rows.removeIf { it.id == id }) 1 else 0
        override suspend fun count() = rows.size
        override suspend fun countCreatedAfter(sinceEpochMillis: Long) = rows.count { it.createdAt > sinceEpochMillis }
        override suspend fun getAllPhotoFiles() = rows.map { it.photoFile }
    }
    private class FakePhotos(var failSave: Boolean = false) : PhotoSaver {
        val saved = mutableSetOf<String>(); val deleted = mutableListOf<String>()
        override fun fileNameFor(recordId: String) = "$recordId.jpg"
        override suspend fun saveResized(source: File, recordId: String): File { if (failSave) throw IOException("no space"); saved += fileNameFor(recordId); return File(fileNameFor(recordId)) }
        override fun delete(name: String): Boolean { deleted += name; return saved.remove(name) }
    }
    private fun temp(): File = File.createTempFile("matjip", ".img").apply { writeText("x"); deleteOnExit() }
    private val at = Instant.ofEpochMilli(1_800_000_000_000)
    private fun saver(dao: FakeDao, photos: FakePhotos) = NewRecordSaver(dao, photos, now = { at }, newId = { "fixed-id" })

    @Test fun savesPhotoThenRecordAndRemovesTemp() = runTest {
        val dao = FakeDao(); val photos = FakePhotos(); val t = temp()
        val r = saver(dao, photos).save(t, RecordInput(restaurant = " 을지 면가 ", region = "  ", menu = "평양냉면", category = Category.KOREAN, recommended = true, visitDate = LocalDate.of(2026, 12, 14)))
        assertTrue(r is SaveResult.Saved)
        val saved = (r as SaveResult.Saved).record
        assertEquals("fixed-id", saved.id); assertEquals("fixed-id.jpg", saved.photoFile)
        assertEquals("을지 면가", saved.restaurant); assertNull(saved.region)   // 공백 정리
        assertEquals(at, saved.createdAt); assertEquals(at, saved.updatedAt)
        assertEquals(1, dao.rows.size); assertTrue("fixed-id.jpg" in photos.saved)
        assertFalse("임시 사진은 지워진다", t.exists())
    }

    @Test fun photoFailureSavesNothingAndKeepsTemp() = runTest {
        val dao = FakeDao(); val photos = FakePhotos(failSave = true); val t = temp()
        val r = saver(dao, photos).save(t, RecordInput(menu = "라멘"))
        assertTrue(r is SaveResult.Failed)
        assertEquals(0, dao.rows.size); assertTrue(photos.saved.isEmpty())
        assertTrue("재시도할 수 있게 임시 사진은 남긴다", t.exists())
    }

    @Test fun recordFailureDeletesTheJustSavedPhoto() = runTest {
        val dao = FakeDao(failInsert = true); val photos = FakePhotos(); val t = temp()
        val r = saver(dao, photos).save(t, RecordInput())
        assertTrue(r is SaveResult.Failed)
        assertTrue("사진만 남는 반쪽 상태를 만들지 않는다", photos.saved.isEmpty())
        assertTrue("fixed-id.jpg" in photos.deleted)
        assertTrue(t.exists())
    }

    @Test fun emptyInputIsAllowedAndIncomplete() {
        val rec = NewRecordSaver.buildRecord("i", "i.jpg", RecordInput(), at)
        assertNull(rec.restaurant); assertNull(rec.category); assertNull(rec.visitDate); assertFalse(rec.recommended)
        assertTrue(rec.isIncomplete)
    }
}
