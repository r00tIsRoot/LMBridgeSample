package com.isroot.lmbridgesample.core.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTest {

    @Test
    fun `paragraph lines are joined until a blank line`() {
        assertEquals(
            listOf(MdBlock.Paragraph("a\nb"), MdBlock.Paragraph("c")),
            parseMarkdown("a\nb\n\nc"),
        )
    }

    @Test
    fun `headings and list items are separate blocks`() {
        assertEquals(
            listOf(
                MdBlock.Heading(2, "제목"),
                MdBlock.Bullet("•", "하나"),
                MdBlock.Bullet("2.", "둘"),
            ),
            parseMarkdown("## 제목\n- 하나\n2. 둘"),
        )
    }

    @Test
    fun `closed code fence keeps language and content`() {
        assertEquals(
            listOf(MdBlock.Code("kotlin", "val a = 1\n\nval b = 2", closed = true), MdBlock.Paragraph("끝")),
            parseMarkdown("```kotlin\nval a = 1\n\nval b = 2\n```\n끝"),
        )
    }

    @Test
    fun `unclosed fence while streaming becomes an open code block`() {
        assertEquals(
            listOf(MdBlock.Paragraph("보세요"), MdBlock.Code("", "print(1)", closed = false)),
            parseMarkdown("보세요\n```\nprint(1)"),
        )
    }

    @Test
    fun `asterisk followed by space is not emphasis`() {
        assertEquals(listOf(MdBlock.Paragraph("2 * 3 = 6")), parseMarkdown("2 * 3 = 6"))
    }
}
