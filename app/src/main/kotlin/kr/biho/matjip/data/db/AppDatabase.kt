package kr.biho.matjip.data.db

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * 앱 데이터베이스. 스키마는 빌드 때 app/schemas/에 JSON으로 내보내져 커밋된다(TRD.md 6장 규칙 3).
 *
 * 구조를 바꿀 때의 규칙:
 *  1. version을 1 올린다.
 *  2. [MIGRATIONS]에 이전 버전 → 새 버전 Migration을 추가한다.
 *  3. androidTest의 MigrationTest로 옛 스키마의 기록이 옮겨지는지 확인한다.
 *  fallbackToDestructiveMigration 계열은 절대 쓰지 않는다. 기록이 지워진다.
 */
/** 현재 스키마 버전. 구조를 바꾸면 1 올리고 MIGRATIONS를 더한다. */
const val DB_VERSION = 1

@Database(entities = [RecordEntity::class], version = DB_VERSION, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao

    companion object {
        const val NAME = "matjip.db"
        const val LATEST_VERSION = DB_VERSION

        /** 버전이 오를 때마다 여기에 Migration(1, 2) 같은 항목을 더한다. */
        val MIGRATIONS: Array<Migration> = emptyArray()

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder<AppDatabase>(context.applicationContext, context.getDatabasePath(NAME).absolutePath)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
