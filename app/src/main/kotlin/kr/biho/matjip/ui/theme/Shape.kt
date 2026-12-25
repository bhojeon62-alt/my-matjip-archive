package kr.biho.matjip.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** 모서리(DG.md 1항·16항). 알약 모양은 CircleShape를 쓴다. */
val MatjipShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // 입력칸
    small = RoundedCornerShape(8.dp),        // 칩
    medium = RoundedCornerShape(12.dp),      // 격자 칸, 카드, 알림 줄
    large = RoundedCornerShape(16.dp),       // [+] 버튼
    extraLarge = RoundedCornerShape(28.dp),  // 다이얼로그
)
