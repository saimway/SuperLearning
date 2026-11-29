package com.saimway.superlearning.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.saimway.superlearning.data.repository.SuperLearningSnapshot
import com.saimway.superlearning.domain.DriveUrlParser
import com.saimway.superlearning.domain.GameStateReducer
import com.saimway.superlearning.domain.ParkinsonEngine
import com.saimway.superlearning.ui.components.BouncyGlassCard
import com.saimway.superlearning.ui.components.TactileGlowButton
import com.saimway.superlearning.ui.theme.LocalSuperTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun PlayerScreen(
    chapterId: String,
    lectureId: String,
    snapshot: SuperLearningSnapshot,
    onBack: () -> Unit,
    onAttachDriveLink: (lectureId: String, rawInput: String) -> Unit,
    onSaveNotes: (lectureId: String, notes: String) -> Unit,
    onProceedToQuiz: (chapterId: String, lectureId: String, sprintBeat: Boolean) -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val chapter = snapshot.catalog.chapters.firstOrNull { it.id == chapterId }
    val lecture = remember(chapter, snapshot.appState.customLectures, lectureId) {
        chapter?.let {
            GameStateReducer.mergedLecturesFor(it, snapshot.appState.customLectures)
                .firstOrNull { l -> l.id == lectureId }
        }
    }

    if (chapter == null || lecture == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Lecture not found", color = tokens.textPrimary)
        }
        return
    }

    val lecProgress = snapshot.appState.lectureProgress[lecture.id]
    val activeDriveId = lecProgress?.customDriveFileId?.takeIf { it.isNotBlank() } ?: lecture.driveFileId
    val embedUrl = remember(activeDriveId) {
        if (activeDriveId.isNotBlank()) DriveUrlParser.buildPreviewEmbedUrl(activeDriveId) else ""
    }

    val sprintTotalSeconds = remember(lecture.id, lecture.durationMinutes) {
        (lecture.durationMinutes.coerceAtLeast(10) * 75)
    }
    var sprintRemainingSeconds by remember(lecture.id) { mutableIntStateOf(sprintTotalSeconds) }
    var timerRunning by remember { mutableStateOf(true) }
    var showNotes by remember { mutableStateOf(false) }
    var notesDraft by remember(lecture.id) { mutableStateOf(lecProgress?.notes.orEmpty()) }
    var inlineDriveInput by remember(lecture.id) { mutableStateOf("") }

    LaunchedEffect(timerRunning, lecture.id) {
        while (isActive && timerRunning && sprintRemainingSeconds > 0) {
            delay(1000L)
            sprintRemainingSeconds--
        }
    }

    val sprintBeat = sprintRemainingSeconds > 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = tokens.textPrimary,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chapter.title,
                    color = tokens.accentPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lecture.title,
                    color = tokens.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                onClick = { timerRunning = !timerRunning },
                shape = RoundedCornerShape(14.dp),
                color = if (sprintBeat) tokens.surfaceCardAlt else tokens.dangerCrimson.copy(alpha = 0.16f),
                border = BorderStroke(
                    1.dp,
                    if (sprintBeat) tokens.accentPrimary.copy(alpha = 0.7f) else tokens.dangerCrimson,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Toggle timer",
                        tint = if (sprintBeat) tokens.accentPrimary else tokens.dangerCrimson,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = ParkinsonEngine.formatCountdown(sprintRemainingSeconds * 1000L),
                        color = if (sprintBeat) tokens.textPrimary else tokens.dangerCrimson,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (embedUrl.isNotEmpty()) {
                DriveEmbedStage(
                    embedUrl = embedUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp)),
                )
            } else {
                BouncyGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = tokens.accentPrimary.copy(alpha = 0.5f),
                    containerColor = tokens.surfaceCardAlt,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Attach Google Drive Video",
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                            )
                        }
                        Text(
                            text = "Paste your Google Drive class link below (set Drive sharing to 'Anyone with the link') to stream inside this Theater.",
                            color = tokens.textSecondary,
                            fontSize = 12.sp,
                        )
                        OutlinedTextField(
                            value = inlineDriveInput,
                            onValueChange = { inlineDriveInput = it },
                            placeholder = { Text("https://drive.google.com/file/d/.../view", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = tokens.accentPrimary,
                                unfocusedBorderColor = tokens.borderSubtle,
                                focusedTextColor = tokens.textPrimary,
                                unfocusedTextColor = tokens.textPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val validId = DriveUrlParser.extractFileId(inlineDriveInput) != null
                        Button(
                            onClick = { onAttachDriveLink(lecture.id, inlineDriveInput) },
                            enabled = validId,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Load Video Into Theater", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (sprintBeat) tokens.successMint.copy(alpha = 0.1f) else tokens.dangerCrimson.copy(alpha = 0.1f),
                border = BorderStroke(
                    1.dp,
                    if (sprintBeat) tokens.successMint.copy(alpha = 0.4f) else tokens.dangerCrimson.copy(alpha = 0.4f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (sprintBeat) tokens.successMint else tokens.dangerCrimson,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (sprintBeat) {
                            "Parkinson Sprint Active: Clear the Boss Quiz before the timer hits 00:00:00 for +25 Bonus Coins!"
                        } else {
                            "Sprint timer elapsed — you can still clear the Boss Attack Quiz for standard rewards!"
                        },
                        color = tokens.textPrimary,
                        fontSize = 12.sp,
                    )
                }
            }

            BouncyGlassCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showNotes = !showNotes },
                containerColor = tokens.surfaceCard,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = tokens.accentSecondary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Quick Formula & Keypoint Notes",
                                color = tokens.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                        }
                        Text(
                            text = if (showNotes) "HIDE" else "OPEN",
                            color = tokens.accentPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                        )
                    }

                    AnimatedVisibility(visible = showNotes) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            OutlinedTextField(
                                value = notesDraft,
                                onValueChange = {
                                    notesDraft = it
                                    onSaveNotes(lecture.id, it)
                                },
                                placeholder = { Text("Jot key equations, shortcuts, or timestamps...", fontSize = 12.sp) },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            var showSwapLink by remember { mutableStateOf(false) }
            if (embedUrl.isNotEmpty()) {
                Surface(
                    onClick = { showSwapLink = !showSwapLink },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.surfaceCard,
                    border = BorderStroke(1.dp, tokens.borderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Linked ID: ${activeDriveId.take(18)}...",
                            color = tokens.textMuted,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = if (showSwapLink) "CLOSE" else "CHANGE LINK",
                            color = tokens.accentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                AnimatedVisibility(visible = showSwapLink) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inlineDriveInput,
                            onValueChange = { inlineDriveInput = it },
                            placeholder = { Text("Paste new Google Drive link or ID", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                onAttachDriveLink(lecture.id, inlineDriveInput)
                                showSwapLink = false
                            },
                            enabled = DriveUrlParser.extractFileId(inlineDriveInput) != null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Update Video Link", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.bgElevated)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            TactileGlowButton(
                text = "CLASS DONE — ATTACK BOSS QUIZ",
                onClick = { onProceedToQuiz(chapter.id, lecture.id, sprintBeat) },
                modifier = Modifier.fillMaxWidth(),
                accentColor = tokens.successMint,
                leadingIcon = {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.bgDeep, modifier = Modifier.size(18.dp))
                },
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DriveEmbedStage(
    embedUrl: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(AndroidColor.parseColor("#06080E"))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                loadWithOverviewMode = true
                useWideViewPort = true
                cacheMode = WebSettings.LOAD_DEFAULT
            }
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        update = { view ->
            if (view.tag != embedUrl) {
                view.tag = embedUrl
                view.loadUrl(embedUrl)
            }
        },
        modifier = modifier,
    )
}
