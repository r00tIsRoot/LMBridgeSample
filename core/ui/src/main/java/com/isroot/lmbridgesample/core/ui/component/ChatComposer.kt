package com.isroot.lmbridgesample.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.isroot.lmbridgesample.core.ui.theme.Radius
import com.isroot.lmbridgesample.core.ui.theme.Spacing

/** 입력창의 "+" 메뉴 항목(첨부 등). */
data class ComposerAction(val label: String, val emoji: String, val onClick: () -> Unit)

/**
 * 대화 입력창. 첨부 메뉴(+) · 여러 줄 입력 · 전송/중지 버튼을 알약형 면 하나에 담는다.
 *
 * 생성 중에도 다음 메시지를 미리 쓸 수 있게 입력은 막지 않고, 전송 버튼만 중지 버튼으로 바뀐다.
 *
 * @param canSend 생성 중이 아닐 때 전송 버튼 활성 여부(텍스트나 첨부가 있을 때).
 * @param attachments 입력란 위에 놓을 첨부 미리보기. 없으면 null.
 */
@Composable
fun ChatComposer(
    value: String,
    onValueChange: (String) -> Unit,
    generating: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    actions: List<ComposerAction> = emptyList(),
    actionsEnabled: Boolean = true,
    placeholder: String = "메시지 보내기",
    attachments: (@Composable () -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(Radius.pill),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(Spacing.xs)) {
            if (attachments != null) {
                Box(Modifier.padding(start = Spacing.sm, top = Spacing.sm, end = Spacing.sm)) { attachments() }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                if (actions.isNotEmpty()) {
                    Box(Modifier.padding(bottom = Spacing.xs)) {
                        var menuOpen by remember { mutableStateOf(false) }
                        IconButton(onClick = { menuOpen = true }, enabled = actionsEnabled) {
                            Icon(Icons.Filled.Add, contentDescription = "첨부")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            actions.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(action.label) },
                                    leadingIcon = { Text(action.emoji) },
                                    onClick = {
                                        menuOpen = false
                                        action.onClick()
                                    },
                                )
                            }
                        }
                    }
                }
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text(placeholder) },
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.padding(end = Spacing.xs, bottom = Spacing.sm)) {
                    if (generating) {
                        FilledIconButton(onClick = onStop) {
                            // 정지 아이콘은 확장 아이콘 세트에만 있어 사각형을 직접 그린다.
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .background(LocalContentColor.current, RoundedCornerShape(2.dp)),
                            )
                        }
                    } else {
                        FilledIconButton(onClick = onSend, enabled = canSend) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "전송", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
