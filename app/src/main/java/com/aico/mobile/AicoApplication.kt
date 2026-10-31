package com.aico.mobile

import android.app.Application
import com.aico.mobile.comfy.ComfyQueueService
import com.aico.mobile.comfy.ComfyQueueWork
import com.aico.mobile.ui.theme.AicoThemeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AicoApplication : Application() {
    lateinit var graph: AppGraph
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        AicoThemeState.load(this)
        graph = AppGraph(this)
        scope.launch {
            graph.comfy.activeJobs.collect { jobs ->
                if (jobs.isEmpty()) {
                    ComfyQueueWork.cancel(this@AicoApplication)
                    ComfyQueueService.stop(this@AicoApplication)
                } else {
                    ComfyQueueWork.schedule(this@AicoApplication)
                    ComfyQueueService.start(this@AicoApplication)
                }
            }
        }
    }

    override fun onTerminate() {
        scope.cancel()
        graph.shutdown()
        super.onTerminate()
    }
}
