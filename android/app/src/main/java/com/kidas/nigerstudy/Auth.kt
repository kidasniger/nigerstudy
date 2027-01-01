package com.kidas.nigerstudy

import android.content.Context
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

data class UserProfile(val uid: String, val name: String, val email: String)

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data object LoadFailed : AuthState
    data class Onboarding(val profile: UserProfile) : AuthState
    data class Ready(val profile: UserProfile) : AuthState
}

class AuthNotConfiguredException : Exception("Firebase non configure")

private val levelKeys = listOf("primary", "middle", "high", "university", "adult")
private val subjectKeys = listOf(
    "maths", "physics_chemistry", "biology", "history_geography", "french",
    "english", "hausa", "computer_science", "economics", "other"
)
private val goalOptions = listOf(10, 20, 30, 45, 60)

/**
 * Comptes Niger Study : Firebase Authentication (e-mail / mot de passe) et
 * profil dans Firestore, document users/{uid}. Aucun mode invite.
 *
 * Tant que google-services.json n'est pas depose (voir JOURNAL.md),
 * BuildConfig.FIREBASE_CONFIGURED vaut false : l'appli affiche l'accueil
 * avec un avis clair au lieu de planter sur Firebase non initialise.
 */
class AuthController(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("ns", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val configured: Boolean = BuildConfig.FIREBASE_CONFIGURED

    var state by mutableStateOf<AuthState>(AuthState.Loading)
        private set

    private val auth: FirebaseAuth? by lazy {
        if (configured) runCatching { FirebaseAuth.getInstance() }.getOrNull() else null
    }
    private val db: FirebaseFirestore? by lazy {
        if (configured) runCatching { FirebaseFirestore.getInstance() }.getOrNull() else null
    }

    init {
        // « Se souvenir de moi » decoche : on ferme la session au prochain
        // demarrage a froid du processus (pas lors d'un recreate() de langue
        // ou de theme, d'ou le garde-fou par processus).
        if (!coldStartChecked) {
            coldStartChecked = true
            if (prefs.getBoolean("session_only", false)) {
                prefs.edit().remove("session_only").apply()
                runCatching { auth?.signOut() }
            }
        }
        refresh()
    }

    fun refresh() {
        val user = auth?.currentUser
        if (user == null) {
            state = AuthState.SignedOut
            return
        }
        state = AuthState.Loading
        scope.launch {
            state = runCatching { loadState(user.uid, user.displayName, user.email) }
                .getOrElse { AuthState.LoadFailed }
        }
    }

    private suspend fun loadState(uid: String, displayName: String?, email: String?): AuthState {
        val fallback = UserProfile(uid, displayName.orEmpty(), email.orEmpty())
        val doc = db?.collection("users")?.document(uid)?.get()?.await()
        if (doc == null || !doc.exists()) return AuthState.Onboarding(fallback)
        val profile = UserProfile(
            uid = uid,
            name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: fallback.name,
            email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: fallback.email
        )
        val onboarded = doc.getBoolean("onboarded") == true || prefs.getBoolean("onboarded_$uid", false)
        return if (onboarded) AuthState.Ready(profile) else AuthState.Onboarding(profile)
    }

    private fun requireAuth(): FirebaseAuth = auth ?: throw AuthNotConfiguredException()

    suspend fun signUp(name: String, email: String, password: String, language: String) {
        val a = requireAuth()
        a.setLanguageCode(language)
        val result = a.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: throw IllegalStateException("Compte cree sans utilisateur")
        runCatching {
            user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()).await()
        }
        prefs.edit().remove("session_only").apply()
        // Creation du profil ; si Firestore refuse (regles pas encore publiees,
        // hors ligne...), la personnalisation reessaiera en fusionnant.
        runCatching {
            db?.collection("users")?.document(user.uid)?.set(
                mapOf(
                    "name" to name.trim(),
                    "email" to email.trim(),
                    "level" to null,
                    "subjects" to emptyList<String>(),
                    "goalMinutes" to 20,
                    "examDate" to null,
                    "language" to language,
                    "onboarded" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )?.await()
        }
        state = AuthState.Onboarding(UserProfile(user.uid, name.trim(), email.trim()))
    }

    suspend fun signIn(email: String, password: String, remember: Boolean, language: String) {
        val a = requireAuth()
        a.setLanguageCode(language)
        val result = a.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: throw IllegalStateException("Connexion sans utilisateur")
        prefs.edit().putBoolean("session_only", !remember).apply()
        state = loadState(user.uid, user.displayName, user.email)
    }

    suspend fun sendPasswordReset(email: String, language: String) {
        val a = requireAuth()
        a.setLanguageCode(language)
        a.sendPasswordResetEmail(email.trim()).await()
    }

    /** Retourne false si l'ecriture Firestore a echoue (l'utilisateur peut continuer quand meme). */
    suspend fun saveOnboarding(
        level: String?, subjects: List<String>, goalMinutes: Int, examDate: String?, language: String
    ): Boolean {
        val user = auth?.currentUser ?: return false
        val saved = runCatching {
            val ref = db?.collection("users")?.document(user.uid) ?: throw AuthNotConfiguredException()
            val exists = ref.get().await().exists()
            val data = mutableMapOf<String, Any?>(
                "name" to (user.displayName ?: ""),
                "email" to (user.email ?: ""),
                "level" to level,
                "subjects" to subjects,
                "goalMinutes" to goalMinutes,
                "examDate" to examDate,
                "language" to language,
                "onboarded" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!exists) data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data, SetOptions.merge()).await()
        }.isSuccess
        if (saved) finishLocally()
        return saved
    }

    fun finishLocally() {
        val user = auth?.currentUser ?: return
        prefs.edit().putBoolean("onboarded_${user.uid}", true).apply()
        state = AuthState.Ready(UserProfile(user.uid, user.displayName.orEmpty(), user.email.orEmpty()))
    }

    fun signOut() {
        runCatching { auth?.signOut() }
        prefs.edit().remove("session_only").apply()
        state = AuthState.SignedOut
    }

    companion object {
        private var coldStartChecked = false
    }
}

fun authErrorRes(e: Throwable): Int = when {
    e is AuthNotConfiguredException -> R.string.auth_not_configured
    e is FirebaseAuthException -> when (e.errorCode) {
        "ERROR_INVALID_EMAIL" -> R.string.err_email
        "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL" -> R.string.err_invalid_credentials
        "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.err_account_exists
        "ERROR_WEAK_PASSWORD" -> R.string.err_password
        "ERROR_NETWORK_REQUEST_FAILED" -> R.string.err_network
        "ERROR_TOO_MANY_REQUESTS" -> R.string.err_too_many
        "ERROR_USER_DISABLED" -> R.string.err_user_disabled
        "ERROR_OPERATION_NOT_ALLOWED" -> R.string.err_not_allowed
        else -> R.string.err_generic
    }
    else -> R.string.err_generic
}

private fun emailOk(email: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

/** 0 = vide, 1 = faible, 2 = moyen, 3 = bon, 4 = excellent. */
private fun passwordScore(pw: String): Int {
    if (pw.isEmpty()) return 0
    var score = 0
    if (pw.length >= 8) score++
    if (pw.any { it.isDigit() } && pw.any { it.isLetter() }) score++
    if (pw.length >= 12) score++
    if ((pw.any { it.isLowerCase() } && pw.any { it.isUpperCase() }) || pw.any { !it.isLetterOrDigit() }) score++
    return score.coerceIn(1, 4)
}

private fun passwordOk(pw: String): Boolean =
    pw.length >= 8 && pw.any { it.isLetter() } && pw.any { it.isDigit() }

private enum class AuthScreen { Welcome, SignUp, SignIn, Forgot, ForgotSent }

@Composable
fun AuthScreens(controller: AuthController, onLanguageChange: (String) -> Unit) {
    var screen by rememberSaveable { mutableStateOf(AuthScreen.Welcome) }
    Surface(
        Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
    when (val s = controller.state) {
        AuthState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
        }
        AuthState.LoadFailed -> Column(
            Modifier.fillMaxSize().padding(24.dp),
            Arrangement.Center, Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.err_profile_load), textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = controller::refresh) { Text(stringResource(R.string.retry)) }
            TextButton(onClick = controller::signOut, colors = nigerLinkButtonColors()) { Text(stringResource(R.string.sign_out)) }
        }
        is AuthState.Onboarding -> OnboardingScreen(controller)
        else -> {
            BackHandler(enabled = screen != AuthScreen.Welcome) { screen = AuthScreen.Welcome }
            when (screen) {
                AuthScreen.Welcome -> WelcomeScreen(
                    configured = controller.configured,
                    onSignUp = { screen = AuthScreen.SignUp },
                    onSignIn = { screen = AuthScreen.SignIn },
                    onLanguageChange = onLanguageChange
                )
                AuthScreen.SignUp -> SignUpScreen(
                    controller = controller,
                    onSignIn = { screen = AuthScreen.SignIn }
                )
                AuthScreen.SignIn -> SignInScreen(
                    controller = controller,
                    onSignUp = { screen = AuthScreen.SignUp },
                    onForgot = { screen = AuthScreen.Forgot }
                )
                AuthScreen.Forgot -> ForgotScreen(
                    controller = controller,
                    onSent = { screen = AuthScreen.ForgotSent },
                    onBack = { screen = AuthScreen.SignIn }
                )
                AuthScreen.ForgotSent -> ForgotSentScreen(onBack = { screen = AuthScreen.SignIn })
            }
        }
    }
    }
}

@Composable
private fun PatternBand(modifier: Modifier = Modifier) {
    val orange = MaterialTheme.colorScheme.primary
    val green = MaterialTheme.colorScheme.secondary
    Canvas(modifier.fillMaxWidth().height(22.dp)) {
        val u = 14.dp.toPx()
        var x = 0f
        var flip = false
        while (x < size.width) {
            val path = Path().apply {
                if (!flip) {
                    moveTo(x, 11.dp.toPx()); lineTo(x + u, 3.dp.toPx()); lineTo(x + 2 * u, 11.dp.toPx())
                } else {
                    moveTo(x, 11.dp.toPx()); lineTo(x + u, 19.dp.toPx()); lineTo(x + 2 * u, 11.dp.toPx())
                }
                close()
            }
            drawPath(path, if (flip) green.copy(alpha = 0.55f) else orange.copy(alpha = 0.65f))
            x += u
            flip = !flip
        }
    }
}

/** Illustration d'accueil : chapeau de diplome, d'apres illuCap de la maquette. */
@Composable
private fun CapIllustration(modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surface
    val orange = Color(0xFFE05206)
    val green = Color(0xFF0DB02B)
    Canvas(modifier.size(width = 180.dp, height = 120.dp)) {
        fun p(x: Float, y: Float) = Offset(size.width * x / 180f, size.height * y / 120f)
        val board = Path().apply {
            moveTo(p(20f, 54f).x, p(20f, 54f).y)
            lineTo(p(90f, 24f).x, p(90f, 24f).y)
            lineTo(p(160f, 54f).x, p(160f, 54f).y)
            lineTo(p(90f, 84f).x, p(90f, 84f).y)
            close()
        }
        drawPath(board, surface)
        drawPath(board, ink, style = Stroke(width = 2.5.dp.toPx()))
        val head = Path().apply {
            moveTo(p(46f, 66f).x, p(46f, 66f).y)
            lineTo(p(46f, 84f).x, p(46f, 84f).y)
            quadraticBezierTo(p(46f, 100f).x, p(46f, 100f).y, p(90f, 100f).x, p(90f, 100f).y)
            quadraticBezierTo(p(134f, 100f).x, p(134f, 100f).y, p(134f, 84f).x, p(134f, 84f).y)
            lineTo(p(134f, 66f).x, p(134f, 66f).y)
        }
        drawPath(head, ink, style = Stroke(width = 2.5.dp.toPx()))
        drawLine(orange, p(160f, 54f), p(160f, 76f), strokeWidth = 3.dp.toPx())
        drawCircle(orange, radius = 3.5.dp.toPx(), center = p(160f, 80f))
        drawLine(green.copy(alpha = 0.7f), p(12f, 106f), p(44f, 106f), strokeWidth = 2.dp.toPx())
        drawLine(green.copy(alpha = 0.7f), p(136f, 106f), p(168f, 106f), strokeWidth = 2.dp.toPx())
    }
}

@Composable
private fun WelcomeScreen(
    configured: Boolean,
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    onLanguageChange: (String) -> Unit
) {
    val currentLang = LocalConfiguration.current.locales[0].language
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = nigerCardColors(),
            border = nigerCardBorder()
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(250.dp))
                Text(
                    stringResource(R.string.slogan),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.hero_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                AssistChip(
                    onClick = {},
                    label = { Text(stringResource(R.string.free_badge)) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    border = AssistChipDefaults.assistChipBorder(
                        enabled = true,
                        borderColor = MaterialTheme.colorScheme.secondary
                    )
                )
                CapIllustration()
                PatternBand()
                if (!configured) {
                    Text(
                        stringResource(R.string.auth_not_configured),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                Button(onClick = onSignUp, Modifier.fillMaxWidth().height(52.dp)) {
                    Text(stringResource(R.string.create_account))
                }
                OutlinedButton(onClick = onSignIn, Modifier.fillMaxWidth().height(52.dp), colors = nigerOutlinedButtonColors(), border = nigerOutlinedButtonBorder()) {
                    Text(stringResource(R.string.sign_in))
                }
            }
        }
        FeatureCard(R.drawable.ic_library, R.string.feat1, R.string.feat1d)
        FeatureCard(R.drawable.ic_cards, R.string.feat2, R.string.feat2d)
        FeatureCard(R.drawable.ic_spark, R.string.feat3, R.string.feat3d)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            listOf("fr" to "Français", "en" to "English", "ha" to "Hausa").forEach { (code, name) ->
                FilterChip(
                    selected = currentLang == code,
                    onClick = { if (currentLang != code) onLanguageChange(code) },
                    label = { Text(name) },
                    modifier = Modifier.padding(horizontal = 4.dp),
                    colors = nigerChipColors(),
                    border = nigerChipBorder(currentLang == code)
                )
            }
        }
    }
}

@Composable
private fun FeatureCard(icon: Int, title: Int, desc: Int) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = nigerCardColors(),
        border = nigerCardBorder()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AuthCard(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = nigerCardColors(),
            border = nigerCardBorder()
        ) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(200.dp))
                Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
                content()
            }
        }
    }
}

@Composable
private fun ErrorText(res: Int?) {
    if (res != null) {
        Text(
            stringResource(res),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SubmitButton(label: Int, busy: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        if (busy) {
            CircularProgressIndicator(
                Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.loading))
        } else {
            Text(stringResource(label))
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onChange: (String) -> Unit,
    label: Int,
    error: Int?,
    supporting: (@Composable () -> Unit)? = null
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = true,
        isError = error != null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            TextButton(onClick = { visible = !visible }, colors = nigerLinkButtonColors()) {
                Text(stringResource(if (visible) R.string.hide_password else R.string.show_password))
            }
        },
        supportingText = {
            when {
                error != null -> Text(stringResource(error), color = MaterialTheme.colorScheme.error)
                supporting != null -> supporting()
            }
        },
        colors = nigerTextFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun EmailField(value: String, onChange: (String) -> Unit, error: Int?) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.email)) },
        singleLine = true,
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        supportingText = {
            if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
        },
        colors = nigerTextFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SignUpScreen(controller: AuthController, onSignIn: () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var terms by rememberSaveable { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<Int?>(null) }
    var emailError by remember { mutableStateOf<Int?>(null) }
    var passwordError by remember { mutableStateOf<Int?>(null) }
    var confirmError by remember { mutableStateOf<Int?>(null) }
    var termsError by remember { mutableStateOf<Int?>(null) }
    var generalError by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    val score = passwordScore(password)

    AuthCard(R.string.sign_up) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.full_name)) },
            singleLine = true,
            isError = nameError != null,
            supportingText = {
                if (nameError != null) Text(stringResource(nameError!!), color = MaterialTheme.colorScheme.error)
            },
            colors = nigerTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        EmailField(email, { email = it }, emailError)
        PasswordField(password, { password = it }, R.string.password, passwordError) {
            Column(Modifier.fillMaxWidth()) {
                LinearProgressIndicator(
                    progress = { score / 4f },
                    modifier = Modifier.fillMaxWidth(),
                    color = when (score) {
                        0, 1 -> MaterialTheme.colorScheme.error
                        2 -> LocalNigerPalette.current.amberInk
                        else -> LocalNigerPalette.current.greenStrong
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                Text(
                    stringResource(
                        when (score) {
                            0 -> R.string.err_password
                            1 -> R.string.pw_weak
                            2 -> R.string.pw_fair
                            3 -> R.string.pw_good
                            else -> R.string.pw_strong
                        }
                    )
                )
            }
        }
        PasswordField(confirm, { confirm = it }, R.string.confirm_password, confirmError)
        Column(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = terms, onCheckedChange = { terms = it }, colors = nigerCheckboxColors())
                Text(stringResource(R.string.terms), style = MaterialTheme.typography.bodyMedium)
            }
            if (termsError != null) {
                Text(
                    stringResource(termsError!!),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        ErrorText(generalError)
        SubmitButton(R.string.create_account, busy) {
            nameError = if (name.isBlank()) R.string.err_required else null
            emailError = if (!emailOk(email)) R.string.err_email else null
            passwordError = if (!passwordOk(password)) R.string.err_password else null
            confirmError = if (confirm != password) R.string.err_password_match else null
            termsError = if (!terms) R.string.err_terms else null
            generalError = null
            if (listOf(nameError, emailError, passwordError, confirmError, termsError).any { it != null }) {
                return@SubmitButton
            }
            busy = true
            scope.launch {
                runCatching { controller.signUp(name, email, password, language) }
                    .onFailure { generalError = authErrorRes(it) }
                busy = false
            }
        }
        TextButton(onClick = onSignIn, colors = nigerLinkButtonColors()) {
            Text(stringResource(R.string.have_account) + " " + stringResource(R.string.sign_in))
        }
    }
}

@Composable
private fun SignInScreen(controller: AuthController, onSignUp: () -> Unit, onForgot: () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var rememberMe by rememberSaveable { mutableStateOf(true) }
    var emailError by remember { mutableStateOf<Int?>(null) }
    var passwordError by remember { mutableStateOf<Int?>(null) }
    var generalError by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }

    AuthCard(R.string.sign_in) {
        EmailField(email, { email = it }, emailError)
        PasswordField(password, { password = it }, R.string.password, passwordError)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = rememberMe, onCheckedChange = { rememberMe = it }, colors = nigerCheckboxColors())
            Text(stringResource(R.string.remember_me), style = MaterialTheme.typography.bodyMedium)
        }
        ErrorText(generalError)
        SubmitButton(R.string.sign_in, busy) {
            emailError = if (!emailOk(email)) R.string.err_email else null
            passwordError = if (password.isEmpty()) R.string.err_required else null
            generalError = null
            if (emailError != null || passwordError != null) return@SubmitButton
            busy = true
            scope.launch {
                runCatching { controller.signIn(email, password, rememberMe, language) }
                    .onFailure { generalError = authErrorRes(it) }
                busy = false
            }
        }
        TextButton(onClick = onForgot, colors = nigerLinkButtonColors()) { Text(stringResource(R.string.forgot_password)) }
        TextButton(onClick = onSignUp, colors = nigerLinkButtonColors()) {
            Text(stringResource(R.string.no_account) + " " + stringResource(R.string.sign_up))
        }
    }
}

@Composable
private fun ForgotScreen(controller: AuthController, onSent: () -> Unit, onBack: () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var emailError by remember { mutableStateOf<Int?>(null) }
    var generalError by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }

    AuthCard(R.string.forgot_title) {
        Text(
            stringResource(R.string.forgot_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        EmailField(email, { email = it }, emailError)
        ErrorText(generalError)
        SubmitButton(R.string.forgot_send, busy) {
            emailError = if (!emailOk(email)) R.string.err_email else null
            generalError = null
            if (emailError != null) return@SubmitButton
            busy = true
            scope.launch {
                runCatching { controller.sendPasswordReset(email, language) }
                    .onSuccess { onSent() }
                    .onFailure { generalError = authErrorRes(it) }
                busy = false
            }
        }
        TextButton(onClick = onBack, colors = nigerLinkButtonColors()) { Text(stringResource(R.string.back_to_sign_in)) }
    }
}

@Composable
private fun ForgotSentScreen(onBack: () -> Unit) {
    AuthCard(R.string.forgot_sent) {
        Text(
            stringResource(R.string.forgot_sent_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(onClick = onBack, Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.back_to_sign_in))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OnboardingScreen(controller: AuthController) {
    val language = LocalConfiguration.current.locales[0].language
    val scope = rememberCoroutineScope()
    val levels = stringArrayResource(R.array.levels)
    val subjects = stringArrayResource(R.array.subjects)
    var step by rememberSaveable { mutableIntStateOf(0) }
    var level by rememberSaveable { mutableStateOf<String?>(null) }
    var chosenSubjects by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var goal by rememberSaveable { mutableIntStateOf(20) }
    var examDate by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    BackHandler(enabled = step > 0) { step-- }

    fun finish() {
        busy = true
        saveFailed = false
        scope.launch {
            val saved = controller.saveOnboarding(level, chosenSubjects, goal, examDate, language)
            if (!saved) saveFailed = true
            busy = false
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(120.dp))
            TextButton(onClick = { finish() }, enabled = !busy, colors = nigerLinkButtonColors()) { Text(stringResource(R.string.skip)) }
        }
        Text(stringResource(R.string.ob_title), style = MaterialTheme.typography.titleLarge)
        LinearProgressIndicator(
            progress = { (step + 1) / 4f },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
        Text(
            stringResource(R.string.ob_step, step + 1),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = nigerCardColors(),
            border = nigerCardBorder()
        ) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    0 -> {
                        Text(stringResource(R.string.ob_level), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.ob_level_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            levelKeys.forEachIndexed { i, key ->
                                FilterChip(
                                    selected = level == key,
                                    onClick = { level = key },
                                    label = { Text(levels.getOrElse(i) { key }) },
                                    colors = nigerChipColors(),
                                    border = nigerChipBorder(level == key)
                                )
                            }
                        }
                    }
                    1 -> {
                        Text(stringResource(R.string.ob_subjects), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.ob_subjects_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            subjectKeys.forEachIndexed { i, key ->
                                FilterChip(
                                    selected = key in chosenSubjects,
                                    onClick = {
                                        chosenSubjects =
                                            if (key in chosenSubjects) chosenSubjects - key else chosenSubjects + key
                                    },
                                    label = { Text(subjects.getOrElse(i) { key }) },
                                    colors = nigerChipColors(),
                                    border = nigerChipBorder(key in chosenSubjects)
                                )
                            }
                        }
                    }
                    2 -> {
                        Text(stringResource(R.string.ob_goal), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.ob_goal_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            goalOptions.forEach { minutes ->
                                FilterChip(
                                    selected = goal == minutes,
                                    onClick = { goal = minutes },
                                    label = { Text(stringResource(R.string.min_per_day, minutes)) },
                                    colors = nigerChipColors(),
                                    border = nigerChipBorder(goal == minutes)
                                )
                            }
                        }
                    }
                    else -> {
                        Text(
                            stringResource(R.string.ob_exam) + " (" + stringResource(R.string.optional) + ")",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            stringResource(R.string.ob_exam_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val formatted = examDate?.let {
                            runCatching {
                                LocalDate.parse(it).format(
                                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                                        .withLocale(Locale(language))
                                )
                            }.getOrNull()
                        }
                        OutlinedButton(onClick = { showDatePicker = true }, Modifier.fillMaxWidth().height(52.dp), colors = nigerOutlinedButtonColors(), border = nigerOutlinedButtonBorder()) {
                            Text(formatted ?: stringResource(R.string.ob_exam_pick))
                        }
                        if (examDate != null) {
                            TextButton(onClick = { examDate = null }, colors = nigerLinkButtonColors()) {
                                Text(stringResource(R.string.ob_exam_clear))
                            }
                        }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CapIllustration() }
                    }
                }
            }
        }
        if (saveFailed) {
            ErrorText(R.string.err_profile_save)
            OutlinedButton(onClick = controller::finishLocally, Modifier.fillMaxWidth(), colors = nigerOutlinedButtonColors(), border = nigerOutlinedButtonBorder()) {
                Text(stringResource(R.string.continue_anyway))
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            if (step > 0) {
                OutlinedButton(onClick = { step-- }, enabled = !busy, colors = nigerOutlinedButtonColors(), border = nigerOutlinedButtonBorder()) { Text(stringResource(R.string.back)) }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            val canNext = when (step) {
                0 -> level != null
                1 -> chosenSubjects.isNotEmpty()
                else -> true
            }
            if (step < 3) {
                Button(onClick = { step++ }, enabled = canNext && !busy) { Text(stringResource(R.string.next)) }
            } else {
                Button(
                    onClick = { finish() },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LocalNigerPalette.current.greenStrong,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.ob_finish))
                }
            }
        }
        TextButton(onClick = controller::signOut, modifier = Modifier.align(Alignment.CenterHorizontally), colors = nigerLinkButtonColors()) {
            Text(stringResource(R.string.sign_out))
        }
    }

    if (showDatePicker) {
        val initial = examDate?.let {
            runCatching { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        examDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }, colors = nigerLinkButtonColors()) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }, colors = nigerLinkButtonColors()) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
