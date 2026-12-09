@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ir.niooshablue.personalaccounting

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

class AccountingApplication : Application()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AccountingViewModel = viewModel()
            PersonalAccountingTheme { AccountingApp(vm) }
        }
    }
}

private enum class Destination(val title: String, val icon: ImageVector) {
    HOME("خانه", Icons.Outlined.Home),
    TRANSACTIONS("تراکنش‌ها", Icons.Outlined.ReceiptLong),
    CHEQUES("چک‌ها", Icons.Outlined.AccountBalanceWallet),
    PEOPLE("اشخاص", Icons.Outlined.People),
    MORE("بیشتر", Icons.Outlined.GridView)
}

private enum class EntrySheet { TRANSACTION, CHEQUE, PERSON, CATEGORY }

@Composable
private fun AccountingApp(vm: AccountingViewModel) {
    val context = LocalContext.current
    val transactions by vm.transactions.collectAsState()
    val cheques by vm.cheques.collectAsState()
    val people by vm.people.collectAsState()
    val categories by vm.categories.collectAsState()
    val dashboard by vm.dashboard.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var destination by remember { mutableStateOf(Destination.HOME) }
    var entrySheet by remember { mutableStateOf<EntrySheet?>(null) }
    var restorePreview by remember { mutableStateOf<BackupData?>(null) }

    fun notify(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { ExportTools.writeCsv(context, uri, transactions) }
            .onSuccess { notify("خروجی اکسل با موفقیت ذخیره شد") }
            .onFailure { notify(it.message ?: "ساخت خروجی ناموفق بود") }
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { ExportTools.writeBackup(context, uri, vm.backupSnapshot()) }
            .onSuccess { notify("نسخه پشتیبان ذخیره شد") }
            .onFailure { notify(it.message ?: "پشتیبان‌گیری ناموفق بود") }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching { ExportTools.readBackup(context, uri) }
            .onSuccess { restorePreview = it }
            .onFailure { notify(it.message ?: "فایل پشتیبان معتبر نیست") }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    Destination.entries.forEach { item ->
                        NavigationBarItem(
                            selected = destination == item,
                            onClick = { destination = item },
                            icon = { Icon(item.icon, item.title) },
                            label = { Text(item.title) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                        )
                    }
                }
            },
            floatingActionButton = {
                if (destination == Destination.HOME || destination == Destination.TRANSACTIONS) {
                    ExtendedFloatingActionButton(
                        onClick = { entrySheet = EntrySheet.TRANSACTION },
                        icon = { Icon(Icons.Outlined.Add, null) },
                        text = { Text("تراکنش جدید") }
                    )
                }
            }
        ) { padding ->
            AnimatedContent(destination, label = "destination") { current ->
                when (current) {
                    Destination.HOME -> HomeScreen(dashboard, transactions, cheques, Modifier.padding(padding))
                    Destination.TRANSACTIONS -> TransactionsScreen(transactions, Modifier.padding(padding), { entrySheet = EntrySheet.TRANSACTION }, vm::deleteTransaction)
                    Destination.CHEQUES -> ChequesScreen(cheques, Modifier.padding(padding), { entrySheet = EntrySheet.CHEQUE }, vm::settleCheque, vm::deleteCheque)
                    Destination.PEOPLE -> PeopleScreen(people, Modifier.padding(padding), { entrySheet = EntrySheet.PERSON }, vm::archivePerson)
                    Destination.MORE -> MoreScreen(
                        transactions = transactions,
                        categories = categories,
                        modifier = Modifier.padding(padding),
                        onAddCategory = { entrySheet = EntrySheet.CATEGORY },
                        onRemoveCategory = vm::removeCategory,
                        onExport = { csvLauncher.launch("تراکنش‌ها-${System.currentTimeMillis()}.csv") },
                        onBackup = { backupLauncher.launch("پشتیبان-حسابداری-${System.currentTimeMillis()}.json") },
                        onRestore = { restoreLauncher.launch(arrayOf("application/json", "text/plain")) }
                    )
                }
            }
        }

        when (entrySheet) {
            EntrySheet.TRANSACTION -> TransactionSheet(categories, people, { entrySheet = null }) { vm.addTransaction(it); entrySheet = null }
            EntrySheet.CHEQUE -> ChequeSheet(people, { entrySheet = null }) { vm.addCheque(it); entrySheet = null }
            EntrySheet.PERSON -> PersonSheet({ entrySheet = null }) { vm.addPerson(it); entrySheet = null }
            EntrySheet.CATEGORY -> CategorySheet({ entrySheet = null }) { vm.addCategory(it); entrySheet = null }
            null -> Unit
        }

        restorePreview?.let { backup ->
            AlertDialog(
                onDismissRequest = { restorePreview = null },
                icon = { Icon(Icons.Outlined.Restore, null) },
                title = { Text("بازیابی نسخه پشتیبان؟") },
                text = {
                    Text(
                        "این فایل شامل ${backup.transactions.size.toString().toPersianDigits()} تراکنش، " +
                            "${backup.cheques.size.toString().toPersianDigits()} چک، " +
                            "${backup.people.size.toString().toPersianDigits()} شخص و " +
                            "${backup.categories.size.toString().toPersianDigits()} دسته است. داده‌های فعلی جایگزین می‌شوند."
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        restorePreview = null
                        vm.restore(backup) { result ->
                            notify(if (result.isSuccess) "بازیابی با موفقیت انجام شد" else result.exceptionOrNull()?.message ?: "بازیابی ناموفق بود")
                        }
                    }) { Text("بازیابی") }
                },
                dismissButton = { TextButton(onClick = { restorePreview = null }) { Text("انصراف") } }
            )
        }
    }
}
