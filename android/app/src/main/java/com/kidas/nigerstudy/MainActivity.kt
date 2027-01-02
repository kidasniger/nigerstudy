package com.kidas.nigerstudy

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            // Durée du splash de la maquette : 1750 ms
            if (splash) { delay(1750); splash = false }
        }
        LaunchedEffect(Unit) { updater.check(manual = false) }

        if (splash) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                SplashScreen()
            }
            return
        }
        val ready = auth.state as? AuthState.Ready
        if (ready == null) {
            AuthScreens(auth) { code -> set("lang", code) }
            UpdateSheet(updater)
            return
        }
        val scheme = MaterialTheme.colorScheme
        Scaffold(
            containerColor = scheme.background,
            contentColor = scheme.onBackground,
            topBar = {
                // .appbar : hauteur min 56, padding 6 12 6 8, titre 17 gras
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding()
                        .heightIn(min = 56.dp)
                        .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(
                            when (tab) {
                                0 -> R.string.dashboard
                                1 -> R.string.review
                                2 -> R.string.library
                                else -> tabs[tab].first
                            }
                        ),
                        color = scheme.onSurface,
                        fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            },
            bottomBar = {
                // .tabbar : hauteur 66, padding 6 8 14, fond surface, bordure haute --border
                Column(
                    Modifier.fillMaxWidth()
                        .background(scheme.surface)
                        .navigationBarsPadding()
                ) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LocalNigerPalette.current.border))
                    Row(
                        Modifier.fillMaxWidth().height(66.dp)
                            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 14.dp)
                    ) {
                        tabs.forEachIndexed { i, (label, icon) ->
                            val selected = tab == i
                            // .tab : rayon 14, écart 3, label 10.5 semibold ;
                            // .tab.on : primary-ink sur primary-soft
                            Column(
                                Modifier.weight(1f).fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) scheme.primaryContainer else Color.Transparent)
                                    .clickable(role = Role.Tab) { tab = i },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                            ) {
                                Icon(
                                    painterResource(icon), null,
                                    Modifier.size(22.dp),
                                    tint = if (selected) LocalNigerPalette.current.primaryInk
                                           else scheme.onSurfaceVariant
                                )
                                Text(
                                    stringResource(label),
                                    color = if (selected) LocalNigerPalette.current.primaryInk
                                            else scheme.onSurfaceVariant,
                                    fontSize = 10.5.sp, lineHeight = 13.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        ) { pad ->
            Column(
                Modifier.padding(pad).fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
            ) {
                if (tab == 0) DashboardScreen(ready.profile) { tab = 2 }
                else if (tab == 1) ReviewScreen { tab = 2 }
                else if (tab == 2) LibraryScreen()
                else if (tab == 4) Settings(isDark, updater, ready.profile, auth::signOut)
                else Text(
                    stringResource(R.string.soon),
                    color = scheme.onSurfaceVariant,
                    fontSize = 15.sp, lineHeight = 22.5.sp
                )
            }
        }
        UpdateSheet(updater)
    }

    @Composable
    private fun Settings(isDark: Boolean, updater: Updater, profile: UserProfile, onSignOut: () -> Unit) {
        val scheme = MaterialTheme.colorScheme
        val palette = LocalNigerPalette.current
        val current = LocalConfiguration.current.locales[0].language

        // Carte profil maquette : .prof-card marge bas 12, avatar-lg 72, nom h2, e-mail .card-sub
        NigerCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(scheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        profile.name.trim().firstOrNull()?.uppercase() ?: "?",
                        color = palette.primaryInk,
                        fontSize = 25.sp, fontWeight = FontWeight.Bold
                    )
                }
                Column(Modifier.weight(1f)) {
                    if (profile.name.isNotBlank()) Text(
                        profile.name, color = scheme.onSurface,
                        fontSize = 22.sp, lineHeight = 27.5.sp, fontWeight = FontWeight.Bold
                    )
                    if (profile.email.isNotBlank()) Text(
                        profile.email, color = scheme.onSurfaceVariant,
                        fontSize = 13.sp, lineHeight = 18.85.sp
                    )
                }
            }
        }

        // Réglages : langue, thème, mise à jour (carte .card-pad)
        NigerCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
            Text(
                stringResource(R.string.language), color = scheme.onSurfaceVariant,
                fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("fr" to "Français", "en" to "English", "ha" to "Hausa").forEach { (code, name) ->
                    NigerChip(name, selected = current == code,
                        onClick = { if (current != code) set("lang", code) })
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth(),
                Arrangement.SpaceBetween, Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.theme), color = scheme.onSurface,
                    fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold
                )
                NigerSwitch(checked = isDark) { set("theme", if (it) "dark" else "light") }
            }
            Spacer(Modifier.height(16.dp))
            NigerButton(
                stringResource(R.string.check), { updater.check(manual = true) },
                Modifier.fillMaxWidth(), kind = NigerButtonKind.Secondary
            )
        }

        // Déconnexion : .list-item avec icône danger-soft (maquette profil)
        NigerCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button, onClick = onSignOut)
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                        .background(scheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    NigerIcon(NigerIconKind.Logout, 20.dp, scheme.onErrorContainer)
                }
                Text(
                    stringResource(R.string.sign_out), color = scheme.onSurface,
                    fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text(
            "v" + BuildConfig.VERSION_NAME,
            color = scheme.onSurfaceVariant,
            fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp)
        )
    }

    /** .switch maquette : 50x30 pilule, pouce blanc 24 décalé de 3, actif fond --green. */
    @Composable
    private fun NigerSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
        val scheme = MaterialTheme.colorScheme
        Box(
            Modifier.size(width = 50.dp, height = 30.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (checked) scheme.secondary else LocalNigerPalette.current.borderStrong)
                .border(1.dp, if (checked) scheme.secondary else LocalNigerPalette.current.borderStrong,
                    RoundedCornerShape(999.dp))
                .clickable(role = Role.Switch) { onCheckedChange(!checked) }
        ) {
            Box(
                Modifier.offset(x = if (checked) 23.dp else 3.dp, y = 3.dp)
                    .size(24.dp).clip(CircleShape).background(Color.White)
            )
        }
    }
}
