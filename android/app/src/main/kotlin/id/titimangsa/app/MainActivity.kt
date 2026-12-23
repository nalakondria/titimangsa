package id.titimangsa.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import id.titimangsa.app.ui.TitimangsaApp

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Scheduler.ensureChannel(this)
        vm.rescheduleAll()
        if (savedInstanceState == null) {
            handleWidgetIntent(intent)
        }
        setContent { TitimangsaApp(vm) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        TitimangsaWidget.updateAll(this)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null || !intent.hasExtra(TitimangsaWidget.EXTRA_JDN)) return
        val jdn = intent.getIntExtra(TitimangsaWidget.EXTRA_JDN, Scheduler.todayJdn())
        val openDetail = intent.getBooleanExtra(TitimangsaWidget.EXTRA_OPEN_DETAIL, false)
        vm.openFromWidget(jdn, openDetail)
    }
}
