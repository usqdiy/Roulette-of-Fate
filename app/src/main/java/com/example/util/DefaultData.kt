package com.example.util

import com.example.domain.model.Penalty
import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SliceType
import com.example.domain.model.SliceType.ALL
import com.example.domain.model.SliceType.BLANK
import com.example.domain.model.SliceType.RESPIN
import com.example.domain.model.SliceType.STEAL
import com.example.domain.model.SliceType.TWO

object DefaultData {
    /** 검은 글자가 모두 잘 읽히는 밝은 색. 이웃한 칸이 뚜렷이 구분되는 순서다. */
    val sliceColors: List<Long> = listOf(
        0xFFFF8A73, // 토마토
        0xFF86C5FF, // 하늘
        0xFFFFD65A, // 버터
        0xFFE0A3F5, // 라일락
        0xFF82DDA9, // 민트
        0xFFFFB566, // 살구
        0xFFA9B1FF, // 제비꽃
        0xFFFF9FC4  // 분홍
    )

    /** 여덟 명까지는 기본 색, 그 뒤로는 조금 옅거나 짙은 색을 쓴다. */
    val playerColors: List<Long> = sliceColors + listOf(
        0xFFE3C9A8, 0xFF9AD8DC, 0xFFD3E07A, 0xFFC7B8E8, 0xFFB8C4CF, 0xFFFFC7B8,
        0xFF6FB3A8, 0xFFE2A04F, 0xFF7E9BE8, 0xFFD77FB0, 0xFFA9C46C, 0xFFBFA58F
    )

    fun playerColorForSeat(seatIndex: Int): Long =
        playerColors[seatIndex % playerColors.size]

    fun sliceColorForIndex(index: Int): Long =
        sliceColors[index % sliceColors.size]

    /** 예전 버전의 색이면 새 색으로 바꾼다. */
    fun currentColor(stored: Long, index: Int): Long = if (stored in sliceColors) stored else sliceColorForIndex(index)

    /** 순서와 색을 다시 매긴다. 맞닿는 첫 칸과 마지막 칸이 같은 색이 되지 않게 한다. */
    fun reindex(slices: List<RouletteSlice>): List<RouletteSlice> = slices.mapIndexed { i, s ->
        val wraps = i > 0 && i == slices.lastIndex && i % sliceColors.size == 0
        s.copy(orderIndex = i, colorHex = sliceColorForIndex(if (wraps) i + 3 else i))
    }

    private fun slice(label: String, score: Int, coins: Int, type: SliceType = SliceType.NORMAL, detail: String = "") =
        RouletteSlice(orderIndex = 0, label = label, score = score, coins = coins, colorHex = 0L, type = type, detail = detail)

    /** 이름만 넣은 새 칸의 기본 점수와 코인 */
    fun namedSlice(name: String): RouletteSlice = slice(name, 20, 10)

    val penalties: List<Penalty> = listOf(
        Penalty("엉덩이로 이름 쓰기", "자리에서 일어나 자기 이름을 끝까지 씁니다."),
        Penalty("스쿼트 15개", "다 같이 개수를 세어 줍니다."),
        Penalty("1분 동안 존댓말", "반말이 나오면 처음부터 다시 시작합니다."),
        Penalty("한 명 칭찬하기", "옆 사람의 좋은 점을 세 가지 말합니다.")
    )

    fun defaultSlices(): List<RouletteSlice> = reindex(
        listOf(
            slice("간식 쏘기", -30, 15, detail = "다음에 만날 때 모두의 간식을 준비합니다."),
            slice("보너스 대박", 100, 40),
            slice("노래 한 소절", 40, 20, detail = "듣는 사람이 제목을 맞히면 성공입니다."),
            slice("점수 뺏기", 30, 10, STEAL),
            slice("행운의 코인", 20, 50),
            slice("전원 당첨", 20, 10, ALL),
            slice("성대모사 10초", 60, 25, detail = "누구를 따라 하는지 말하지 않고 시작합니다.\n한 명이라도 맞히면 성공입니다."),
            slice("한 번 더", 0, 0, RESPIN)
        )
    )

    /** 처음부터 들어 있는 룰렛 세트. 음수 id를 써서 저장한 세트와 구분한다. */
    val builtInSets: List<RouletteSet> = listOf(
        RouletteSet(-1, "기본 8칸", defaultSlices(), builtIn = true),
        RouletteSet(
            -2, "벌칙 룰렛",
            reindex(
                listOf(
                    slice("스쿼트 10개", 30, 15),
                    slice("애교 3종 세트", 50, 20),
                    slice("꽝", 0, 0, BLANK),
                    slice("노래 한 소절", 40, 20),
                    slice("2명이 커플 댄스", 40, 20, TWO),
                    slice("한 발로 30초", 30, 15),
                    slice("점수 뺏기", 40, 10, STEAL),
                    slice("성대모사 하기", 50, 20),
                    slice("다 같이 만세", 10, 10, ALL),
                    slice("한 번 더", 0, 0, RESPIN)
                )
            ),
            builtIn = true
        ),
        RouletteSet(
            -3, "모임 룰렛",
            reindex(
                listOf(
                    slice("건배사 하기", 40, 20),
                    slice("진실 혹은 도전", 50, 25),
                    slice("2명이 러브샷 포즈", 30, 15, TWO),
                    slice("안주 정하기", 20, 20),
                    slice("꽝", 0, 0, BLANK),
                    slice("물 한 잔 마시기", 10, 15),
                    slice("다 같이 짠", 10, 10, ALL),
                    slice("점수 뺏기", 50, 10, STEAL),
                    slice("2차 장소 정하기", 30, 20),
                    slice("한 번 더", 0, 0, RESPIN)
                )
            ),
            builtIn = true
        ),
        RouletteSet(
            -4, "점심 메뉴",
            reindex(
                listOf(
                    "김치찌개", "제육볶음", "돈가스", "짜장면", "초밥", "햄버거",
                    "쌀국수", "비빔밥", "칼국수", "떡볶이", "샐러드", "국밥"
                ).map { slice(it, 10, 10) }
            ),
            builtIn = true
        )
    )
}
