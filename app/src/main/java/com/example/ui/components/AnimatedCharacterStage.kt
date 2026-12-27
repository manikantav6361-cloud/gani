package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnimalPreset
import com.example.data.StoryboardScene
import com.example.data.WildToonCatalog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class ActorAction {
    HOP_JUMP,
    WAVE,
    WALK_RUN,
    SWIM,
    FLY,
    DANCE,
    SPLASH,
    TALK_GESTURE,
    IDLE,
}

fun parseActorAction(actionText: String): ActorAction {
    val t = actionText.lowercase()
    return when {
        listOf("fly", "swoop", "soar", "flap", "wing", "glide").any { it in t } -> ActorAction.FLY
        listOf("swim", "dive", "zoom", "underwater", "bubble").any { it in t } -> ActorAction.SWIM
        listOf("splash", "spray", "water", "mist").any { it in t } -> ActorAction.SPLASH
        listOf("hop", "jump", "leap", "bounce", "spring").any { it in t } -> ActorAction.HOP_JUMP
        listOf("dance", "celebrate", "spin", "party", "twirl").any { it in t } -> ActorAction.DANCE
        listOf("wave", "greet", "cheer", "point", "reach", "clap").any { it in t } -> ActorAction.WAVE
        listOf("walk", "run", "race", "march", "skip", "chase", "stroll", "dash").any { it in t } -> ActorAction.WALK_RUN
        listOf("talk", "speak", "chat", "laugh", "sing", "shout").any { it in t } -> ActorAction.TALK_GESTURE
        else -> ActorAction.IDLE
    }
}

@Composable
fun AnimatedCharacterActorsRow(
    scene: StoryboardScene,
    isTalkingActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val castList = remember(scene.characters, scene.speaker) {
        val raw = scene.characters.filter { it.isNotBlank() }
        val resolved = if (raw.isNotEmpty()) raw else listOf(scene.speaker.ifBlank { "Fox" })
        resolved.take(4)
    }
    val action = remember(scene.action) { parseActorAction(scene.action) }

    val transition = rememberInfiniteTransition(label = "ActorMotion")
    val bodyPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "BodyPhase",
    )
    val lipPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Restart),
        label = "LipPhase",
    )
    val blinkPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "BlinkPhase",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val perSlotWidth = (maxWidth - 16.dp) / castList.size.coerceAtLeast(1)
        val actorWidth = perSlotWidth.coerceIn(58.dp, 108.dp)
        val actorHeight = (maxHeight - 24.dp).coerceIn(66.dp, 148.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            castList.forEachIndexed { index, actorName ->
                val preset = remember(actorName) { WildToonCatalog.findAnimal(actorName) }
                val isSpeaker = actorName.equals(scene.speaker, ignoreCase = true) ||
                    (scene.speaker.isNotBlank() &&
                        actorName.contains(scene.speaker, ignoreCase = true) &&
                        castList.none { it.equals(scene.speaker, ignoreCase = true) }) ||
                    (scene.speaker.isBlank() && index == 0)

                val speakerSpeakingNow = isSpeaker && isTalkingActive
                val phaseOffset = (index * 0.27f)
                val actorBodyPhase = (bodyPhase + phaseOffset) % 1f
                val actorBlinkClosed = ((blinkPhase + index * 0.31f) % 1f) > 0.93f

            // Subtle distinct tint variation for duplicate characters of the same species (e.g. Monkey #2)
            val variantTintShift = remember(actorName, index) {
                when {
                    actorName.contains("#2") -> 0.14f
                    actorName.contains("#3") -> -0.14f
                    actorName.contains("#4") -> 0.22f
                    else -> 0f
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.width(actorWidth + 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(actorWidth)
                        .height(actorHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(actorWidth)
                            .height(actorHeight),
                    ) {
                        drawAnimatedActor(
                            preset = preset,
                            actorLabel = actorName,
                            action = action,
                            expression = scene.expression,
                            bodyPhase = actorBodyPhase,
                            lipOpen = if (speakerSpeakingNow) {
                                // Smooth natural syllable cadence (0..1)
                                (0.15f + 0.85f * abs(sin(lipPhase * 2f * PI.toFloat()))).coerceIn(0f, 1f)
                            } else 0f,
                            lipCycle = lipPhase,
                            isSpeaking = speakerSpeakingNow,
                            isBlinking = actorBlinkClosed,
                            variantTintShift = variantTintShift,
                            isListener = !isSpeaker && isTalkingActive,
                        )
                    }
                }

                // Cast name badge beneath character
                Surface(
                    color = if (speakerSpeakingNow) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        Color.Black.copy(alpha = 0.56f)
                    },
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = if (speakerSpeakingNow) "● $actorName" else actorName,
                        color = if (speakerSpeakingNow) MaterialTheme.colorScheme.onSecondary else Color.White,
                        fontSize = 10.sp,
                        fontWeight = if (isSpeaker) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
}

private fun DrawScope.drawAnimatedActor(
    preset: AnimalPreset,
    actorLabel: String,
    action: ActorAction,
    expression: String,
    bodyPhase: Float,
    lipOpen: Float,
    lipCycle: Float,
    isSpeaking: Boolean,
    isBlinking: Boolean,
    variantTintShift: Float,
    isListener: Boolean,
) {
    val labelLower = actorLabel.lowercase()
    val sizeScale = when {
        "baby" in labelLower || "tiny" in labelLower -> 0.80f
        "kid" in labelLower -> 0.88f
        "elder" in labelLower || "hero" in labelLower -> 1.04f
        else -> 0.96f
    }
    val hasCrown = "royal" in labelLower || preset.species == "Royal Princess" || preset.species == "Lion" && "royal" in labelLower
    val hasCape = "hero" in labelLower
    val isElder = "elder" in labelLower || preset.species == "Wise Elder"

    val baseColor = shiftColor(parsePresetColor(preset.colorHex), variantTintShift)
    val lighterColor = lerpColor(baseColor, Color.White, 0.38f)
    val darkerColor = lerpColor(baseColor, Color.Black, 0.25f)
    val skinColor = when {
        preset.species.contains("Girl") || preset.species.contains("Princess") -> Color(0xFFF5C8A8)
        preset.species.contains("Scientist") || preset.species.contains("Astronaut") -> Color(0xFFD9A37C)
        preset.species.contains("Elder") || preset.species.contains("Farmer") -> Color(0xFFE5B893)
        else -> Color(0xFFF2C29B)
    }

    val waveAngle = sin(bodyPhase * 2f * PI.toFloat())
    val doubleWave = sin(bodyPhase * 4f * PI.toFloat())

    // Action-driven physical movement offsets
    val bounceY = when (action) {
        ActorAction.HOP_JUMP -> -abs(waveAngle) * size.height * 0.16f
        ActorAction.DANCE -> -abs(doubleWave) * size.height * 0.10f
        ActorAction.SWIM -> waveAngle * size.height * 0.08f
        ActorAction.FLY -> -size.height * 0.08f + waveAngle * size.height * 0.09f
        ActorAction.SPLASH -> -abs(doubleWave) * size.height * 0.12f
        ActorAction.WALK_RUN -> -abs(doubleWave) * size.height * 0.07f
        ActorAction.WAVE -> -abs(waveAngle) * size.height * 0.05f
        ActorAction.TALK_GESTURE -> if (isSpeaking) -abs(doubleWave) * size.height * 0.04f else 0f
        ActorAction.IDLE -> when {
            isSpeaking -> -abs(doubleWave) * size.height * 0.035f
            isListener -> -abs(waveAngle) * size.height * 0.02f
            else -> waveAngle * size.height * 0.015f
        }
    }

    val swayDeg = when (action) {
        ActorAction.DANCE -> waveAngle * 11f
        ActorAction.WALK_RUN -> waveAngle * 7.5f
        ActorAction.SWIM -> waveAngle * 9f
        ActorAction.FLY -> waveAngle * 6f
        ActorAction.WAVE -> waveAngle * 4f
        ActorAction.HOP_JUMP -> waveAngle * 5f
        ActorAction.SPLASH -> doubleWave * 5f
        ActorAction.TALK_GESTURE -> if (isSpeaking) waveAngle * 4.5f else waveAngle * 1.5f
        ActorAction.IDLE -> if (isSpeaking) waveAngle * 3f else waveAngle * 1.5f
    }

    val armSwingDeg = when (action) {
        ActorAction.WAVE -> -68f + doubleWave * 28f
        ActorAction.DANCE -> -45f + doubleWave * 36f
        ActorAction.FLY -> -24f + doubleWave * 34f
        ActorAction.SWIM -> -15f + waveAngle * 42f
        ActorAction.HOP_JUMP -> -48f + abs(waveAngle) * -22f
        ActorAction.SPLASH -> -54f + doubleWave * 28f
        ActorAction.WALK_RUN -> waveAngle * 36f
        ActorAction.TALK_GESTURE -> if (isSpeaking) -34f + doubleWave * 20f else 8f
        ActorAction.IDLE -> if (isSpeaking) -22f + doubleWave * 14f else 6f + waveAngle * 6f
    }

    val legSwing = when (action) {
        ActorAction.WALK_RUN -> waveAngle * size.width * 0.06f
        ActorAction.DANCE -> doubleWave * size.width * 0.04f
        ActorAction.HOP_JUMP -> -abs(waveAngle) * size.height * 0.02f
        else -> 0f
    }

    val cx = size.width / 2f
    val groundY = size.height * 0.94f

    // Ground contact shadow (shrinks when jumping higher!)
    val shadowFactor = (1f - (abs(bounceY) / (size.height * 0.25f))).coerceIn(0.48f, 1f)
    drawOval(
        color = Color.Black.copy(alpha = 0.24f * shadowFactor),
        topLeft = Offset(cx - size.width * 0.28f * shadowFactor, groundY - 5f),
        size = Size(size.width * 0.56f * shadowFactor, 11f),
    )

    val headRadius = size.minDimension * 0.27f * sizeScale
    val bodyW = headRadius * 1.48f
    val bodyH = headRadius * 1.38f
    val bodyCenterY = groundY - headRadius * 0.72f - bodyH * 0.35f + bounceY
    val headCenter = Offset(cx, bodyCenterY - bodyH * 0.52f - headRadius * 0.56f)

    // Sound-wave arcs beside speaker while talking
    if (isSpeaking) {
        val pulse1 = 0.45f + 0.55f * abs(sin(lipCycle * 2f * PI.toFloat()))
        val waveOrigin = Offset(headCenter.x + headRadius * 1.05f, headCenter.y - headRadius * 0.05f)
        drawArc(
            color = Color(0xFFFFF0A8).copy(alpha = 0.85f * pulse1),
            startAngle = -38f,
            sweepAngle = 76f,
            useCenter = false,
            topLeft = Offset(waveOrigin.x - 10f, waveOrigin.y - 12f),
            size = Size(20f, 24f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.65f * (1f - pulse1 * 0.4f)),
            startAngle = -42f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(waveOrigin.x - 6f, waveOrigin.y - 20f),
            size = Size(30f, 40f),
            style = Stroke(width = 2.6f, cap = StrokeCap.Round),
        )
    }

    // Water splash droplets for splash/swim actions
    if (action == ActorAction.SPLASH || action == ActorAction.SWIM) {
        val dropY = groundY - 12f - abs(doubleWave) * 18f
        drawCircle(Color(0xFF9BE7FF).copy(alpha = 0.85f), radius = 4.5f, center = Offset(cx - bodyW * 0.72f, dropY))
        drawCircle(Color.White.copy(alpha = 0.75f), radius = 3.5f, center = Offset(cx + bodyW * 0.70f, dropY - 6f))
    }

    rotate(degrees = swayDeg, pivot = Offset(cx, groundY - 4f)) {
        // Optional Hero cape behind body
        if (hasCape) {
            val capePath = Path().apply {
                moveTo(cx - bodyW * 0.36f, bodyCenterY - bodyH * 0.38f)
                lineTo(cx + bodyW * 0.36f, bodyCenterY - bodyH * 0.38f)
                lineTo(cx + bodyW * 0.56f + waveAngle * 6f, bodyCenterY + bodyH * 0.66f)
                lineTo(cx - bodyW * 0.56f + waveAngle * 6f, bodyCenterY + bodyH * 0.66f)
                close()
            }
            drawPath(capePath, color = Color(0xFFD63B30))
        }

        // Animal tail behind body (for furry/reptile friends)
        if (!preset.isHuman && preset.species !in listOf("Penguin", "Parrot", "Elephant", "Panda")) {
            val tailPath = Path().apply {
                moveTo(cx + bodyW * 0.32f, bodyCenterY + bodyH * 0.16f)
                quadraticTo(
                    cx + bodyW * 0.82f,
                    bodyCenterY + waveAngle * 14f,
                    cx + bodyW * 0.66f,
                    bodyCenterY - bodyH * 0.25f + waveAngle * 10f,
                )
            }
            drawPath(
                tailPath,
                color = darkerColor,
                style = Stroke(width = headRadius * 0.26f, cap = StrokeCap.Round),
            )
        }

        // Legs / feet
        val legW = headRadius * 0.34f
        val legH = headRadius * 0.54f
        val legTop = bodyCenterY + bodyH * 0.36f
        val footColor = if (preset.species in listOf("Penguin", "Parrot")) Color(0xFFF2A52C) else darkerColor
        drawRoundRect(
            color = footColor,
            topLeft = Offset(cx - bodyW * 0.34f + legSwing, legTop),
            size = Size(legW, legH),
            cornerRadius = CornerRadius(legW / 2f, legW / 2f),
        )
        drawRoundRect(
            color = footColor,
            topLeft = Offset(cx + bodyW * 0.34f - legW - legSwing, legTop),
            size = Size(legW, legH),
            cornerRadius = CornerRadius(legW / 2f, legW / 2f),
        )

        // Arms / Wings
        val armColor = if (preset.isHuman) baseColor else baseColor
        val armLen = headRadius * 0.92f
        val armW = headRadius * 0.30f
        // Left arm
        rotate(
            degrees = -armSwingDeg,
            pivot = Offset(cx - bodyW * 0.42f, bodyCenterY - bodyH * 0.22f),
        ) {
            drawRoundRect(
                color = armColor,
                topLeft = Offset(cx - bodyW * 0.42f - armLen * 0.72f, bodyCenterY - bodyH * 0.26f),
                size = Size(armLen, armW),
                cornerRadius = CornerRadius(armW / 2f, armW / 2f),
            )
        }
        // Right arm (waves enthusiastically on WAVE / SPEAK!)
        rotate(
            degrees = armSwingDeg,
            pivot = Offset(cx + bodyW * 0.42f, bodyCenterY - bodyH * 0.22f),
        ) {
            drawRoundRect(
                color = armColor,
                topLeft = Offset(cx + bodyW * 0.42f - armLen * 0.28f, bodyCenterY - bodyH * 0.26f),
                size = Size(armLen, armW),
                cornerRadius = CornerRadius(armW / 2f, armW / 2f),
            )
        }

        // Torso / Outfit
        drawRoundRect(
            color = baseColor,
            topLeft = Offset(cx - bodyW / 2f, bodyCenterY - bodyH / 2f),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(bodyW * 0.44f, bodyW * 0.44f),
        )
        // Belly patch / Shirt highlight
        drawOval(
            color = if (preset.isHuman) Color.White.copy(alpha = 0.24f) else lighterColor,
            topLeft = Offset(cx - bodyW * 0.30f, bodyCenterY - bodyH * 0.24f),
            size = Size(bodyW * 0.60f, bodyH * 0.64f),
        )

        // Ears / Mane / Species accessories behind head
        if (preset.isHuman) {
            drawHumanHead(
                headCenter = headCenter,
                headRadius = headRadius,
                skinColor = skinColor,
                hairColor = if (isElder) Color(0xFFD5DCE2) else darkerColor,
                hasCrown = hasCrown,
            )
        } else {
            drawAnimalHeadBase(
                species = preset.species,
                headCenter = headCenter,
                headRadius = headRadius,
                baseColor = baseColor,
                lighterColor = lighterColor,
                darkerColor = darkerColor,
                hasCrown = hasCrown,
            )
        }

        // Eyes + Blinking + Expression Brows
        drawFacialExpressionAndEyes(
            headCenter = headCenter,
            headRadius = headRadius,
            expression = expression,
            isBlinking = isBlinking,
            isHuman = preset.isHuman,
            isElder = isElder,
        )

        // Rosy cheeks
        drawCircle(
            color = Color(0xFFFF8BA7).copy(alpha = 0.42f),
            radius = headRadius * 0.14f,
            center = Offset(headCenter.x - headRadius * 0.46f, headCenter.y + headRadius * 0.18f),
        )
        drawCircle(
            color = Color(0xFFFF8BA7).copy(alpha = 0.42f),
            radius = headRadius * 0.14f,
            center = Offset(headCenter.x + headRadius * 0.46f, headCenter.y + headRadius * 0.18f),
        )

        // Species nose / trunk / beak
        if (preset.species == "Elephant") {
            val trunkPath = Path().apply {
                moveTo(headCenter.x, headCenter.y + headRadius * 0.12f)
                quadraticTo(
                    headCenter.x + waveAngle * 10f,
                    headCenter.y + headRadius * 0.66f,
                    headCenter.x - headRadius * 0.16f + waveAngle * 12f,
                    headCenter.y + headRadius * 0.88f,
                )
            }
            drawPath(
                trunkPath,
                color = baseColor,
                style = Stroke(width = headRadius * 0.30f, cap = StrokeCap.Round),
            )
            drawPath(
                trunkPath,
                color = lighterColor.copy(alpha = 0.35f),
                style = Stroke(width = headRadius * 0.10f, cap = StrokeCap.Round),
            )
        } else if (preset.species in listOf("Parrot", "Penguin")) {
            val beakOpen = lipOpen * headRadius * 0.14f
            val upperBeak = Path().apply {
                moveTo(headCenter.x - headRadius * 0.22f, headCenter.y + headRadius * 0.16f)
                lineTo(headCenter.x + headRadius * 0.22f, headCenter.y + headRadius * 0.16f)
                lineTo(headCenter.x, headCenter.y + headRadius * 0.40f - beakOpen * 0.4f)
                close()
            }
            drawPath(upperBeak, color = Color(0xFFFFB703))
            if (isSpeaking && lipOpen > 0.25f) {
                drawOval(
                    color = Color(0xFF421C1C),
                    topLeft = Offset(headCenter.x - headRadius * 0.14f, headCenter.y + headRadius * 0.28f),
                    size = Size(headRadius * 0.28f, beakOpen * 1.4f + 4f),
                )
            }
        } else if (!preset.isHuman) {
            drawOval(
                color = Color(0xFF2B211E),
                topLeft = Offset(headCenter.x - headRadius * 0.14f, headCenter.y + headRadius * 0.08f),
                size = Size(headRadius * 0.28f, headRadius * 0.18f),
            )
        }

        // Animated Lip-Sync Mouth (skipped for birds since beak animates above)
        if (preset.species !in listOf("Parrot", "Penguin")) {
            val mouthY = headCenter.y + if (preset.species == "Elephant") headRadius * 0.44f else headRadius * 0.40f
            drawLipSyncMouth(
                center = Offset(headCenter.x, mouthY),
                headRadius = headRadius,
                lipOpen = lipOpen,
                lipCycle = lipCycle,
                expression = expression,
                isSpeaking = isSpeaking,
            )
        }
    }
}

private fun DrawScope.drawHumanHead(
    headCenter: Offset,
    headRadius: Float,
    skinColor: Color,
    hairColor: Color,
    hasCrown: Boolean,
) {
    // Ears
    drawCircle(skinColor, radius = headRadius * 0.22f, center = Offset(headCenter.x - headRadius * 0.94f, headCenter.y + headRadius * 0.04f))
    drawCircle(skinColor, radius = headRadius * 0.22f, center = Offset(headCenter.x + headRadius * 0.94f, headCenter.y + headRadius * 0.04f))
    // Hair back
    drawCircle(hairColor, radius = headRadius * 1.04f, center = Offset(headCenter.x, headCenter.y - headRadius * 0.14f))
    // Face
    drawCircle(skinColor, radius = headRadius * 0.94f, center = headCenter)
    // Bangs / Hair cap
    drawArc(
        color = hairColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(headCenter.x - headRadius * 0.98f, headCenter.y - headRadius * 1.06f),
        size = Size(headRadius * 1.96f, headRadius * 1.24f),
    )
    if (hasCrown) drawTinyCrown(headCenter, headRadius)
}

private fun DrawScope.drawAnimalHeadBase(
    species: String,
    headCenter: Offset,
    headRadius: Float,
    baseColor: Color,
    lighterColor: Color,
    darkerColor: Color,
    hasCrown: Boolean,
) {
    when (species) {
        "Lion" -> {
            // Fluffy lion mane ring
            for (i in 0 until 10) {
                val angle = i * (2f * PI / 10f)
                val mx = headCenter.x + kotlin.math.cos(angle).toFloat() * headRadius * 0.88f
                val my = headCenter.y + kotlin.math.sin(angle).toFloat() * headRadius * 0.88f
                drawCircle(Color(0xFF9E5A10), radius = headRadius * 0.42f, center = Offset(mx, my))
            }
        }
        "Elephant" -> {
            // Big round elephant ears
            drawOval(
                color = baseColor,
                topLeft = Offset(headCenter.x - headRadius * 1.56f, headCenter.y - headRadius * 0.72f),
                size = Size(headRadius * 0.88f, headRadius * 1.28f),
            )
            drawOval(
                color = Color(0xFFE7B6C2).copy(alpha = 0.65f),
                topLeft = Offset(headCenter.x - headRadius * 1.40f, headCenter.y - headRadius * 0.50f),
                size = Size(headRadius * 0.56f, headRadius * 0.88f),
            )
            drawOval(
                color = baseColor,
                topLeft = Offset(headCenter.x + headRadius * 0.68f, headCenter.y - headRadius * 0.72f),
                size = Size(headRadius * 0.88f, headRadius * 1.28f),
            )
            drawOval(
                color = Color(0xFFE7B6C2).copy(alpha = 0.65f),
                topLeft = Offset(headCenter.x + headRadius * 0.84f, headCenter.y - headRadius * 0.50f),
                size = Size(headRadius * 0.56f, headRadius * 0.88f),
            )
        }
        "Rabbit" -> {
            // Long bunny ears
            drawOval(
                color = baseColor,
                topLeft = Offset(headCenter.x - headRadius * 0.68f, headCenter.y - headRadius * 1.92f),
                size = Size(headRadius * 0.48f, headRadius * 1.24f),
            )
            drawOval(
                color = Color(0xFFFFC2D1),
                topLeft = Offset(headCenter.x - headRadius * 0.56f, headCenter.y - headRadius * 1.72f),
                size = Size(headRadius * 0.24f, headRadius * 0.86f),
            )
            drawOval(
                color = baseColor,
                topLeft = Offset(headCenter.x + headRadius * 0.20f, headCenter.y - headRadius * 1.92f),
                size = Size(headRadius * 0.48f, headRadius * 1.24f),
            )
            drawOval(
                color = Color(0xFFFFC2D1),
                topLeft = Offset(headCenter.x + headRadius * 0.32f, headCenter.y - headRadius * 1.72f),
                size = Size(headRadius * 0.24f, headRadius * 0.86f),
            )
        }
        "Fox", "Cat", "Wolf", "Tiger", "Squirrel" -> {
            // Pointy ears
            val leftEar = Path().apply {
                moveTo(headCenter.x - headRadius * 0.86f, headCenter.y - headRadius * 0.28f)
                lineTo(headCenter.x - headRadius * 0.72f, headCenter.y - headRadius * 1.28f)
                lineTo(headCenter.x - headRadius * 0.16f, headCenter.y - headRadius * 0.76f)
                close()
            }
            val rightEar = Path().apply {
                moveTo(headCenter.x + headRadius * 0.86f, headCenter.y - headRadius * 0.28f)
                lineTo(headCenter.x + headRadius * 0.72f, headCenter.y - headRadius * 1.28f)
                lineTo(headCenter.x + headRadius * 0.16f, headCenter.y - headRadius * 0.76f)
                close()
            }
            drawPath(leftEar, baseColor)
            drawPath(rightEar, baseColor)
        }
        "Dinosaur", "Crocodile" -> {
            // Cute crest spikes on top
            for (i in -1..1) {
                val sx = headCenter.x + i * headRadius * 0.38f
                val spike = Path().apply {
                    moveTo(sx - 7f, headCenter.y - headRadius * 0.78f)
                    lineTo(sx, headCenter.y - headRadius * 1.24f)
                    lineTo(sx + 7f, headCenter.y - headRadius * 0.78f)
                    close()
                }
                drawPath(spike, color = Color(0xFFF4B942))
            }
        }
        "Parrot", "Penguin" -> {
            // No ears; cute feather tuft for parrot
            if (species == "Parrot") {
                drawOval(
                    color = Color(0xFFFF595E),
                    topLeft = Offset(headCenter.x - 6f, headCenter.y - headRadius * 1.28f),
                    size = Size(16f, headRadius * 0.45f),
                )
            }
        }
        else -> {
            // Round ears (Monkey, Bear, Panda, Dog, Deer, Cow, Horse, Giraffe, Zebra, Kangaroo)
            val earColor = if (species == "Panda") Color(0xFF1F2622) else darkerColor
            drawCircle(earColor, radius = headRadius * 0.36f, center = Offset(headCenter.x - headRadius * 0.82f, headCenter.y - headRadius * 0.62f))
            drawCircle(earColor, radius = headRadius * 0.36f, center = Offset(headCenter.x + headRadius * 0.82f, headCenter.y - headRadius * 0.62f))
            drawCircle(lighterColor, radius = headRadius * 0.18f, center = Offset(headCenter.x - headRadius * 0.82f, headCenter.y - headRadius * 0.62f))
            drawCircle(lighterColor, radius = headRadius * 0.18f, center = Offset(headCenter.x + headRadius * 0.82f, headCenter.y - headRadius * 0.62f))
        }
    }

    // Main Head
    drawCircle(baseColor, radius = headRadius, center = headCenter)
    // Inner face/muzzle mask
    if (species == "Panda" || species == "Penguin" || species == "Monkey" || species == "Fox") {
        drawOval(
            color = if (species == "Monkey") Color(0xFFF3CFA6) else Color(0xFFFFFBF4),
            topLeft = Offset(headCenter.x - headRadius * 0.68f, headCenter.y - headRadius * 0.24f),
            size = Size(headRadius * 1.36f, headRadius * 1.06f),
        )
    } else {
        drawOval(
            color = lighterColor.copy(alpha = 0.72f),
            topLeft = Offset(headCenter.x - headRadius * 0.56f, headCenter.y + headRadius * 0.04f),
            size = Size(headRadius * 1.12f, headRadius * 0.76f),
        )
    }

    if (hasCrown) drawTinyCrown(headCenter, headRadius)
}

private fun DrawScope.drawTinyCrown(headCenter: Offset, headRadius: Float) {
    val crown = Path().apply {
        moveTo(headCenter.x - headRadius * 0.42f, headCenter.y - headRadius * 0.82f)
        lineTo(headCenter.x - headRadius * 0.46f, headCenter.y - headRadius * 1.24f)
        lineTo(headCenter.x - headRadius * 0.16f, headCenter.y - headRadius * 1.02f)
        lineTo(headCenter.x, headCenter.y - headRadius * 1.32f)
        lineTo(headCenter.x + headRadius * 0.16f, headCenter.y - headRadius * 1.02f)
        lineTo(headCenter.x + headRadius * 0.46f, headCenter.y - headRadius * 1.24f)
        lineTo(headCenter.x + headRadius * 0.42f, headCenter.y - headRadius * 0.82f)
        close()
    }
    drawPath(crown, color = Color(0xFFFFD166))
}

private fun DrawScope.drawFacialExpressionAndEyes(
    headCenter: Offset,
    headRadius: Float,
    expression: String,
    isBlinking: Boolean,
    isHuman: Boolean,
    isElder: Boolean,
) {
    val eyeX = headRadius * 0.34f
    val eyeY = headCenter.y - headRadius * 0.14f
    val eyeR = headRadius * 0.17f

    if (isBlinking || expression.equals("Sleepy", true)) {
        drawLine(
            Color(0xFF1F1B1A),
            Offset(headCenter.x - eyeX - eyeR, eyeY),
            Offset(headCenter.x - eyeX + eyeR, eyeY),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round,
        )
        drawLine(
            Color(0xFF1F1B1A),
            Offset(headCenter.x + eyeX - eyeR, eyeY),
            Offset(headCenter.x + eyeX + eyeR, eyeY),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round,
        )
    } else {
        // White sclera + dark pupil + sparkle highlight
        drawCircle(Color.White, radius = eyeR, center = Offset(headCenter.x - eyeX, eyeY))
        drawCircle(Color.White, radius = eyeR, center = Offset(headCenter.x + eyeX, eyeY))
        val pupilR = eyeR * 0.62f
        drawCircle(Color(0xFF1A1818), radius = pupilR, center = Offset(headCenter.x - eyeX, eyeY))
        drawCircle(Color(0xFF1A1818), radius = pupilR, center = Offset(headCenter.x + eyeX, eyeY))
        drawCircle(Color.White, radius = pupilR * 0.36f, center = Offset(headCenter.x - eyeX - pupilR * 0.28f, eyeY - pupilR * 0.28f))
        drawCircle(Color.White, radius = pupilR * 0.36f, center = Offset(headCenter.x + eyeX - pupilR * 0.28f, eyeY - pupilR * 0.28f))
    }

    // Eyebrows driven by facial expression
    val browLift = when (expression.lowercase()) {
        "surprised", "excited" -> headRadius * 0.34f
        "curious" -> headRadius * 0.28f
        else -> headRadius * 0.24f
    }
    val browColor = if (isElder) Color(0xFFD5DCE2) else if (isHuman) Color(0xFF3E2E24) else Color(0xFF2B211E)
    val leftTilt = if (expression.equals("Determined", true)) 5f else if (expression.equals("Curious", true)) -5f else 0f
    drawLine(
        browColor,
        Offset(headCenter.x - eyeX - eyeR, eyeY - browLift + leftTilt),
        Offset(headCenter.x - eyeX + eyeR, eyeY - browLift - leftTilt),
        strokeWidth = 2.8f,
        cap = StrokeCap.Round,
    )
    drawLine(
        browColor,
        Offset(headCenter.x + eyeX - eyeR, eyeY - browLift - leftTilt),
        Offset(headCenter.x + eyeX + eyeR, eyeY - browLift + leftTilt),
        strokeWidth = 2.8f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawLipSyncMouth(
    center: Offset,
    headRadius: Float,
    lipOpen: Float,
    lipCycle: Float,
    expression: String,
    isSpeaking: Boolean,
) {
    val mouthW = headRadius * 0.56f
    if (isSpeaking && lipOpen > 0.18f) {
        // Alternate between wide vowel mouth and rounded "O" mouth for lifelike lip-sync
        val isRoundO = lipCycle in 0.45f..0.72f
        val curW = if (isRoundO) mouthW * 0.56f else mouthW * (0.78f + 0.22f * lipOpen)
        val curH = headRadius * (0.14f + 0.30f * lipOpen)
        drawOval(
            color = Color(0xFF421818),
            topLeft = Offset(center.x - curW / 2f, center.y - curH / 2f),
            size = Size(curW, curH),
        )
        // Little tongue inside open mouth
        drawOval(
            color = Color(0xFFE86F82),
            topLeft = Offset(center.x - curW * 0.28f, center.y + curH * 0.04f),
            size = Size(curW * 0.56f, curH * 0.40f),
        )
        // Tiny top teeth edge when mouth is wide open
        if (!isRoundO && lipOpen > 0.55f) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(center.x - curW * 0.26f, center.y - curH * 0.44f),
                size = Size(curW * 0.52f, curH * 0.22f),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }
    } else if (expression.equals("Surprised", true)) {
        drawOval(
            color = Color(0xFF421818),
            topLeft = Offset(center.x - mouthW * 0.22f, center.y - headRadius * 0.12f),
            size = Size(mouthW * 0.44f, headRadius * 0.26f),
        )
    } else {
        // Warm resting smile
        val smilePath = Path().apply {
            moveTo(center.x - mouthW * 0.44f, center.y - 2f)
            quadraticTo(
                center.x,
                center.y + headRadius * if (expression.equals("Laughing", true) || expression.equals("Excited", true)) 0.30f else 0.20f,
                center.x + mouthW * 0.44f,
                center.y - 2f,
            )
        }
        drawPath(
            smilePath,
            color = Color(0xFF2B1B18),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
    }
}

private fun parsePresetColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    Color(0xFF107F55)
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

private fun shiftColor(color: Color, shift: Float): Color =
    if (shift == 0f) color
    else if (shift > 0f) lerpColor(color, Color(0xFF17A2B8), shift)
    else lerpColor(color, Color(0xFF9C4DCC), -shift)
