package com.isroot.lmbridgesample.core.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.isroot.lmbridgesample.core.ui.theme.ChatDimens
import com.isroot.lmbridgesample.core.ui.theme.Radius
import com.isroot.lmbridgesample.core.ui.theme.Spacing

// 대화 UI 정책(AI 채팅 앱의 공통 패턴):
// - 사용자 메시지만 말풍선으로 오른쪽에 둔다.
// - 모델 답변은 말풍선 없이 화면 폭 전체를 쓰는 문서처럼 보여 긴 답변·코드를 읽기 쉽게 한다.
// - 생각(thinking)은 접어 두고, 답이 나오기 전까지만 펼친다.

/** 사용자 메시지 말풍선. 오른쪽 아래 모서리만 덜 둥글게 해 발화 방향을 나타낸다. */
@Composable
fun UserMessageBubble(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = ChatDimens.userBubbleStartInset),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(
                topStart = Radius.lg,
                topEnd = Radius.lg,
                bottomEnd = Radius.sm,
                bottomStart = Radius.lg,
            ),
        ) {
            SelectionContainer {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md - 2.dp),
                )
            }
        }
    }
}

/**
 * 모델 답변 1개.
 *
 * @param streaming 생성 중이면 true. 본문이 비어 있으면 입력 중 표시를, 생각만 왔으면 생각 블록을 펼친다.
 * @param footnote 완료 후 보여 줄 보조 정보(처리 속도 등).
 * @param onCopy null이면 복사 버튼을 숨긴다.
 */
@Composable
fun AssistantMessage(
    name: String,
    text: String,
    modifier: Modifier = Modifier,
    thought: String = "",
    streaming: Boolean = false,
    interrupted: Boolean = false,
    footnote: String? = null,
    onCopy: (() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssistantAvatar(ChatDimens.avatarSmall)
            Spacer(Modifier.width(Spacing.sm))
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.sm))

        if (thought.isNotBlank()) {
            ThinkingBlock(thought = thought, thinking = streaming && text.isEmpty())
            Spacer(Modifier.height(Spacing.sm))
        }

        when {
            text.isNotEmpty() -> SelectionContainer { MarkdownText(text) }
            streaming && thought.isBlank() -> TypingIndicator(Modifier.padding(vertical = Spacing.sm))
            !streaming -> Text(
                "(응답 없음)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!streaming && (interrupted || footnote != null || onCopy != null)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                val meta = listOfNotNull(if (interrupted) "중단됨" else null, footnote).joinToString(" · ")
                Text(
                    meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f),
                )
                if (onCopy != null) TextButton(onClick = onCopy) { Text("복사") }
            }
        }
    }
}

/** 모델의 생각 과정. 생각 중에는 펼쳐 진행을 보여 주고, 답이 시작되면 접힌 채로 남는다. */
@Composable
fun ThinkingBlock(thought: String, thinking: Boolean, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val open = expanded || thinking
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(Radius.md),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !thinking) { expanded = !expanded }
                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (thinking) "생각 중…" else "생각 과정",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (open) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(open) {
                Text(
                    thought.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.md, end = Spacing.md, bottom = Spacing.md),
                )
            }
        }
    }
}

/** 첫 토큰 전까지 보여 주는 점 세 개 애니메이션. */
@Composable
fun TypingIndicator(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 150),
                ),
                label = "dot$index",
            )
            Box(
                Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .background(color, CircleShape),
            )
        }
    }
}

/** 모델을 나타내는 원형 아바타. */
@Composable
fun AssistantAvatar(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "✦",
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.5f).sp,
        )
    }
}
