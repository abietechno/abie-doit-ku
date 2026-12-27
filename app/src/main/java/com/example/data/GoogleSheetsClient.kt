package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class RemoteSnapshot(
    val spreadsheetName: String,
    val transactions: List<TransactionEntity>,
    val categories: List<CategoryEntity>,
    val pockets: List<PocketEntity>,
    val members: List<FamilyMemberEntity>
)

data class PingResult(
    val spreadsheetName: String,
    val serverTime: String
)

class GoogleSheetsClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(35, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private fun validateUrl(rawUrl: String): String {
        val url = rawUrl.trim()
        require(url.startsWith("https://script.google.com/")) {
            "URL harus diawali https://script.google.com/..."
        }
        return url
    }

    suspend fun ping(rawUrl: String, token: String): Result<PingResult> = withContext(Dispatchers.IO) {
        runCatching {
            val base = validateUrl(rawUrl)
            val sep = if (base.contains("?")) "&" else "?"
            val encodedToken = URLEncoder.encode(token.trim(), "UTF-8")
            val fullUrl = "${base}${sep}action=ping&token=$encodedToken"
            val request = Request.Builder().url(fullUrl).get().build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: gagal menghubungi Apps Script")
                }
                val json = parseJsonOrThrow(text)
                if (!json.optBoolean("ok", false)) {
                    error(json.optString("error", "Respons tidak valid dari Google Sheets"))
                }
                PingResult(
                    spreadsheetName = json.optString("spreadsheetName", "Google Spreadsheet"),
                    serverTime = json.optString("serverTime", "")
                )
            }
        }
    }

    suspend fun pushAll(
        rawUrl: String,
        token: String,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        pockets: List<PocketEntity>,
        members: List<FamilyMemberEntity>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = validateUrl(rawUrl)
            val payload = JSONObject().apply {
                put("action", "syncAll")
                put("token", token.trim())
                put("transactions", JSONArray().apply {
                    transactions.forEach { put(txToJson(it)) }
                })
                put("categories", JSONArray().apply {
                    categories.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("type", c.type)
                            put("iconKey", c.iconKey)
                            put("colorKey", c.colorKey)
                            put("monthlyBudget", c.monthlyBudget)
                        })
                    }
                })
                put("pockets", JSONArray().apply {
                    pockets.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("accountLabel", p.accountLabel)
                            put("initialBalance", p.initialBalance)
                            put("goalAmount", p.goalAmount)
                            put("colorKey", p.colorKey)
                            put("iconKey", p.iconKey)
                        })
                    }
                })
                put("members", JSONArray().apply {
                    members.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("name", m.name)
                            put("role", m.role)
                        })
                    }
                })
            }
            val responseJson = postJson(url, payload)
            responseJson.optString("spreadsheetName", "Google Spreadsheet")
        }
    }

    suspend fun pullAll(rawUrl: String, token: String): Result<RemoteSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val base = validateUrl(rawUrl)
            val sep = if (base.contains("?")) "&" else "?"
            val encodedToken = URLEncoder.encode(token.trim(), "UTF-8")
            val fullUrl = "${base}${sep}action=pullAll&token=$encodedToken"
            val request = Request.Builder().url(fullUrl).get().build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: gagal menarik data dari Sheets")
                }
                val json = parseJsonOrThrow(text)
                if (!json.optBoolean("ok", false)) {
                    error(json.optString("error", "Gagal membaca data dari Sheets"))
                }
                val txs = mutableListOf<TransactionEntity>()
                val txArr = json.optJSONArray("transactions") ?: JSONArray()
                for (i in 0 until txArr.length()) {
                    val o = txArr.getJSONObject(i)
                    txs.add(
                        TransactionEntity(
                            id = o.optString("id"),
                            dateIso = o.optString("dateIso").take(10),
                            type = o.optString("type", "EXPENSE"),
                            amount = o.optLong("amount", 0L),
                            categoryId = o.optString("categoryId"),
                            categoryName = o.optString("categoryName"),
                            pocketId = o.optString("pocketId"),
                            pocketName = o.optString("pocketName"),
                            memberName = o.optString("memberName"),
                            note = o.optString("note"),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }

                val cats = mutableListOf<CategoryEntity>()
                val catArr = json.optJSONArray("categories") ?: JSONArray()
                for (i in 0 until catArr.length()) {
                    val o = catArr.getJSONObject(i)
                    cats.add(
                        CategoryEntity(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            type = o.optString("type", "EXPENSE"),
                            iconKey = o.optString("iconKey", "TAG"),
                            colorKey = o.optString("colorKey", "AMBER"),
                            monthlyBudget = o.optLong("monthlyBudget", 0L)
                        )
                    )
                }

                val pockets = mutableListOf<PocketEntity>()
                val pArr = json.optJSONArray("pockets") ?: JSONArray()
                for (i in 0 until pArr.length()) {
                    val o = pArr.getJSONObject(i)
                    pockets.add(
                        PocketEntity(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            accountLabel = o.optString("accountLabel"),
                            initialBalance = o.optLong("initialBalance", 0L),
                            goalAmount = o.optLong("goalAmount", 0L),
                            colorKey = o.optString("colorKey", "CYAN"),
                            iconKey = o.optString("iconKey", "WALLET"),
                            sortOrder = i
                        )
                    )
                }

                val members = mutableListOf<FamilyMemberEntity>()
                val mArr = json.optJSONArray("members") ?: JSONArray()
                for (i in 0 until mArr.length()) {
                    val o = mArr.getJSONObject(i)
                    members.add(
                        FamilyMemberEntity(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            role = o.optString("role", "Keluarga")
                        )
                    )
                }

                RemoteSnapshot(
                    spreadsheetName = json.optString("spreadsheetName", "Google Spreadsheet"),
                    transactions = txs.filter { it.id.isNotBlank() && it.dateIso.length == 10 },
                    categories = cats.filter { it.id.isNotBlank() && it.name.isNotBlank() },
                    pockets = pockets.filter { it.id.isNotBlank() && it.name.isNotBlank() },
                    members = members.filter { it.id.isNotBlank() && it.name.isNotBlank() }
                )
            }
        }
    }

    suspend fun upsertTransactionRemote(rawUrl: String, token: String, tx: TransactionEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = validateUrl(rawUrl)
                val payload = JSONObject().apply {
                    put("action", "updateTransaction")
                    put("token", token.trim())
                    put("transaction", txToJson(tx))
                }
                postJson(url, payload)
                Unit
            }
        }

    suspend fun deleteTransactionRemote(rawUrl: String, token: String, txId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = validateUrl(rawUrl)
                val payload = JSONObject().apply {
                    put("action", "deleteTransaction")
                    put("token", token.trim())
                    put("id", txId)
                }
                postJson(url, payload)
                Unit
            }
        }

    suspend fun generateMonthlyReport(rawUrl: String, token: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = validateUrl(rawUrl)
                val payload = JSONObject().apply {
                    put("action", "generateMonthlyReport")
                    put("token", token.trim())
                }
                postJson(url, payload)
                Unit
            }
        }

    private fun postJson(url: String, payload: JSONObject): JSONObject {
        val body = payload.toString().toRequestBody(jsonMediaType)
        val request = Request.Builder().url(url).post(body).build()
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: gagal mengirim data ke Apps Script")
            }
            val json = parseJsonOrThrow(text)
            if (!json.optBoolean("ok", false)) {
                error(json.optString("error", "Apps Script mengembalikan error"))
            }
            return json
        }
    }

    private fun parseJsonOrThrow(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) {
            error("Respons bukan JSON. Pastikan Deploy Web App diatur 'Who has access: Anyone'.")
        }
        return JSONObject(trimmed)
    }

    private fun txToJson(t: TransactionEntity): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("dateIso", t.dateIso)
        put("type", t.type)
        put("amount", t.amount)
        put("categoryId", t.categoryId)
        put("categoryName", t.categoryName)
        put("pocketId", t.pocketId)
        put("pocketName", t.pocketName)
        put("memberName", t.memberName)
        put("note", t.note)
        put("updatedAt", t.updatedAt)
    }
}
