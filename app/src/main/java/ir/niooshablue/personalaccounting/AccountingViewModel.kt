package ir.niooshablue.personalaccounting

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountingViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AccountingDatabase.get(app).dao()
    val transactions = dao.transactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val cheques = dao.cheques().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val people = dao.people().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val categories = dao.categories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun addTransaction(v: Transaction) = viewModelScope.launch { dao.addTransaction(v) }
    fun deleteTransaction(v: Transaction) = viewModelScope.launch { dao.deleteTransaction(v) }
    fun addCheque(v: Cheque) = viewModelScope.launch { dao.addCheque(v) }
    fun updateCheque(v: Cheque) = viewModelScope.launch { dao.updateCheque(v) }
    fun deleteCheque(v: Cheque) = viewModelScope.launch { dao.deleteCheque(v) }
    fun addPerson(v: Person) = viewModelScope.launch { dao.addPerson(v) }
    fun deletePerson(v: Person) = viewModelScope.launch { dao.deletePerson(v) }
    fun addCategory(v: Category) = viewModelScope.launch { dao.addCategory(v) }
    fun deleteCategory(v: Category) = viewModelScope.launch { dao.deleteCategory(v) }
}
