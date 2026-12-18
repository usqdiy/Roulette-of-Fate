package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import com.example.R

private val Pretendard = FontFamily(
    Font(R.font.pretendard_medium, FontWeight.Medium),
    Font(R.font.pretendard_bold, FontWeight.Bold),
    Font(R.font.pretendard_extrabold, FontWeight.ExtraBold)
)

/** 숫자 폭을 고정해 점수가 바뀌어도 자리가 흔들리지 않게 하고, 한글은 어절 단위로 줄을 바꾼다. */
private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = Pretendard,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
    fontFeatureSettings = "tnum",
    lineBreak = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase),
    localeList = LocaleList("ko")
)

val AppTypography = Typography(
    displayLarge = style(52, 58, FontWeight.ExtraBold, -1.6),
    displayMedium = style(40, 46, FontWeight.ExtraBold, -1.2),
    displaySmall = style(34, 40, FontWeight.ExtraBold, -0.9),
    headlineLarge = style(30, 37, FontWeight.ExtraBold, -0.7),
    headlineMedium = style(25, 32, FontWeight.ExtraBold, -0.5),
    headlineSmall = style(22, 28, FontWeight.Bold, -0.4),
    titleLarge = style(19, 26, FontWeight.Bold, -0.3),
    titleMedium = style(17, 24, FontWeight.Bold, -0.2),
    titleSmall = style(15, 21, FontWeight.Bold, -0.1),
    bodyLarge = style(16, 25, FontWeight.Medium),
    bodyMedium = style(14, 21, FontWeight.Medium),
    bodySmall = style(13, 18, FontWeight.Medium),
    labelLarge = style(15, 20, FontWeight.Bold, -0.1),
    labelMedium = style(13, 18, FontWeight.Bold),
    labelSmall = style(12, 16, FontWeight.Bold)
)
