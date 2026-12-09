package ir.niooshablue.personalaccounting

import android.content.Context
import android.net.Uri
import java.io.BufferedWriter
import java.io.OutputStreamWriter

object ExportTools {
    fun writeCsv(context: Context, uri: Uri, transactions: List<Transaction>) {
        context.contentResolver.openOutputStream(uri, "w")?.use { output ->
            BufferedWriter(OutputStreamWriter(output, Charsets.UTF_8)).use { writer ->
                writer.write("\uFEFF")
                writer.appendLine("عنوان,مبلغ,نوع,دسته,شخص,تاریخ شمسی,یادداشت")
                transactions.forEach { tx ->
                    writer.appendLine(
                        listOf(
                            tx.title,
                            tx.amount.toString(),
                            if (tx.type == TxType.INCOME) "دریافت" else "پرداخت",
                            tx.category,
                            tx.person,
                            tx.date.jalaliLabel(),
                            tx.note
                        ).joinToString(",") { csvCell(it) }
                    )
                }
            }
        } ?: error("امکان ساخت فایل CSV وجود ندارد")
    }

    fun writeBackup(context: Context, uri: Uri, data: BackupData) {
        context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use {
            it.write(BackupCodec.encode(data))
        } ?: error("امکان ساخت فایل پشتیبان وجود ندارد")
    }

    fun readBackup(context: Context, uri: Uri): BackupData {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: error("فایل پشتیبان قابل خواندن نیست")
        return BackupCodec.decode(text)
    }

    private fun csvCell(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}
