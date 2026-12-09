package ir.niooshablue.personalaccounting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportsTest {
    @Test fun `report totals confirmed transactions and groups expenses`() {
        val report = buildFinancialReport(
            listOf(
                Transaction(title = "حقوق", amount = 20_000_000, type = TxType.INCOME, category = "حقوق"),
                Transaction(title = "خرید", amount = 3_000_000, type = TxType.EXPENSE, category = "خوراک"),
                Transaction(title = "تاکسی", amount = 1_000_000, type = TxType.EXPENSE, category = "رفت‌وآمد"),
                Transaction(title = "رستوران", amount = 2_000_000, type = TxType.EXPENSE, category = "خوراک")
            )
        )
        assertEquals(20_000_000L, report.income)
        assertEquals(6_000_000L, report.expense)
        assertEquals(14_000_000L, report.net)
        assertEquals("خوراک", report.expenseByCategory.first().name)
        assertEquals(5_000_000L, report.expenseByCategory.first().amount)
        assertTrue(report.expenseByCategory.first().share > 0.83f)
    }

    @Test fun `empty report does not divide by zero`() {
        val report = buildFinancialReport(emptyList())
        assertEquals(0L, report.income)
        assertEquals(0L, report.expense)
        assertEquals(0L, report.net)
        assertTrue(report.expenseByCategory.isEmpty())
    }
}
