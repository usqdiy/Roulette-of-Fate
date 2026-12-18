package com.example.util

import com.example.domain.model.RouletteSlice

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

    fun defaultSlices(): List<RouletteSlice> = listOf(
        RouletteSlice(orderIndex = 0, label = "간식 쏘기", score = -30, coins = 15, colorHex = sliceColors[0]),
        RouletteSlice(orderIndex = 1, label = "보너스 대박", score = 100, coins = 40, colorHex = sliceColors[1]),
        RouletteSlice(orderIndex = 2, label = "노래 한 소절", score = 40, coins = 20, colorHex = sliceColors[2]),
        RouletteSlice(orderIndex = 3, label = "행운의 코인", score = 20, coins = 50, colorHex = sliceColors[3]),
        RouletteSlice(orderIndex = 4, label = "진실 혹은 도전", score = 30, coins = 15, colorHex = sliceColors[4]),
        RouletteSlice(orderIndex = 5, label = "물 한 잔 원샷", score = -10, coins = 10, colorHex = sliceColors[5]),
        RouletteSlice(orderIndex = 6, label = "성대모사 10초", score = 60, coins = 25, colorHex = sliceColors[6]),
        RouletteSlice(orderIndex = 7, label = "다음 판 휴식", score = 0, coins = 30, colorHex = sliceColors[7])
    )
}
