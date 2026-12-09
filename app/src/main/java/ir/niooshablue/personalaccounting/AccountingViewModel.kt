package ir.niooshablue.personalaccounting

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardState(
    val confirmedIncome: Long = 0,
    val confirmedExpense: Long = 0,
    val openChequeAmount: Long = 0,
    val openChequeCount: Int = 0
) {
    val net: Long get() = confirmedIncome - confirmedExpense
}

class AccountingViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = AccountingRepository(AccountingDatabase.get(app).dao())

    val transactions = repository.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val cheques = repository.cheques.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val people = repository.people.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val categories = repository.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dashboard = combine(transactions, cheques) { txs, checks ->
        val open = checks.filter { it.status == ChequeStatus.PENDING }
        DashboardState(
            confirmedIncome = txs.filter { it.type == TxType.INCOME }.sumOf { it.amount },
            confirmedExpense = txs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount },
            openChequeAmount = open.sumOf { it.amount },
            openChequeCount = open.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState())

    init { viewModelScope.launch { repository.seed() } }

    fun addTransaction(v: Transaction) = viewModelScope.launch { repository.addTransaction(v) }
    fun updateTransaction(v: Transaction) = viewModelScope.launch { repository.updateTransaction(v) }
    fun deleteTransaction(v: Transaction) = viewModelScope.launch { repository.deleteTransaction(v) }

    fun addCheque(v: Cheque) = viewModelScope.launch { repository.addCheque(v) }
    fun updateCheque(v: Cheque) = viewModelScope.launch { repository.updateCheque(v) }
    fun deleteCheque(v: Cheque) = viewModelScope.launch { repository.deleteCheque(v) }
    fun settleCheque(v: Cheque) = viewModelScope.launch { repository.settleCheque(v.id) }

    fun addPerson(v: Person) = viewModelScope.launch { repository.addPerson(v) }
    fun updatePerson(v: Person) = viewModelScope.launch { repository.updatePerson(v) }
    fun archivePerson(v: Person) = viewModelScope.launch { repository.archivePerson(v.id) }

    fun addCategory(v: Category) = viewModelScope.launch { repository.addCategory(v) }
    fun updateCategory(v: Category) = viewModelScope.launch { repository.updateCategory(v) }
    fun removeCategory(v: Category) = viewModelScope.launch { repository.removeCategory(v.id) }

    fun backupSnapshot(): BackupData = BackupData(
        categories = categories.value,
        people = people.value,
        transactions = transactions.value,
        cheques = cheques.value
    )

    fun restore(data: BackupData, done: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val result = runCatching { repository.replaceAll(data) }
            done(result)
        }
    }
}
