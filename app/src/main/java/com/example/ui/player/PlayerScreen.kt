package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.network.NetworkConfig
import com.example.gecko.GeckoManager
import com.example.ui.theme.KinoAccent
import com.example.ui.theme.KinoBackground
import com.example.ui.theme.KinoOutline
import com.example.ui.theme.KinoTextPrimary
import com.example.ui.theme.KinoTextSecondary
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebRequestError

@Composable
fun PlayerScreen(
    providerType: String,
    iframeUrl: String,
    movieTitle: String,
    geckoManager: GeckoManager,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val runtime = remember(geckoManager) {
        geckoManager.initializeRuntime()
        geckoManager.runtime
    }

    var canGoBack by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var hasLoadError by remember(iframeUrl) { mutableStateOf(false) }

    val session = remember(runtime, iframeUrl) {
        if (runtime != null) GeckoSession() else null
    }

    val handleBack = {
        val activeSession = session
        if (activeSession != null && canGoBack) {
            activeSession.goBack()
        } else {
            onNavigateBack()
        }
    }

    BackHandler(onBack = handleBack)

    DisposableEffect(session, runtime, iframeUrl) {
        if (session == null || runtime == null) {
            hasLoadError = true
            return@DisposableEffect onDispose {}
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                isLoading = true
                hasLoadError = false
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                isLoading = false
                if (!success) {
                    loadProgress = 0
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                loadProgress = progress
            }
        }

        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onCanGoBack(session: GeckoSession, canGoBackValue: Boolean) {
                canGoBack = canGoBackValue
            }

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError,
            ): GeckoResult<String>? {
                hasLoadError = true
                isLoading = false
                return null
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                isFullScreen = fullScreen
                activity?.let { act ->
                    setImmersiveMode(act, view, fullScreen)
                }
            }
        }

        session.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission,
            ): GeckoResult<Int>? {
                return when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE,
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE -> {
                        GeckoResult.fromValue(
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        )
                    }

                    else -> super.onContentPermissionRequest(session, perm)
                }
            }
        }

        session.open(runtime)
        session.load(
            GeckoSession.Loader()
                .uri(iframeUrl)
                .referrer(NetworkConfig.PLAYER_REFERER),
        )

        onDispose {
            activity?.let { act ->
                setImmersiveMode(act, view, false)
            }
            session.close()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (session != null && !hasLoadError) {
            AndroidView(
                factory = { ctx ->
                    GeckoView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(AndroidColor.BLACK)
                        setSession(session)
                    }
                },
                update = { geckoView ->
                    if (geckoView.session !== session) {
                        geckoView.setSession(session)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("gecko_player_view"),
            )
        }

        AnimatedVisibility(
            visible = !isFullScreen && !hasLoadError,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = handleBack,
                    color = Color(0xCC111111),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, KinoOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_back_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = KinoTextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.back_cd),
                            style = MaterialTheme.typography.labelLarge,
                            color = KinoTextPrimary,
                        )
                    }
                }

                Surface(
                    color = Color(0xB3111111),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, KinoOutline),
                ) {
                    Text(
                        text = buildString {
                            append(providerType)
                            if (movieTitle.isNotBlank()) {
                                append(" · ")
                                append(movieTitle)
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = KinoTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        if ((isLoading || loadProgress in 1..99) && !hasLoadError) {
            LinearProgressIndicator(
                progress = { (loadProgress.coerceIn(0, 100)) / 100f },
                color = KinoAccent,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .testTag("player_progress_indicator"),
            )
        }

        if (hasLoadError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KinoBackground)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 360.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = KinoAccent,
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.player_error_message),
                        style = MaterialTheme.typography.titleLarge,
                        color = KinoTextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onNavigateBack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KinoAccent,
                            contentColor = KinoTextPrimary,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_error_back_button"),
                    ) {
                        Text(stringResource(R.string.player_back_to_watch))
                    }
                }
            }
        }
    }
}

private fun setImmersiveMode(
    activity: Activity,
    view: android.view.View,
    enabled: Boolean,
) {
    val window = activity.window ?: return
    val controller = WindowCompat.getInsetsController(window, view)
    if (enabled) {
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
