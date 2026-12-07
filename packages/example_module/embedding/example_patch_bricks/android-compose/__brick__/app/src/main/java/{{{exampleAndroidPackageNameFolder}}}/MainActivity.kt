package {{exampleAndroidPackageName}}

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.compose.AndroidFragment
import be.krispypen.plugins.flutter_embedding.FlutterEmbedding
import be.krispypen.plugins.flutter_embedding.FlutterEmbeddingFlutterFragment
import {{flutterEmbeddingPackageName}}.{{flutterEmbeddingName}}

/**
 * Jetpack Compose host for the Flutter module.
 *
 * The Flutter screen is shown with [AndroidFragment] (androidx.fragment:fragment-compose), so the
 * composition owns the fragment: it is added when [FlutterScreen] enters the composition, removed when
 * it leaves (tab switch, "Remove Flutter view"), and saved and restored with the Activity (rotation,
 * dark mode, background). Do not wrap getOrCreateFragment / clearFragment in an AndroidView for this.
 */
class MainActivity : AppCompatActivity() {

    private var engineRunning by mutableStateOf(false)
    private var communicationView: CommunicationView? = null
    private var flutterInView by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        // When Android killed the process while the app was in the background, the engine (and the
        // start params it was started with) is gone. Restoring would re-create the Flutter fragment,
        // which then fails on the missing cached engine, so start from scratch in that case.
        val engineAlive = {{flutterEmbeddingName}}.instance().getEngine() != null
        super.onCreate(if (engineAlive) savedInstanceState else null)

        engineRunning = engineAlive
        if (engineAlive) {
            engineCommunicationView?.setMainActivity(this)
        }
        flutterInView = engineAlive && savedInstanceState?.getBoolean(KEY_FLUTTER_IN_VIEW) == true

        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    MainScreen()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_FLUTTER_IN_VIEW, flutterInView)
    }

    /** Called by [CommunicationView] when the Flutter app asks to exit. */
    internal fun handleFlutterExit() {
        if (flutterInView) {
            flutterInView = false
        } else {
            {{flutterEmbeddingName}}.instance().stopScreen()
        }
    }

    @Composable
    private fun MainScreen() {
        // movableContentOf keeps the settings panel (and the CommunicationView in it) when the layout
        // switches between narrow and wide, e.g. when a foldable is unfolded
        val settingsPanel = remember { movableContentOf { modifier: Modifier -> SettingsPanel(modifier) } }
        // kept outside the narrow layout so the selected tab survives rotating to the wide layout and back
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val wide = LocalConfiguration.current.screenWidthDp >= 600
        if (wide) {
            Row(Modifier.fillMaxSize().safeDrawingPadding()) {
                settingsPanel(Modifier.widthIn(max = 400.dp).fillMaxHeight())
                FlutterPanel(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Settings") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Flutter") })
                }
                Box(Modifier.fillMaxSize()) {
                    // the settings stay composed under the Flutter tab, so the CommunicationView keeps
                    // what was entered in it
                    settingsPanel(Modifier.fillMaxSize())
                    if (selectedTab == 1) {
                        // the Flutter tab enters and leaves the composition: switching tabs removes and
                        // re-adds the Flutter fragment, the cached engine keeps its state in between
                        Surface(Modifier.fillMaxSize()) {
                            FlutterPanel(Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SettingsPanel(modifier: Modifier) {
        Column(
            modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "{{flutterEmbeddingName}} Demo (Compose)",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 18.dp),
            )
            if (!engineRunning) {
                Button(onClick = ::startEngine, modifier = Modifier.fillMaxWidth()) { Text("startEngine") }
            } else {
                Button(onClick = ::stopEngine, modifier = Modifier.fillMaxWidth()) { Text("stopEngine") }
                Button(onClick = ::startScreen, modifier = Modifier.fillMaxWidth()) { Text("startScreen") }
                if (!flutterInView) {
                    Button(onClick = { flutterInView = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Flutter in View")
                    }
                } else {
                    Button(onClick = { flutterInView = false }, modifier = Modifier.fillMaxWidth()) {
                        Text("Remove Flutter View")
                    }
                }
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { context ->
                    CommunicationView(context).apply {
                        setMainActivity(this@MainActivity)
                        communicationView = this
                    }
                },
                update = { it.setEngineRunning(engineRunning) },
            )
        }
    }

    @Composable
    private fun FlutterPanel(modifier: Modifier) {
        Box(modifier, contentAlignment = Alignment.Center) {
            if (engineRunning && flutterInView) {
                FlutterScreen(Modifier.fillMaxSize())
            } else {
                Text(if (engineRunning) "Tap \"Open Flutter in View\"" else "Start the engine first")
            }
        }
    }

    @Composable
    private fun FlutterScreen(modifier: Modifier) {
        AndroidFragment<FlutterEmbeddingFlutterFragment>(
            modifier = modifier,
            arguments = FlutterEmbedding.instance().createFragmentArguments(),
        )
    }

    private fun startEngine() {
        // the CommunicationView builds the start params from what is entered in it
        val communicationView = communicationView ?: return
        communicationView.startEngine { success, error ->
            runOnUiThread {
                engineRunning = success
                if (success) {
                    engineCommunicationView = communicationView
                    Log.d(TAG, "Successfully started engine")
                } else {
                    Log.e(TAG, "Error when starting engine: $error")
                    Toast.makeText(this, error?.message ?: "Something went wrong", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun stopEngine() {
        flutterInView = false
        {{flutterEmbeddingName}}.instance().stopEngine()
        engineCommunicationView = null
        engineRunning = false
    }

    private fun startScreen() {
        try {
            {{flutterEmbeddingName}}.instance().startScreen(this)
        } catch (e: Exception) {
            Log.e(TAG, "Error when starting screen: $e")
            Toast.makeText(this, "Error starting Flutter screen: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val KEY_FLUTTER_IN_VIEW = "flutter_in_view"

        // The CommunicationView that started the engine: the engine's handover service (exit and the
        // other handovers to the host) belongs to it, so it lives as long as the engine and outlives a
        // recreated Activity (dark mode, language, ...). Point it at the current Activity in onCreate,
        // otherwise those handovers still go to the destroyed one.
        @SuppressLint("StaticFieldLeak")
        private var engineCommunicationView: CommunicationView? = null
    }
}
