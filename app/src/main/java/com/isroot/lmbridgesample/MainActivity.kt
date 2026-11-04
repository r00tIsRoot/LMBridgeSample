package com.isroot.lmbridgesample

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.isroot.lmbridgesample.core.ui.component.AssistantMessage
import com.isroot.lmbridgesample.core.ui.component.AttachmentChip
import com.isroot.lmbridgesample.core.ui.component.Badge
import com.isroot.lmbridgesample.core.ui.component.ChatComposer
import com.isroot.lmbridgesample.core.ui.component.ChatEmptyState
import com.isroot.lmbridgesample.core.ui.component.ChatTopBar
import com.isroot.lmbridgesample.core.ui.component.ComposerAction
import com.isroot.lmbridgesample.core.ui.component.DrawerModelCard
import com.isroot.lmbridgesample.core.ui.component.DrawerNewChatButton
import com.isroot.lmbridgesample.core.ui.component.DrawerRoomItem
import com.isroot.lmbridgesample.core.ui.component.ErrorBanner
import com.isroot.lmbridgesample.core.ui.component.LoadingState
import com.isroot.lmbridgesample.core.ui.component.SectionHeader
import com.isroot.lmbridgesample.core.ui.component.UserMessageBubble
import com.isroot.lmbridgesample.core.ui.theme.LMBridgeSampleTheme
import com.isroot.lmbridgesample.core.ui.theme.Radius
import com.isroot.lmbridgesample.core.ui.theme.Spacing
import com.isroot.lmbridgesample.data.MessageStatus
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LMBridgeSampleTheme {
                val vm: ChatViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                // 지난 실행에서 마지막으로 쓴 모델을 자동으로 연다(ViewModel이 프로세스당 한 번만 수행).
                LaunchedEffect(Unit) { vm.restoreLastModel() }
                when (state.screen) {
                    Screen.ModelSelect -> ModelSelectScreen(state, onSelect = vm::selectModel)
                    Screen.Downloading -> DownloadScreen(state, onDownload = vm::downloadModel)
                    Screen.Chat -> ChatScreen(
                        state = state,
                        onSend = vm::send,
                        onStop = vm::stop,
                        onNewRoom = vm::createRoom,
                        onSelectRoom = vm::selectRoom,
                        onDeleteRoom = vm::deleteRoom,
                        onChangeModel = vm::changeModel,
                        onAttachImage = vm::attachImage,
                        onAttachAudio = vm::attachAudio,
                        onAttachDocument = vm::attachDocument,
                        onRemoveAttachment = vm::removeAttachment,
                        onDismissAttachError = vm::dismissAttachError,
                    )
                }
            }
        }
    }
}

// 빈 대화에서 한 번에 보낼 수 있는 예시 질문. 온디바이스 모델이 짧게 답할 수 있는 것으로 고른다.
private val SUGGESTIONS = listOf(
    "온디바이스 AI의 장점을 세 가지로 정리해줘",
    "오늘 저녁 메뉴를 추천해줘",
    "\"좋은 아침입니다\"를 영어와 일본어로 번역해줘",
)

// ── 모델 선택 ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelSelectScreen(state: UiState, onSelect: (String) -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("모델 선택") }) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.lg),
        ) {
            Text(
                "사용할 온디바이스 모델을 고르세요.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.loadError != null) {
                Spacer(Modifier.height(Spacing.md))
                ErrorBanner(state.loadError)
            }
            Spacer(Modifier.height(Spacing.lg))
            // 받아 둔 모델을 위에 따로 모아 바로 고를 수 있게 한다.
            val (installed, others) = state.models.partition { it.downloaded }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                contentPadding = PaddingValues(bottom = Spacing.lg),
            ) {
                if (installed.isNotEmpty()) {
                    item { SectionHeader("설치된 모델 (${installed.size})") }
                    items(installed, key = { it.key }) { m -> ModelCard(m, onSelect) }
                    item { SectionHeader("다운로드 가능한 모델") }
                }
                items(others, key = { it.key }) { m -> ModelCard(m, onSelect) }
            }
        }
    }
}

@Composable
private fun ModelCard(m: ModelUi, onSelect: (String) -> Unit) {
    Card(
        shape = RoundedCornerShape(Radius.lg),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(m.key) },
    ) {
        Column(Modifier.padding(Spacing.lg)) {
            Text(m.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(Spacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.sizeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp)) {
                    if (m.downloaded) Badge("다운로드됨", MaterialTheme.colorScheme.primary)
                    if (m.gated) Badge("게이트", MaterialTheme.colorScheme.tertiary)
                }
            }
            Spacer(Modifier.height(Spacing.md))
            Button(onClick = { onSelect(m.key) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (m.downloaded) "선택" else "다운로드 후 선택")
            }
        }
    }
}

// ── 다운로드 ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadScreen(state: UiState, onDownload: (String?) -> Unit) {
    var token by remember { mutableStateOf("") }
    Scaffold(
        topBar = { TopAppBar(title = { Text("모델 다운로드") }) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(state.downloadModelLabel, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Spacing.sm))
            Text(
                state.downloadError ?: state.downloadStatus,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = if (state.downloadError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(Spacing.xl))

            if (state.isDownloading) {
                if (state.downloadPercent > 0) {
                    LinearProgressIndicator(progress = { state.downloadPercent / 100f }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            } else {
                if (state.requiresToken) {
                    Text(
                        "게이트(제한) 모델입니다. 다운로드하려면:\n" +
                            "① ${state.modelPageUrl} 에서 로그인 후 라이선스 동의\n" +
                            "② huggingface.co/settings/tokens 에서 읽기 권한 토큰(hf_…) 발급\n" +
                            "③ 아래에 붙여넣기",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Spacing.md))
                }
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text(if (state.requiresToken) "HF Access Token (필수)" else "HF Access Token (선택)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.md))
                Button(
                    onClick = { onDownload(token) },
                    enabled = !(state.requiresToken && token.isBlank()),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (state.downloadError != null) "다시 시도" else "다운로드")
                }
            }
        }
    }
}

// ── 채팅(드로어 + 대화) ──────────────────────────────────────────────────────

@Composable
private fun ChatScreen(
    state: UiState,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onNewRoom: () -> Unit,
    onSelectRoom: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onChangeModel: () -> Unit,
    onAttachImage: (Uri) -> Unit,
    onAttachAudio: (Uri) -> Unit,
    onAttachDocument: (Uri) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onDismissAttachError: () -> Unit,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val busy = state.isGenerating || state.preparing

    // 드로어가 열린 상태의 뒤로 가기는 앱 종료가 아니라 드로어 닫기다(ModalNavigationDrawer가 직접 처리하지 않는다).
    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                DrawerContent(
                    state = state,
                    busy = busy,
                    onNewRoom = { onNewRoom(); scope.launch { drawerState.close() } },
                    onSelectRoom = { onSelectRoom(it); scope.launch { drawerState.close() } },
                    onDeleteRoom = onDeleteRoom,
                    onChangeModel = { onChangeModel(); scope.launch { drawerState.close() } },
                )
            }
        },
    ) {
        Scaffold(
            topBar = {
                ChatTopBar(
                    title = state.activeModelLabel.ifEmpty { "채팅" },
                    subtitle = state.activeBackend,
                    onMenu = { scope.launch { drawerState.open() } },
                    onNewChat = onNewRoom,
                    newChatEnabled = !busy,
                )
            },
        ) { padding ->
            // 키보드가 올라오면 입력창이 함께 올라가도록, Scaffold가 이미 준 여백(내비게이션 바)은 소비 처리해
            // imePadding이 키보드 높이에서 그만큼을 빼게 한다.
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
            ) {
                if (state.preparing) {
                    LoadingState("모델 준비 중…")
                } else {
                    ChatArea(
                        state = state,
                        onSend = onSend,
                        onStop = onStop,
                        onAttachImage = onAttachImage,
                        onAttachAudio = onAttachAudio,
                        onAttachDocument = onAttachDocument,
                        onRemoveAttachment = onRemoveAttachment,
                        onDismissAttachError = onDismissAttachError,
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerContent(
    state: UiState,
    busy: Boolean,
    onNewRoom: () -> Unit,
    onSelectRoom: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onChangeModel: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(Spacing.md),
    ) {
        Text(
            "LMBridge",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.md),
        )
        DrawerNewChatButton(onClick = onNewRoom, enabled = !busy)
        Spacer(Modifier.height(Spacing.lg))
        SectionHeader("최근 대화", Modifier.padding(horizontal = Spacing.sm))
        Spacer(Modifier.height(Spacing.xs))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(state.rooms, key = { it.id }) { room ->
                DrawerRoomItem(
                    title = room.title,
                    selected = room.id == state.activeRoomId,
                    enabled = !busy,
                    onClick = { onSelectRoom(room.id) },
                    onDelete = { onDeleteRoom(room.id) },
                )
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        DrawerModelCard(
            modelLabel = state.activeModelLabel,
            backend = state.activeBackend,
            onChange = onChangeModel,
            enabled = !busy,
        )
    }
}

@Composable
private fun ChatArea(
    state: UiState,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onAttachImage: (Uri) -> Unit,
    onAttachAudio: (Uri) -> Unit,
    onAttachDocument: (Uri) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onDismissAttachError: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    // 파일 선택기: 이미지는 사진 선택기(PickVisualMedia), 오디오/문서는 GetContent(MIME 지정).
    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(onAttachImage) }
    val pickAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri -> uri?.let(onAttachAudio) }
    val pickDocument = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri -> uri?.let(onAttachDocument) }

    // 맨 아래 따라가기. 대화 진입·생성 중에는 맨 아래를 유지하되, 사용자가 직접 스크롤하면 그쪽을 우선한다.
    var followBottom by remember { mutableStateOf(true) }

    // 사용자가 끌기 시작하면 따라가기를 멈춘다. 이때 진행 중인 자동 스크롤은 사용자 입력 우선순위에 밀려 취소된다.
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) followBottom = false
        }
    }
    // 사용자가 스스로 맨 아래까지 내려오면 따라가기를 재개한다.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to listState.canScrollForward }
            .collect { (scrolling, canScrollForward) -> if (!scrolling && !canScrollForward) followBottom = true }
    }
    // 방 진입, 생성 시작·완료 시에는 사용자가 위로 올려 두었더라도 맨 아래로 돌아간다.
    LaunchedEffect(state.activeRoomId, state.isGenerating) { followBottom = true }

    // 마지막 메시지(본문·생각·통계)가 자랄 때마다 맨 아래로. animateScrollToItem(index)는 항목의 "윗변"을
    // 화면 위에 맞춰 긴 답변의 첫 몇 줄만 보였다. 오프셋을 최대로 주면 목록 끝(마지막 항목의 아랫변)에서 멈춘다.
    val last = state.messages.lastOrNull()
    LaunchedEffect(state.messages.size, last, followBottom) {
        if (followBottom && state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex, Int.MAX_VALUE)
        }
    }

    fun submit() {
        onSend(input)
        input = ""
    }

    Column(Modifier.fillMaxSize()) {
        if (state.messages.isEmpty()) {
            ChatEmptyState(
                title = "무엇을 도와드릴까요?",
                subtitle = "${state.activeModelLabel} · 이 기기 안에서 실행됩니다",
                suggestions = SUGGESTIONS,
                onSuggestion = onSend,
                enabled = !state.isGenerating,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xl),
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    if (msg.role == Role.USER) {
                        UserMessageBubble(msg.text)
                    } else {
                        val streaming = msg.status == MessageStatus.STREAMING
                        AssistantMessage(
                            name = state.activeModelLabel,
                            text = msg.text,
                            thought = msg.thought,
                            streaming = streaming,
                            interrupted = msg.status == MessageStatus.INTERRUPTED,
                            footnote = msg.stats,
                            onCopy = msg.text.takeIf { it.isNotEmpty() }?.let { text ->
                                { clipboard.setText(AnnotatedString(text)) }
                            },
                        )
                    }
                }
            }
        }

        Column(
            Modifier.padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            state.attachError?.let { ErrorBanner(it, onDismiss = onDismissAttachError) }

            // 첨부 메뉴는 모델 능력에 따라 노출. 문서는 모든 모델에서 동작.
            val actions = buildList {
                if (state.visionActive) {
                    add(
                        ComposerAction("이미지", "🖼️") {
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    )
                }
                if (state.audioActive) add(ComposerAction("오디오", "🎵") { pickAudio.launch("audio/*") })
                add(ComposerAction("문서", "📄") { pickDocument.launch("text/*") })
            }

            ChatComposer(
                value = input,
                onValueChange = { input = it },
                generating = state.isGenerating,
                // 텍스트가 없어도 첨부가 있으면 전송 가능.
                canSend = input.isNotBlank() || state.attachments.isNotEmpty(),
                onSend = ::submit,
                onStop = onStop,
                actions = actions,
                actionsEnabled = !state.isGenerating,
                attachments = if (state.attachments.isEmpty()) {
                    null
                } else {
                    { AttachmentRow(state.attachments, enabled = !state.isGenerating, onRemove = onRemoveAttachment) }
                },
            )
            Text(
                "기기 안에서 실행 · AI 응답은 정확하지 않을 수 있습니다",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 전송 대기 중인 첨부 목록. 이미지는 축소 미리보기를, 나머지는 종류 아이콘을 보여 준다. */
@Composable
private fun AttachmentRow(attachments: List<AttachmentUi>, enabled: Boolean, onRemove: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        items(attachments, key = { it.id }) { att ->
            AttachmentChip(label = att.label, enabled = enabled, onRemove = { onRemove(att.id) }) {
                val preview = att.preview
                if (att.kind == AttachmentKind.IMAGE && preview != null) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(Radius.sm)),
                    )
                } else {
                    Text(
                        when (att.kind) {
                            AttachmentKind.IMAGE -> "🖼️"
                            AttachmentKind.AUDIO -> "🎵"
                            AttachmentKind.DOCUMENT -> "📄"
                        },
                    )
                }
            }
        }
    }
}
