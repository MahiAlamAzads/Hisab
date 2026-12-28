package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.AiAgentUiState
import com.example.ai.AiChatMessage
import com.example.ai.AiChatMode
import com.example.ai.AiProviderId
import com.example.ai.AiToolCallBadge
import com.example.ai.PendingToolApproval
import com.example.ai.RealtimeCallStatus
import com.example.ai.ToolPermissionTier
import com.example.ai.ToolSafetyPolicy
import com.example.i18n.AiAgentStrings
import com.example.i18n.AppLanguage
import com.example.i18n.aiAgentStringsFor
import com.example.ui.components.HisabCard
import com.example.ui.components.HisabHeroGlassCard
import com.example.ui.components.HisabIconActionButton
import com.example.ui.components.HisabPrimaryButton
import com.example.ui.components.HisabSecondaryButton
import com.example.ui.components.HisabText
import com.example.ui.theme.HisabMotion
import com.example.ui.theme.HisabSpacing
import com.example.ui.theme.LocalHisabExtraColors
import com.example.ui.theme.LocalReducedMotion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAgentScreen(
    language: AppLanguage,
    aiState: AiAgentUiState,
    onBack: () -> Unit,
    onSetMode: (AiChatMode) -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onToggleVoiceChat: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onStartRealtimeCall: () -> Unit,
    onStopRealtimeCall: () -> Unit,
    onToggleRealtimeMute: () -> Unit,
    onSendRealtimeText: (String) -> Unit,
    onResolveApproval: (Boolean) -> Unit,
    onUndoTool: (String) -> Unit,
    onNewThread: () -> Unit,
    onSelectThread: (String) -> Unit,
    onDeleteThread: (String) -> Unit,
    onSaveProvider: (AiProviderId, String?, String, String, String, String, Boolean) -> Unit,
    onSetActiveProvider: (AiProviderId) -> Unit,
    onRemoveKey: (AiProviderId) -> Unit,
    onSafetyPolicyChange: (ToolSafetyPolicy) -> Unit,
    onClearChatsAndLogs: () -> Unit,
    onClearError: () -> Unit,
) {
    BackHandler {
        if (aiState.realtimeStatus != RealtimeCallStatus.IDLE) {
            onStopRealtimeCall()
        }
        onBack()
    }

    val strings = remember(language) { aiAgentStringsFor(language) }
    val extra = LocalHisabExtraColors.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current

    var showVaultSheet by remember { mutableStateOf(false) }
    var showAuditSheet by remember { mutableStateOf(false) }
    var showThreadsSheet by remember { mutableStateOf(false) }
    var draftText by remember { mutableStateOf("") }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            pendingMicAction?.invoke()
        }
        pendingMicAction = null
    }

    fun requireMicAndRun(action: () -> Unit) {
        val grantedNow = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = grantedNow
        if (grantedNow) {
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extra.background)
            .imePadding()
            .testTag("ai_agent_screen"),
    ) {
        // 1. Top App Bar + Active Provider Pill
        Surface(
            color = extra.glassSurface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        HisabIconActionButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            onClick = {
                                if (aiState.realtimeStatus != RealtimeCallStatus.IDLE) onStopRealtimeCall()
                                onBack()
                            },
                            modifier = Modifier.testTag("ai_agent_back_button"),
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            HisabText(
                                text = strings.screenTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = extra.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                onClick = { showVaultSheet = true },
                                shape = RoundedCornerShape(99.dp),
                                color = if (aiState.isActiveProviderReady) extra.primarySoft else extra.warningSoft,
                                modifier = Modifier.testTag("ai_provider_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (aiState.isActiveProviderReady) extra.income else extra.warning)
                                    )
                                    HisabText(
                                        text = "${aiState.activeProvider.shortBadge} · ${aiState.activeConfig.effectiveChatModel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HisabIconActionButton(
                            icon = Icons.Outlined.Forum,
                            contentDescription = strings.threadsTitle,
                            onClick = { showThreadsSheet = true },
                            modifier = Modifier.testTag("ai_threads_btn"),
                        )
                        HisabIconActionButton(
                            icon = Icons.Outlined.History,
                            contentDescription = strings.auditLogTitle,
                            onClick = { showAuditSheet = true },
                            modifier = Modifier.testTag("ai_audit_btn"),
                        )
                        HisabIconActionButton(
                            icon = Icons.Outlined.Key,
                            contentDescription = strings.vaultTitle,
                            onClick = { showVaultSheet = true },
                            modifier = Modifier.testTag("ai_vault_btn"),
                        )
                    }
                }

                // 2. 3-Mode Selector: Text | Voice | Live Call
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HisabSpacing.screenHorizontal)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        Triple(AiChatMode.TEXT, strings.modeText, Icons.Outlined.ChatBubbleOutline),
                        Triple(AiChatMode.VOICE, strings.modeVoice, Icons.Outlined.Mic),
                        Triple(AiChatMode.REALTIME, strings.modeRealtime, Icons.Outlined.GraphicEq),
                    ).forEach { (mode, label, icon) ->
                        val selected = aiState.mode == mode
                        Surface(
                            onClick = { onSetMode(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) extra.primary else extra.surface,
                            border = BorderStroke(1.dp, if (selected) extra.primary else extra.border),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("ai_mode_${mode.key.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else extra.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                HisabText(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else extra.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.glassBorder, thickness = 1.dp)
            }
        }

        // Error Banner
        AnimatedVisibility(visible = !aiState.errorMessage.isNullOrBlank()) {
            Surface(
                color = extra.expenseSoft,
                border = BorderStroke(1.dp, extra.expense.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HisabSpacing.screenHorizontal, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HisabText(
                        text = aiState.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClearError, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Close, null, tint = extra.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Security Approval Card (shared across Text, Voice, and Real-Time Call!)
        aiState.pendingApproval?.let { pending ->
            ToolApprovalCard(
                pending = pending,
                strings = strings,
                onApprove = { onResolveApproval(true) },
                onDeny = { onResolveApproval(false) },
                modifier = Modifier.padding(horizontal = HisabSpacing.screenHorizontal, vertical = 8.dp),
            )
        }

        // Main Workspace
        AnimatedContent(
            targetState = aiState.mode == AiChatMode.REALTIME,
            transitionSpec = { HisabMotion.tabCrossfade(reduced) },
            modifier = Modifier.weight(1f),
            label = "ai_mode_workspace",
        ) { isRealtimeMode ->
            if (isRealtimeMode) {
                AiRealtimeCallWorkspace(
                    aiState = aiState,
                    strings = strings,
                    hasMicPermission = hasMicPermission,
                    onConfigureVault = { showVaultSheet = true },
                    onStartCall = { requireMicAndRun(onStartRealtimeCall) },
                    onEndCall = onStopRealtimeCall,
                    onToggleMute = onToggleRealtimeMute,
                    onSendMidCallText = onSendRealtimeText,
                    onUndoTool = onUndoTool,
                )
            } else {
                AiChatAndVoiceWorkspace(
                    aiState = aiState,
                    strings = strings,
                    draftText = draftText,
                    onDraftChange = { draftText = it },
                    onConfigureVault = { showVaultSheet = true },
                    onSend = { msg ->
                        onSendMessage(msg)
                        draftText = ""
                    },
                    onStopGeneration = onStopGeneration,
                    onToggleVoice = { requireMicAndRun(onToggleVoiceChat) },
                    onStopSpeaking = onStopSpeaking,
                    onSetAutoSpeak = onSetAutoSpeak,
                    onSwitchToLive = {
                        onSetMode(AiChatMode.REALTIME)
                        if (aiState.isActiveProviderReady) requireMicAndRun(onStartRealtimeCall)
                    },
                    onUndoTool = onUndoTool,
                )
            }
        }
    }

    if (showVaultSheet) {
        AiVaultSettingsSheet(
            aiState = aiState,
            strings = strings,
            onDismiss = { showVaultSheet = false },
            onSaveProvider = onSaveProvider,
            onSetActiveProvider = onSetActiveProvider,
            onRemoveKey = onRemoveKey,
            onSafetyPolicyChange = onSafetyPolicyChange,
            onOpenAuditLog = {
                showVaultSheet = false
                showAuditSheet = true
            },
            onClearChatsAndLogs = onClearChatsAndLogs,
        )
    }

    if (showAuditSheet) {
        AiAuditLogSheet(
            logs = aiState.auditLogs,
            strings = strings,
            onUndoTool = onUndoTool,
            onDismiss = { showAuditSheet = false },
        )
    }

    if (showThreadsSheet) {
        AiThreadsSheet(
            threads = aiState.threads,
            activeThreadId = aiState.activeThreadId,
            strings = strings,
            onNewThread = onNewThread,
            onSelectThread = onSelectThread,
            onDeleteThread = onDeleteThread,
            onDismiss = { showThreadsSheet = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChatAndVoiceWorkspace(
    aiState: AiAgentUiState,
    strings: AiAgentStrings,
    draftText: String,
    onDraftChange: (String) -> Unit,
    onConfigureVault: () -> Unit,
    onSend: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onToggleVoice: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSwitchToLive: () -> Unit,
    onUndoTool: (String) -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    val listState = rememberLazyListState()

    LaunchedEffect(aiState.messages.size, aiState.streamingText.length, aiState.isGenerating) {
        val total = aiState.messages.size + if (aiState.isGenerating) 1 else 0
        if (total > 0) {
            runCatching { listState.animateScrollToItem(total - 1) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("ai_chat_message_list"),
            contentPadding = PaddingValues(
                horizontal = HisabSpacing.screenHorizontal,
                vertical = 14.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!aiState.isActiveProviderReady) {
                item {
                    HisabHeroGlassCard(contentPadding = 18.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Key, null, tint = extra.primary, modifier = Modifier.size(22.dp))
                            HisabText(strings.providerNotConfiguredTitle, style = MaterialTheme.typography.titleMedium, color = extra.textPrimary)
                        }
                        Spacer(Modifier.height(8.dp))
                        HisabText(strings.providerNotConfiguredBody, style = MaterialTheme.typography.bodySmall, color = extra.textSecondary)
                        Spacer(Modifier.height(14.dp))
                        HisabPrimaryButton(
                            text = strings.configureProviderCta,
                            icon = Icons.Outlined.Key,
                            onClick = onConfigureVault,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_configure_key_cta"),
                        )
                    }
                }
            }

            if (aiState.messages.isEmpty() && !aiState.isGenerating) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(extra.primary.copy(alpha = 0.25f), extra.secondary.copy(alpha = 0.25f))
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = extra.primary, modifier = Modifier.size(28.dp))
                        }
                        HisabText(
                            text = strings.emptyHeroTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = extra.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        HisabText(
                            text = strings.emptyHeroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                strings.quickPrompt1,
                                strings.quickPrompt2,
                                strings.quickPrompt3,
                                strings.quickPrompt4,
                            ).forEach { prompt ->
                                Surface(
                                    onClick = { onSend(prompt) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = extra.surface,
                                    border = BorderStroke(1.dp, extra.border),
                                ) {
                                    HisabText(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extra.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(aiState.messages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    strings = strings,
                    onUndoTool = onUndoTool,
                )
            }

            if (aiState.isGenerating) {
                item(key = "streaming_bubble") {
                    HisabCard(glass = true, contentPadding = 14.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = extra.primary,
                            )
                            val statusLabel = aiState.activeToolStatus?.let { "${strings.runningToolPrefix} $it" }
                                ?: strings.thinkingStatus
                            HisabText(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = extra.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (aiState.streamingText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            HisabText(
                                text = aiState.streamingText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Bottom Composer (Text Mode vs Voice Chat Mode)
        Surface(
            color = extra.glassSurface,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column {
                HorizontalDivider(color = extra.glassBorder, thickness = 1.dp)
                if (aiState.mode == AiChatMode.VOICE) {
                    VoiceChatDock(
                        aiState = aiState,
                        strings = strings,
                        onToggleListen = onToggleVoice,
                        onStopSpeaking = onStopSpeaking,
                        onSetAutoSpeak = onSetAutoSpeak,
                        onSwitchToLive = onSwitchToLive,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onToggleVoice,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (aiState.voiceChatListening) extra.expenseSoft else extra.primarySoft),
                        ) {
                            Icon(
                                imageVector = if (aiState.voiceChatListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                contentDescription = strings.tapToSpeak,
                                tint = if (aiState.voiceChatListening) extra.expense else extra.primary,
                            )
                        }

                        OutlinedTextField(
                            value = draftText,
                            onValueChange = onDraftChange,
                            placeholder = {
                                HisabText(
                                    text = if (aiState.voiceChatListening) {
                                        aiState.voiceChatPartialTranscript.ifBlank { strings.listeningNow }
                                    } else strings.inputPlaceholder,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input"),
                        )

                        if (aiState.isGenerating) {
                            IconButton(
                                onClick = onStopGeneration,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(extra.expense),
                            ) {
                                Icon(Icons.Outlined.Stop, strings.stopAction, tint = Color.White)
                            }
                        } else {
                            IconButton(
                                onClick = { if (draftText.isNotBlank()) onSend(draftText) },
                                enabled = draftText.isNotBlank(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (draftText.isNotBlank()) extra.primary else extra.surface)
                                    .testTag("ai_chat_send_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = strings.sendAction,
                                    tint = if (draftText.isNotBlank()) MaterialTheme.colorScheme.onPrimary else extra.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceChatDock(
    aiState: AiAgentUiState,
    strings: AiAgentStrings,
    onToggleListen: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSwitchToLive: () -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    val pulseScale by animateFloatAsState(
        targetValue = if (aiState.voiceChatListening) 1.06f + aiState.voiceAmplitude * 0.2f else 1f,
        label = "voice_ptt_scale",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HisabSpacing.screenHorizontal, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (aiState.voiceChatPartialTranscript.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extra.primarySoft,
                modifier = Modifier.fillMaxWidth(),
            ) {
                HisabText(
                    text = aiState.voiceChatPartialTranscript,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.textPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = if (aiState.voiceChatAutoSpeak) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                    contentDescription = null,
                    tint = extra.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                HisabText(strings.autoSpeakLabel, style = MaterialTheme.typography.labelMedium, color = extra.textSecondary)
                Switch(checked = aiState.voiceChatAutoSpeak, onCheckedChange = onSetAutoSpeak)
            }
            if (aiState.voiceChatSpeaking) {
                TextButton(onClick = onStopSpeaking) {
                    HisabText(strings.stopSpeaking, color = extra.expense, fontWeight = FontWeight.SemiBold)
                }
            } else {
                TextButton(onClick = onSwitchToLive) {
                    Icon(Icons.Outlined.GraphicEq, null, tint = extra.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    HisabText(strings.modeRealtime, color = extra.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Box(contentAlignment = Alignment.Center) {
            Surface(
                onClick = onToggleListen,
                shape = CircleShape,
                color = if (aiState.voiceChatListening) extra.expense else extra.primary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size((72 * pulseScale).dp)
                    .testTag("ai_voice_ptt_btn"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (aiState.voiceChatListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                        contentDescription = strings.tapToSpeak,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
        HisabText(
            text = if (aiState.voiceChatListening) strings.listeningNow else strings.tapToSpeak,
            style = MaterialTheme.typography.labelMedium,
            color = extra.textSecondary,
        )
    }
}

@Composable
private fun AiRealtimeCallWorkspace(
    aiState: AiAgentUiState,
    strings: AiAgentStrings,
    hasMicPermission: Boolean,
    onConfigureVault: () -> Unit,
    onStartCall: () -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onSendMidCallText: (String) -> Unit,
    onUndoTool: (String) -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    val reduced = LocalReducedMotion.current
    val isLive = aiState.realtimeStatus != RealtimeCallStatus.IDLE && aiState.realtimeStatus != RealtimeCallStatus.ERROR
    var midCallText by remember { mutableStateOf("") }
    val captionListState = rememberLazyListState()

    LaunchedEffect(aiState.realtimeCaptions.size) {
        if (aiState.realtimeCaptions.isNotEmpty()) {
            runCatching { captionListState.animateScrollToItem(aiState.realtimeCaptions.lastIndex) }
        }
    }

    val statusText = when (aiState.realtimeStatus) {
        RealtimeCallStatus.CONNECTING -> strings.liveStatusConnecting
        RealtimeCallStatus.LISTENING -> strings.liveStatusListening
        RealtimeCallStatus.THINKING -> strings.liveStatusThinking
        RealtimeCallStatus.RUNNING_TOOL -> "${strings.runningToolPrefix} ${aiState.realtimeActiveToolName.orEmpty()}"
        RealtimeCallStatus.SPEAKING -> strings.liveStatusSpeaking
        RealtimeCallStatus.AWAITING_APPROVAL -> strings.liveStatusAwaitingApproval
        RealtimeCallStatus.IDLE, RealtimeCallStatus.ERROR -> strings.liveStatusIdle
    }

    val orbColor = when (aiState.realtimeStatus) {
        RealtimeCallStatus.LISTENING -> extra.income
        RealtimeCallStatus.SPEAKING -> extra.primary
        RealtimeCallStatus.THINKING, RealtimeCallStatus.RUNNING_TOOL, RealtimeCallStatus.CONNECTING -> extra.warning
        RealtimeCallStatus.AWAITING_APPROVAL, RealtimeCallStatus.ERROR -> extra.expense
        RealtimeCallStatus.IDLE -> extra.secondary
    }

    val breathe = if (reduced) {
        0.5f
    } else {
        val inf = rememberInfiniteTransition(label = "live_orb")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orb_breathe",
        )
        p
    }
    val smoothAmp by animateFloatAsState(targetValue = aiState.voiceAmplitude, label = "orb_amp")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = HisabSpacing.screenHorizontal, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Transport mode badge
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = extra.primarySoft,
            border = BorderStroke(1.dp, extra.primary.copy(alpha = 0.25f)),
        ) {
            HisabText(
                text = aiState.realtimeTransportLabel.ifBlank {
                    if (aiState.activeProvider.supportsNativeRealtimeAudio) strings.liveNativeBadge else strings.liveLoopBadge
                },
                style = MaterialTheme.typography.labelSmall,
                color = extra.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        if (!aiState.isActiveProviderReady) {
            HisabCard(elevated = true, contentPadding = 16.dp) {
                HisabText(strings.providerNotConfiguredTitle, style = MaterialTheme.typography.titleMedium, color = extra.textPrimary)
                Spacer(Modifier.height(6.dp))
                HisabText(strings.providerNotConfiguredBody, style = MaterialTheme.typography.bodySmall, color = extra.textSecondary)
                Spacer(Modifier.height(12.dp))
                HisabPrimaryButton(text = strings.configureProviderCta, onClick = onConfigureVault, modifier = Modifier.fillMaxWidth())
            }
        }

        // Animated Audio-Reactive Orb
        Box(
            modifier = Modifier
                .size(184.dp)
                .testTag("ai_realtime_orb"),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseR = size.minDimension * 0.30f
                val outerScale = if (isLive) 1.0f + 0.14f * breathe + 0.36f * smoothAmp else 0.95f + 0.05f * breathe
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbColor.copy(alpha = 0.34f), Color.Transparent),
                        center = center,
                        radius = baseR * 1.95f * outerScale,
                    ),
                    radius = baseR * 1.95f * outerScale,
                    center = center,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbColor.copy(alpha = 0.55f), orbColor.copy(alpha = 0.12f)),
                        center = center,
                        radius = baseR * 1.32f * outerScale,
                    ),
                    radius = baseR * 1.32f * outerScale,
                    center = center,
                )
                drawCircle(
                    color = orbColor,
                    radius = baseR * (0.85f + 0.12f * smoothAmp),
                    center = center,
                )
            }
            Icon(
                imageVector = if (aiState.realtimeMuted) Icons.Outlined.MicOff else Icons.Outlined.GraphicEq,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp),
            )
        }

        HisabText(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            color = extra.textPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        HisabText(
            text = if (aiState.activeProvider.supportsNativeRealtimeAudio) strings.liveSubtitleNative else strings.liveSubtitleOpenRouter,
            style = MaterialTheme.typography.bodySmall,
            color = extra.textSecondary,
            textAlign = TextAlign.Center,
        )

        // Live rolling captions + tool cards
        LazyColumn(
            state = captionListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(aiState.realtimeCaptions, key = { it.id }) { cap ->
                if (cap.toolBadge != null) {
                    ToolCallBadgePill(badge = cap.toolBadge, strings = strings, onUndo = onUndoTool)
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (cap.isUser) extra.primarySoft else extra.surface,
                        border = BorderStroke(1.dp, extra.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        HisabText(
                            text = (if (cap.isUser) "You: " else "Hisab AI: ") + cap.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Mid-call text injection bar (when live)
        if (isLive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = midCallText,
                    onValueChange = { midCallText = it },
                    placeholder = { HisabText(strings.liveTextFallbackHint, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        if (midCallText.isNotBlank()) {
                            onSendMidCallText(midCallText)
                            midCallText = ""
                        }
                    },
                    enabled = midCallText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(extra.primarySoft),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, strings.sendAction, tint = extra.primary)
                }
            }
        }

        // Call Control Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLive) {
                HisabSecondaryButton(
                    text = if (aiState.realtimeMuted) strings.unmuteMic else strings.muteMic,
                    icon = if (aiState.realtimeMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                    onClick = onToggleMute,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onEndCall,
                    shape = RoundedCornerShape(14.dp),
                    color = extra.expense,
                    modifier = Modifier
                        .weight(1.2f)
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("ai_realtime_call_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.CallEnd, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        HisabText(strings.endLiveCall, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                HisabPrimaryButton(
                    text = if (!hasMicPermission) strings.grantMicAction else strings.startLiveCall,
                    icon = Icons.Outlined.Call,
                    enabled = aiState.isActiveProviderReady,
                    onClick = onStartCall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_realtime_call_btn"),
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: AiChatMessage,
    strings: AiAgentStrings,
    onUndoTool: (String) -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    val isUser = message.role == "USER"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (!isUser && message.toolBadges.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(0.94f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                message.toolBadges.forEach { badge ->
                    ToolCallBadgePill(badge = badge, strings = strings, onUndo = onUndoTool)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp,
            ),
            color = if (isUser) extra.primary else extra.surface,
            border = if (isUser) null else BorderStroke(1.dp, extra.border),
            modifier = Modifier.fillMaxWidth(0.90f),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.modality != "TEXT") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Icon(
                            imageVector = if (message.modality == "REALTIME_AUDIO") Icons.Outlined.GraphicEq else Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else extra.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        HisabText(
                            text = if (message.modality == "REALTIME_AUDIO") strings.modeRealtime else strings.modeVoice,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else extra.textSecondary,
                        )
                    }
                }
                HisabText(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else extra.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun ToolCallBadgePill(
    badge: AiToolCallBadge,
    strings: AiAgentStrings,
    onUndo: (String) -> Unit,
) {
    val extra = LocalHisabExtraColors.current
    val accent = when (badge.tier) {
        ToolPermissionTier.READ -> extra.primary
        ToolPermissionTier.WRITE -> extra.income
        ToolPermissionTier.DESTRUCTIVE -> extra.expense
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Security, null, tint = accent, modifier = Modifier.size(13.dp))
                    HisabText(
                        text = badge.toolName,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                HisabText(
                    text = badge.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (badge.canUndo && badge.auditId.isNotBlank()) {
                Surface(
                    onClick = { onUndo(badge.auditId) },
                    shape = RoundedCornerShape(8.dp),
                    color = extra.surface,
                    border = BorderStroke(1.dp, extra.border),
                    modifier = Modifier.testTag("ai_undo_tool_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Outlined.Undo, null, tint = extra.primary, modifier = Modifier.size(13.dp))
                        HisabText(strings.undoToolAction, style = MaterialTheme.typography.labelSmall, color = extra.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolApprovalCard(
    pending: PendingToolApproval,
    strings: AiAgentStrings,
    onApprove: () -> Unit,
    onDeny: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalHisabExtraColors.current
    val isDestructive = pending.tier == ToolPermissionTier.DESTRUCTIVE
    val accent = if (isDestructive) extra.expense else extra.warning
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_tool_approval_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HisabText(
                    text = strings.approvalRequiredTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = extra.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.22f),
                ) {
                    HisabText(
                        text = if (isDestructive) strings.approvalDestructiveTag else strings.approvalWriteTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            HisabText(
                text = "${pending.toolName}: ${pending.humanSummary}",
                style = MaterialTheme.typography.bodyMedium,
                color = extra.textPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HisabSecondaryButton(
                    text = strings.denyAction,
                    onClick = onDeny,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_deny_tool_btn"),
                )
                HisabPrimaryButton(
                    text = strings.approveAction,
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_approve_tool_btn"),
                )
            }
        }
    }
}
