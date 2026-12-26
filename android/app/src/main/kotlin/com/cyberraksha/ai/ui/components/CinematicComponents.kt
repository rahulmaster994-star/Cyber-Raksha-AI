package com.cyberraksha.ai.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberraksha.ai.ui.theme.CinematicNavTab
import com.cyberraksha.ai.ui.theme.CinematicSoundHelper
import com.cyberraksha.ai.ui.theme.CinematicStateMapper
import com.cyberraksha.ai.ui.theme.FeatureTheme
import kotlin.math.cos
import kotlin.math.sin

data class DeviceTilt(val x: Float = 0f, val y: Float = 0f)

/**
 * Battery-safe subtle device-tilt parallax listener using Accelerometer at SENSOR_DELAY_UI.
 * Immediately returns zero and unregisters when motion is disabled or app is backgrounded.
 */
@Composable
fun rememberDeviceTilt(enabled: Boolean): State<DeviceTilt> {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val tiltState = remember { mutableStateOf(DeviceTilt()) }
    var isResumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            isResumed = event != androidx.lifecycle.Lifecycle.Event.ON_PAUSE &&
                event != androidx.lifecycle.Lifecycle.Event.ON_STOP
            if (!isResumed) tiltState.value = DeviceTilt(0f, 0f)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val active = enabled && isResumed
    DisposableEffect(active, context) {
        if (!active) {
            tiltState.value = DeviceTilt(0f, 0f)
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || accel == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val e = event ?: return
                val nx = (-e.values[0] / 9.81f).coerceIn(-0.6f, 0.6f)
                val ny = (e.values[1] / 9.81f).coerceIn(-0.6f, 0.6f)
                tiltState.value = DeviceTilt(
                    x = tiltState.value.x * 0.85f + nx * 0.15f,
                    y = tiltState.value.y * 0.85f + ny * 0.15f
                )
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    return tiltState
}

/**
 * Animated cinematic gradient mesh background with subtle tilt + scroll parallax.
 */
@Composable
fun CinematicMeshBackground(
    featureTheme: FeatureTheme,
    lightTheme: Boolean = false,
    tilt: DeviceTilt = DeviceTilt(),
    scrollParallaxPx: Float = 0f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val topColor by animateColorAsState(featureTheme.bgTop(lightTheme), tween(550), label = "meshTop")
    val bottomColor by animateColorAsState(featureTheme.bgBottom(lightTheme), tween(550), label = "meshBottom")
    val accent by animateColorAsState(featureTheme.primary, tween(550), label = "meshAccent")
    val secondary by animateColorAsState(featureTheme.secondary, tween(550), label = "meshSec")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ox = tilt.x * size.width * 0.10f
            val oy = tilt.y * size.height * 0.08f - (scrollParallaxPx * 0.15f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = if (lightTheme) 0.16f else 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.22f + ox, size.height * 0.18f + oy),
                    radius = size.minDimension * 0.72f
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width * 0.22f + ox, size.height * 0.18f + oy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = if (lightTheme) 0.12f else 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.80f - ox, size.height * 0.58f - oy),
                    radius = size.minDimension * 0.68f
                ),
                radius = size.minDimension * 0.68f,
                center = Offset(size.width * 0.80f - ox, size.height * 0.58f - oy)
            )
        }
        content()
    }
}

/**
 * Hero layered Compose 3D Shield.
 * Chosen over SceneView/Filament GLB to preserve lean APK size (~3 MB vs ~20+ MB native libs)
 * while delivering smooth 60fps perspective tilt, orbital rings, specular reflections, and live pulse.
 */
@Composable
fun Hero3DShield(
    posture: String,
    activeShieldCount: Int,
    totalShieldCount: Int,
    tilt: DeviceTilt = DeviceTilt(),
    motionEnabled: Boolean = true,
    elderlyMode: Boolean = false,
    size: Dp = 176.dp,
    modifier: Modifier = Modifier
) {
    val palette = remember(posture) { CinematicStateMapper.shieldPaletteForPosture(posture) }
    val coreColor by animateColorAsState(Color(palette.coreHex), tween(600), label = "shieldCore")
    val ringColor by animateColorAsState(Color(palette.ringHex), tween(600), label = "shieldRing")

    val infinite = rememberInfiniteTransition(label = "hero3d")
    val idleAngle by if (motionEnabled) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
            label = "orbitAngle"
        )
    } else remember { mutableFloatStateOf(0f) }

    val pulse by if (motionEnabled) {
        infinite.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                tween(palette.pulsePeriodMs, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "pulse"
        )
    } else remember { mutableFloatStateOf(1f) }

    val floatY by if (motionEnabled) {
        infinite.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "floatY"
        )
    } else remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    cameraDistance = 12f * density
                    rotationY = if (motionEnabled) tilt.x * 18f + sin(Math.toRadians(idleAngle.toDouble())).toFloat() * 6f else 0f
                    rotationX = if (motionEnabled) tilt.y * 14f else 0f
                    translationY = floatY
                    scaleX = pulse
                    scaleY = pulse
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)

                // Deep glow halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(coreColor.copy(alpha = 0.34f), Color.Transparent),
                        center = c,
                        radius = r * 1.05f
                    ),
                    radius = r * 1.05f,
                    center = c
                )

                // Outer orbital ring
                drawCircle(
                    color = ringColor.copy(alpha = 0.45f),
                    radius = r * 0.88f,
                    center = c,
                    style = Stroke(width = 3f)
                )

                // Orbiting node
                val rad = Math.toRadians(idleAngle.toDouble())
                val orbitNode = Offset(
                    x = c.x + (r * 0.88f * cos(rad)).toFloat(),
                    y = c.y + (r * 0.88f * sin(rad)).toFloat()
                )
                drawCircle(color = ringColor, radius = 7f, center = orbitNode)

                // Inner frosted shield polygon
                val path = Path().apply {
                    moveTo(c.x, c.y - r * 0.62f)
                    lineTo(c.x + r * 0.48f, c.y - r * 0.36f)
                    lineTo(c.x + r * 0.42f, c.y + r * 0.14f)
                    cubicTo(c.x + r * 0.34f, c.y + r * 0.42f, c.x + r * 0.12f, c.y + r * 0.56f, c.x, c.y + r * 0.64f)
                    cubicTo(c.x - r * 0.12f, c.y + r * 0.56f, c.x - r * 0.34f, c.y + r * 0.42f, c.x - r * 0.42f, c.y + r * 0.14f)
                    lineTo(c.x - r * 0.48f, c.y - r * 0.36f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(coreColor.copy(alpha = 0.65f), ringColor.copy(alpha = 0.35f)),
                        start = Offset(c.x - r * 0.4f, c.y - r * 0.6f),
                        end = Offset(c.x + r * 0.4f, c.y + r * 0.6f)
                    )
                )
                // Specular border highlight
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.8f), coreColor.copy(alpha = 0.5f))
                    ),
                    style = Stroke(width = 4f)
                )
            }

            val appStrings = com.cyberraksha.ai.core.LocalAppStrings.current
            val localizedPosture = when (posture.uppercase()) {
                "PROTECTED" -> appStrings.shieldsActive
                "PARTIAL" -> appStrings.partialCoverage
                "AT_RISK" -> appStrings.atRisk
                com.cyberraksha.ai.core.CurrentStrings.trf("f_paused_99b243") -> appStrings.protectionPaused
                else -> appStrings.actionNeeded
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$activeShieldCount/$totalShieldCount",
                    fontSize = if (elderlyMode) 28.sp else 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = localizedPosture,
                    fontSize = if (elderlyMode) 13.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

/**
 * Frosted glass depth card with top specular highlight and subtle theme-tinted border.
 */
@Composable
fun GlassDepthCard(
    accentColor: Color = Color(0xFF00F0FF),
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 8.dp, shape = shape, ambientColor = accentColor.copy(alpha = 0.2f))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), accentColor.copy(alpha = 0.35f))
                ),
                shape = shape
            )
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

/**
 * Blueprint scanning grid + animated scan-line overlay for QR / OCR / APK / URL / Email checks.
 */
@Composable
fun BlueprintScanOverlay(
    isScanning: Boolean,
    accentColor: Color = Color(0xFFFBBF24),
    label: String = com.cyberraksha.ai.core.CurrentStrings.trf("f_scanning_blueprint_e48fc9"),
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isScanning,
        enter = fadeIn(tween(if (reducedMotion) 0 else 200)),
        exit = fadeOut(tween(if (reducedMotion) 0 else 250))
    ) {
        val inf = rememberInfiniteTransition(label = "blueprint")
        val lineY by if (!reducedMotion) {
            inf.animateFloat(
                initialValue = 0.08f,
                targetValue = 0.92f,
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
                label = "scanLineY"
            )
        } else remember { mutableFloatStateOf(0.5f) }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.08f))
                .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 22.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(accentColor.copy(alpha = 0.16f), Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(accentColor.copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
                val sy = size.height * lineY
                drawLine(accentColor, Offset(0f, sy), Offset(size.width, sy), 3f)
            }
            Text(label, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/**
 * 5-tab cinematic bottom navigation bar: Home / Shields / Check / Alerts / Family.
 * Elderly mode increases text size, switches labels to Hindi, and pins a Guardian / 1930 bar.
 */
@Composable
fun CinematicBottomNavBar(
    currentRoute: String?,
    elderlyMode: Boolean,
    soundEnabled: Boolean,
    guardianPhone: String?,
    onNavigate: (String) -> Unit,
    onCallGuardian: () -> Unit,
    onCall1930: () -> Unit
) {
    val strings = com.cyberraksha.ai.core.LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        if (elderlyMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF7C2D12).copy(alpha = 0.92f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        CinematicSoundHelper.playTap(soundEnabled)
                        onCallGuardian()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFB923C))
                ) {
                    Text(
                        if (!guardianPhone.isNullOrBlank()) strings.callGuardian else com.cyberraksha.ai.core.CurrentStrings.trf("f_guardian_25d6e8"),
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = {
                        CinematicSoundHelper.playTap(soundEnabled)
                        onCall1930()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                ) {
                    Text(strings.call1930, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CinematicNavTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint by animateColorAsState(
                    if (selected) tab.theme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    tween(280),
                    label = "navTint"
                )
                val icon = when (tab) {
                    CinematicNavTab.HOME -> Icons.Default.Home
                    CinematicNavTab.SHIELDS -> Icons.Default.Shield
                    CinematicNavTab.CHECK -> Icons.Default.QrCodeScanner
                    CinematicNavTab.ALERTS -> Icons.Default.Notifications
                    CinematicNavTab.FAMILY -> Icons.Default.FamilyRestroom
                }
                val localizedLabel = when {
                    strings.language.code != "en" -> when (tab) {
                        CinematicNavTab.HOME -> strings.navHome
                        CinematicNavTab.SHIELDS -> strings.navShields
                        CinematicNavTab.CHECK -> strings.navCheck
                        CinematicNavTab.ALERTS -> strings.navAlerts
                        CinematicNavTab.FAMILY -> strings.navFamily
                    }
                    else -> tab.label(elderlyMode)
                }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) tab.theme.primary.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable {
                            CinematicSoundHelper.playTap(soundEnabled)
                            onNavigate(tab.route)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = tab.labelEn, tint = tint, modifier = Modifier.size(if (elderlyMode) 26.dp else 22.dp))
                    Text(
                        text = localizedLabel,
                        color = tint,
                        fontSize = if (elderlyMode) 12.sp else 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
