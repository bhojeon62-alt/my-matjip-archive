package kr.biho.matjip.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kr.biho.matjip.R

/** 날짜·개수 전용 고정폭 글꼴(DG.md 12항). 본문은 시스템 글꼴(Noto Sans KR). */
val RobotoMono = FontFamily(
    Font(R.font.roboto_mono_regular, FontWeight.Normal),
    Font(R.font.roboto_mono_medium, FontWeight.Medium),
)

/** 타입 스케일(DG.md 2항). 줄 간격은 한글에 맞춰 M3 기본보다 약간 넓다. */
val MatjipTypography = Typography(
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 34.sp, fontWeight = FontWeight.Normal),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

/** 격자 칸 날짜(11sp)와 설정의 백업 시각(13sp)에 쓰는 고정폭 스타일. */
val DateStyleSmall = TextStyle(fontFamily = RobotoMono, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
val DateStyle = TextStyle(fontFamily = RobotoMono, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
