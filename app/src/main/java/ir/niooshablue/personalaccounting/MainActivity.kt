package ir.niooshablue.personalaccounting

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PeopleAlt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AccountingApplication : Application()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AccountingApp() }
    }
}

enum class Page(val title: String) {
    DASHBOARD("خانه"),
    TRANSACTIONS("تراکنش‌ها"),
    CHEQUES("چک‌ها"),
    PEOPLE("اشخاص"),
    CATEGORIES("دسته‌ها"),
    REPORTS("گزارش‌ها")
}

private object AppColors {
    val ink = Color(0xFF152A32)
    val muted = Color(0xFF718187)
    val canvas = Color(0xFFF4F7F6)
    val surface = Color(0xFFFFFFFF)
    val border = Color(0xFFE5ECE9)
    val primary = Color(0xFF176B5B)
    val primaryDark = Color(0xFF104C43)
    val mint = Color(0xFFE6F4EF)
    val green = Color(0xFF168461)
    val greenSoft = Color(0xFFE9F6EF)
    val red = Color(0xFFC85B57)
    val redSoft = Color(0xFFFFEFED)
    val amber = Color(0xFFB47B21)
    val amberSoft = Color(0xFFFFF5DF)
    val blue = Color(0xFF587AA4)
    val blueSoft = Color(0xFFEDF3FA)
    val chart = listOf(
        Color(0xFF176B5B), Color(0xFF4F91A1), Color(0xFFD5A552),
        Color(0xFF9D78A8), Color(0xFF6D8C70), Color(0xFFCC776B)
    )
}

private val moneyFormatter = NumberFormat.getNumberInstance(Locale("fa", "IR"))
fun Long.money(): String = "${moneyFormatter.format(this)} تومان"
fun Long.dateText(): String = SimpleDateFormat("yyyy/MM/dd", Locale("fa", "IR")).format(Date(this))
fun String.amount(): Long {
    val ascii = map { ch ->
        when (ch) {
            in '\u06F0'..'\u06F9' -> ('0'.code + ch.code - '\u06F0'.code).toChar()
            in '\u0660'..'\u0669' -> ('0'.code + ch.code - '\u0660'.code).toChar()
            else -> ch
        }
    }
    return ascii.joinToString("").filter { it.isDigit() || it == '-' }.toLongOrNull() ?: 0L
}

private fun TxType.label(): String = if (this == TxType.INCOME) "دریافتی" else "پرداختی"
private fun ChequeStatus.label(): String = when (this) {
    ChequeStatus.PENDING -> "در انتظار وصول"
    ChequeStatus.CLEARED -> "وصول‌شده"
    ChequeStatus.BOUNCED -> "برگشت‌خورده"
    ChequeStatus.CANCELLED -> "لغوشده"
}

@Composable
fun AccountingApp(vm: AccountingViewModel = viewModel()) {
    var page by remember { mutableStateOf(Page.DASHBOARD) }
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = AppColors.primary,
            onPrimary = Color.White,
            secondary = AppColors.green,
            background = AppColors.canvas,
            surface = AppColors.surface,
            onSurface = AppColors.ink,
            error = AppColors.red
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                containerColor = AppColors.canvas,
                bottomBar = {
                    NavigationBar(
                        containerColor = AppColors.surface,
                        tonalElevation = 0.dp
                    ) {
                        val destinations = listOf(
                            Page.DASHBOARD to Icons.Default.Home,
                            Page.TRANSACTIONS to Icons.Default.ReceiptLong,
                            Page.CHEQUES to Icons.Default.AccountBalanceWallet,
                            Page.PEOPLE to Icons.Default.PeopleAlt,
                            Page.REPORTS to Icons.Default.BarChart
                        )
                        destinations.forEach { (destination, icon) ->
                            NavigationBarItem(
                                selected = page == destination,
                                onClick = { page = destination },
                                icon = { Icon(icon, contentDescription = destination.title) },
                                label = { Text(destination.title, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AppColors.primary,
                                    selectedTextColor = AppColors.primary,
                                    indicatorColor = AppColors.mint,
                                    unselectedIconColor = AppColors.muted,
                                    unselectedTextColor = AppColors.muted
                                )
                            )
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when (page) {
                        Page.DASHBOARD -> Dashboard(vm, go = { page = it })
                        Page.TRANSACTIONS -> TransactionsScreen(vm)
                        Page.CHEQUES -> ChequesScreen(vm)
                        Page.PEOPLE -> PeopleScreen(vm)
                        Page.CATEGORIES -> CategoriesScreen(vm)
                        Page.REPORTS -> ReportsScreen(vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun Dashboard(vm: AccountingViewModel, go: (Page) -> Unit) {
    val transactions by vm.transactions.collectAsState()
    val cheques by vm.cheques.collectAsState()
    val income = transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expense = transactions.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val balance = income - expense
    val pending = cheques.filter { it.status == ChequeStatus.PENDING }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("سلام، خوش آمدید", color = AppColors.muted, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(3.dp))
                    Text("حسابداری شخصی", color = AppColors.ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                IconBadge(icon = Icons.Default.Wallet, tint = AppColors.primary, background = AppColors.mint, size = 48.dp)
            }
        }
        item { BalanceHero(balance, transactionCount = transactions.size) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                FinanceStatCard("دریافتی‌ها", income.money(), AppColors.green, AppColors.greenSoft, Icons.Default.ArrowDownward, Modifier.weight(1f))
                FinanceStatCard("پرداختی‌ها", expense.money(), AppColors.red, AppColors.redSoft, Icons.Default.ArrowUpward, Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("دسترسی سریع", color = AppColors.ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("ثبت آسان", color = AppColors.muted, style = MaterialTheme.typography.labelMedium)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuickAction("تراکنش", Icons.Default.SwapHoriz, AppColors.primary, AppColors.mint, Modifier.weight(1f)) { go(Page.TRANSACTIONS) }
                QuickAction("چک جدید", Icons.Default.ReceiptLong, AppColors.amber, AppColors.amberSoft, Modifier.weight(1f)) { go(Page.CHEQUES) }
                QuickAction("دسته‌ها", Icons.Default.Category, AppColors.blue, AppColors.blueSoft, Modifier.weight(1f)) { go(Page.CATEGORIES) }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("آخرین تراکنش‌ها", color = AppColors.ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("نمایی از فعالیت‌های مالی اخیر", color = AppColors.muted, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { go(Page.TRANSACTIONS) }) { Text("مشاهده همه") }
            }
        }
        if (transactions.isEmpty()) {
            item { EmptyState("هنوز تراکنشی ثبت نشده", "اولین دریافت یا پرداخت خود را ثبت کنید.", Icons.Default.ReceiptLong, action = { go(Page.TRANSACTIONS) }) }
        } else {
            items(transactions.take(4), key = { "tx-${it.id}" }) { transaction ->
                TransactionCard(transaction)
            }
        }
        item {
            SectionHeader("چک‌های در جریان", "${pending.size} مورد")
        }
        item {
            PendingChequeSummary(pending) { go(Page.CHEQUES) }
        }
    }
}

@Composable
private fun BalanceHero(balance: Long, transactionCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(AppColors.primary, AppColors.primaryDark)))
            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconBadge(icon = Icons.Default.AccountBalanceWallet, tint = Color.White, background = Color.White.copy(alpha = 0.14f), size = 42.dp)
                    Column {
                        Text("مانده کل", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.bodyMedium)
                        Text("نمای کلی حساب شما", color = Color.White.copy(alpha = 0.62f), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text("این دستگاه", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    NumberFormat.getNumberInstance(Locale("fa", "IR")).format(balance),
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("تومان", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("بر اساس مجموع دریافت‌ها و پرداخت‌ها", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                Text("$transactionCount تراکنش", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FinanceStatCard(title: String, value: String, tint: Color, tintBg: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = AppColors.surface,
        border = BorderStroke(1.dp, AppColors.border)
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(title, color = AppColors.muted, style = MaterialTheme.typography.labelMedium)
                IconBadge(icon, tint, tintBg, 34.dp)
            }
            Text(value, color = AppColors.ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuickAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, tintBg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = AppColors.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, AppColors.border)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.padding(vertical = 14.dp, horizontal = 5.dp)) {
            IconBadge(icon, tint, tintBg, 40.dp)
            Text(title, color = AppColors.ink, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun IconBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, background: Color, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(title, color = AppColors.ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        if (trailing != null) Text(trailing, color = AppColors.muted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ScreenHeading(title: String, subtitle: String, action: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, color = AppColors.ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = AppColors.muted, style = MaterialTheme.typography.bodySmall)
        }
        action?.invoke()
    }
}

@Composable
private fun TransactionCard(transaction: Transaction, onDelete: (() -> Unit)? = null) {
    val income = transaction.type == TxType.INCOME
    val tint = if (income) AppColors.green else AppColors.red
    val soft = if (income) AppColors.greenSoft else AppColors.redSoft
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AppColors.surface,
        border = BorderStroke(1.dp, AppColors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(if (income) Icons.Default.CallMade else Icons.Default.ArrowUpward, tint, soft, 42.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(transaction.title.ifBlank { transaction.type.label() }, color = AppColors.ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(transaction.category.ifBlank { "بدون دسته" }, transaction.date.dateText()).joinToString("  •  "),
                    color = AppColors.muted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    (if (income) "+" else "−") + NumberFormat.getNumberInstance(Locale("fa", "IR")).format(transaction.amount),
                    color = tint,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
                Text("تومان", color = AppColors.muted, style = MaterialTheme.typography.labelSmall)
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف تراکنش", tint = AppColors.muted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun PendingChequeSummary(pending: List<Cheque>, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = AppColors.surface,
        border = BorderStroke(1.dp, AppColors.border)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(Icons.Default.ReceiptLong, AppColors.amber, AppColors.amberSoft, 44.dp)
            Column(Modifier.weight(1f)) {
                Text(if (pending.isEmpty()) "چک بازی ندارید" else "مبلغ چک‌های در جریان", color = AppColors.ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(if (pending.isEmpty()) "وضعیت چک‌ها را از این بخش مدیریت کنید" else "${pending.size} چک در انتظار وصول", color = AppColors.muted, style = MaterialTheme.typography.labelSmall)
            }
            if (pending.isNotEmpty()) {
                Text(pending.sumOf { it.amount }.money(), color = AppColors.amber, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 2)
            } else {
                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = AppColors.muted)
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: (() -> Unit)? = null, actionLabel: String = "شروع کنید") {
    Surface(color = AppColors.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, AppColors.border), modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 20.dp, vertical = 26.dp)) {
            IconBadge(icon, AppColors.primary, AppColors.mint, 54.dp)
            Text(title, color = AppColors.ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(message, color = AppColors.muted, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            if (action != null) {
                FilledTonalButton(onClick = action, colors = ButtonDefaults.filledTonalButtonColors(containerColor = AppColors.mint, contentColor = AppColors.primary)) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun TransactionsScreen(vm: AccountingViewModel) {
    val data by vm.transactions.collectAsState()
    var addDialog by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<TxType?>(null) }
    val filtered = data.filter { transaction ->
        (filter == null || transaction.type == filter) &&
            (query.isBlank() || listOf(transaction.title, transaction.category, transaction.person, transaction.note).any { it.contains(query, ignoreCase = true) })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeading("تراکنش‌ها", "مدیریت دریافت‌ها و پرداخت‌های شما") {
                IconButton(onClick = { addDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "ثبت تراکنش", tint = AppColors.primary)
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جست‌وجوی عنوان، دسته یا شخص") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AppColors.muted) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("همه") })
                FilterChip(selected = filter == TxType.INCOME, onClick = { filter = TxType.INCOME }, label = { Text("دریافتی") })
                FilterChip(selected = filter == TxType.EXPENSE, onClick = { filter = TxType.EXPENSE }, label = { Text("پرداختی") })
            }
        }
        item { SectionHeader("فهرست تراکنش‌ها", "${filtered.size} مورد") }
        if (filtered.isEmpty()) {
            item { EmptyState("موردی پیدا نشد", "جست‌وجو یا فیلتر را تغییر دهید، یا یک تراکنش جدید ثبت کنید.", Icons.Default.ReceiptLong, { addDialog = true }, "ثبت تراکنش") }
        } else {
            items(filtered, key = { "transaction-${it.id}" }) { transaction ->
                TransactionCard(transaction) { vm.deleteTransaction(transaction) }
            }
        }
    }
    if (addDialog) TransactionDialog(close = { addDialog = false }) { vm.addTransaction(it); addDialog = false }
}

@Composable
private fun ChequesScreen(vm: AccountingViewModel) {
    val data by vm.cheques.collectAsState()
    var addDialog by remember { mutableStateOf(false) }
    val pending = data.filter { it.status == ChequeStatus.PENDING }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeading("مدیریت چک‌ها", "سررسیدها و وضعیت وصول را پیگیری کنید") {
                IconButton(onClick = { addDialog = true }) { Icon(Icons.Default.Add, contentDescription = "ثبت چک", tint = AppColors.primary) }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = AppColors.amberSoft, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("در انتظار وصول", color = AppColors.amber, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(4.dp))
                        Text("${pending.size} چک", color = AppColors.ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(pending.sumOf { it.amount }.money(), color = AppColors.amber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { SectionHeader("همه چک‌ها", "${data.size} مورد") }
        if (data.isEmpty()) {
            item { EmptyState("هنوز چکی ثبت نشده", "چک‌های مدت‌دار خود را ثبت کنید تا سررسیدشان را فراموش نکنید.", Icons.Default.AccountBalanceWallet, { addDialog = true }, "ثبت چک") }
        } else {
            items(data, key = { "cheque-${it.id}" }) { cheque ->
                ChequeCard(
                    cheque = cheque,
                    onClear = { vm.updateCheque(cheque.copy(status = ChequeStatus.CLEARED)) },
                    onDelete = { vm.deleteCheque(cheque) }
                )
            }
        }
    }
    if (addDialog) ChequeDialog(close = { addDialog = false }) { vm.addCheque(it); addDialog = false }
}

@Composable
private fun ChequeCard(cheque: Cheque, onClear: () -> Unit, onDelete: () -> Unit) {
    val (tint, soft) = when (cheque.status) {
        ChequeStatus.PENDING -> AppColors.amber to AppColors.amberSoft
        ChequeStatus.CLEARED -> AppColors.green to AppColors.greenSoft
        ChequeStatus.BOUNCED -> AppColors.red to AppColors.redSoft
        ChequeStatus.CANCELLED -> AppColors.muted to AppColors.canvas
    }
    Surface(shape = RoundedCornerShape(22.dp), color = AppColors.surface, border = BorderStroke(1.dp, AppColors.border), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(Icons.Default.AccountBalanceWallet, tint, soft, 44.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(cheque.title, color = AppColors.ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOf(cheque.bank.ifBlank { "بدون نام بانک" }, cheque.person.ifBlank { "بدون طرف حساب" }).joinToString("  •  "), color = AppColors.muted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(cheque.amount.money(), color = AppColors.ink, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("سررسید ${cheque.dueDate.dateText()}", color = AppColors.muted, style = MaterialTheme.typography.labelSmall)
                    Text(cheque.status.label(), color = tint, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (cheque.status == ChequeStatus.PENDING) {
                        TextButton(onClick = onClear) {
                            Icon(Icons.Default.Done, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("وصول شد")
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف چک", tint = AppColors.muted, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PeopleScreen(vm: AccountingViewModel) {
    val people by vm.people.collectAsState()
    var addDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeading("اشخاص", "طرف‌حساب‌ها و مخاطبان مالی") {
                IconButton(onClick = { addDialog = true }) { Icon(Icons.Default.Add, contentDescription = "افزودن شخص", tint = AppColors.primary) }
            }
        }
        item { SectionHeader("فهرست اشخاص", "${people.size} نفر") }
        if (people.isEmpty()) {
            item { EmptyState("فهرست شما خالی است", "اشخاص مرتبط با دریافت‌ها و پرداخت‌ها را اینجا نگه دارید.", Icons.Default.PeopleAlt, { addDialog = true }, "افزودن شخص") }
        } else {
            items(people, key = { "person-${it.id}" }) { person ->
                Surface(shape = RoundedCornerShape(20.dp), color = AppColors.surface, border = BorderStroke(1.dp, AppColors.border), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconBadge(Icons.Default.Person, AppColors.blue, AppColors.blueSoft, 44.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(person.name, color = AppColors.ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(listOf(person.phone, person.note).filter { it.isNotBlank() }.ifEmpty { listOf("بدون توضیحات") }.joinToString("  •  "), color = AppColors.muted, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { vm.deletePerson(person) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف شخص", tint = AppColors.muted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
    if (addDialog) PersonDialog(close = { addDialog = false }) { vm.addPerson(it); addDialog = false }
}

@Composable
private fun CategoriesScreen(vm: AccountingViewModel) {
    val categories by vm.categories.collectAsState()
    var addDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeading("دسته‌بندی‌ها", "تراکنش‌ها را مرتب و قابل‌پیگیری کنید") {
                IconButton(onClick = { addDialog = true }) { Icon(Icons.Default.Add, contentDescription = "افزودن دسته", tint = AppColors.primary) }
            }
        }
        item { SectionHeader("دسته‌های شما", "${categories.size} دسته") }
        if (categories.isEmpty()) {
            item { EmptyState("دسته‌ای ثبت نشده", "برای دسته‌بندی دریافت‌ها و پرداخت‌ها، اولین مورد را بسازید.", Icons.Default.Category, { addDialog = true }, "افزودن دسته") }
        } else {
            items(categories, key = { "category-${it.id}" }) { category ->
                val income = category.type == TxType.INCOME
                Surface(shape = RoundedCornerShape(18.dp), color = AppColors.surface, border = BorderStroke(1.dp, AppColors.border), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 15.dp, end = 8.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconBadge(Icons.Default.Category, if (income) AppColors.green else AppColors.blue, if (income) AppColors.greenSoft else AppColors.blueSoft, 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(category.name, color = AppColors.ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(category.type.label(), color = AppColors.muted, style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { vm.deleteCategory(category) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف دسته", tint = AppColors.muted)
                        }
                    }
                }
            }
        }
    }
    if (addDialog) CategoryDialog(close = { addDialog = false }) { vm.addCategory(it); addDialog = false }
}

@Composable
private fun ReportsScreen(vm: AccountingViewModel) {
    val transactions by vm.transactions.collectAsState()
    val cheques by vm.cheques.collectAsState()
    val context = LocalContext.current
    val income = transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expenses = transactions.filter { it.type == TxType.EXPENSE }
    val totalExpense = expenses.sumOf { it.amount }
    val grouped = expenses.groupBy { it.category.ifBlank { "بدون دسته" } }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }
    val maxValue = grouped.maxOfOrNull { it.second } ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeading("گزارش مالی", "خلاصه‌ای روشن از دریافت‌ها و هزینه‌ها") {
                IconButton(onClick = { exportCsv(context, transactions, cheques) }) {
                    Icon(Icons.Default.FileDownload, contentDescription = "خروجی CSV", tint = AppColors.primary)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                FinanceStatCard("مجموع دریافتی", income.money(), AppColors.green, AppColors.greenSoft, Icons.Default.ArrowDownward, Modifier.weight(1f))
                FinanceStatCard("مجموع پرداختی", totalExpense.money(), AppColors.red, AppColors.redSoft, Icons.Default.ArrowUpward, Modifier.weight(1f))
            }
        }
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = AppColors.surface, border = BorderStroke(1.dp, AppColors.border), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("هزینه بر اساس دسته", color = AppColors.ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("مقایسه سهم هر دسته از پرداختی‌ها", color = AppColors.muted, style = MaterialTheme.typography.labelSmall)
                    }
                    if (grouped.isEmpty()) {
                        Text("با ثبت پرداختی‌ها، گزارش دسته‌بندی‌شده در اینجا نمایش داده می‌شود.", color = AppColors.muted, style = MaterialTheme.typography.bodySmall)
                    } else {
                        grouped.forEachIndexed { index, (name, amount) ->
                            CategorySpendRow(name, amount, totalExpense, maxValue, AppColors.chart[index % AppColors.chart.size])
                        }
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = AppColors.primaryDark, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBadge(Icons.Default.FileDownload, Color.White, Color.White.copy(alpha = 0.13f), 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text("داده‌ها همراه خودتان", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Text("دریافت فایل CSV سازگار با Excel", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                    }
                    Button(onClick = { exportCsv(context, transactions, cheques) }, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AppColors.primaryDark)) {
                        Text("خروجی")
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySpendRow(name: String, amount: Long, total: Long, max: Long, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                Text(name, color = AppColors.ink, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("${amount.money()}  ·  ${if (total > 0) (amount * 100 / total) else 0}%", color = AppColors.muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(AppColors.canvas)) {
            val fraction = if (max > 0L) (amount.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth(fraction).height(8.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun TransactionDialog(close: () -> Unit, save: (Transaction) -> Unit) {
    var title by remember { mutableStateOf("") }
    var sum by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var person by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("ثبت تراکنش جدید", color = AppColors.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TxType.EXPENSE, onClick = { type = TxType.EXPENSE }, label = { Text("پرداختی") })
                    FilterChip(selected = type == TxType.INCOME, onClick = { type = TxType.INCOME }, label = { Text("دریافتی") })
                }
                OutlinedTextField(title, { title = it }, label = { Text("عنوان تراکنش") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(sum, { sum = it }, label = { Text("مبلغ به تومان") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number), shape = RoundedCornerShape(16.dp))
                OutlinedTextField(category, { category = it }, label = { Text("دسته‌بندی (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(person, { person = it }, label = { Text("طرف حساب (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(note, { note = it }, label = { Text("توضیحات (اختیاری)") }, modifier = Modifier.fillMaxWidth(), minLines = 2, shape = RoundedCornerShape(16.dp))
            }
        },
        confirmButton = {
            Button(onClick = { save(Transaction(title = title.trim(), amount = sum.amount(), type = type, category = category.trim(), person = person.trim(), note = note.trim())) }, enabled = title.isNotBlank() && sum.amount() > 0) { Text("ذخیره تراکنش") }
        },
        dismissButton = { TextButton(onClick = close) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
        containerColor = AppColors.surface
    )
}

@Composable
private fun ChequeDialog(close: () -> Unit, save: (Cheque) -> Unit) {
    var title by remember { mutableStateOf("") }
    var sum by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var person by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("۳۰") }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("ثبت چک جدید", color = AppColors.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("عنوان چک") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(sum, { sum = it }, label = { Text("مبلغ به تومان") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number), shape = RoundedCornerShape(16.dp))
                OutlinedTextField(bank, { bank = it }, label = { Text("نام بانک") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(number, { number = it }, label = { Text("شماره چک") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(person, { person = it }, label = { Text("طرف حساب") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(days, { days = it }, label = { Text("روز تا سررسید") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number), shape = RoundedCornerShape(16.dp))
            }
        },
        confirmButton = {
            Button(onClick = {
                val due = System.currentTimeMillis() + days.amount().coerceAtLeast(1) * 86_400_000L
                save(Cheque(title = title.trim(), amount = sum.amount(), bank = bank.trim(), number = number.trim(), person = person.trim(), dueDate = due))
            }, enabled = title.isNotBlank() && sum.amount() > 0) { Text("ذخیره چک") }
        },
        dismissButton = { TextButton(onClick = close) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
        containerColor = AppColors.surface
    )
}

@Composable
private fun PersonDialog(close: () -> Unit, save: (Person) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("افزودن شخص", color = AppColors.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("نام") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(phone, { phone = it }, label = { Text("شماره تماس") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone), shape = RoundedCornerShape(16.dp))
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت") }, modifier = Modifier.fillMaxWidth(), minLines = 2, shape = RoundedCornerShape(16.dp))
            }
        },
        confirmButton = { Button(onClick = { save(Person(name = name.trim(), phone = phone.trim(), note = note.trim())) }, enabled = name.isNotBlank()) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = close) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
        containerColor = AppColors.surface
    )
}

@Composable
private fun CategoryDialog(close: () -> Unit, save: (Category) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("دسته‌بندی جدید", color = AppColors.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("نام دسته") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp))
                Text("نوع دسته", color = AppColors.muted, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TxType.EXPENSE, onClick = { type = TxType.EXPENSE }, label = { Text("پرداختی") })
                    FilterChip(selected = type == TxType.INCOME, onClick = { type = TxType.INCOME }, label = { Text("دریافتی") })
                }
            }
        },
        confirmButton = { Button(onClick = { save(Category(name = name.trim(), type = type)) }, enabled = name.isNotBlank()) { Text("ذخیره دسته") } },
        dismissButton = { TextButton(onClick = close) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
        containerColor = AppColors.surface
    )
}

fun exportCsv(context: Context, tx: List<Transaction>, checks: List<Cheque>) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, "personal-accounting.csv")
    fun row(values: List<String>) = values.joinToString(",") { value -> "\"${value.replace("\"", "\"\"")}\"" }
    val rows = buildList {
        add(row(listOf("نوع", "عنوان", "مبلغ", "دسته", "طرف حساب", "تاریخ", "وضعیت")))
        tx.forEach { transaction ->
            add(row(listOf(transaction.type.label(), transaction.title, transaction.amount.toString(), transaction.category, transaction.person, transaction.date.dateText(), "")))
        }
        checks.forEach { cheque ->
            add(row(listOf("چک", cheque.title, cheque.amount.toString(), cheque.bank, cheque.person, cheque.dueDate.dateText(), cheque.status.label())))
        }
    }
    file.writeText("\uFEFF" + rows.joinToString("\n"), Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "خروجی حسابداری"))
}
