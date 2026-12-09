package ir.niooshablue.personalaccounting

data class CategoryReportRow(
    val name: String,
    val amount: Long,
    val share: Float
)

data class FinancialReport(
    val income: Long,
    val expense: Long,
    val net: Long,
    val expenseByCategory: List<CategoryReportRow>
)

fun buildFinancialReport(transactions: List<Transaction>): FinancialReport {
    val income = transactions.asSequence().filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val expenseTransactions = transactions.filter { it.type == TxType.EXPENSE }
    val expense = expenseTransactions.sumOf { it.amount }
    val rows = expenseTransactions
        .groupBy { it.category.ifBlank { "بدون دسته" } }
        .map { (name, values) ->
            val amount = values.sumOf { it.amount }
            CategoryReportRow(name, amount, if (expense == 0L) 0f else amount.toFloat() / expense.toFloat())
        }
        .sortedByDescending { it.amount }
    return FinancialReport(income, expense, income - expense, rows)
}
