package com.kidas.nigerstudy

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.util.Locale

private val tabs = listOf(
    R.string.tab1 to R.drawable.ic_home, R.string.tab2 to R.drawable.ic_cards,
    R.string.tab3 to R.drawable.ic_library, R.string.tab4 to R.drawable.ic_spark,
    R.string.tab5 to R.drawable.ic_user
)

class MainActivity : ComponentActivity() {
    private val prefs get() = getSharedPreferences("ns", MODE_PRIVATE)

    override fun attachBaseContext(base: Context) {
        val p = base.getSharedPreferences("ns", MODE_PRIVATE)
        val conf = Configuration(base.resources.configuration)
        p.getString("lang", null)?.let { conf.setLocale(Locale(it)) }
        p.getString("theme", null)?.let {
            val night = if (it == "dark") Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            conf.uiMode = (conf.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
        super.attachBaseContext(base.createConfigurationContext(conf))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDark = isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
            NigerTheme(isDark) { App(isDark) }
        }
    }

    private fun set(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
        recreate()
    }

    @Composable
    private fun App(isDark: Boolean) {
        var splash by rememberSaveable { mutableStateOf(true) }
        var tab by rememberSaveable { mutableIntStateOf(0) }
        val updater = remember { Updater(applicationContext) }
        val auth = remember { AuthController(applicationContext) }
        LaunchedEffect(Unit) {
            if (splash) { delay(1400); splash = false }
        }
        LaunchedEffect(Unit) { updater.check(manual = false) }

        if (splash) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                    Image(painterResource(R.drawable.logo), stringResource(R.string.app_name))
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.slogan), style = MaterialTheme.typography.bodyLarge)
                }
            }
            return
        }
        val ready = auth.state as? AuthState.Ready
        if (ready == null) {
            AuthScreens(auth) { code -> set("lang", code) }
            UpdateSheet(updater)
            return
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    tabs.forEachIndexed { i, (label, icon) ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i },
                            icon = { Icon(painterResource(icon), null) },
                            label = { Text(stringResource(label), maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = LocalNigerPalette.current.primaryInk,
                                selectedTextColor = LocalNigerPalette.current.primaryInk,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(tabs[tab].first), style = MaterialTheme.typography.titleLarge)
                if (tab == 4) Settings(isDark, updater, ready.profile, auth::signOut)
                else Text(stringResource(R.string.soon))
            }
        }
        UpdateSheet(updater)
    }

    @Composable
    private fun Settings(isDark: Boolean, updater: Updater, profile: UserProfile, onSignOut: () -> Unit) {
        val current = LocalConfiguration.current.locales[0].language
        if (profile.name.isNotBlank()) Text(profile.name, style = MaterialTheme.typography.titleMedium)
        if (profile.email.isNotBlank()) Text(profile.email, style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.language))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("fr" to "Français", "en" to "English", "ha" to "Hausa").forEach { (code, name) ->
                FilterChip(selected = current == code, onClick = { set("lang", code) }, label = { Text(name) }, colors = nigerChipColors(), border = nigerChipBorder(current == code))
            }
        }
        Text(stringResource(R.string.theme))
        Switch(
            checked = isDark,
            onCheckedChange = { set("theme", if (it) "dark" else "light") },
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.surface,
                checkedTrackColor = MaterialTheme.colorScheme.secondary,
                checkedBorderColor = MaterialTheme.colorScheme.secondary,
                uncheckedThumbColor = MaterialTheme.colorScheme.surface,
                uncheckedTrackColor = LocalNigerPalette.current.borderStrong,
                uncheckedBorderColor = LocalNigerPalette.current.borderStrong
            )
        )
        OutlinedButton(onClick = { updater.check(manual = true) }, colors = nigerOutlinedButtonColors(), border = nigerOutlinedButtonBorder()) { Text(stringResource(R.string.check)) }
        OutlinedButton(onClick = onSignOut, colors = nigerOutlinedButtonColors(), border = nigerOutlinedButtonBorder()) { Text(stringResource(R.string.sign_out)) }
        Text("v" + BuildConfig.VERSION_NAME, style = MaterialTheme.typography.labelMedium)
    }
}
