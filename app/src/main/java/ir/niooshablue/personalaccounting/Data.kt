package ir.niooshablue.personalaccounting

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

enum class TxType { INCOME, EXPENSE }
enum class ChequeType { RECEIVABLE, PAYABLE }
enum class ChequeStatus { PENDING, CLEARED, PAID, BOUNCED, CANCELLED }

@Entity(tableName = "categories", indices = [Index(value = ["name", "type"], unique = true)])
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TxType,
    @ColumnInfo(defaultValue = "1") val active: Boolean = true
)

@Entity(tableName = "people", indices = [Index("name")])
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val note: String = "",
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false
)

@Entity(
    tableName = "transactions",
    indices = [Index("date"), Index("type"), Index("categoryId"), Index("personId")]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val type: TxType,
    val category: String = "",
    val person: String = "",
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    @ColumnInfo(defaultValue = "'TOMAN'") val currency: String = "TOMAN",
    val categoryId: Long? = null,
    val personId: Long? = null
)

@Entity(
    tableName = "cheques",
    indices = [Index("dueDate"), Index("personId"), Index(value = ["settlementTransactionId"], unique = true)]
)
data class Cheque(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val dueDate: Long,
    val bank: String = "",
    val number: String = "",
    val person: String = "",
    val status: ChequeStatus = ChequeStatus.PENDING,
    val note: String = "",
    @ColumnInfo(defaultValue = "'RECEIVABLE'") val chequeType: ChequeType = ChequeType.RECEIVABLE,
    val personId: Long? = null,
    @ColumnInfo(defaultValue = "0") val statusChangedAt: Long = 0,
    val settlementTransactionId: Long? = null
)

class DbConverters {
    @TypeConverter fun txToString(v: TxType): String = v.name
    @TypeConverter fun stringToTx(v: String): TxType = TxType.valueOf(v)
    @TypeConverter fun statusToString(v: ChequeStatus): String = v.name
    @TypeConverter fun stringToStatus(v: String): ChequeStatus = runCatching { ChequeStatus.valueOf(v) }.getOrDefault(ChequeStatus.PENDING)
    @TypeConverter fun chequeTypeToString(v: ChequeType): String = v.name
    @TypeConverter fun stringToChequeType(v: String): ChequeType = runCatching { ChequeType.valueOf(v) }.getOrDefault(ChequeType.RECEIVABLE)
}

@Dao
interface AccountingDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC") fun transactions(): Flow<List<Transaction>>
    @Query("SELECT * FROM cheques ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END, dueDate ASC") fun cheques(): Flow<List<Cheque>>
    @Query("SELECT * FROM people WHERE archived = 0 ORDER BY name") fun people(): Flow<List<Person>>
    @Query("SELECT * FROM categories WHERE active = 1 ORDER BY type, name") fun categories(): Flow<List<Category>>

    @Query("SELECT COUNT(*) FROM categories") suspend fun categoryCount(): Int
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addCategory(v: Category): Long
    @Update suspend fun updateCategory(v: Category)
    @Query("UPDATE categories SET active = 0 WHERE id = :id") suspend fun archiveCategory(id: Long)
    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id") suspend fun categoryUsage(id: Long): Int

    @Insert suspend fun addTransaction(v: Transaction): Long
    @Update suspend fun updateTransaction(v: Transaction)
    @Delete suspend fun deleteTransaction(v: Transaction)

    @Insert suspend fun addCheque(v: Cheque): Long
    @Update suspend fun updateCheque(v: Cheque)
    @Delete suspend fun deleteCheque(v: Cheque)
    @Query("SELECT * FROM cheques WHERE id = :id LIMIT 1") suspend fun chequeById(id: Long): Cheque?
    @Query("UPDATE cheques SET status = :status, statusChangedAt = :time, settlementTransactionId = :transactionId WHERE id = :id AND status = 'PENDING' AND settlementTransactionId IS NULL")
    suspend fun markChequeSettled(id: Long, status: ChequeStatus, time: Long, transactionId: Long): Int

    @Insert suspend fun addPerson(v: Person): Long
    @Update suspend fun updatePerson(v: Person)
    @Query("UPDATE people SET archived = 1 WHERE id = :id") suspend fun archivePerson(id: Long)

    @Query("DELETE FROM transactions") suspend fun clearTransactions()
    @Query("DELETE FROM cheques") suspend fun clearCheques()
    @Query("DELETE FROM people") suspend fun clearPeople()
    @Query("DELETE FROM categories") suspend fun clearCategories()

    @androidx.room.Transaction
    suspend fun settleCheque(id: Long): Boolean {
        val cheque = chequeById(id) ?: return false
        if (cheque.status != ChequeStatus.PENDING || cheque.settlementTransactionId != null) return false
        val now = System.currentTimeMillis()
        val txType = if (cheque.chequeType == ChequeType.RECEIVABLE) TxType.INCOME else TxType.EXPENSE
        val settledStatus = if (cheque.chequeType == ChequeType.RECEIVABLE) ChequeStatus.CLEARED else ChequeStatus.PAID
        val transactionId = addTransaction(
            Transaction(
                title = "تسویه چک: ${cheque.title}",
                amount = cheque.amount,
                type = txType,
                person = cheque.person,
                personId = cheque.personId,
                date = now,
                note = "تسویه خودکار چک ${cheque.number}".trim()
            )
        )
        return markChequeSettled(id, settledStatus, now, transactionId) == 1
    }

    @androidx.room.Transaction
    suspend fun replaceAll(backup: BackupData) {
        clearCheques()
        clearTransactions()
        clearPeople()
        clearCategories()
        backup.categories.forEach { addCategory(it) }
        backup.people.forEach { addPerson(it) }
        backup.transactions.forEach { addTransaction(it) }
        backup.cheques.forEach { addCheque(it) }
    }
}

data class BackupData(
    val version: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
    val categories: List<Category>,
    val people: List<Person>,
    val transactions: List<Transaction>,
    val cheques: List<Cheque>
)

class AccountingRepository(private val dao: AccountingDao) {
    val transactions = dao.transactions()
    val cheques = dao.cheques()
    val people = dao.people()
    val categories = dao.categories()

    suspend fun seed() {
        if (dao.categoryCount() == 0) {
            listOf(
                Category(name = "حقوق", type = TxType.INCOME),
                Category(name = "فروش", type = TxType.INCOME),
                Category(name = "هدیه", type = TxType.INCOME),
                Category(name = "خوراک", type = TxType.EXPENSE),
                Category(name = "رفت‌وآمد", type = TxType.EXPENSE),
                Category(name = "مسکن", type = TxType.EXPENSE),
                Category(name = "درمان", type = TxType.EXPENSE)
            ).forEach { dao.addCategory(it) }
        }
    }

    suspend fun addTransaction(v: Transaction) = dao.addTransaction(v)
    suspend fun updateTransaction(v: Transaction) = dao.updateTransaction(v)
    suspend fun deleteTransaction(v: Transaction) = dao.deleteTransaction(v)
    suspend fun addCheque(v: Cheque) = dao.addCheque(v)
    suspend fun updateCheque(v: Cheque) = dao.updateCheque(v)
    suspend fun deleteCheque(v: Cheque) = dao.deleteCheque(v)
    suspend fun settleCheque(id: Long) = dao.settleCheque(id)
    suspend fun addPerson(v: Person) = dao.addPerson(v)
    suspend fun updatePerson(v: Person) = dao.updatePerson(v)
    suspend fun archivePerson(id: Long) = dao.archivePerson(id)
    suspend fun addCategory(v: Category) = dao.addCategory(v)
    suspend fun updateCategory(v: Category) = dao.updateCategory(v)
    suspend fun removeCategory(id: Long): Boolean {
        val unused = dao.categoryUsage(id) == 0
        dao.archiveCategory(id)
        return unused
    }
    suspend fun replaceAll(data: BackupData) = dao.replaceAll(data)
}

@Database(
    entities = [Category::class, Person::class, Transaction::class, Cheque::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(DbConverters::class)
abstract class AccountingDatabase : RoomDatabase() {
    abstract fun dao(): AccountingDao

    companion object {
        @Volatile private var instance: AccountingDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN active INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE people ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN currency TEXT NOT NULL DEFAULT 'TOMAN'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN categoryId INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN personId INTEGER")
                db.execSQL("ALTER TABLE cheques ADD COLUMN chequeType TEXT NOT NULL DEFAULT 'RECEIVABLE'")
                db.execSQL("ALTER TABLE cheques ADD COLUMN personId INTEGER")
                db.execSQL("ALTER TABLE cheques ADD COLUMN statusChangedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cheques ADD COLUMN settlementTransactionId INTEGER")
                db.execSQL("DELETE FROM categories WHERE id NOT IN (SELECT MIN(id) FROM categories GROUP BY name, type)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name_type ON categories(name, type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_people_name ON people(name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_date ON transactions(date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_type ON transactions(type)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_categoryId ON transactions(categoryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_personId ON transactions(personId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cheques_dueDate ON cheques(dueDate)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_cheques_personId ON cheques(personId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_cheques_settlementTransactionId ON cheques(settlementTransactionId)")
                db.execSQL("UPDATE transactions SET categoryId = (SELECT id FROM categories WHERE categories.name = transactions.category AND categories.type = transactions.type LIMIT 1) WHERE category != ''")
                db.execSQL("UPDATE transactions SET personId = (SELECT id FROM people WHERE people.name = transactions.person LIMIT 1) WHERE person != ''")
                db.execSQL("UPDATE cheques SET personId = (SELECT id FROM people WHERE people.name = cheques.person LIMIT 1) WHERE person != ''")
            }
        }

        fun get(context: Context): AccountingDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AccountingDatabase::class.java,
                "accounting.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
