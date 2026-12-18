package com.example.util

import com.example.domain.model.RouletteSet
import com.example.domain.model.RouletteSlice
import com.example.domain.model.SliceType
import com.example.domain.model.SliceType.ALL
import com.example.domain.model.SliceType.BLANK
import com.example.domain.model.SliceType.RESPIN
import com.example.domain.model.SliceType.STEAL
import com.example.domain.model.SliceType.TWO

object DefaultData {
    // 20 distinct vibrant player colors optimized for Midnight Arcade dark background
    val playerColors: List<Long> = listOf(
        0xFFFF5E6C, // Coral
        0xFFC6FF4D, // Electric Lime
        0xFF8B5CF6, // Violet
        0xFF2DD4BF, // Teal
        0xFFFFC857, // Amber Gold
        0xFF38BDF8, // Sky Blue
        0xFFFF85A1, // Rose Pink
        0xFF4ADE80, // Mint Green
        0xFFA78BFA, // Lavender
        0xFFFB923C, // Tangerine
        0xFF60A5FA, // Cobalt
        0xFFFACC15, // Lemon
        0xFFE879F9, // Orchid
        0xFF34D399, // Emerald
        0xFFFF7849, // Vermilion
        0xFF22D3EE, // Cyan
        0xFFF472B6, // Bubblegum
        0xFF94A3B8, // Steel Mist
        0xFFBEF264, // Chartreuse
        0xFF818CF8  // Indigo
    )

    // 12 harmonious alternating wheel colors with high text contrast
    val sliceColors: List<Long> = listOf(
        0xFFFF5E6C, // Coral
        0xFF7C3AED, // Deep Violet
        0xFF2DD4BF, // Teal
        0xFFFFB703, // Gold
        0xFFE0488A, // Magenta
        0xFF3B82F6, // Electric Blue
        0xFF84CC16, // Lime
        0xFFFB7185, // Flamingo
        0xFF6366F1, // Indigo
        0xFF14B8A6, // Jade
        0xFFF97316, // Sunset Orange
        0xFFA855F7  // Amethyst
    )

    fun playerColorForSeat(seatIndex: Int): Long =
        playerColors[seatIndex % playerColors.size]

    fun sliceColorForIndex(index: Int): Long =
        sliceColors[index % sliceColors.size]

    /** 순서와 색을 다시 매긴다. 맞닿는 첫 칸과 마지막 칸이 같은 색이 되지 않게 한다. */
    fun reindex(slices: List<RouletteSlice>): List<RouletteSlice> = slices.mapIndexed { i, s ->
        val wraps = i > 0 && i == slices.lastIndex && i % sliceColors.size == 0
        s.copy(orderIndex = i, colorHex = sliceColorForIndex(if (wraps) i + 5 else i))
    }

    private fun slice(label: String, score: Int, coins: Int, type: SliceType = SliceType.NORMAL) =
        RouletteSlice(orderIndex = 0, label = label, score = score, coins = coins, colorHex = 0L, type = type)

    fun defaultSlices(): List<RouletteSlice> = reindex(
        listOf(
            slice("간식 쏘기", -30, 15),
            slice("보너스 대박", 100, 40),
            slice("노래 한 소절", 40, 20),
            slice("점수 뺏기", 30, 10, STEAL),
            slice("행운의 코인", 20, 50),
            slice("전원 당첨", 20, 10, ALL),
            slice("성대모사 10초", 60, 25),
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
