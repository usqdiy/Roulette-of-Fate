package com.example.domain

import com.example.domain.model.SliceType

data class ParsedSliceDraft(
    val label: String,
    val score: Int,
    val coins: Int,
    val type: SliceType = SliceType.NORMAL
)

data class BulkParseResult(
    val slices: List<ParsedSliceDraft>,
    val skippedLineCount: Int
)

object BulkSliceParser {
    const val MAX_LABEL_LENGTH = 30
    const val MIN_SCORE = -999
    const val MAX_SCORE = 999
    const val MIN_COINS = 0
    const val MAX_COINS = 999

    /**
     * 한 줄에 하나씩 "내용,점수,코인" 또는 "내용,점수,코인,종류"를 읽는다.
     */
    fun parse(rawText: String, availableSlots: Int): BulkParseResult {
        if (rawText.isBlank() || availableSlots <= 0) {
            return BulkParseResult(emptyList(), 0)
        }

        val parsed = mutableListOf<ParsedSliceDraft>()
        var skipped = 0

        val lines = rawText.lineSequence()
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val parts = line.split(",")
            if (parts.size !in 3..4) {
                skipped++
                continue
            }

            val label = parts[0].trim()
            val score = parts[1].trim().toIntOrNull()
            val coins = parts[2].trim().toIntOrNull()

            val type = if (parts.size == 4) parseType(parts[3]) else SliceType.NORMAL
            if (type == null) {
                skipped++
                continue
            }

            if (label.isEmpty() || label.length > MAX_LABEL_LENGTH || score == null || coins == null) {
                skipped++
                continue
            }

            if (score !in MIN_SCORE..MAX_SCORE || coins !in MIN_COINS..MAX_COINS) {
                skipped++
                continue
            }

            if (parsed.size >= availableSlots) {
                skipped++
                continue
            }

            parsed.add(ParsedSliceDraft(label = label, score = score, coins = coins, type = type))
        }

        return BulkParseResult(slices = parsed, skippedLineCount = skipped)
    }

    private fun parseType(raw: String): SliceType? {
        val key = raw.filterNot { it.isWhitespace() }
        return SliceType.entries.firstOrNull { it.korean == key }
    }
}
