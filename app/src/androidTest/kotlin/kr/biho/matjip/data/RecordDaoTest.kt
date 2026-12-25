package kr.biho.matjip.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kr.biho.matjip.data.db.AppDatabase
import kr.biho.matjip.data.db.RecordEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecordDaoTest {
    private lateinit var db: AppDatabase

    @Before fun open() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder<AppDatabase>(ctx).setDriver(BundledSQLiteDriver()).build()
    }

    @After fun close() = db.close()

    @Test fun insertReadUpdateDelete() = runBlocking {
        val dao = db.recordDao()
        val e = RecordEntity("u1", "u1.jpg", "을지 면가", "을지로", "평양냉면", "KOREAN", false, "2026-12-14", 10, 10)
        dao.insert(e)
        assertEquals(e, dao.getById("u1"))
        dao.update(e.copy(recommended = true, updatedAt = 20))
        assertEquals(true, dao.getById("u1")?.recommended)
        assertEquals(1, dao.count())
        assertEquals(listOf("u1.jpg"), dao.getAllPhotoFiles())
        assertEquals(1, dao.deleteById("u1"))
        assertNull(dao.getById("u1"))
    }

    @Test fun countCreatedAfterForBackupBanner() = runBlocking {
        val dao = db.recordDao()
        repeat(3) { i -> dao.insert(RecordEntity("r$i", "r$i.jpg", null, null, null, null, false, null, 100L + i, 100L + i)) }
        assertEquals(2, dao.countCreatedAfter(100))
        assertEquals(0, dao.countCreatedAfter(102))
    }
}
