package kr.biho.matjip.data

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import kr.biho.matjip.data.db.AppDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * 마이그레이션 시험 뼈대(TRD.md 6장 규칙 3). app/schemas/의 JSON을 읽어 옛 버전 DB를 만들고
 * [AppDatabase.MIGRATIONS]로 올린 뒤 현재 스키마와 같은지 검사한다.
 * 버전 2를 만들 때: createDatabase(1)에 옛 형식 기록을 넣고, runMigrationsAndValidate(2, …) 뒤 그 기록이 남아 있는지 확인하는 시험을 더한다.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbFile: File =
        InstrumentationRegistry.getInstrumentation().targetContext.getDatabasePath("migration-test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = dbFile,
        driver = BundledSQLiteDriver(),
        databaseClass = AppDatabase::class,
    )

    @Test
    fun currentSchemaMatchesExportedJson() = runBlocking {
        helper.createDatabase(AppDatabase.LATEST_VERSION).close()
        helper.runMigrationsAndValidate(AppDatabase.LATEST_VERSION, AppDatabase.MIGRATIONS.toList()).close()
    }
}
