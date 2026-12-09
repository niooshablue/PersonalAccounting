package ir.niooshablue.personalaccounting

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

enum class TxType { INCOME, EXPENSE }
enum class ChequeStatus { PENDING, CLEARED, BOUNCED, CANCELLED }

@Entity(tableName = "categories")
data class Category(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val type: TxType)

@Entity(tableName = "people")
data class Person(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val phone: String = "", val note: String = "")

@Entity(tableName = "transactions")
data class Transaction(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val amount: Long, val type: TxType, val category: String = "", val person: String = "", val date: Long = System.currentTimeMillis(), val note: String = "")

@Entity(tableName = "cheques")
data class Cheque(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val amount: Long, val dueDate: Long, val bank: String = "", val number: String = "", val person: String = "", val status: ChequeStatus = ChequeStatus.PENDING, val note: String = "")

class DbConverters {
    @TypeConverter fun txToString(v: TxType) = v.name
    @TypeConverter fun stringToTx(v: String) = TxType.valueOf(v)
    @TypeConverter fun statusToString(v: ChequeStatus) = v.name
    @TypeConverter fun stringToStatus(v: String) = ChequeStatus.valueOf(v)
}

@Dao
interface AccountingDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC") fun transactions(): Flow<List<Transaction>>
    @Query("SELECT * FROM cheques ORDER BY dueDate ASC") fun cheques(): Flow<List<Cheque>>
    @Query("SELECT * FROM people ORDER BY name") fun people(): Flow<List<Person>>
    @Query("SELECT * FROM categories ORDER BY name") fun categories(): Flow<List<Category>>
    @Insert suspend fun addTransaction(v: Transaction)
    @Update suspend fun updateTransaction(v: Transaction)
    @Delete suspend fun deleteTransaction(v: Transaction)
    @Insert suspend fun addCheque(v: Cheque)
    @Update suspend fun updateCheque(v: Cheque)
    @Delete suspend fun deleteCheque(v: Cheque)
    @Insert suspend fun addPerson(v: Person)
    @Delete suspend fun deletePerson(v: Person)
    @Insert suspend fun addCategory(v: Category)
    @Delete suspend fun deleteCategory(v: Category)
}

@Database(entities = [Category::class, Person::class, Transaction::class, Cheque::class], version = 1, exportSchema = false)
@TypeConverters(DbConverters::class)
abstract class AccountingDatabase : RoomDatabase() {
    abstract fun dao(): AccountingDao
    companion object {
        @Volatile private var instance: AccountingDatabase? = null
        fun get(context: Context): AccountingDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AccountingDatabase::class.java, "accounting.db").build().also { instance = it }
        }
    }
}
