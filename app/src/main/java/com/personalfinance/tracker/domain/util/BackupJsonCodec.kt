package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.CategoryItem
import com.personalfinance.tracker.domain.model.CategoryScope
import com.personalfinance.tracker.domain.model.DebtDirection
import com.personalfinance.tracker.domain.model.DebtRecord
import com.personalfinance.tracker.domain.model.FavoriteTemplate
import com.personalfinance.tracker.domain.model.RecurringItem
import com.personalfinance.tracker.domain.model.SavingsGoal
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import com.personalfinance.tracker.domain.model.Wallet
import java.time.LocalDate

/**
 * Pure-Kotlin JSON serializer and parser for full Masarifi backups (v1 & v2).
 * Keeps exact Long minor units (never converts currency values through Double) and works
 * in both Android runtime and plain JVM unit tests with zero external JSON libraries.
 */
object BackupJsonCodec {

    fun encode(snapshot: BackupSnapshot): String {
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"schemaVersion\": ${snapshot.schemaVersion},")
        sb.appendLine("  \"exportedAt\": \"${escapeJson(snapshot.exportedAtIso)}\",")
        sb.appendLine("  \"currency\": \"${escapeJson(snapshot.currencyCode)}\",")

        sb.append("  \"budgets\": {")
        val sortedBudgets = snapshot.budgets.entries.sortedBy { it.key }
        if (sortedBudgets.isNotEmpty()) {
            sb.appendLine()
            sortedBudgets.forEachIndexed { index, (key, limitMinor) ->
                val comma = if (index < sortedBudgets.lastIndex) "," else ""
                sb.appendLine("    \"${escapeJson(key)}\": $limitMinor$comma")
            }
            sb.appendLine("  },")
        } else {
            sb.appendLine("},")
        }

        sb.append("  \"wallets\": [")
        if (snapshot.wallets.isNotEmpty()) {
            sb.appendLine()
            snapshot.wallets.forEachIndexed { index, w ->
                val comma = if (index < snapshot.wallets.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"id\": ${w.id},")
                sb.appendLine("      \"name\": \"${escapeJson(w.name)}\",")
                sb.appendLine("      \"iconKey\": \"${escapeJson(w.iconKey)}\",")
                sb.appendLine("      \"colorArgb\": ${w.colorArgb}")
                sb.appendLine("    }$comma")
            }
            sb.appendLine("  ],")
        } else {
            sb.appendLine("],")
        }

        sb.append("  \"customCategories\": [")
        if (snapshot.customCategories.isNotEmpty()) {
            sb.appendLine()
            snapshot.customCategories.forEachIndexed { index, c ->
                val comma = if (index < snapshot.customCategories.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"key\": \"${escapeJson(c.key)}\",")
                sb.appendLine("      \"displayName\": \"${escapeJson(c.displayName)}\",")
                sb.appendLine("      \"colorArgb\": ${c.colorArgb},")
                sb.appendLine("      \"scope\": \"${c.scope.name}\"")
                sb.appendLine("    }$comma")
            }
            sb.appendLine("  ],")
        } else {
            sb.appendLine("],")
        }

        sb.append("  \"recurringItems\": [")
        if (snapshot.recurringItems.isNotEmpty()) {
            sb.appendLine()
            snapshot.recurringItems.forEachIndexed { index, r ->
                val comma = if (index < snapshot.recurringItems.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"title\": \"${escapeJson(r.title)}\",")
                sb.appendLine("      \"type\": \"${r.type.name}\",")
                sb.appendLine("      \"amountMinorUnits\": ${r.amountMinorUnits},")
                sb.appendLine("      \"categoryKey\": \"${escapeJson(r.categoryKey)}\",")
                sb.appendLine("      \"walletId\": ${r.walletId},")
                sb.appendLine("      \"dayOfMonth\": ${r.dayOfMonth},")
                sb.appendLine("      \"note\": \"${escapeJson(r.note)}\",")
                val lastLoggedJson = r.lastLoggedYearMonth?.let { "\"${escapeJson(it)}\"" } ?: "null"
                sb.appendLine("      \"lastLoggedYearMonth\": $lastLoggedJson")
                sb.appendLine("    }$comma")
            }
            sb.appendLine("  ],")
        } else {
            sb.appendLine("],")
        }

        sb.append("  \"savingsGoals\": [")
        if (snapshot.savingsGoals.isNotEmpty()) {
            sb.appendLine()
            snapshot.savingsGoals.forEachIndexed { index, g ->
                val comma = if (index < snapshot.savingsGoals.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"name\": \"${escapeJson(g.name)}\",")
                sb.appendLine("      \"targetMinorUnits\": ${g.targetMinorUnits},")
                sb.appendLine("      \"savedMinorUnits\": ${g.savedMinorUnits},")
                sb.appendLine("      \"colorArgb\": ${g.colorArgb},")
                val targetDateJson = g.targetDate?.toEpochDay()?.toString() ?: "null"
                sb.appendLine("      \"targetDateEpochDay\": $targetDateJson")
                sb.appendLine("    }$comma")
            }
            sb.appendLine("  ],")
        } else {
            sb.appendLine("],")
        }

        sb.append("  \"debts\": [")
        if (snapshot.debts.isNotEmpty()) {
            sb.appendLine()
            snapshot.debts.forEachIndexed { index, d ->
                val comma = if (index < snapshot.debts.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"personName\": \"${escapeJson(d.personName)}\",")
                sb.appendLine("      \"direction\": \"${d.direction.name}\",")
                sb.appendLine("      \"totalMinorUnits\": ${d.totalMinorUnits},")
                sb.appendLine("      \"paidMinorUnits\": ${d.paidMinorUnits},")
                sb.appendLine("      \"walletId\": ${d.walletId},")
                val dueDateJson = d.dueDate?.toEpochDay()?.toString() ?: "null"
                sb.appendLine("      \"dueDateEpochDay\": $dueDateJson,")
                sb.appendLine("      \"note\": \"${escapeJson(d.note)}\",")
                sb.appendLine("      \"isSettled\": ${d.isSettled}")
                sb.appendLine("    }$comma")
            }
            sb.appendLine("  ],")
        } else {
            sb.appendLine("],")
        }

        sb.append("  \"favoriteTemplates\": [")
        if (snapshot.favoriteTemplates.isNotEmpty()) {
            sb.appendLine()
            snapshot.favoriteTemplates.forEachIndexed { index, t ->
                val comma = if (index < snapshot.favoriteTemplates.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"title\": \"${escapeJson(t.title)}\",")
                sb.appendLine("      \"type\": \"${t.type.name}\",")
                sb.appendLine("      \"amountMinorUnits\": ${t.amountMinorUnits},")
                sb.appendLine("      \"categoryKey\": \"${escapeJson(t.categoryKey)}\",")
                sb.appendLine("      \"walletId\": ${t.walletId},")
                sb.appendLine("      \"note\": \"${escapeJson(t.note)}\",")
                sb.appendLine("      \"tags\": \"${escapeJson(TagCodec.encode(t.tags))}\"")
                sb.appendLine("    }$comma")
            }
            sb.appendLine("  ],")
        } else {
            sb.appendLine("],")
        }

        sb.append("  \"transactions\": [")
        if (snapshot.transactions.isNotEmpty()) {
            sb.appendLine()
            snapshot.transactions.forEachIndexed { index, tx ->
                val comma = if (index < snapshot.transactions.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"type\": \"${tx.type.name}\",")
                sb.appendLine("      \"amountMinorUnits\": ${tx.amountMinorUnits},")
                sb.appendLine("      \"category\": \"${escapeJson(tx.categoryKey)}\",")
                sb.appendLine("      \"walletId\": ${tx.walletId},")
                val toWalletJson = tx.toWalletId?.toString() ?: "null"
                sb.appendLine("      \"toWalletId\": $toWalletJson,")
                sb.appendLine("      \"note\": \"${escapeJson(tx.note)}\",")
                sb.appendLine("      \"tags\": \"${escapeJson(TagCodec.encode(tx.tags))}\",")
                sb.appendLine("      \"dateEpochDay\": ${tx.date.toEpochDay()}")
                sb.appendLine("    }$comma")
            }
            sb.appendLine("  ]")
        } else {
            sb.appendLine("]")
        }
        sb.append("}")
        return sb.toString()
    }

    fun decode(rawJson: String): BackupSnapshot {
        val cleaned = rawJson.removePrefix("\uFEFF")
        val root = JsonParser(cleaned).parseObject()

        val schemaVersion = (root["schemaVersion"] as? Long)?.toInt()
            ?: throw IllegalArgumentException("Missing schemaVersion in backup file")
        if (schemaVersion <= 0 || schemaVersion > BackupSnapshot.CURRENT_SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup version: $schemaVersion")
        }

        val exportedAt = root["exportedAt"] as? String ?: ""
        val currency = root["currency"] as? String ?: MoneyFormatter.CURRENCY_CODE

        val budgets = mutableMapOf<String, Long>()
        @Suppress("UNCHECKED_CAST")
        val rawBudgets = root["budgets"] as? Map<String, Any?>
            ?: throw IllegalArgumentException("Missing budgets section in backup file")
        for ((key, value) in rawBudgets) {
            val limit = value as? Long ?: continue
            if (key.isNotBlank() && limit > 0L) {
                budgets[key] = limit
            }
        }

        val wallets = mutableListOf<Wallet>()
        @Suppress("UNCHECKED_CAST")
        val rawWallets = root["wallets"] as? List<Any?>
        if (rawWallets != null) {
            for (item in rawWallets) {
                @Suppress("UNCHECKED_CAST")
                val obj = item as? Map<String, Any?> ?: continue
                val id = obj["id"] as? Long ?: 0L
                val name = (obj["name"] as? String)?.trim() ?: continue
                if (name.isEmpty()) continue
                val iconKey = obj["iconKey"] as? String ?: Wallet.ICON_CASH
                val color = obj["colorArgb"] as? Long ?: 0xFF2E7D32
                wallets.add(Wallet(id = id, name = name, iconKey = iconKey, colorArgb = color))
            }
        }

        val customCategories = mutableListOf<CategoryItem>()
        @Suppress("UNCHECKED_CAST")
        val rawCategories = root["customCategories"] as? List<Any?>
        if (rawCategories != null) {
            for (item in rawCategories) {
                @Suppress("UNCHECKED_CAST")
                val obj = item as? Map<String, Any?> ?: continue
                val key = (obj["key"] as? String)?.trim() ?: continue
                val name = (obj["displayName"] as? String)?.trim() ?: continue
                if (key.isEmpty() || name.isEmpty()) continue
                val color = obj["colorArgb"] as? Long ?: 0xFF5C7AEA
                val scope = CategoryScope.fromNameOrDefault(obj["scope"] as? String ?: "EXPENSE")
                customCategories.add(
                    CategoryItem(
                        key = key,
                        displayName = name,
                        colorArgb = color,
                        scope = scope,
                        isCustom = true
                    )
                )
            }
        }

        val recurringItems = mutableListOf<RecurringItem>()
        @Suppress("UNCHECKED_CAST")
        val rawRecurring = root["recurringItems"] as? List<Any?>
        if (rawRecurring != null) {
            for (item in rawRecurring) {
                @Suppress("UNCHECKED_CAST")
                val obj = item as? Map<String, Any?> ?: continue
                val title = (obj["title"] as? String)?.trim() ?: continue
                val amountMinor = obj["amountMinorUnits"] as? Long ?: continue
                if (title.isEmpty() || amountMinor <= 0L) continue
                val type = TransactionType.fromNameOrDefault(obj["type"] as? String ?: "EXPENSE")
                if (type == TransactionType.TRANSFER) continue
                val catKey = obj["categoryKey"] as? String ?: Category.OTHER.name
                val walletId = obj["walletId"] as? Long ?: Wallet.DEFAULT_WALLET_ID
                val day = ((obj["dayOfMonth"] as? Long) ?: 1L).toInt().coerceIn(1, 28)
                val note = (obj["note"] as? String ?: "").take(120)
                val lastLogged = obj["lastLoggedYearMonth"] as? String
                recurringItems.add(
                    RecurringItem(
                        id = 0L,
                        title = title,
                        type = type,
                        amountMinorUnits = amountMinor,
                        categoryKey = catKey,
                        walletId = walletId,
                        dayOfMonth = day,
                        note = note,
                        lastLoggedYearMonth = lastLogged
                    )
                )
            }
        }

        val transactions = mutableListOf<Transaction>()
        @Suppress("UNCHECKED_CAST")
        val rawTxs = root["transactions"] as? List<Any?>
            ?: throw IllegalArgumentException("Missing transactions section in backup file")
        for (item in rawTxs) {
            @Suppress("UNCHECKED_CAST")
            val obj = item as? Map<String, Any?>
                ?: throw IllegalArgumentException("Invalid transaction entry in backup file")
            val typeStr = obj["type"] as? String
                ?: throw IllegalArgumentException("Transaction missing type")
            val amountMinor = obj["amountMinorUnits"] as? Long
                ?: throw IllegalArgumentException("Transaction missing amountMinorUnits")
            if (amountMinor <= 0L) continue
            val categoryStr = obj["category"] as? String ?: Category.OTHER.name
            val walletId = obj["walletId"] as? Long ?: Wallet.DEFAULT_WALLET_ID
            val toWalletId = obj["toWalletId"] as? Long
            val note = (obj["note"] as? String ?: "").take(120)
            val tags = TagCodec.decode(obj["tags"] as? String)
            val dateEpochDay = obj["dateEpochDay"] as? Long
                ?: throw IllegalArgumentException("Transaction missing dateEpochDay")

            transactions.add(
                Transaction(
                    id = 0L,
                    type = TransactionType.fromNameOrDefault(typeStr),
                    amountMinorUnits = amountMinor,
                    category = Category.fromNameOrDefault(categoryStr),
                    categoryKey = categoryStr,
                    walletId = walletId,
                    toWalletId = toWalletId,
                    note = note,
                    date = LocalDate.ofEpochDay(dateEpochDay),
                    tags = tags
                )
            )
        }

        val savingsGoals = mutableListOf<SavingsGoal>()
        @Suppress("UNCHECKED_CAST")
        val rawGoals = root["savingsGoals"] as? List<Any?>
        if (rawGoals != null) {
            for (item in rawGoals) {
                @Suppress("UNCHECKED_CAST")
                val obj = item as? Map<String, Any?> ?: continue
                val name = (obj["name"] as? String)?.trim() ?: continue
                val target = obj["targetMinorUnits"] as? Long ?: continue
                if (name.isEmpty() || target <= 0L) continue
                val saved = (obj["savedMinorUnits"] as? Long ?: 0L).coerceAtLeast(0L)
                val color = obj["colorArgb"] as? Long ?: 0xFF0D6E6E
                val targetEpoch = obj["targetDateEpochDay"] as? Long
                savingsGoals.add(
                    SavingsGoal(
                        id = 0L,
                        name = name,
                        targetMinorUnits = target,
                        savedMinorUnits = saved,
                        colorArgb = color,
                        targetDate = targetEpoch?.let { LocalDate.ofEpochDay(it) }
                    )
                )
            }
        }

        val debts = mutableListOf<DebtRecord>()
        @Suppress("UNCHECKED_CAST")
        val rawDebts = root["debts"] as? List<Any?>
        if (rawDebts != null) {
            for (item in rawDebts) {
                @Suppress("UNCHECKED_CAST")
                val obj = item as? Map<String, Any?> ?: continue
                val person = (obj["personName"] as? String)?.trim() ?: continue
                val total = obj["totalMinorUnits"] as? Long ?: continue
                if (person.isEmpty() || total <= 0L) continue
                val direction = DebtDirection.fromNameOrDefault(obj["direction"] as? String ?: "I_OWE")
                val paid = (obj["paidMinorUnits"] as? Long ?: 0L).coerceAtLeast(0L)
                val walletId = obj["walletId"] as? Long ?: Wallet.DEFAULT_WALLET_ID
                val dueEpoch = obj["dueDateEpochDay"] as? Long
                val note = (obj["note"] as? String ?: "").take(120)
                val settled = obj["isSettled"] as? Boolean ?: (paid >= total)
                debts.add(
                    DebtRecord(
                        id = 0L,
                        personName = person,
                        direction = direction,
                        totalMinorUnits = total,
                        paidMinorUnits = paid,
                        walletId = walletId,
                        dueDate = dueEpoch?.let { LocalDate.ofEpochDay(it) },
                        note = note,
                        isSettled = settled
                    )
                )
            }
        }

        val favoriteTemplates = mutableListOf<FavoriteTemplate>()
        @Suppress("UNCHECKED_CAST")
        val rawTemplates = root["favoriteTemplates"] as? List<Any?>
        if (rawTemplates != null) {
            for (item in rawTemplates) {
                @Suppress("UNCHECKED_CAST")
                val obj = item as? Map<String, Any?> ?: continue
                val title = (obj["title"] as? String)?.trim() ?: continue
                val amount = obj["amountMinorUnits"] as? Long ?: continue
                if (title.isEmpty() || amount <= 0L) continue
                val type = TransactionType.fromNameOrDefault(obj["type"] as? String ?: "EXPENSE")
                if (type == TransactionType.TRANSFER) continue
                val catKey = obj["categoryKey"] as? String ?: Category.FOOD.name
                val walletId = obj["walletId"] as? Long ?: Wallet.DEFAULT_WALLET_ID
                val note = (obj["note"] as? String ?: "").take(120)
                val tags = TagCodec.decode(obj["tags"] as? String)
                favoriteTemplates.add(
                    FavoriteTemplate(
                        id = 0L,
                        title = title,
                        type = type,
                        amountMinorUnits = amount,
                        categoryKey = catKey,
                        walletId = walletId,
                        note = note,
                        tags = tags
                    )
                )
            }
        }

        return BackupSnapshot(
            schemaVersion = schemaVersion,
            exportedAtIso = exportedAt,
            currencyCode = currency,
            transactions = transactions,
            budgets = budgets,
            wallets = wallets,
            customCategories = customCategories,
            recurringItems = recurringItems,
            savingsGoals = savingsGoals,
            debts = debts,
            favoriteTemplates = favoriteTemplates
        )
    }

    private fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    private class JsonParser(private val input: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            val obj = readObject()
            skipWhitespace()
            if (pos != input.length) {
                throw IllegalArgumentException("Unexpected trailing characters in JSON")
            }
            return obj
        }

        private fun readValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (input[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                '-', in '0'..'9' -> readLong()
                else -> throw IllegalArgumentException("Unexpected token '${input[pos]}' at $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val map = LinkedHashMap<String, Any?>()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                val value = readValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val list = ArrayList<Any?>()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) {
                                    throw IllegalArgumentException("Incomplete unicode escape")
                                }
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string literal")
        }

        private fun readLong(): Long {
            val start = pos
            if (peek() == '-') pos++
            while (pos < input.length && input[pos].isDigit()) {
                pos++
            }
            val token = input.substring(start, pos)
            return token.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid integer '$token' at $start")
        }

        private fun readBoolean(): Boolean {
            return when {
                input.startsWith("true", pos) -> {
                    pos += 4
                    true
                }
                input.startsWith("false", pos) -> {
                    pos += 5
                    false
                }
                else -> throw IllegalArgumentException("Invalid boolean at $pos")
            }
        }

        private fun readNull(): Any? {
            if (input.startsWith("null", pos)) {
                pos += 4
                return null
            }
            throw IllegalArgumentException("Invalid null token at $pos")
        }

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
