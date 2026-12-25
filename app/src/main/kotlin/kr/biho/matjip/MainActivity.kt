package kr.biho.matjip

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kr.biho.matjip.ui.home.HomeEmptyScreen
import kr.biho.matjip.ui.theme.MatjipTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 가장자리까지 그리고, 시스템 바 아이콘은 항상 밝은 색(다크 전용, DG.md 16항)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            MatjipTheme {
                // 2단계: 기록이 하나도 없는 홈(DG.md 시안 1-D)만 보여 준다. 목록·작성은 4~5단계.
                HomeEmptyScreen(onAddPhoto = { /* 4단계에서 사진 선택 창으로 연결 */ })
            }
        }
    }
}
