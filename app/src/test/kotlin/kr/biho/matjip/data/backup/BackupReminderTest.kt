package kr.biho.matjip.data.backup

import kr.biho.matjip.data.Record
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class BackupReminderTest {
    private fun recs(n: Int, from: Long) = (0 until n).map { i -> Record("r$i", "r$i.jpg", null, null, null, null, false, null, Instant.ofEpochMilli(from + i), Instant.ofEpochMilli(from + i)) }

    @Test fun neverBackedUp_countsAll() { assertEquals(25, BackupReminder.newSinceBackup(recs(25, 0), null)); assertTrue(BackupReminder.shouldRemind(recs(20, 0), null)); assertFalse(BackupReminder.shouldRemind(recs(19, 0), null)) }
    @Test fun afterBackup_countsOnlyCreatedAfter() {
        val list = recs(10, 0) + recs(25, 1_000)
        assertEquals(25, BackupReminder.newSinceBackup(list, Instant.ofEpochMilli(500)))
        assertFalse(BackupReminder.shouldRemind(recs(30, 0), Instant.ofEpochMilli(10_000)))
    }
    @Test fun editsDoNotCount_createdAtBased() {
        val edited = recs(30, 0).map { it.copy(updatedAt = Instant.ofEpochMilli(99_999)) }
        assertFalse(BackupReminder.shouldRemind(edited, Instant.ofEpochMilli(10_000)))
    }
}
