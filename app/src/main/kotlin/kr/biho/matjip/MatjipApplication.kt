package kr.biho.matjip

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kr.biho.matjip.data.StartupCleanup

class MatjipApplication : Application() {
    lateinit var container: AppContainer
        private set

    /** 앱이 사는 동안 도는 작업용(시작 시 정리 등). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch { StartupCleanup.run(container.photoStore, container.recordDao) }   // UC-18
    }
}
