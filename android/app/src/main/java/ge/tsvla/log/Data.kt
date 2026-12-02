package ge.tsvla.log

import android.app.Application
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "shifts", indices = [Index("workDate")])
data class Shift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workDate: String, val label: String,
    val startMinute: Int, val endMinute: Int, val breakMinutes: Int,
    val rateTet: Long, val tipsTet: Long,
) {
    fun result() = ShiftMath.calc(startMinute, endMinute, breakMinutes, rateTet, tipsTet)
}
@Entity(tableName = "receipts")
data class Receipt(@PrimaryKey val month: String, val receivedTet: Long)

@Dao
interface LogDao {
    @Query("SELECT * FROM shifts WHERE workDate >= :start AND workDate < :end ORDER BY workDate DESC, startMinute DESC, id DESC")
    fun watchShifts(start: String, end: String): Flow<List<Shift>>
    @Query("SELECT * FROM receipts WHERE month = :month")
    fun watchReceipt(month: String): Flow<Receipt?>
    @Upsert suspend fun put(shift: Shift)
    @Delete suspend fun remove(shift: Shift)
    @Upsert suspend fun put(receipt: Receipt)
    @Query("DELETE FROM receipts WHERE month = :month") suspend fun removeReceipt(month: String)
}
@Database(entities = [Shift::class, Receipt::class], version = 1, exportSchema = true)
abstract class LogDb : RoomDatabase() { abstract fun log(): LogDao }

class TsvlaApplication : Application() {
    val repository by lazy {
        LogRepository(Room.databaseBuilder(this, LogDb::class.java, "tsvla-log.db").build().log())
    }
}
class LogRepository(private val dao: LogDao) : LogDao by dao
