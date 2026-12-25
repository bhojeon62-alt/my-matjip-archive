package kr.biho.matjip

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import kr.biho.matjip.ui.MatjipNavHost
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
            MatjipTheme { MatjipNavHost() }
        }
    }
}
