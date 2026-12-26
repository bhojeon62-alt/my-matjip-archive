package kr.biho.matjip.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {
    /** 홈 목록용. 정렬 규칙(TRD.md 4장)은 search/ 쪽 순수 함수가 맡으므로 여기서는 만든 순서만 둔다. */
    @Query("SELECT * FROM records ORDER BY created_at DESC")
    fun observeAll(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records ORDER BY created_at DESC")
    suspend fun getAll(): List<RecordEntity>

    @Query("SELECT * FROM records WHERE id = :id")
    suspend fun getById(id: String): RecordEntity?

    /** 상세 화면용. 기록이 지워지면 null이 흘러온다(UC-10 예외: 홈으로). */
    @Query("SELECT * FROM records WHERE id = :id")
    fun observeById(id: String): Flow<RecordEntity?>

    /** 같은 기록 번호가 이미 있으면 실패한다(백업 불러오기는 '없는 기록만 더한다'를 따로 처리). */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: RecordEntity)

    @Update
    suspend fun update(entity: RecordEntity)

    @Query("DELETE FROM records WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("SELECT COUNT(*) FROM records")
    suspend fun count(): Int

    /** 백업 알림용: 이 시각 뒤에 만든 기록 수(TRD.md 4장 '백업 알림'). */
    @Query("SELECT COUNT(*) FROM records WHERE created_at > :sinceEpochMillis")
    suspend fun countCreatedAfter(sinceEpochMillis: Long): Int

    /** 시작 시 정리용(UC-18): 기록이 가진 사진 파일 이름 전부. */
    @Query("SELECT photo_file FROM records")
    suspend fun getAllPhotoFiles(): List<String>
}
