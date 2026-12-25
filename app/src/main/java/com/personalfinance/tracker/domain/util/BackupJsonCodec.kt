package com.personalfinance.tracker.domain.util

import com.personalfinance.tracker.domain.model.BackupSnapshot
import com.personalfinance.tracker.domain.model.Category
import com.personalfinance.tracker.domain.model.Transaction
import com.personalfinance.tracker.domain.model.TransactionType
import java.time.LocalDate

/**
 * Pure-Kotlin JSON serializer and parser for full Masarifi backups.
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

        sb.append("  \"transactions\": [")
        if (snapshot.transactions.isNotEmpty()) {
            sb.appendLine()
            snapshot.transactions.forEachIndexed { index, tx ->
                val comma = if (index < snapshot.transactions.lastIndex) "," else ""
                sb.appendLine("    {")
                sb.appendLine("      \"type\": \"${tx.type.name}\",")
                sb.appendLine("      \"amountMinorUnits\": ${tx.amountMinorUnits},")
                sb.appendLine("      \"category\": \"${tx.category.name}\",")
                sb.appendLine("      \"note\": \"${escapeJson(tx.note)}\",")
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
            val note = (obj["note"] as? String ?: "").take(120)
            val dateEpochDay = obj["dateEpochDay"] as? Long
                ?: throw IllegalArgumentException("Transaction missing dateEpochDay")

            transactions.add(
                Transaction(
                    id = 0L,
                    type = TransactionType.fromNameOrDefault(typeStr),
                    amountMinorUnits = amountMinor,
                    category = Category.fromNameOrDefault(categoryStr),
                    note = note,
                    date = LocalDate.ofEpochDay(dateEpochDay)
                )
            )
        }

        return BackupSnapshot(
            schemaVersion = schemaVersion,
            exportedAtIso = exportedAt,
            currencyCode = currency,
            transactions = transactions,
            budgets = budgets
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
