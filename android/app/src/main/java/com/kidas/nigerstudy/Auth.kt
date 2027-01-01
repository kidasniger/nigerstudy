package com.kidas.nigerstudy

import android.content.Context
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

data class UserProfile(val uid: String, val name: String, val email: String, val goalMinutes: Int = 20)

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
            email = doc.getString("email")?.takeIf { it.isNotBlank() } ?: fallback.email,
            goalMinutes = (doc.getLong("goalMinutes") ?: 20L).toInt().coerceAtLeast(1)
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
    private var pendingGoalMinutes = 20

    suspend fun saveOnboarding(
        level: String?, subjects: List<String>, goalMinutes: Int, examDate: String?, language: String
    ): Boolean {
        pendingGoalMinutes = goalMinutes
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
        state = AuthState.Ready(UserProfile(user.uid, user.displayName.orEmpty(), user.email.orEmpty(), pendingGoalMinutes))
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
            Modifier.fillMaxSize().statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp)
        ) {
            NigerCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)) {
                NigerBanner(stringResource(R.string.err_profile_load), Modifier.padding(bottom = 14.dp))
                NigerButton(stringResource(R.string.retry), controller::refresh, Modifier.fillMaxWidth())
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    NigerLinkButton(stringResource(R.string.sign_out), controller::signOut)
                }
            }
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

/** Bandeau à motifs de la maquette (patternBand) : triangles primary-soft / green-soft. */
@Composable
private fun PatternBand(width: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val orange = MaterialTheme.colorScheme.primaryContainer
    val green = MaterialTheme.colorScheme.secondaryContainer
    Canvas(modifier.width(width).height(22.dp)) {
        val u = 14.dp.toPx()
        var x = 0f
        while (x < size.width) {
            val up = Path().apply {
                moveTo(x, 11.dp.toPx()); lineTo(x + u, 3.dp.toPx()); lineTo(x + 2 * u, 11.dp.toPx()); close()
            }
            drawPath(up, orange)
            val down = Path().apply {
                moveTo(x + u, 11.dp.toPx()); lineTo(x + 2 * u, 19.dp.toPx()); lineTo(x + 3 * u, 11.dp.toPx()); close()
            }
            drawPath(down, green)
            x += 2 * u
        }
    }
}

/** Illustration d'accueil de la maquette (illuHero, 300x169) redessinée en Canvas. */
@Composable
private fun HeroIllustration(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    Canvas(modifier.fillMaxWidth().aspectRatio(320f / 180f)) {
        val sx = size.width / 320f
        val sy = size.height / 180f
        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
        drawCircle(scheme.primaryContainer, radius = 34f * sx, center = p(252f, 46f))
        drawCircle(scheme.primary, radius = 22f * sx, center = p(252f, 46f))
        val cloud = Path().apply {
            moveTo(p(14f, 52f).x, p(14f, 52f).y)
            cubicTo(p(28f, 49f).x, p(28f, 49f).y, p(38f, 56f).x, p(38f, 56f).y, p(48f, 55f).x, p(48f, 55f).y)
            moveTo(p(42f, 66f).x, p(42f, 66f).y)
            cubicTo(p(51f, 64f).x, p(51f, 64f).y, p(57f, 68f).x, p(57f, 68f).y, p(64f, 68f).x, p(64f, 68f).y)
        }
        drawPath(cloud, scheme.onSurfaceVariant.copy(alpha = 0.5f),
            style = Stroke(width = 1.6f * sx, cap = StrokeCap.Round))
        val hill1 = Path().apply {
            moveTo(0f, p(0f, 148f).y)
            cubicTo(p(46f, 122f).x, p(46f, 122f).y, p(76f, 132f).x, p(76f, 132f).y, p(108f, 140f).x, p(108f, 140f).y)
            cubicTo(p(142f, 149f).x, p(142f, 149f).y, p(170f, 144f).x, p(170f, 144f).y, p(200f, 130f).x, p(200f, 130f).y)
            cubicTo(p(222f, 120f).x, p(222f, 120f).y, p(248f, 118f).x, p(248f, 118f).y, p(320f, 128f).x, p(320f, 128f).y)
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(hill1, scheme.secondaryContainer)
        val hill2 = Path().apply {
            moveTo(0f, p(0f, 168f).y)
            cubicTo(p(60f, 150f).x, p(60f, 150f).y, p(106f, 160f).x, p(106f, 160f).y, p(150f, 170f).x, p(150f, 170f).y)
            cubicTo(p(190f, 179f).x, p(190f, 179f).y, p(224f, 174f).x, p(224f, 174f).y, p(320f, 156f).x, p(320f, 156f).y)
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(hill2, scheme.surfaceVariant)
        // Arbre
        val trunk = Path().apply {
            moveTo(p(150f, 96f).x, p(150f, 96f).y)
            cubicTo(p(152f, 108f).x, p(152f, 108f).y, p(156f, 126f).x, p(156f, 126f).y, p(157f, 138f).x, p(157f, 138f).y)
            moveTo(p(150f, 96f).x, p(150f, 96f).y)
            cubicTo(p(148f, 106f).x, p(148f, 106f).y, p(142f, 112f).x, p(142f, 112f).y, p(128f, 118f).x, p(128f, 118f).y)
        }
        drawPath(trunk, scheme.onSurface.copy(alpha = 0.8f),
            style = Stroke(width = 3f * sx, cap = StrokeCap.Round))
        val leaf1 = Path().apply {
            moveTo(p(128f, 112f).x, p(128f, 112f).y)
            cubicTo(p(114f, 116f).x, p(114f, 116f).y, p(100f, 114f).x, p(100f, 114f).y, p(92f, 106f).x, p(92f, 106f).y)
            cubicTo(p(106f, 98f).x, p(106f, 98f).y, p(122f, 100f).x, p(122f, 100f).y, p(128f, 112f).x, p(128f, 112f).y)
            close()
        }
        val leaf2 = Path().apply {
            moveTo(p(155f, 116f).x, p(155f, 116f).y)
            cubicTo(p(171f, 118f).x, p(171f, 118f).y, p(185f, 112f).x, p(185f, 112f).y, p(189f, 103f).x, p(189f, 103f).y)
            cubicTo(p(174f, 100f).x, p(174f, 100f).y, p(159f, 105f).x, p(159f, 105f).y, p(155f, 116f).x, p(155f, 116f).y)
            close()
        }
        drawPath(leaf1, scheme.onSurface.copy(alpha = 0.8f))
        drawPath(leaf2, scheme.onSurface.copy(alpha = 0.8f))
        // Livre ouvert (translate 38,118)
        drawRoundRect(scheme.surfaceContainerHighest, topLeft = p(38f, 132f),
            size = Size(58f * sx, 8f * sy), cornerRadius = CornerRadius(4f * sx, 4f * sy))
        val book = Path().apply {
            moveTo(p(42f, 134f).x, p(42f, 134f).y)
            cubicTo(p(50f, 140f).x, p(50f, 140f).y, p(60f, 140f).x, p(60f, 140f).y, p(68f, 134f).x, p(68f, 134f).y)
            cubicTo(p(76f, 140f).x, p(76f, 140f).y, p(86f, 140f).x, p(86f, 140f).y, p(94f, 134f).x, p(94f, 134f).y)
            lineTo(p(94f, 120f).x, p(94f, 120f).y)
            lineTo(p(42f, 120f).x, p(42f, 120f).y)
            close()
        }
        drawPath(book, scheme.surface)
        drawPath(book, palette.borderStrong, style = Stroke(width = 1.5f * sx))
        drawLine(palette.borderStrong, p(68f, 120f), p(68f, 134f), strokeWidth = 1.5f * sx)
        // Étoile
        val star = Path().apply {
            val pts = listOf(
                230f to 96f, 235f to 106f, 246f to 107.5f, 238f to 115f, 240f to 126f,
                230f to 120.5f, 220f to 126f, 222f to 115f, 214f to 107.5f, 225f to 106f
            )
            moveTo(p(pts[0].first, pts[0].second).x, p(pts[0].first, pts[0].second).y)
            pts.drop(1).forEach { lineTo(p(it.first, it.second).x, p(it.first, it.second).y) }
            close()
        }
        drawPath(star, scheme.primaryContainer)
    }
}

/** Chapeau de diplôme de la maquette (illuCap, 180x120), étape 4 de personnalisation. */
@Composable
private fun CapIllustration(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier.size(width = 180.dp, height = 120.dp)) {
        fun p(x: Float, y: Float) = Offset(size.width * x / 180f, size.height * y / 120f)
        val board = Path().apply {
            moveTo(p(20f, 54f).x, p(20f, 54f).y)
            lineTo(p(90f, 24f).x, p(90f, 24f).y)
            lineTo(p(160f, 54f).x, p(160f, 54f).y)
            lineTo(p(90f, 84f).x, p(90f, 84f).y)
            close()
        }
        drawPath(board, scheme.surface)
        drawPath(board, scheme.onSurface,
            style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round))
        val head = Path().apply {
            moveTo(p(46f, 66f).x, p(46f, 66f).y)
            lineTo(p(46f, 84f).x, p(46f, 84f).y)
            cubicTo(p(46f, 92f).x, p(46f, 92f).y, p(66f, 100f).x, p(66f, 100f).y, p(90f, 100f).x, p(90f, 100f).y)
            cubicTo(p(114f, 100f).x, p(114f, 100f).y, p(134f, 92f).x, p(134f, 92f).y, p(134f, 84f).x, p(134f, 84f).y)
            lineTo(p(134f, 66f).x, p(134f, 66f).y)
        }
        drawPath(head, scheme.onSurface, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        drawLine(scheme.primary, p(160f, 54f), p(160f, 76f),
            strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(scheme.primary, radius = 3.5.dp.toPx(), center = p(160f, 80f))
        val zig = Path().apply {
            moveTo(p(12f, 106f).x, p(12f, 106f).y)
            lineTo(p(20f, 100f).x, p(20f, 100f).y); lineTo(p(28f, 106f).x, p(28f, 106f).y)
            lineTo(p(36f, 100f).x, p(36f, 100f).y); lineTo(p(44f, 106f).x, p(44f, 106f).y)
            moveTo(p(136f, 106f).x, p(136f, 106f).y)
            lineTo(p(144f, 100f).x, p(144f, 100f).y); lineTo(p(152f, 106f).x, p(152f, 106f).y)
            lineTo(p(160f, 100f).x, p(160f, 100f).y); lineTo(p(168f, 106f).x, p(168f, 106f).y)
        }
        drawPath(zig, scheme.secondary.copy(alpha = 0.7f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Écran de démarrage maquette (.splash) : logo 250, slogan 17 semibold, bandeau, 3 points. */
@Composable
fun SplashScreen() {
    val scheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "splash")
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(30.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(250.dp))
        Text(
            stringResource(R.string.slogan),
            color = scheme.onSurfaceVariant,
            fontSize = 17.sp,
            lineHeight = 25.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        PatternBand(210.dp)
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf(scheme.primary, scheme.secondary, scheme.primary).forEachIndexed { i, color ->
                val dy by transition.animateFloat(
                    initialValue = 0f, targetValue = -7f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(500, delayMillis = i * 150, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ), label = "dot$i"
                )
                Box(
                    Modifier.offset(y = dy.dp).size(9.dp)
                        .clip(CircleShape).background(color)
                )
            }
        }
    }
}

@Composable
private fun WelcomeScreen(
    configured: Boolean,
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    onLanguageChange: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val currentLang = LocalConfiguration.current.locales[0].language
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp)
    ) {
        // .hero-card : padding 26 20 22, centré
        NigerCard(
            Modifier.fillMaxWidth(),
            padding = PaddingValues(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 22.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // .hero-top margin-bottom 14, logo 250
                Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(250.dp))
                Spacer(Modifier.height(14.dp))
                // .hero-slogan 21px, interligne 1.3, marges 6 / 10
                Text(
                    stringResource(R.string.slogan),
                    color = scheme.onSurface,
                    fontSize = 21.sp,
                    lineHeight = 27.3.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
                )
                // .hero-sub 14px muted, max 30ch, marge bas 14
                Text(
                    stringResource(R.string.hero_sub),
                    color = scheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp).padding(bottom = 14.dp)
                )
                NigerBadge(stringResource(R.string.free_badge), green = true)
                // .hero-illu marges 6 / 18, illustration 300 de large
                Box(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 18.dp),
                    contentAlignment = Alignment.Center) {
                    HeroIllustration(Modifier.widthIn(max = 300.dp))
                }
                if (!configured) {
                    NigerBanner(stringResource(R.string.auth_not_configured))
                    Spacer(Modifier.height(10.dp))
                }
                NigerButton(stringResource(R.string.create_account), onSignUp, Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                NigerButton(
                    stringResource(R.string.sign_in), onSignIn,
                    Modifier.fillMaxWidth(), kind = NigerButtonKind.Secondary
                )
            }
        }
        // .feat : margin-top 12, padding 14
        Spacer(Modifier.height(12.dp))
        FeatureCard(NigerIconKind.BookOpen, green = false, R.string.feat1, R.string.feat1d)
        Spacer(Modifier.height(12.dp))
        FeatureCard(NigerIconKind.Refresh, green = true, R.string.feat2, R.string.feat2d)
        Spacer(Modifier.height(12.dp))
        FeatureCard(NigerIconKind.Chart, green = false, R.string.feat3, R.string.feat3d)
        // Choix de langue (remplace le lien invité, supprimé par décision du propriétaire)
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            listOf("fr" to "Français", "en" to "English", "ha" to "Hausa").forEach { (code, name) ->
                NigerChip(name, selected = currentLang == code,
                    onClick = { if (currentLang != code) onLanguageChange(code) })
            }
        }
    }
}

@Composable
private fun FeatureCard(icon: NigerIconKind, green: Boolean, title: Int, desc: Int) {
    val scheme = MaterialTheme.colorScheme
    NigerCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // .li-icon 42x42 rayon 13 ; .feat-ic primary-soft / green-soft
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                    .background(if (green) scheme.secondaryContainer else scheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                NigerIcon(
                    icon, 22.dp,
                    if (green) LocalNigerPalette.current.greenInk else LocalNigerPalette.current.primaryInk
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(title), color = scheme.onSurface,
                    fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(desc), color = scheme.onSurfaceVariant,
                    fontSize = 13.sp, lineHeight = 18.85.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/**
 * .auth-wrap (padding-top 10) + .auth-card (padding 22 20) :
 * logo 200 centré (marge bas 14), titre 22 centré (marge bas 16).
 */
@Composable
private fun AuthCard(
    title: Int?,
    showLogo: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp)
    ) {
        NigerCard(
            Modifier.fillMaxWidth(),
            padding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
        ) {
            if (showLogo) {
                Box(Modifier.fillMaxWidth().padding(bottom = 14.dp), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(200.dp))
                }
            }
            if (title != null) {
                Text(
                    stringResource(title),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 22.sp,
                    lineHeight = 27.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                )
            }
            content()
        }
    }
}

/** .f-error : 12.5px semibold danger, icône alert 14, écart 6. */
@Composable
private fun FieldError(res: Int?) {
    if (res != null) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NigerIcon(NigerIconKind.Alert, 14.dp, MaterialTheme.colorScheme.error)
            Text(
                stringResource(res),
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ErrorBanner(res: Int?) {
    if (res != null) {
        NigerBanner(stringResource(res), Modifier.padding(bottom = 14.dp))
    }
}

/**
 * Champ maquette (.field + .input-wrap) : label 13 semibold au-dessus (écart 6),
 * boîte hauteur min 50, rayon 14, bordure 1.5 --border-strong, fond surface,
 * padding 0 14, icône 20 --faint, texte 15 ; focus bordure --primary et
 * anneau 3px --primary-soft ; erreur bordure --danger et anneau --danger-soft.
 * Marge bas 14 comme .field.
 */
@Composable
private fun NigerField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    icon: NigerIconKind,
    error: Int?,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    showEye: Boolean = false,
    below: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    var visible by rememberSaveable { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val borderColor = when {
        error != null -> scheme.error
        focused -> scheme.primary
        else -> palette.borderStrong
    }
    val ringColor = when {
        error != null -> scheme.errorContainer
        focused -> scheme.primaryContainer
        else -> Color.Transparent
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label, color = scheme.onSurface,
            fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold
        )
        Box(
            Modifier.fillMaxWidth()
                .border(3.dp, ringColor, RoundedCornerShape(17.dp))
                .padding(3.dp)
                .clip(shape)
                .background(scheme.surface)
                .border(1.5.dp, borderColor, shape)
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NigerIcon(icon, 20.dp, palette.faint)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = scheme.onSurface, fontFamily = NigerFontFamily, fontSize = 15.sp, lineHeight = 21.sp
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation =
                        if (password && !visible) PasswordVisualTransformation()
                        else VisualTransformation.None,
                    cursorBrush = SolidColor(palette.primaryInk),
                    modifier = Modifier.weight(1f)
                        .onFocusChanged { focused = it.isFocused }
                        .padding(vertical = 9.dp)
                )
                if (showEye) {
                    // .iw-eye 36x36 rayon 10, icône 20 muted
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button) { visible = !visible },
                        contentAlignment = Alignment.Center
                    ) {
                        NigerIcon(
                            if (visible) NigerIconKind.EyeOff else NigerIconKind.Eye,
                            20.dp, scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        below?.invoke()
        FieldError(error)
    }
}

@Composable
private fun SubmitButton(label: Int, busy: Boolean, onClick: () -> Unit) {
    NigerButton(
        text = stringResource(if (busy) R.string.loading else label),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = !busy,
        leading = if (busy) {
            {
                CircularProgressIndicator(
                    Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer,
                    strokeWidth = 2.dp
                )
            }
        } else null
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
    val scheme = MaterialTheme.colorScheme

    AuthCard(R.string.sign_up) {
        NigerField(stringResource(R.string.full_name), name, { name = it },
            NigerIconKind.User, nameError)
        NigerField(stringResource(R.string.email), email, { email = it },
            NigerIconKind.Mail, emailError, keyboardType = KeyboardType.Email)
        NigerField(
            stringResource(R.string.password), password, { password = it },
            NigerIconKind.Lock, passwordError,
            keyboardType = KeyboardType.Password, password = true, showEye = true
        ) {
            // .pw-meter 6px + .f-hint
            NigerProgressBar(
                fraction = score / 4f,
                color = when (score) {
                    0, 1 -> scheme.error
                    2 -> LocalNigerPalette.current.amberInk
                    else -> scheme.secondary
                }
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
                ),
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp, lineHeight = 16.sp
            )
        }
        NigerField(
            stringResource(R.string.confirm_password), confirm, { confirm = it },
            NigerIconKind.Lock, confirmError,
            keyboardType = KeyboardType.Password, password = true, showEye = false
        )
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            NigerCheckboxRow(terms, { terms = it }, stringResource(R.string.terms), alignTop = true)
            FieldError(termsError)
        }
        ErrorBanner(generalError)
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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            NigerLinkButton(
                stringResource(R.string.have_account) + " " + stringResource(R.string.sign_in),
                onSignIn
            )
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
        NigerField(stringResource(R.string.email), email, { email = it },
            NigerIconKind.Mail, emailError, keyboardType = KeyboardType.Email)
        NigerField(
            stringResource(R.string.password), password, { password = it },
            NigerIconKind.Lock, passwordError,
            keyboardType = KeyboardType.Password, password = true, showEye = true
        )
        NigerCheckboxRow(rememberMe, { rememberMe = it }, stringResource(R.string.remember_me))
        Spacer(Modifier.height(12.dp))
        ErrorBanner(generalError)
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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            NigerLinkButton(stringResource(R.string.forgot_password), onForgot)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            NigerLinkButton(
                stringResource(R.string.no_account) + " " + stringResource(R.string.sign_up),
                onSignUp
            )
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
    val scheme = MaterialTheme.colorScheme

    // Maquette : pas de logo sur cet écran, titre centré, description .card-sub marge bas 16
    AuthCard(R.string.forgot_title, showLogo = false) {
        Text(
            stringResource(R.string.forgot_desc),
            color = scheme.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 18.85.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        NigerField(stringResource(R.string.email), email, { email = it },
            NigerIconKind.Mail, emailError, keyboardType = KeyboardType.Email)
        ErrorBanner(generalError)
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
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            NigerLinkButton(stringResource(R.string.back_to_sign_in), onBack)
        }
    }
}

@Composable
private fun ForgotSentScreen(onBack: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Maquette : .empty (padding 30 18, haut 6), icône mail 30 sur fond vert doux,
    // h3 16.5, texte 13.5 muted, bouton pleine largeur marge haut 10
    AuthCard(title = null, showLogo = false) {
        Column(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                    .background(scheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                NigerIcon(NigerIconKind.Mail, 30.dp, LocalNigerPalette.current.greenInk)
            }
            Text(
                stringResource(R.string.forgot_sent),
                color = scheme.onSurface,
                fontSize = 16.5.sp, lineHeight = 20.6.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.forgot_sent_desc),
                color = scheme.onSurfaceVariant,
                fontSize = 13.5.sp, lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            NigerButton(stringResource(R.string.back_to_sign_in), onBack, Modifier.fillMaxWidth())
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
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current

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

    // .ob-wrap : padding-top 14, marges page 20, bas 28
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp)
    ) {
        // .ob-top margin-bottom 14 : logo 120, « Passer » .btn-ghost .btn-sm
        Row(
            Modifier.fillMaxWidth().padding(bottom = 14.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically
        ) {
            Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.width(120.dp))
            NigerButton(
                stringResource(R.string.skip), { finish() },
                kind = NigerButtonKind.GhostSmall, enabled = !busy
            )
        }
        // .ob-title 22, marge bas 14
        Text(
            stringResource(R.string.ob_title),
            color = scheme.onSurface,
            fontSize = 22.sp, lineHeight = 27.5.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 14.dp)
        )
        // .ob-steps-bar 6px + .ob-steps-txt 12 semibold muted marge haut 6
        NigerProgressBar(fraction = (step + 1) / 4f)
        Text(
            stringResource(R.string.ob_step, step + 1),
            color = scheme.onSurfaceVariant,
            fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
        )
        // .ob-card : .card + .card-pad 16, marge bas 16 ; h2 18
        NigerCard(Modifier.fillMaxWidth().padding(bottom = 16.dp), padding = PaddingValues(16.dp)) {
            val titles = listOf(R.string.ob_level, R.string.ob_subjects, R.string.ob_goal, R.string.ob_exam)
            val descs = listOf(R.string.ob_level_desc, R.string.ob_subjects_desc, R.string.ob_goal_desc, null)
            Text(
                stringResource(titles[step]),
                color = scheme.onSurface,
                fontSize = 18.sp, lineHeight = 22.5.sp, fontWeight = FontWeight.Bold
            )
            val desc = descs[step]
            if (desc != null) {
                Text(
                    stringResource(desc),
                    color = scheme.onSurfaceVariant,
                    fontSize = 13.sp, lineHeight = 18.85.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                )
            } else {
                Spacer(Modifier.height(10.dp))
            }
            when (step) {
                0 -> FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    levelKeys.forEachIndexed { i, key ->
                        Box(Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                            NigerChip(levels.getOrElse(i) { key }, selected = level == key,
                                onClick = { level = key })
                        }
                    }
                }
                1 -> FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subjectKeys.forEachIndexed { i, key ->
                        Box(Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                            NigerChip(subjects.getOrElse(i) { key }, selected = key in chosenSubjects,
                                onClick = {
                                    chosenSubjects =
                                        if (key in chosenSubjects) chosenSubjects - key else chosenSubjects + key
                                })
                        }
                    }
                }
                2 -> FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    goalOptions.forEach { minutes ->
                        Box(Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                            NigerChip(stringResource(R.string.min_per_day, minutes),
                                selected = goal == minutes, onClick = { goal = minutes })
                        }
                    }
                }
                else -> {
                    // Champ date maquette : label + (facultatif), input-wrap icône calendar,
                    // hint dessous, illustration .ob-illu marge haut 6
                    val formatted = examDate?.let {
                        runCatching {
                            LocalDate.parse(it).format(
                                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                                    .withLocale(Locale(language))
                            )
                        }.getOrNull()
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.ob_exam) + " (" + stringResource(R.string.optional) + ")",
                            color = scheme.onSurface,
                            fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold
                        )
                        val shape = RoundedCornerShape(14.dp)
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(shape)
                                .background(scheme.surface)
                                .border(1.5.dp, palette.borderStrong, shape)
                                .clickable(role = Role.Button) { showDatePicker = true }
                                .heightIn(min = 50.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NigerIcon(NigerIconKind.Calendar, 20.dp, palette.faint)
                            Text(
                                formatted ?: stringResource(R.string.ob_exam_pick),
                                color = if (formatted != null) scheme.onSurface else palette.faint,
                                fontSize = 15.sp, lineHeight = 21.sp,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                        Text(
                            stringResource(R.string.ob_exam_hint),
                            color = scheme.onSurfaceVariant,
                            fontSize = 12.sp, lineHeight = 16.sp
                        )
                        if (examDate != null) {
                            NigerLinkButton(stringResource(R.string.ob_exam_clear), { examDate = null })
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        contentAlignment = Alignment.Center
                    ) { CapIllustration() }
                }
            }
        }
        if (saveFailed) {
            NigerBanner(stringResource(R.string.err_profile_save), Modifier.padding(bottom = 12.dp))
            NigerButton(
                stringResource(R.string.continue_anyway), controller::finishLocally,
                Modifier.fillMaxWidth().padding(bottom = 12.dp), kind = NigerButtonKind.Secondary
            )
        }
        // .ob-nav : space-between, écart 10
        Row(
            Modifier.fillMaxWidth(),
            Arrangement.SpaceBetween, Alignment.CenterVertically
        ) {
            if (step > 0) {
                NigerButton(
                    stringResource(R.string.back), { step-- },
                    kind = NigerButtonKind.Secondary, enabled = !busy,
                    leading = { NigerIcon(NigerIconKind.ChevronLeft, 20.dp, scheme.onSurface) }
                )
            } else {
                Spacer(Modifier.width(1.dp))
            }
            val canNext = when (step) {
                0 -> level != null
                1 -> chosenSubjects.isNotEmpty()
                else -> true
            }
            if (step < 3) {
                NigerButton(
                    stringResource(R.string.next), { step++ },
                    enabled = canNext && !busy,
                    trailing = { NigerIcon(NigerIconKind.ChevronRight, 20.dp, scheme.onPrimary) }
                )
            } else {
                NigerButton(
                    stringResource(R.string.ob_finish), { finish() },
                    kind = NigerButtonKind.Green, enabled = !busy,
                    leading = {
                        if (busy) {
                            CircularProgressIndicator(
                                Modifier.size(18.dp), color = scheme.onPrimary,
                                trackColor = scheme.secondaryContainer, strokeWidth = 2.dp
                            )
                        } else {
                            NigerIcon(NigerIconKind.Check, 20.dp, scheme.onPrimary)
                        }
                    }
                )
            }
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
                NigerLinkButton(stringResource(R.string.ok), {
                    pickerState.selectedDateMillis?.let { millis ->
                        examDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                })
            },
            dismissButton = {
                NigerLinkButton(stringResource(R.string.cancel), { showDatePicker = false })
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
