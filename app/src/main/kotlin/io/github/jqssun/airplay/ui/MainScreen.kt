package io.github.jqssun.airplay.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn as AndroidxOptIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.jqssun.airplay.Prefs
import io.github.jqssun.airplay.R
import io.github.jqssun.airplay.service.AirPlayService.ServerState
import io.github.jqssun.airplay.ui.gestures.BrightnessState
import io.github.jqssun.airplay.ui.gestures.DoubleTapIndicator
import io.github.jqssun.airplay.ui.gestures.GestureInfoText
import io.github.jqssun.airplay.ui.gestures.SeekGestureState
import io.github.jqssun.airplay.ui.gestures.TapGestureState
import io.github.jqssun.airplay.ui.gestures.VerticalGesture
import io.github.jqssun.airplay.ui.gestures.VideoContentScale
import io.github.jqssun.airplay.ui.gestures.VerticalProgressIndicator
import io.github.jqssun.airplay.ui.gestures.VideoPlayerGestures
import io.github.jqssun.airplay.ui.gestures.VolumeAndBrightnessGestureState
import io.github.jqssun.airplay.ui.gestures.ServerVolumeState
import io.github.jqssun.airplay.ui.gestures.ZoomState
import io.github.jqssun.airplay.ui.theme.DesignBackground
import io.github.jqssun.airplay.ui.theme.DesignGlow
import io.github.jqssun.airplay.ui.theme.DesignPalette
import io.github.jqssun.airplay.viewmodel.DebugInfo
import io.github.jqssun.airplay.viewmodel.LocalNetworkAccess
import io.github.jqssun.airplay.viewmodel.MainViewModel
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.ui.compose.material3.MiniController
import androidx.media3.ui.compose.material3.buttons.NextButton
import androidx.media3.ui.compose.material3.buttons.PlayPauseButton
import androidx.media3.ui.compose.material3.buttons.PreviousButton
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    isInPip: Boolean = false,
    onSurfaceAvailable: (android.view.Surface) -> Unit,
    onSurfaceDestroyed: (android.view.Surface) -> Unit,
    onPip: () -> Unit = {},
    onLocalNetwork: () -> Unit = {}
) {
    var fullscreen by remember { mutableStateOf(false) }
    val pin by viewModel.pinCode.collectAsState()
    val connections by viewModel.connectionCount.collectAsState()
    val audioOnly by viewModel.audioOnly.collectAsState()
    val videoPlaybackActive by viewModel.videoPlaybackActive.collectAsState()
    val videoSessionPending by viewModel.videoSessionPending.collectAsState()
    val mirroringActive by viewModel.mirroringActive.collectAsState()
    val autoFullscreen by viewModel.pref(Prefs.AUTO_FULLSCREEN).collectAsState()

    // don't use movableContentOf: moving AndroidView across subcomposition boundaries makes it crash on reparent
    val video: @Composable () -> Unit = {
        val aspect by viewModel.videoAspect.collectAsState()
        VideoSurfaceView(
            onSurfaceAvailable = onSurfaceAvailable,
            onSurfaceDestroyed = onSurfaceDestroyed,
            aspectRatio = aspect
        )
    }

    // fullscreen only once mirroring reports a size: connections rise before the kind is known
    var prevMirroringActive by remember { mutableStateOf(false) }
    LaunchedEffect(mirroringActive, audioOnly, videoPlaybackActive, pin) {
        val justStarted = !prevMirroringActive && mirroringActive
        prevMirroringActive = mirroringActive
        if (justStarted && !audioOnly && !videoPlaybackActive && autoFullscreen && pin == null) {
            fullscreen = true
        }
    }

    // manual fullscreen over the idle preview is deliberate; only undo on disconnect
    LaunchedEffect(connections) {
        if (connections == 0) fullscreen = false
    }

    // leaving video playback must not fall through to a stale mirroring fullscreen
    LaunchedEffect(videoPlaybackActive) {
        if (videoPlaybackActive) fullscreen = false
    }

    val activity = LocalContext.current as? Activity
    val videoScreen = videoPlaybackActive || videoSessionPending
    LaunchedEffect(fullscreen, videoScreen) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (fullscreen || videoScreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    if (videoScreen) {
        val videoPlaybackAspect by viewModel.videoPlaybackAspect.collectAsState()
        val playback: @Composable () -> Unit = {
            VideoSurfaceView(
                onSurfaceAvailable = { viewModel.onVideoPlaybackSurfaceAvailable(it) },
                onSurfaceDestroyed = { viewModel.onVideoPlaybackSurfaceDestroyed(it) },
                aspectRatio = videoPlaybackAspect
            )
        }
        if (isInPip) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                playback()
            }
            return
        }
        val overlayTick by viewModel.videoOverlayTick.collectAsState()
        val playing by viewModel.videoPlaying.collectAsState()
        val positionMs by viewModel.videoPositionMs.collectAsState()
        val durationMs by viewModel.videoDurationMs.collectAsState()
        val scrubPositionMs by viewModel.videoScrubPositionMs.collectAsState()
        val downloadProgress by viewModel.videoDownloadProgress.collectAsState()
        val scrubbing = scrubPositionMs != null
        val downloading = downloadProgress != null
        var overlayVisible by remember { mutableStateOf(false) }
        LaunchedEffect(overlayTick, playing, scrubbing, downloading, videoPlaybackActive) {
            // tick 0 = fresh session; a pending session or a running download pins the overlay
            if (!videoPlaybackActive) {
                overlayVisible = true
            } else if (overlayTick == 0L) {
                overlayVisible = false
            } else {
                overlayVisible = true
                if (playing && !scrubbing && !downloading) {
                    delay(VIDEO_OVERLAY_HIDE_MS)
                    overlayVisible = false
                }
            }
        }
        val gestureScope = rememberCoroutineScope()
        val tapGestureState = remember(viewModel) { TapGestureState(viewModel, gestureScope) }
        val seekGestureState = remember(viewModel) { SeekGestureState(viewModel) }
        val context = LocalContext.current
        val serverVolume = remember { ServerVolumeState(context) }
        val brightnessState = remember(activity) { activity?.window?.let { BrightnessState(it) } }
        val volumeAndBrightnessGestureState = remember(serverVolume, brightnessState) {
            VolumeAndBrightnessGestureState(serverVolume, brightnessState, gestureScope)
        }
        val zoomState = remember(viewModel) { ZoomState(viewModel, gestureScope) }
        var controlsLocked by remember { mutableStateOf(false) }
        DisposableEffect(serverVolume) { serverVolume.handleLifecycle(this) }
        LaunchedEffect(overlayTick) {
            if (overlayTick == 0L) {
                zoomState.reset()
                controlsLocked = false
            }
        }
        DisposableEffect(brightnessState) {
            onDispose { brightnessState?.clearOverride() }
        }
        // orientation follows the video aspect; manual rotate holds until the next video
        LaunchedEffect(videoPlaybackAspect) {
            activity?.requestedOrientation = if (videoPlaybackAspect < 1f) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
        DisposableEffect(activity) {
            onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
        val videoPlaybackSize by viewModel.videoPlaybackSize.collectAsState()
        val buffering by viewModel.videoBuffering.collectAsState()
        val videoTitle by viewModel.videoTitle.collectAsState()
        val videoLocation by viewModel.videoLocation.collectAsState()
        val speed by viewModel.videoSpeed.collectAsState()
        val isPipSupported = remember {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        }
        var showSpeedSelector by remember { mutableStateOf(false) }
        BackHandler { viewModel.stopVideoPlayback() }

        val rootFocusRequester = remember { FocusRequester() }
        val playPauseFocusRequester = remember { FocusRequester() }
        val unlockFocusRequester = remember { FocusRequester() }
        var isPlayPauseFocused by remember { mutableStateOf(false) }
        var isUnlockFocused by remember { mutableStateOf(false) }
        LaunchedEffect(overlayVisible, controlsLocked, showSpeedSelector) {
            if (showSpeedSelector) return@LaunchedEffect
            if (!overlayVisible) {
                runCatching { rootFocusRequester.requestFocus() }
                return@LaunchedEffect
            }
            val locked = controlsLocked
            val target = if (locked) unlockFocusRequester else playPauseFocusRequester
            target.requestFocusUntilLanded(attempts = 20) { if (locked) isUnlockFocused else isPlayPauseFocused }
        }

        // dpad seeking (controls hidden): accumulate the skipped amount and briefly show it
        var dpadSeekOffsetMs by remember { mutableLongStateOf(0L) }
        var dpadSeekTargetMs by remember { mutableLongStateOf(0L) }
        var dpadSeekActive by remember { mutableStateOf(false) }
        var dpadSeekTick by remember { mutableIntStateOf(0) }
        LaunchedEffect(dpadSeekTick) {
            if (!dpadSeekActive) return@LaunchedEffect
            delay(1000)
            dpadSeekActive = false
        }
        val showDpadSeekFeedback: (Long) -> Unit = { deltaMs ->
            if (!dpadSeekActive) dpadSeekOffsetMs = 0L
            dpadSeekOffsetMs += deltaMs
            dpadSeekTargetMs = (dpadSeekTargetMs.takeIf { dpadSeekActive } ?: positionMs).plus(deltaMs)
                .coerceIn(0L, if (durationMs > 0) durationMs else Long.MAX_VALUE)
            dpadSeekActive = true
            dpadSeekTick++
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .focusRequester(rootFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (showSpeedSelector) {
                        false
                    } else {
                        handlePlayerKeyEvent(
                            keyEvent = keyEvent,
                            controlsVisible = overlayVisible,
                            controlsLocked = controlsLocked,
                            isPlayPauseFocused = isPlayPauseFocused,
                            seekIncrementMs = TapGestureState.SEEK_INCREMENT_MS,
                            viewModel = viewModel,
                            showControls = { viewModel.showVideoOverlay() },
                            unlockControls = {
                                controlsLocked = false
                                viewModel.showVideoOverlay()
                            },
                            onDpadSeek = showDpadSeekFeedback,
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            VideoContentFrame(
                aspect = videoPlaybackAspect,
                videoSizePx = videoPlaybackSize,
                contentScale = zoomState.contentScale,
                zoom = zoomState.zoom
            ) { sizeModifier ->
                VideoSurfaceView(
                    onSurfaceAvailable = { viewModel.onVideoPlaybackSurfaceAvailable(it) },
                    onSurfaceDestroyed = { viewModel.onVideoPlaybackSurfaceDestroyed(it) },
                    applyAspectRatio = false,
                    modifier = sizeModifier
                )
            }
            VideoPlayerGestures(
                enabled = videoPlaybackActive,
                locked = controlsLocked,
                onTap = {
                    // a pending session pins the overlay; taps must not unpin it
                    if (!videoPlaybackActive) return@VideoPlayerGestures
                    if (overlayVisible) overlayVisible = false else viewModel.showVideoOverlay()
                },
                tapGestureState = tapGestureState,
                seekGestureState = seekGestureState,
                volumeAndBrightnessGestureState = volumeAndBrightnessGestureState,
                zoomState = zoomState
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = overlayVisible && videoPlaybackActive && !controlsLocked,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut()
            ) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
            }
            if (buffering) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center).size(72.dp))
            }
            DoubleTapIndicator(tapGestureState = tapGestureState)
            val seekAmountMs = seekGestureState.seekAmountMs
            when {
                seekAmountMs != null -> GestureInfoText(
                    info = "${if (seekAmountMs < 0) "-" else "+"}${formatVideoTime(abs(seekAmountMs))}\n" +
                        "[${formatVideoTime(seekGestureState.targetPositionMs ?: 0)}]",
                    modifier = Modifier.align(Alignment.Center)
                )
                zoomState.isZooming -> GestureInfoText(
                    info = "${(zoomState.zoom * 100).toInt()}%",
                    modifier = Modifier.align(Alignment.Center)
                )
                zoomState.showContentScaleIndicator -> GestureInfoText(
                    info = stringResource(zoomState.contentScale.nameRes()),
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> androidx.compose.animation.AnimatedVisibility(
                    visible = overlayVisible && videoPlaybackActive && !controlsLocked,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    PlayPauseButton(
                        playing = playing,
                        onClick = { viewModel.toggleVideoPlayPause() },
                        modifier = Modifier
                            .focusRequester(playPauseFocusRequester)
                            .onFocusChanged { isPlayPauseFocused = it.hasFocus }
                    )
                }
            }
            DpadSeekIndicator(
                visible = dpadSeekActive && dpadSeekOffsetMs != 0L,
                offsetMs = dpadSeekOffsetMs,
                positionMs = dpadSeekTargetMs
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = volumeAndBrightnessGestureState.activeGesture == VerticalGesture.VOLUME,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.CenterStart).padding(24.dp)
            ) {
                VerticalProgressIndicator(value = serverVolume.percentage, icon = Icons.AutoMirrored.Rounded.VolumeUp)
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = volumeAndBrightnessGestureState.activeGesture == VerticalGesture.BRIGHTNESS,
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd).padding(24.dp)
            ) {
                VerticalProgressIndicator(value = brightnessState?.percentage ?: 0, icon = Icons.Rounded.BrightnessHigh)
            }
            if (controlsLocked) {
                if (overlayVisible) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(top = 24.dp)
                    ) {
                        UnlockButton(
                            onClick = {
                                controlsLocked = false
                                viewModel.showVideoOverlay()
                            },
                            modifier = Modifier
                                .focusRequester(unlockFocusRequester)
                                .onFocusChanged { isUnlockFocused = it.hasFocus }
                        )
                    }
                }
            } else {
                androidx.compose.animation.AnimatedVisibility(
                    visible = overlayVisible,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    VideoControlsTop(
                        title = videoTitle,
                        videoUrl = videoLocation,
                        downloadProgress = downloadProgress,
                        showDownload = durationMs > 0,
                        onBackClick = { viewModel.stopVideoPlayback() },
                        onSpeedClick = {
                            overlayVisible = false
                            showSpeedSelector = true
                        },
                        onDownloadClick = { viewModel.toggleVideoDownload() }
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = overlayVisible,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    VideoControlsBottom(
                        positionMs = scrubPositionMs ?: positionMs,
                        durationMs = durationMs,
                        contentScale = zoomState.contentScale,
                        isPipSupported = isPipSupported,
                        onRotateClick = {
                            activity?.let {
                                it.requestedOrientation =
                                    if (it.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                    } else {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    }
                            }
                        },
                        onLockClick = {
                            viewModel.showVideoOverlay()
                            controlsLocked = true
                        },
                        onContentScaleClick = {
                            viewModel.showVideoOverlay()
                            zoomState.switchToNextContentScale()
                        },
                        onPipClick = onPip,
                        onSeek = { seekGestureState.onSeek(it) },
                        onSeekEnd = { seekGestureState.onSeekEnd() },
                        seekBarModifier = Modifier
                            .focusProperties { up = playPauseFocusRequester }
                            .dpadAdjust(
                                onLeft = {
                                    viewModel.seekVideoBy(-TapGestureState.SEEK_INCREMENT_MS)
                                    viewModel.showVideoOverlay()
                                },
                                onRight = {
                                    viewModel.seekVideoBy(TapGestureState.SEEK_INCREMENT_MS)
                                    viewModel.showVideoOverlay()
                                }
                            )
                    )
                }
            }
            val skipSilence by viewModel.videoSkipSilence.collectAsState()
            PlaybackSpeedSelector(
                show = showSpeedSelector,
                speed = speed,
                skipSilence = skipSilence,
                onSpeedChange = { viewModel.setVideoSpeed(it) },
                onSkipSilenceChange = { viewModel.setVideoSkipSilence(it) },
                onDismiss = { showSpeedSelector = false }
            )
        }
        return
    }

    // pip mode: show only the video surface
    if (isInPip) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            video()
        }
        return
    }

    // restore system bars when exiting pip back to non-fullscreen
    LaunchedEffect(isInPip) {
        if (!isInPip && !fullscreen) {
            val window = activity?.window ?: return@LaunchedEffect
            WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // exit fullscreen while a pin is being shown so the dialog isn't covered
    LaunchedEffect(pin) {
        if (pin != null) fullscreen = false
    }

    var showSettings by remember { mutableStateOf(false) }
    BackHandler(enabled = showSettings) { showSettings = false }

    if (fullscreen) {
        BackHandler { fullscreen = false }
        FullscreenVideo(
            viewModel = viewModel,
            video = video,
            onExitFullscreen = { fullscreen = false },
            onPip = onPip
        )
    } else if (showSettings) {
        TvSettingsPage(viewModel = viewModel, onBack = { showSettings = false })
    } else {
        TvOverviewScreen(
            viewModel = viewModel,
            video = video,
            onFullscreen = { fullscreen = true },
            onPip = onPip,
            onOpenSettings = { showSettings = true },
            onLocalNetwork = onLocalNetwork
        )
    }

    // pin dialog
    if (pin != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissPin() },
            title = { Text(stringResource(R.string.dialog_pin_title)) },
            text = {
                Text(
                    text = pin!!,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF5F7FB),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissPin() }) { Text(stringResource(R.string.btn_ok)) }
            },
            containerColor = Color(0xFF1A1F2D)
        )
    }

}

@Composable
private fun TvOverviewScreen(
    viewModel: MainViewModel,
    video: @Composable () -> Unit,
    onFullscreen: () -> Unit,
    onPip: () -> Unit,
    onOpenSettings: () -> Unit,
    onLocalNetwork: () -> Unit
) {
    val state by viewModel.serverState.collectAsState()
    val connections by viewModel.connectionCount.collectAsState()
    val audioOnly by viewModel.audioOnly.collectAsState()
    val mirroringActive by viewModel.mirroringActive.collectAsState()
    val videoPlaybackActive by viewModel.videoPlaybackActive.collectAsState()
    val idlePreview by viewModel.pref(Prefs.IDLE_PREVIEW).collectAsState()
    val debugEnabled by viewModel.pref(Prefs.DEBUG_ENABLED).collectAsState()
    val debugInfo by viewModel.debugInfo.collectAsState()
    val videoResolution by viewModel.videoResolution.collectAsState()
    val tv = isTv()
    val primaryFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }

    // every non-audio page requests focus itself as soon as it composes
    LaunchedEffect(audioOnly, connections, tv) {
        if (tv && audioOnly && connections > 0 && state == ServerState.RUNNING) {
            playFocus.requestFocusUntilLanded(attempts = 12)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF060A15), Color(0xFF0D1730), Color(0xFF0A1020))))
    ) {
        // soft coloured glows for depth
        Box(
            Modifier.align(Alignment.TopEnd).offset(x = 150.dp, y = (-170).dp).size(520.dp)
                .background(Brush.radialGradient(listOf(Color(0x333B82F6), Color.Transparent)), CircleShape)
        )
        Box(
            Modifier.align(Alignment.BottomStart).offset(x = (-170).dp, y = 150.dp).size(560.dp)
                .background(Brush.radialGradient(listOf(Color(0x2230D158), Color.Transparent)), CircleShape)
        )

        if (state == ServerState.RUNNING && connections > 0 && audioOnly) {
            TvNowPlayingContent(viewModel, playFocus, onOpenSettings)
        } else if (state == ServerState.RUNNING && mirroringActive && !videoPlaybackActive) {
            // design04: live mirror preview + connection stats
            TvMirrorScreen(viewModel = viewModel, video = video, onPip = onPip, onFullscreen = onFullscreen)
        } else if (state == ServerState.RUNNING && idlePreview && !videoPlaybackActive) {
            // developer opt-in idle preview keeps its own surface + quick settings pill
            LaunchedEffect(Unit) { if (tv) primaryFocus.requestFocusUntilLanded(attempts = 6) }
            Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color.Black)
                        .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    video()
                    Row(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                        if (mirroringActive) {
                            IconButton(
                                onClick = onPip,
                                modifier = Modifier.dpadFocus(CircleShape).background(Color.Black.copy(0.45f), CircleShape)
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_pip), contentDescription = stringResource(R.string.cd_pip),
                                    tint = Color.White.copy(0.88f)
                                )
                            }
                            IconButton(
                                onClick = onFullscreen,
                                modifier = Modifier.dpadFocus(CircleShape).background(Color.Black.copy(0.45f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Default.Fullscreen, contentDescription = stringResource(R.string.cd_fullscreen),
                                    tint = Color.White.copy(0.88f)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(26.dp)).background(Color(0xDD0F1628))
                        .border(1.dp, Color.White.copy(0.10f), RoundedCornerShape(26.dp))
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(9.dp).background(Color(0xFF30D158), CircleShape))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (mirroringActive) "正在接收屏幕镜像" else "等待连接",
                        color = Color(0xFFE8ECF5), fontSize = 16.sp, fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.width(20.dp))
                    TvActionButton(
                        icon = Icons.Default.Settings, text = "设置", onClick = onOpenSettings,
                        modifier = Modifier.focusRequester(primaryFocus), primary = false
                    )
                }
            }
        } else {
            // design01: music idle page (default screen)
            TvIdleScreen(
                viewModel = viewModel,
                onOpenSettings = onOpenSettings,
                onLocalNetwork = onLocalNetwork
            )
        }

        if (debugEnabled && connections > 0) {
            DebugOverlay(debugInfo, Modifier.align(Alignment.TopStart).padding(10.dp))
        }
        var showRes by remember { mutableStateOf(false) }
        LaunchedEffect(videoResolution) {
            if (videoResolution.isNotEmpty() && !audioOnly) {
                showRes = true
                delay(5000)
                showRes = false
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = showRes && connections > 0 && !audioOnly,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
        ) {
            Text(text = videoResolution, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}

// design01 · default page: music idle screen (glass placeholder cover + waiting-for-cast copy)
@Composable
private fun TvIdleScreen(
    viewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onLocalNetwork: () -> Unit
) {
    val state by viewModel.serverState.collectAsState()
    val localNetwork by viewModel.localNetwork.collectAsState()
    val serverName by viewModel.pref(Prefs.SERVER_NAME).collectAsState()
    val grant = state != ServerState.RUNNING && localNetwork != LocalNetworkAccess.GRANTED
    val tv = isTv()
    val rootFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (tv) rootFocus.requestFocusUntilLanded(attempts = 10) }

    val statusText = when {
        grant -> "需要本地网络权限 · 按确定键授权"
        state == ServerState.ERROR -> stringResource(R.string.error_starting_server)
        state != ServerState.RUNNING -> "接收器未运行 · 请在设置中开启"
        else -> "接收运行中 · 设备「$serverName」"
    }
    val statusColor = when {
        grant -> Color(0xFFFFB84D)
        state == ServerState.ERROR -> Color(0xFFFF6B6B)
        state == ServerState.RUNNING -> DesignPalette.Green
        else -> DesignPalette.Dim
    }
    val statusLive = state == ServerState.RUNNING && !grant

    val pulse = rememberInfiniteTransition(label = "idlePulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f, targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "coverPulseScale"
    )
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.7f, targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "coverPulseAlpha"
    )
    val blinkAlpha by pulse.animateFloat(
        initialValue = 1f, targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "statusBlink"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(rootFocus)
            .focusable()
            // OK opens settings (local-network grant first while the permission is missing)
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        if (grant) onLocalNetwork() else onOpenSettings()
                        true
                    }
                    else -> false
                }
            }
    ) {
        DesignBackground(
            base = Brush.linearGradient(listOf(DesignPalette.BgTop, DesignPalette.BgBottom)),
            glows = listOf(
                DesignGlow(Color(0x592B4FA8), 620.dp, 0.22f, 0.40f),
                DesignGlow(Color(0x594B3FBF), 700.dp, 0.80f, 0.70f),
                DesignGlow(Color(0x4D0E7FA8), 520.dp, 0.65f, 0.15f)
            )
        )
        // dark veil over the artwork (design .veil)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x9E04060C),
                    0.45f to Color(0x6B04060C),
                    1f to Color(0xD104060C)
                )
            )
        )

        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 96.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // 360dp glass placeholder cover with breathing pulse
            Box(
                Modifier.size(360.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.linearGradient(listOf(Color(0x1AFFFFFF), Color(0x08FFFFFF))))
                    .border(1.dp, Color.White.copy(0.18f), RoundedCornerShape(32.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.matchParentSize().clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0x24FFFFFF), Color.Transparent),
                                start = Offset(0f, 0f),
                                end = Offset(0.45f, 1f)
                            )
                        )
                )
                Box(
                    Modifier.size(150.dp)
                        .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale; alpha = pulseAlpha }
                        .background(Brush.radialGradient(listOf(Color(0x595AC8FA), Color.Transparent)), CircleShape)
                )
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                    tint = Color.White.copy(0.75f)
                )
            }

            Spacer(Modifier.width(64.dp))

            Column(Modifier.widthIn(max = 620.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(18.dp)
                            .graphicsLayer { alpha = if (statusLive) blinkAlpha else 1f },
                        contentAlignment = Alignment.Center
                    ) {
                        if (statusLive) {
                            Box(
                                Modifier.size(18.dp).background(
                                    Brush.radialGradient(listOf(statusColor.copy(alpha = 0.5f), Color.Transparent)),
                                    CircleShape
                                )
                            )
                        }
                        Box(Modifier.size(10.dp).background(statusColor, CircleShape))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = buildAnnotatedString {
                        append("等待")
                        pushStyle(SpanStyle(brush = DesignPalette.accentBrush, fontWeight = FontWeight.ExtraBold))
                        append("投屏")
                        pop()
                    },
                    color = Color.White,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    lineHeight = 64.sp
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = buildAnnotatedString {
                        append("打开手机上的音乐、视频或相册，选择「")
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White.copy(0.9f)))
                        append(serverName)
                        pop()
                        append("」即可上屏\niPhone 也可从控制中心镜像或投送音频")
                    },
                    color = Color.White.copy(0.62f),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 36.sp
                )

                Spacer(Modifier.height(22.dp))

                Text(
                    text = "🎧 支持音乐 · 视频 · 图片 · 屏幕镜像",
                    color = Color.White.copy(0.66f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(0.07f))
                        .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 20.dp, vertical = 9.dp)
                )

                // disabled progress + controls silhouette (design .progress / .ctrls)
                Column(
                    modifier = Modifier.padding(top = 40.dp).graphicsLayer { alpha = 0.45f }
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(0.16f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("00:00", color = Color.White.copy(0.55f), fontSize = 17.sp)
                        Text("00:00", color = Color.White.copy(0.55f), fontSize = 17.sp)
                    }
                }

                Row(
                    modifier = Modifier.padding(top = 36.dp).graphicsLayer { alpha = 0.38f },
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IdleControlCircle(56.dp) {
                        Icon(Icons.Default.SkipPrevious, null, Modifier.size(24.dp), tint = Color.White.copy(0.85f))
                    }
                    IdleControlCircle(74.dp) {
                        Icon(Icons.Default.PlayArrow, null, Modifier.size(30.dp), tint = Color.White.copy(0.9f))
                    }
                    Box(
                        Modifier.size(92.dp).clip(CircleShape)
                            .background(DesignPalette.accentBrush)
                            .border(1.dp, Color.White.copy(0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Pause, null, Modifier.size(36.dp), tint = Color.White)
                    }
                    IdleControlCircle(74.dp) {
                        Icon(Icons.Default.SkipNext, null, Modifier.size(30.dp), tint = Color.White.copy(0.9f))
                    }
                    IdleControlCircle(56.dp) {
                        Icon(Icons.Default.Menu, null, Modifier.size(24.dp), tint = Color.White.copy(0.9f))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "手机投屏后自动开始播放　",
                color = Color.White.copy(0.42f),
                fontSize = 15.sp,
                letterSpacing = 0.9.sp
            )
            HintKey("返回")
            Text(
                "退出",
                color = Color.White.copy(0.42f),
                fontSize = 15.sp,
                letterSpacing = 0.9.sp
            )
        }
    }
}

@Composable
private fun IdleControlCircle(size: Dp, content: @Composable () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0x1AFFFFFF), Color(0x0BFFFFFF))))
            .border(1.dp, Color.White.copy(0.14f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

// design .k — remote key chip used by the bottom hints
@Composable
private fun HintKey(text: String) {
    Text(
        text = text,
        color = Color.White.copy(0.8f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color.White.copy(0.12f))
            .border(1.dp, Color.White.copy(0.18f), RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

// design04 · mirroring page: glass preview card + connection stats + stop action
@Composable
private fun TvMirrorScreen(
    viewModel: MainViewModel,
    video: @Composable () -> Unit,
    onPip: () -> Unit,
    onFullscreen: () -> Unit
) {
    val serverName by viewModel.pref(Prefs.SERVER_NAME).collectAsState()
    val videoResolution by viewModel.videoResolution.collectAsState()
    val debugInfo by viewModel.debugInfo.collectAsState()
    val tv = isTv()
    val stopFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (tv) stopFocus.requestFocusUntilLanded(attempts = 12) }

    var elapsedSec by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSec++
        }
    }

    val livePulse = rememberInfiniteTransition(label = "liveBlink")
    val liveAlpha by livePulse.animateFloat(
        initialValue = 1f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "liveBlinkAlpha"
    )

    // statistics come from the existing state flows; missing values fall back to a dash
    val latencyLabel = if (debugInfo.framePacingJitterUs > 0) debugInfo.jitterStr else "—"
    val resLabel = if (videoResolution.contains('x')) "${videoResolution.substringAfterLast('x')}p" else "—"
    val fpsLabel = if (debugInfo.videoFps > 0) "${debugInfo.videoFps}fps" else "—"
    val connectedLabel = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60)

    Box(
        modifier = Modifier.fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF0A1024), Color(0xFF0B0A1E))))
    ) {
        Box(
            Modifier.align(Alignment.TopStart).offset(x = (-160).dp, y = (-140).dp).size(760.dp)
                .background(Brush.radialGradient(listOf(Color(0x661D4ED8), Color.Transparent)), CircleShape)
        )
        Box(
            Modifier.align(Alignment.BottomEnd).offset(x = 140.dp, y = 140.dp).size(820.dp)
                .background(Brush.radialGradient(listOf(Color(0x666D28D9), Color.Transparent)), CircleShape)
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x8004060C),
                    0.5f to Color(0x5904060C),
                    1f to Color(0xCC04060C)
                )
            )
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 72.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // glass preview card wrapping the real mirror surface
            Box(
                Modifier.fillMaxWidth(0.6f).widthIn(max = 760.dp).aspectRatio(2f)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.Black)
                    .border(1.dp, Color.White.copy(0.2f), RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                video()

                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 20.dp, top = 18.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(0.45f))
                        .border(1.dp, Color.White.copy(0.2f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(8.dp).graphicsLayer { alpha = liveAlpha }
                            .background(DesignPalette.Red, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "LIVE",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onPip,
                        modifier = Modifier.dpadFocus(CircleShape).background(Color.Black.copy(0.45f), CircleShape)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_pip), contentDescription = stringResource(R.string.cd_pip),
                            tint = Color.White.copy(0.88f)
                        )
                    }
                    IconButton(
                        onClick = onFullscreen,
                        modifier = Modifier.dpadFocus(CircleShape).background(Color.Black.copy(0.45f), CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Fullscreen, contentDescription = stringResource(R.string.cd_fullscreen),
                            tint = Color.White.copy(0.88f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(DesignPalette.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text("i", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column {
                    Text(
                        "iPhone 正在镜像到「$serverName」",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "AirPlay 2 · $resLabel · $fpsLabel · 延迟 $latencyLabel",
                        color = Color.White.copy(0.5f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MirrorStatCard(latencyLabel, "实时延迟")
                MirrorStatCard(resLabel, "画面分辨率")
                MirrorStatCard(connectedLabel, "已连接时长")
                Box(
                    modifier = Modifier.fillMaxHeight().widthIn(min = 170.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFFF453A), Color(0xFFFF2D78))))
                        .border(1.dp, Color.White.copy(0.3f), RoundedCornerShape(999.dp))
                        .focusRequester(stopFocus)
                        .dpadFocus(RoundedCornerShape(999.dp))
                        .clickable { viewModel.stopServer() }
                        .padding(horizontal = 38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("停止镜像", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HintKey("返回")
            Text(
                "停止镜像并退出",
                color = Color.White.copy(0.42f),
                fontSize = 15.sp,
                letterSpacing = 0.9.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun MirrorStatCard(value: String, label: String) {
    Column(
        modifier = Modifier.widthIn(min = 170.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(DesignPalette.glassBrush)
            .border(1.dp, Color.White.copy(0.14f), RoundedCornerShape(22.dp))
            .padding(horizontal = 30.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(value, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Color.White.copy(0.55f), fontSize = 14.sp)
    }
}

@Composable
private fun TvActionButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false
) {
    val shape = RoundedCornerShape(18.dp)
    Button(
        onClick = onClick,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) Color(0xFF2563EB) else Color(0xFF1D263B),
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 26.dp, vertical = 0.dp),
        modifier = modifier.height(56.dp).dpadFocus(shape)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp), tint = Color.White)
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

// design05 · settings page: one glass panel (header + designed rows + the full settings list)
@Composable
private fun TvSettingsPage(viewModel: MainViewModel, onBack: () -> Unit) {
    val state by viewModel.serverState.collectAsState()
    val connections by viewModel.connectionCount.collectAsState()
    val serverName by viewModel.pref(Prefs.SERVER_NAME).collectAsState()
    val bootAutoStart by viewModel.pref(Prefs.BOOT_AUTO_START).collectAsState()
    val tv = isTv()
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "0.0.37"
    }
    val firstRowFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (tv) firstRowFocus.requestFocusUntilLanded(attempts = 10) }

    var showNameDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val statusText = when {
        state == ServerState.RUNNING && connections == 0 -> "运行中 · 等待连接"
        state == ServerState.RUNNING -> "运行中 · $connections 台设备已连接"
        state == ServerState.ERROR -> "启动失败"
        else -> "已停止"
    }
    val statusColor = when {
        state == ServerState.RUNNING -> DesignPalette.Green
        state == ServerState.ERROR -> Color(0xFFFF6B6B)
        else -> DesignPalette.Dim
    }

    Box(Modifier.fillMaxSize()) {
        DesignBackground(
            base = Brush.linearGradient(listOf(Color(0xFF070B14), Color(0xFF05070D), Color(0xFF070A12))),
            glows = listOf(
                DesignGlow(Color(0x4D1E5BFF), 520.dp, 0.11f, 0.11f),
                DesignGlow(Color(0x3800C2FF), 460.dp, 0.88f, 0.96f),
                DesignGlow(Color(0x387C4DFF), 380.dp, 0.60f, 0.66f)
            )
        )

        Column(
            modifier = Modifier.fillMaxSize()
                .padding(start = 72.dp, end = 72.dp, top = 36.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.widthIn(max = 880.dp).fillMaxWidth().weight(1f)
                    .clip(RoundedCornerShape(36.dp))
                    .background(DesignPalette.glassBrush)
                    .border(1.dp, DesignPalette.GlassBorder, RoundedCornerShape(36.dp))
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    SettingsPanelHeader(versionName)
                    DesignDivider()

                    DesignRow(
                        title = "AirPlay 接收",
                        description = "允许 iPhone / iPad / Mac 投屏到本机",
                        modifier = Modifier.focusRequester(firstRowFocus),
                        checked = state == ServerState.RUNNING,
                        onCheckedChange = { on -> if (on) viewModel.startServer() else viewModel.stopServer() },
                        trailing = { DesignSwitch(state == ServerState.RUNNING) }
                    )
                    DesignRow(
                        title = "服务状态",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(9.dp).background(statusColor, CircleShape))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    statusText,
                                    color = statusColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                    DesignRow(
                        title = "设备名称",
                        description = "AirPlay 列表中显示的名字",
                        onClick = { showNameDialog = true },
                        trailing = { RowValue(serverName) }
                    )
                    DesignDivider()

                    DesignRow(
                        title = "开机自动启动",
                        description = "开机后自动开启 AirPlay 接收",
                        checked = bootAutoStart,
                        onCheckedChange = { viewModel.set(Prefs.BOOT_AUTO_START, it) },
                        trailing = { DesignSwitch(bootAutoStart) }
                    )
                    DesignRow(
                        title = "连接的设备",
                        onClick = { showDevicesDialog = true },
                        trailing = {
                            RowValue(if (connections > 0) "$connections 台设备已连接" else "暂无设备连接")
                        }
                    )
                    DesignRow(
                        title = "使用帮助",
                        onClick = { showHelpDialog = true },
                        trailing = { RowChevron() }
                    )
                    DesignDivider()

                    // full existing settings list keeps every option and its persistence
                    SettingsScreen(viewModel)
                    Spacer(Modifier.height(24.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HintKey("↑")
                HintKey("↓")
                Text(
                    "选择　",
                    color = Color.White.copy(0.42f), fontSize = 15.sp, letterSpacing = 0.9.sp
                )
                HintKey("OK")
                Text(
                    "切换 / 进入　",
                    color = Color.White.copy(0.42f), fontSize = 15.sp, letterSpacing = 0.9.sp
                )
                HintKey("返回")
                Text(
                    "退出",
                    color = Color.White.copy(0.42f), fontSize = 15.sp, letterSpacing = 0.9.sp
                )
            }
        }
    }

    if (showNameDialog) {
        var nameDraft by remember(serverName) { mutableStateOf(serverName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("设备名称") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true,
                    label = { Text("AirPlay 列表中显示的名字") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    nameDraft.trim().ifEmpty { serverName }
                        .let { viewModel.set(Prefs.SERVER_NAME, it) }
                    showNameDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("取消") }
            },
            containerColor = Color(0xFF141A2A)
        )
    }

    if (showDevicesDialog) {
        AlertDialog(
            onDismissRequest = { showDevicesDialog = false },
            title = { Text("连接的设备") },
            text = {
                Text(
                    if (connections > 0) {
                        "当前有 $connections 台设备已连接到「$serverName」。"
                    } else {
                        "暂无设备连接。\n在 iPhone / iPad / Mac 的控制中心选择「屏幕镜像」或「音乐投放」→「$serverName」即可连接。"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showDevicesDialog = false }) { Text("好") }
            },
            containerColor = Color(0xFF141A2A)
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("使用帮助") },
            text = {
                Text(
                    "1. 保持盒子与手机在同一 WiFi。\n" +
                        "2. 打开手机控制中心，选择「屏幕镜像」或「音乐投放」。\n" +
                        "3. 选择「$serverName」即可上屏；照片、视频可直接投送。\n" +
                        "4. 遥控器方向键选择，确定键切换，返回键退出。"
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) { Text("好") }
            },
            containerColor = Color(0xFF141A2A)
        )
    }
}

@Composable
private fun SettingsPanelHeader(versionName: String) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(start = 30.dp, end = 30.dp, top = 18.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(76.dp).clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(44.dp), tint = Color.White)
        }
        Spacer(Modifier.width(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "AirPlay 接收器",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "AirPlay 2 · 屏幕镜像 · 音频 · 视频",
                color = Color.White.copy(0.55f),
                fontSize = 16.sp
            )
        }
        Text(
            text = "v$versionName",
            color = Color.White.copy(0.7f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(0.1f))
                .border(1.dp, Color.White.copy(0.16f), RoundedCornerShape(999.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp)
        )
    }
}

// design .row — 14dp vertical padding, cyan focus ring, optional switch / click target
@Composable
private fun DesignRow(
    title: String,
    description: String? = null,
    modifier: Modifier = Modifier,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    var focused by remember { mutableStateOf(false) }

    var rowModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 2.dp)
        .onFocusChanged { focused = it.hasFocus }
        .clip(shape)
    if (focused) {
        rowModifier = rowModifier
            .background(Color.White.copy(0.10f))
            .border(3.dp, DesignPalette.AccentStart, shape)
    }
    rowModifier = if (checked != null && onCheckedChange != null) {
        rowModifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    } else if (onClick != null) {
        rowModifier.clickable(onClick = onClick)
    } else {
        rowModifier
    }
    rowModifier = rowModifier.padding(horizontal = 26.dp, vertical = 14.dp)

    Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (description != null) {
                Spacer(Modifier.height(5.dp))
                Text(description, color = Color.White.copy(0.5f), fontSize = 14.sp)
            }
        }
        Spacer(Modifier.width(16.dp))
        trailing()
    }
}

// design .sw — gradient switch, mirrored knob when off
@Composable
private fun DesignSwitch(checked: Boolean) {
    Box(
        Modifier.size(width = 74.dp, height = 42.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (checked) DesignPalette.accentBrush else SolidColor(Color(0x80787880))
            )
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun RowValue(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            color = Color.White.copy(0.6f),
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 340.dp)
        )
        Spacer(Modifier.width(12.dp))
        RowChevron()
    }
}

@Composable
private fun RowChevron() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
        tint = Color.White.copy(0.45f)
    )
}

@Composable
private fun DesignDivider() {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 8.dp).height(1.dp)
            .background(Color.White.copy(0.1f))
    )
}

@Composable
private fun FullscreenVideo(
    viewModel: MainViewModel,
    video: @Composable () -> Unit,
    onExitFullscreen: () -> Unit,
    onPip: () -> Unit
) {
    val videoResolution by viewModel.videoResolution.collectAsState()
    val debugEnabled by viewModel.pref(Prefs.DEBUG_ENABLED).collectAsState()
    val debugInfo by viewModel.debugInfo.collectAsState()

    var controlsVisible by remember { mutableStateOf(true) }
    var tapTick by remember { mutableStateOf(0) }
    LaunchedEffect(tapTick) {
        controlsVisible = true
        delay(8000)
        controlsVisible = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { tapTick++ } },
        contentAlignment = Alignment.Center
    ) {
        video()
        androidx.compose.animation.AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Row(modifier = Modifier.padding(8.dp)) {
                IconButton(onClick = onPip, modifier = Modifier.dpadFocus()) {
                    Icon(
                        painterResource(R.drawable.ic_pip), contentDescription = stringResource(R.string.cd_pip),
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
                IconButton(onClick = onExitFullscreen, modifier = Modifier.dpadFocus()) {
                    Icon(
                        Icons.Default.FullscreenExit, contentDescription = stringResource(R.string.cd_exit_fullscreen),
                        tint = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }
        if (debugEnabled) {
            DebugOverlay(debugInfo, Modifier.align(Alignment.TopStart).padding(8.dp))
        }
        var showRes by remember { mutableStateOf(false) }
        LaunchedEffect(videoResolution) {
            if (videoResolution.isNotEmpty()) {
                showRes = true
                delay(5000)
                showRes = false
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = showRes,
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
        ) {
            Text(
                text = videoResolution,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
    }
}

// dacp scanning is press-and-hold: beginff/beginrew while held, playresume on release
@Composable
private fun HoldScanButton(
    icon: ImageVector,
    contentDescription: String,
    onBegin: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    onBegin()
                    try {
                        awaitRelease()
                    } finally {
                        onEnd()
                    }
                })
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription)
    }
}

@Composable
@AndroidxOptIn(UnstableApi::class)
private fun AudioMiniController(viewModel: MainViewModel, visible: Boolean, onClick: () -> Unit) {
    if (!visible) return
    val player = viewModel.dacpPlayer ?: return
    val context = LocalContext.current
    MiniController(
        player,
        bitmapLoader = remember { DataSourceBitmapLoader.Builder(context).build() },
        onClick = onClick
    )
}

@Composable
@AndroidxOptIn(UnstableApi::class)
private fun TvNowPlayingContent(viewModel: MainViewModel, playFocus: FocusRequester, onOpenSettings: () -> Unit) {
    // iPhone music apps push every lyric line as the now-playing title; showing/subscribing to
    // the title made the heading re-layout on each lyric change (visible stutter on the TV).
    // The lyric-line title is therefore not shown; derive only the stable fields (artist/album
    // line + cover art) so title-only metadata updates no longer trigger recomposition.
    val trackState = viewModel.trackInfo.collectAsState()
    val coverArt by remember { derivedStateOf { trackState.value.coverArt } }
    val subtitle by remember {
        derivedStateOf {
            val t = trackState.value
            listOf(t.artist, t.album).filter { it.isNotEmpty() }.joinToString(" · ")
        }
    }

    Box(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 96.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            val pulse = rememberInfiniteTransition(label = "artPulse")
            val pulseScale by pulse.animateFloat(
                initialValue = 0.95f, targetValue = 1.04f,
                animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "artScale"
            )
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(450.dp).graphicsLayer { scaleX = pulseScale; scaleY = pulseScale }
                        .background(Brush.radialGradient(listOf(Color(0x553B82F6), Color(0x2230D158), Color.Transparent)), CircleShape)
                )
                Box(
                    Modifier.size(366.dp).clip(RoundedCornerShape(34.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF2A3550), Color(0xFF121828))))
                        .border(1.dp, Color.White.copy(0.14f), RoundedCornerShape(34.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverArt != null) {
                        Image(
                            bitmap = coverArt!!.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_cover_art),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            Modifier.size(128.dp).clip(CircleShape).background(Color.White.copy(0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote, contentDescription = null,
                                modifier = Modifier.size(68.dp), tint = Color.White.copy(0.55f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(64.dp))

            Column(Modifier.widthIn(max = 640.dp)) {
                // design02 · NOW PLAYING eyebrow (equalizer bars + label)
                Row(verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.width(4.dp).height(8.dp).background(Color(0xFF5AC8FA), RoundedCornerShape(1.dp)))
                    Spacer(Modifier.width(3.dp))
                    Box(Modifier.width(4.dp).height(15.dp).background(Color(0xFF5AC8FA), RoundedCornerShape(1.dp)))
                    Spacer(Modifier.width(3.dp))
                    Box(Modifier.width(4.dp).height(10.dp).background(Color(0xFF5AC8FA), RoundedCornerShape(1.dp)))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "NOW PLAYING", color = Color(0xFF5AC8FA), fontSize = 15.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp
                    )
                }
                Spacer(Modifier.height(14.dp))

                // Dynamic title (some iPhone apps push each lyric line as the title). Kept in
                // its own composable so a title change recomposes only this one Text.
                TvTrackTitle(trackState)
                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = subtitle, color = Color.White.copy(0.78f), fontSize = 24.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(18.dp))

                // design02 · source pill
                Text(
                    text = "🎵 来自 iPhone · 音乐",
                    color = Color.White.copy(0.72f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(0.07f))
                        .border(1.dp, Color.White.copy(0.14f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                )

                Spacer(Modifier.height(26.dp))

                val player = viewModel.dacpPlayer
                if (player != null) {
                    var posMs by remember { mutableLongStateOf(0L) }
                    var durMs by remember { mutableLongStateOf(0L) }
                    LaunchedEffect(player) {
                        while (true) {
                            posMs = player.currentPosition.coerceAtLeast(0L)
                            durMs = player.duration
                            delay(500)
                        }
                    }
                    val frac = if (durMs > 0L) (posMs.toFloat() / durMs).coerceIn(0f, 1f) else 0f

                    // design02 · gradient progress bar with white knob
                    BoxWithConstraints(Modifier.fillMaxWidth().height(18.dp)) {
                        val trackW = maxWidth
                        Box(
                            Modifier.align(Alignment.CenterStart).fillMaxWidth().height(8.dp)
                                .clip(RoundedCornerShape(999.dp)).background(Color.White.copy(0.16f))
                        )
                        Box(
                            Modifier.align(Alignment.CenterStart).width(trackW * frac).height(8.dp)
                                .clip(RoundedCornerShape(999.dp)).background(DesignPalette.accentBrush)
                        )
                        Box(
                            Modifier.align(Alignment.CenterStart)
                                .offset(x = (trackW * frac - 7.dp).coerceAtLeast(0.dp))
                                .size(14.dp).clip(CircleShape).background(Color.White)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(fmtClockMs(posMs), color = Color.White.copy(0.55f), fontSize = 16.sp)
                        Text(
                            if (durMs > 0L) "-" + fmtClockMs((durMs - posMs).coerceAtLeast(0L)) else "",
                            color = Color.White.copy(0.55f), fontSize = 16.sp
                        )
                    }

                    Spacer(Modifier.height(28.dp))

                    // design02 · five round controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IdleControlCircle(56.dp) {
                            PreviousButton(player, modifier = Modifier.size(46.dp).dpadFocus(CircleShape))
                        }
                        IdleControlCircle(68.dp) {
                            HoldScanButton(
                                icon = Icons.Default.FastRewind,
                                contentDescription = stringResource(R.string.cd_rewind),
                                onBegin = { viewModel.audioScanBegin(false) },
                                onEnd = { viewModel.audioScanEnd() },
                                modifier = Modifier.size(48.dp).dpadFocus(CircleShape)
                            )
                        }
                        Box(
                            Modifier.size(88.dp).clip(CircleShape)
                                .background(DesignPalette.accentBrush)
                                .border(1.dp, Color.White.copy(0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayPauseButton(
                                player,
                                modifier = Modifier.focusRequester(playFocus).size(74.dp).dpadFocus(CircleShape),
                                iconSize = 40.dp
                            )
                        }
                        IdleControlCircle(68.dp) {
                            HoldScanButton(
                                icon = Icons.Default.FastForward,
                                contentDescription = stringResource(R.string.cd_fast_forward),
                                onBegin = { viewModel.audioScanBegin(true) },
                                onEnd = { viewModel.audioScanEnd() },
                                modifier = Modifier.size(48.dp).dpadFocus(CircleShape)
                            )
                        }
                        IdleControlCircle(56.dp) {
                            Icon(
                                Icons.Default.Menu, contentDescription = "设置",
                                tint = Color.White.copy(0.9f),
                                modifier = Modifier.size(26.dp).dpadFocus(CircleShape).clickable { onOpenSettings() }
                            )
                        }
                    }
                }
            }
        }

        // design02 · bottom key hints
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HintKey("OK")
            Text(" 播放 / 暂停　", color = Color.White.copy(0.42f), fontSize = 15.sp, letterSpacing = 0.9.sp)
            HintKey("←")
            HintKey("→")
            Text(" 快退 / 快进　", color = Color.White.copy(0.42f), fontSize = 15.sp, letterSpacing = 0.9.sp)
            HintKey("返回")
            Text(" 退出", color = Color.White.copy(0.42f), fontSize = 15.sp, letterSpacing = 0.9.sp)
        }
    }
}

/**
 * Title line isolated in its own composable: iPhone music apps push every lyric line as the
 * now-playing title, so this Text may re-layout every few seconds. Reading the title through
 * derivedStateOf keeps the recomposition scope to this one Text (the rest of the music page
 * does not recompose on lyric changes).
 */
@Composable
private fun TvTrackTitle(trackState: androidx.compose.runtime.State<io.github.jqssun.airplay.audio.TrackInfo>) {
    val title by remember { derivedStateOf { trackState.value.title } }
    val text = title.ifEmpty { stringResource(R.string.unknown_track) }
    // Long lyric lines must never wrap to a second row and push everything below down:
    // fixed-height single-line slot, font auto-shrinks as the line gets longer, then ellipsis.
    val fontSize = when {
        text.length <= 8 -> 54.sp
        text.length <= 12 -> 46.sp
        text.length <= 16 -> 38.sp
        text.length <= 22 -> 32.sp
        text.length <= 30 -> 27.sp
        else -> 23.sp
    }
    Box(Modifier.height(72.dp), contentAlignment = Alignment.CenterStart) {
        Text(
            text = text,
            color = Color(0xFFF5F7FB),
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun fmtClockMs(ms: Long): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
}


private const val VIDEO_OVERLAY_HIDE_MS = 4000L

@Composable
private fun DebugOverlay(info: DebugInfo, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val style = MaterialTheme.typography.labelSmall
        val headingStyle = style.copy(fontWeight = FontWeight.Bold)
        val color = Color.White.copy(alpha = 0.9f)
        val headingColor = Color(0xFF80D8FF) // cyan
        val context = LocalContext.current
        debugOverlaySections(context, info).forEachIndexed { i, section ->
            if (i > 0) Spacer(Modifier.height(6.dp))
            Text(section.title.uppercase(), style = headingStyle, color = headingColor)
            section.lines.forEach { Text(it, style = style, color = color) }
        }
    }
}

private data class DebugSection(val title: String, val lines: List<String>)

private fun debugOverlaySections(context: Context, info: DebugInfo): List<DebugSection> = buildList {
    buildList {
        if (info.videoCodec.isNotEmpty()) {
            add(context.getString(R.string.debug_video, info.videoCodec, info.videoRes))
            add(context.getString(R.string.debug_fps_bitrate, info.videoFps, info.bitrateStr))
            add(context.getString(R.string.debug_frames_drops, info.videoFrames, info.droppedFrames))
            add(context.getString(R.string.debug_jitter, info.jitterStr))
        }
    }.takeIf { it.isNotEmpty() }?.let { add(DebugSection(context.getString(R.string.debug_section_video), it)) }

    buildList {
        if (info.audioCodec.isNotEmpty()) add(context.getString(R.string.debug_audio, info.audioCodec, info.serverVolume, info.clientVolume))
        info.audio?.let { a ->
            add(context.getString(R.string.debug_audio_buffer, a.backlogMs, a.tunedCushionMs))
            add(context.getString(R.string.debug_audio_glitch, a.trims, a.drops, a.silences, a.underruns, a.xrun))
            add(context.getString(R.string.debug_audio_decode, formatDecode(a.decodeMeanUs, a.decodeMaxUs, a.decodeHeld, a.decodeErrors)))
        }
    }.takeIf { it.isNotEmpty() }?.let { add(DebugSection(context.getString(R.string.debug_section_audio), it)) }

    add(DebugSection(context.getString(R.string.debug_section_network), listOf(context.getString(R.string.debug_clients, info.connections))))
}

// "mean/max ms held=N", or "held=N" before first latency window lands
private fun formatDecode(meanUs: Int, maxUs: Int, held: Int, errors: Int): String =
    (if (meanUs == 0) "held=$held"
    else "%.1f/%.1f ms held=%d".format(meanUs / 1000.0, maxUs / 1000.0, held)) + " errs=$errors"
