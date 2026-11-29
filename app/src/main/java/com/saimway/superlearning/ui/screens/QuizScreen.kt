package com.saimway.superlearning.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.data.model.ChapterSpec
import com.saimway.superlearning.data.model.LectureSpec
import com.saimway.superlearning.data.model.QuizQuestionSpec
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.ui.components.BouncyGlassCard
import com.saimway.superlearning.ui.components.LiquidProgressBar
import com.saimway.superlearning.ui.components.TactileGlowButton
import com.saimway.superlearning.ui.theme.LocalSuperTokens

@Composable
fun QuizScreen(
    chapterId: String,
    lectureId: String,
    sprintBeat: Boolean,
    isAmbush: Boolean,
    snapshot: SuperLearningSnapshot,
    onBack: () -> Unit,
    onConsumeArmorPiercer: (onResult: (Boolean) -> Unit) -> Unit,
    onSubmitLectureQuiz: (ChapterSpec, LectureSpec, correct: Int, total: Int, sprintBeat: Boolean) -> Unit,
    onCompleteAmbush: (ChapterSpec, passed: Boolean) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val haptic = LocalHapticFeedback.current
    val chapter = snapshot.catalog.chapters.firstOrNull { it.id == chapterId }
    val mergedLectures = remember(chapter, snapshot.appState.customLectures) {
        chapter?.let { GameStateReducer.mergedLecturesFor(it, snapshot.appState.customLectures) }.orEmpty()
    }
    val lecture = mergedLectures.firstOrNull { it.id == lectureId } ?: mergedLectures.firstOrNull()

    val questions: List<QuizQuestionSpec> = remember(chapter, lecture, isAmbush) {
        if (isAmbush && chapter != null) {
            mergedLectures.flatMap { it.questions }.take(3)
        } else {
            lecture?.questions.orEmpty()
        }
    }

    if (chapter == null || lecture == null || questions.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("No quiz questions found for this mission.", color = tokens.textPrimary)
            Spacer(modifier = Modifier.height(12.dp))
            TactileGlowButton(text = "RETURN", onClick = onBack)
        }
        return
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var comboCount by remember { mutableIntStateOf(0) }
    var hiddenIndices by remember(currentIndex) { mutableStateOf<Set<Int>>(emptySet()) }
    var submitted by remember { mutableStateOf(false) }

    val shakeAnim = remember { Animatable(0f) }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeAnim.animateTo(target, tween(40))
            }
        }
    }

    val currentQ = questions[currentIndex]
    val progress = (currentIndex + if (selectedOption != null) 1 else 0).toFloat() / questions.size.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Quiz", tint = tokens.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAmbush) "AMBUSH RECALL DEFENSE" else "BOSS ATTACK: ${chapter.bossName}",
                    color = if (isAmbush) tokens.coinGold else tokens.fireFlame,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = "Strike ${currentIndex + 1} of ${questions.size}",
                    color = tokens.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            if (comboCount >= 2) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.fireFlame.copy(alpha = 0.2f))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "${comboCount}x COMBO",
                        color = tokens.fireFlame,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        LiquidProgressBar(
            progress = progress,
            fillColor = if (isAmbush) tokens.coinGold else tokens.accentPrimary,
            height = 8.dp,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            val piercers = snapshot.appState.profile.armorPiercers
            val canUsePiercer = selectedOption == null && hiddenIndices.isEmpty() && currentQ.options.size >= 4
            Surface(
                onClick = {
                    if (canUsePiercer) {
                        onConsumeArmorPiercer { consumed ->
                            if (consumed) {
                                val wrongIndices = currentQ.options.indices.filter { it != currentQ.correctIndex }.shuffled()
                                hiddenIndices = wrongIndices.take(2).toSet()
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = if (piercers > 0 && canUsePiercer) tokens.coinGold.copy(alpha = 0.16f) else tokens.surfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (piercers > 0 && canUsePiercer) tokens.coinGold else tokens.borderSubtle,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.coinGold, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Armor Piercer 50/50 (x$piercers)",
                        color = tokens.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        AnimatedContent(
            targetState = currentIndex,
            transitionSpec = {
                (slideInHorizontally { it / 2 } + fadeIn(tween(240)))
                    .togetherWith(slideOutHorizontally { -it / 2 } + fadeOut(tween(180)))
            },
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { translationX = shakeAnim.value },
            label = "quizSlide",
        ) { idx ->
            val q = questions[idx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = tokens.surfaceCardAlt,
                ) {
                    Text(
                        text = q.prompt,
                        color = tokens.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 24.sp,
                        modifier = Modifier.padding(18.dp),
                    )
                }

                q.options.forEachIndexed { optIndex, optText ->
                    val eliminated = optIndex in hiddenIndices
                    val answered = selectedOption != null
                    val isPicked = selectedOption == optIndex
                    val isCorrect = optIndex == q.correctIndex

                    val targetBorder = when {
                        eliminated -> tokens.borderSubtle.copy(alpha = 0.25f)
                        answered && isCorrect -> tokens.successMint
                        answered && isPicked && !isCorrect -> tokens.dangerCrimson
                        else -> tokens.borderSubtle
                    }
                    val targetBg = when {
                        eliminated -> tokens.bgDeep.copy(alpha = 0.4f)
                        answered && isCorrect -> tokens.successMint.copy(alpha = 0.14f)
                        answered && isPicked && !isCorrect -> tokens.dangerCrimson.copy(alpha = 0.14f)
                        else -> tokens.surfaceCard
                    }
                    val borderColor by animateColorAsState(targetBorder, label = "optBorder")
                    val bgColor by animateColorAsState(targetBg, label = "optBg")

                    BouncyGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = if (eliminated) 0.3f else 1f },
                        onClick = if (!answered && !eliminated) {
                            {
                                selectedOption = optIndex
                                if (isCorrect) {
                                    correctCount++
                                    comboCount++
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    comboCount = 0
                                    shakeTrigger++
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        } else {
                            null
                        },
                        borderColor = borderColor,
                        containerColor = bgColor,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = optText,
                                color = if (eliminated) tokens.textMuted else tokens.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (answered && isCorrect) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tokens.successMint, modifier = Modifier.size(19.dp))
                            } else if (answered && isPicked && !isCorrect) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = tokens.dangerCrimson, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }

                if (selectedOption != null) {
                    val gotRight = selectedOption == q.correctIndex
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (gotRight) tokens.successMint.copy(alpha = 0.1f) else tokens.accentPrimary.copy(alpha = 0.1f),
                        border = BorderStroke(
                            1.dp,
                            if (gotRight) tokens.successMint.copy(alpha = 0.5f) else tokens.accentPrimary.copy(alpha = 0.5f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TipsAndUpdates,
                                contentDescription = null,
                                tint = if (gotRight) tokens.successMint else tokens.accentPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (gotRight) "Critical Hit! Concept Verified" else "Concept Insight",
                                    color = if (gotRight) tokens.successMint else tokens.accentPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = q.explanation,
                                    color = tokens.textPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedOption != null) {
            val isLast = currentIndex >= questions.lastIndex
            TactileGlowButton(
                text = if (isLast) "CLAIM LOOT & FINISH" else "NEXT STRIKE",
                onClick = {
                    if (!isLast) {
                        selectedOption = null
                        currentIndex++
                    } else if (!submitted) {
                        submitted = true
                        if (isAmbush) {
                            val passed = (correctCount * 100 / questions.size) >= 66
                            onCompleteAmbush(chapter, passed)
                        } else {
                            onSubmitLectureQuiz(chapter, lecture, correctCount, questions.size, sprintBeat)
                        }
                        onBack()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                accentColor = if (isLast) tokens.coinGold else tokens.accentPrimary,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = tokens.bgDeep,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
}
