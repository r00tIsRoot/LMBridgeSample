package com.isroot.lmbridgesample.core.ui.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.isroot.lmbridgesample.core.ui.theme.Radius
import com.isroot.lmbridgesample.core.ui.theme.Spacing

/** 모델 답변에 흔한 마크다운 블록. 표·인용·링크는 다루지 않는다(원문 그대로 보인다). */
internal sealed interface MdBlock {
    data class Paragraph(val text: String) : MdBlock
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Bullet(val marker: String, val text: String) : MdBlock
    /** [closed]가 false면 스트리밍 중이라 닫는 펜스가 아직 오지 않은 코드 블록. */
    data class Code(val language: String, val code: String, val closed: Boolean) : MdBlock
}

private val HEADING = Regex("^(#{1,6})\\s+(.*)$")
private val UNORDERED = Regex("^\\s*[-*+]\\s+(.*)$")
private val ORDERED = Regex("^\\s*(\\d+[.)])\\s+(.*)$")

/** 줄 단위로 블록을 나눈다. 스트리밍 중 잘린 입력에서도 예외 없이 동작해야 한다. */
internal fun parseMarkdown(src: String): List<MdBlock> {
    val blocks = mutableListOf<MdBlock>()
    val paragraph = mutableListOf<String>()
    fun flush() {
        if (paragraph.isNotEmpty()) blocks += MdBlock.Paragraph(paragraph.joinToString("\n"))
        paragraph.clear()
    }

    val lines = src.lines()
    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("```") -> {
                flush()
                val language = trimmed.removePrefix("```").trim()
                val code = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trimStart().startsWith("```")) code += lines[i++]
                blocks += MdBlock.Code(language, code.joinToString("\n"), closed = i < lines.size)
            }
            line.isBlank() -> flush()
            else -> {
                val heading = HEADING.matchEntire(trimmed)
                val unordered = UNORDERED.matchEntire(line)
                val ordered = ORDERED.matchEntire(line)
                when {
                    heading != null -> {
                        flush(); blocks += MdBlock.Heading(heading.groupValues[1].length, heading.groupValues[2])
                    }
                    unordered != null -> {
                        flush(); blocks += MdBlock.Bullet("•", unordered.groupValues[1])
                    }
                    ordered != null -> {
                        flush(); blocks += MdBlock.Bullet(ordered.groupValues[1], ordered.groupValues[2])
                    }
                    else -> paragraph += line
                }
            }
        }
        i++
    }
    flush()
    return blocks
}

/** `**굵게**`, `*기울임*`, `` `코드` ``만 처리한다. 짝이 없는 기호는 그대로 둔다. */
internal fun inlineMarkdown(src: String, codeBackground: Color): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < src.length) {
        val bold = src.startsWith("**", i)
        val end = when {
            bold -> src.indexOf("**", i + 2).takeIf { it > i + 2 }
            src[i] == '`' -> src.indexOf('`', i + 1).takeIf { it > i + 1 }
            // "* 항목"이나 곱셈처럼 뒤에 공백이 오는 *는 강조가 아니다.
            src[i] == '*' && i + 1 < src.length && src[i + 1] != ' ' -> src.indexOf('*', i + 1).takeIf { it > i + 1 }
            else -> null
        }
        if (end == null) {
            append(src[i]); i++
            continue
        }
        when {
            bold -> withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(src.substring(i + 2, end)) }
            src[i] == '`' -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)) {
                append(src.substring(i + 1, end))
            }
            else -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(src.substring(i + 1, end)) }
        }
        i = end + if (bold) 2 else 1
    }
}

/** 모델 답변용 경량 마크다운 렌더러. 스트리밍으로 자라는 텍스트를 매번 다시 파싱한다. */
@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = LocalContentColor.current,
) {
    val blocks = remember(text) { parseMarkdown(text) }
    val codeBackground = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Paragraph -> Text(inlineMarkdown(block.text, codeBackground), style = style, color = color)
                is MdBlock.Heading -> Text(
                    inlineMarkdown(block.text, codeBackground),
                    style = if (block.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                is MdBlock.Bullet -> Row {
                    Text(
                        block.marker,
                        style = style,
                        color = color,
                        modifier = Modifier.widthIn(min = 20.dp).padding(end = Spacing.xs),
                    )
                    Text(inlineMarkdown(block.text, codeBackground), style = style, color = color)
                }
                is MdBlock.Code -> CodeBlock(block.code)
            }
        }
    }
}

@Composable
private fun CodeBlock(code: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(Radius.md),
        modifier = Modifier.fillMaxWidth(),
    ) {
        // 긴 코드 줄은 줄바꿈 대신 가로 스크롤로 보여 들여쓰기를 지킨다.
        Text(
            code,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            softWrap = false,
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(Spacing.md),
        )
    }
}
