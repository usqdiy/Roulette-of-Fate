package com.example.domain

/** 여러 줄 입력. 한 줄이 그대로 이름 하나가 되고 빈 줄은 건너뛴다. */
object BulkLines {
    fun parse(rawText: String): List<String> =
        rawText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
}
