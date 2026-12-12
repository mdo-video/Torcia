package it.mdo.torcia

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mdovideo.fluid.FluidEngine

class MainActivity : ComponentActivity() {

    private var granted by mutableStateOf(false)
    private var running by mutableStateOf(false)
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refresh()
        setContent {
            val dark=isSystemInDarkTheme()
            val cs=if(dark) darkColorScheme(
                primary=Color(0xFFFFD078),onPrimary=Color(0xFF322000),primaryContainer=Color(0xFF44351E),
                background=Color(0xFF111820),surface=Color(0xFF202D39),surfaceContainer=Color(0xFF202D39),
                onSurface=Color(0xFFE9EFF5),onBackground=Color(0xFFE9EFF5),onSurfaceVariant=Color(0xFFB4C0CC),outlineVariant=Color(0xFF394957)
            ) else lightColorScheme(
                primary=Color(0xFF805600),onPrimary=Color.White,primaryContainer=Color(0xFFFFE6B7),
                background=Color(0xFFF4F6F8),surface=Color.White,surfaceContainer=Color.White,
                onSurface=Color(0xFF19232C),onBackground=Color(0xFF19232C),onSurfaceVariant=Color(0xFF53616D),outlineVariant=Color(0xFFD8DFE6)
            )
            MaterialTheme(colorScheme=cs,shapes=Shapes(large=RoundedCornerShape(20.dp),extraLarge=RoundedCornerShape(28.dp))) {
                Surface(Modifier.fillMaxSize(),color=cs.background,contentColor=cs.onBackground) {
                    Box(Modifier.fillMaxSize().systemBarsPadding(),contentAlignment=Alignment.TopCenter) {
                        Column(Modifier.widthIn(max=600.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                            verticalArrangement=Arrangement.spacedBy(12.dp)) {
                            Text("Barra Luce",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
                            Text("Illuminazione sopra le altre app",style=MaterialTheme.typography.bodyMedium,color=cs.onSurfaceVariant)
                            FluidEngine.Panel(Modifier.fillMaxWidth(),radius=24.dp,hero=true) {
                                Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,
                                    verticalArrangement=Arrangement.spacedBy(10.dp)) {
                                    FluidEngine.Ring(if(running)1f else 0f,Modifier.size(124.dp)) {
                                        Icon(painterResource(R.drawable.ic_sun),null,tint=cs.primary,modifier=Modifier.size(48.dp))
                                    }
                                    Text(if(running)"Attiva" else "Spenta",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                                    Text(if(!granted)"Concedi il permesso per mostrare la barra." else if(running)"La barra è attiva." else "La barra è pronta per essere accesa.",
                                        style=MaterialTheme.typography.bodyMedium,color=cs.onSurfaceVariant,textAlign=TextAlign.Center)
                                    Button(onClick={onToggle()},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
                                        Text(if(running)"Spegni la barra" else "Accendi la barra")
                                    }
                                }
                            }
                            Text("Accesso rapido",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                            if(!granted) OutlinedButton(onClick={openPermissionScreen()},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
                                Text("Concedi il permesso sopra le altre app")
                            }
                            OutlinedButton(onClick={addTile()},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
                                Text("Aggiungi ai toggle rapidi")
                            }
                            FluidEngine.Panel(Modifier.fillMaxWidth(),radius=18.dp) {
                                Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                    Text("Controlli della barra",fontWeight=FontWeight.SemiBold)
                                    Text("Regola altezza, larghezza e posizione con le maniglie. Accensione, dimmer e trasparenza sono nella barra.",
                                        color=cs.onSurfaceVariant,style=MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun addTile() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                getSystemService(StatusBarManager::class.java).requestAddTileService(
                    ComponentName(this, BarTileService::class.java),
                    "Barra Luce",
                    Icon.createWithResource(this, R.drawable.ic_sun),
                    mainExecutor,
                    java.util.function.Consumer<Int> { }
                )
                return
            } catch (_: Exception) {
            }
        }
        Toast.makeText(
            this,
            "Apri i toggle rapidi, tocca la matita e trascina Barra Luce tra i tasti attivi.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun openPermissionScreen() {
        startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        )
    }

    private fun onToggle() {
        if (!Settings.canDrawOverlays(this)) {
            openPermissionScreen()
            return
        }
        if (OverlayService.running) {
            startService(Intent(this, OverlayService::class.java).setAction(OverlayService.ACTION_STOP))
        } else {
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            }
            startForegroundService(Intent(this, OverlayService::class.java))
            handler.postDelayed({ moveTaskToBack(true) }, 300)
        }
        handler.postDelayed({ refresh() }, 400)
    }

    private fun refresh() {
        granted = Settings.canDrawOverlays(this)
        running = OverlayService.running
    }
}
