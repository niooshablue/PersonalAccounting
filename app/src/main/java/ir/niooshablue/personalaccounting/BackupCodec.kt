package ir.niooshablue.personalaccounting

import org.json.JSONArray
import org.json.JSONObject

object BackupCodec {
    fun encode(data: BackupData): String = JSONObject().apply {
        put("format", "personal-accounting-backup")
        put("version", data.version)
        put("createdAt", data.createdAt)
        put("categories", JSONArray().apply { data.categories.forEach { put(categoryToJson(it)) } })
        put("people", JSONArray().apply { data.people.forEach { put(personToJson(it)) } })
        put("transactions", JSONArray().apply { data.transactions.forEach { put(transactionToJson(it)) } })
        put("cheques", JSONArray().apply { data.cheques.forEach { put(chequeToJson(it)) } })
    }.toString(2)

    fun decode(text: String): BackupData {
        val root = JSONObject(text)
        require(root.optString("format") == "personal-accounting-backup") { "قالب فایل پشتیبان معتبر نیست" }
        val version = root.optInt("version", 0)
        require(version in 1..2) { "نسخه فایل پشتیبان پشتیبانی نمی‌شود" }
        return BackupData(
            version = version,
            createdAt = root.optLong("createdAt", System.currentTimeMillis()),
            categories = root.getJSONArray("categories").mapObjects(::jsonToCategory),
            people = root.getJSONArray("people").mapObjects(::jsonToPerson),
            transactions = root.getJSONArray("transactions").mapObjects(::jsonToTransaction),
            cheques = root.getJSONArray("cheques").mapObjects(::jsonToCheque)
        )
    }

    private fun categoryToJson(v: Category) = JSONObject().apply {
        put("id", v.id); put("name", v.name); put("type", v.type.name); put("active", v.active)
    }
    private fun personToJson(v: Person) = JSONObject().apply {
        put("id", v.id); put("name", v.name); put("phone", v.phone); put("note", v.note); put("archived", v.archived)
    }
    private fun transactionToJson(v: Transaction) = JSONObject().apply {
        put("id", v.id); put("title", v.title); put("amount", v.amount); put("type", v.type.name)
        put("category", v.category); put("person", v.person); put("date", v.date); put("note", v.note)
        put("currency", v.currency); putNullable("categoryId", v.categoryId); putNullable("personId", v.personId)
    }
    private fun chequeToJson(v: Cheque) = JSONObject().apply {
        put("id", v.id); put("title", v.title); put("amount", v.amount); put("dueDate", v.dueDate)
        put("bank", v.bank); put("number", v.number); put("person", v.person); put("status", v.status.name)
        put("note", v.note); put("chequeType", v.chequeType.name); putNullable("personId", v.personId)
        put("statusChangedAt", v.statusChangedAt); putNullable("settlementTransactionId", v.settlementTransactionId)
    }

    private fun jsonToCategory(o: JSONObject) = Category(o.getLong("id"), o.getString("name"), TxType.valueOf(o.getString("type")), o.optBoolean("active", true))
    private fun jsonToPerson(o: JSONObject) = Person(o.getLong("id"), o.getString("name"), o.optString("phone"), o.optString("note"), o.optBoolean("archived"))
    private fun jsonToTransaction(o: JSONObject) = Transaction(
        id = o.getLong("id"), title = o.getString("title"), amount = o.getLong("amount"),
        type = TxType.valueOf(o.getString("type")), category = o.optString("category"), person = o.optString("person"),
        date = o.getLong("date"), note = o.optString("note"), currency = o.optString("currency", "TOMAN"),
        categoryId = o.optNullableLong("categoryId"), personId = o.optNullableLong("personId")
    )
    private fun jsonToCheque(o: JSONObject) = Cheque(
        id = o.getLong("id"), title = o.getString("title"), amount = o.getLong("amount"), dueDate = o.getLong("dueDate"),
        bank = o.optString("bank"), number = o.optString("number"), person = o.optString("person"),
        status = runCatching { ChequeStatus.valueOf(o.optString("status")) }.getOrDefault(ChequeStatus.PENDING),
        note = o.optString("note"), chequeType = runCatching { ChequeType.valueOf(o.optString("chequeType")) }.getOrDefault(ChequeType.RECEIVABLE),
        personId = o.optNullableLong("personId"), statusChangedAt = o.optLong("statusChangedAt"),
        settlementTransactionId = o.optNullableLong("settlementTransactionId")
    )

    private fun JSONObject.putNullable(key: String, value: Long?) { if (value == null) put(key, JSONObject.NULL) else put(key, value) }
    private fun JSONObject.optNullableLong(key: String): Long? = if (!has(key) || isNull(key)) null else getLong(key)
    private fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> = (0 until length()).map { transform(getJSONObject(it)) }
}
