package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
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
import org.commonmark.node.*
import org.commonmark.parser.Parser

private data class LessonTextBlock(val kind: String, val text: AnnotatedString)
private val lessonMarkdownParser = Parser.builder().build()

/** Native, offline text rendering. HTML is never executed and links are never opened. */
@Composable
fun LearningRichText(
    content: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val accent = MaterialTheme.colorScheme.primary
    val blocks = remember(content, accent) {
        if (content.length > 12000) listOf(LessonTextBlock("body", AnnotatedString(content)))
        else runCatching { parseLessonBlocks(content, accent) }
            .getOrElse { listOf(LessonTextBlock("body", AnnotatedString(content))) }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (block in blocks) {
            Text(block.text, color = color, style = when (block.kind) {
                "heading" -> MaterialTheme.typography.titleMedium
                else -> style
            })
        }
    }
}

private fun parseLessonBlocks(content: String, accent: Color): List<LessonTextBlock> {
    val root = lessonMarkdownParser.parse(content)
    val blocks = mutableListOf<LessonTextBlock>()
    fun inline(builder: AnnotatedString.Builder, node: Node, depth: Int) {
        if (depth > 40) return
        fun children() {
            var child = node.firstChild
            while (child != null) { inline(builder, child, depth+1); child = child.next }
        }
        when (node) {
            is org.commonmark.node.Text -> builder.append(node.literal)
            is StrongEmphasis -> builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { children() }
            is Emphasis -> builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { children() }
            is Code -> builder.withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = accent)) { append(node.literal) }
            is SoftLineBreak, is HardLineBreak -> builder.append("\n")
            is HtmlInline -> builder.append(node.literal)
            // Link labels and image alt text remain inert; no URI or network lookup.
            else -> children()
        }
    }
    fun add(node: Node, kind: String, prefix: String = "") {
        val text = buildAnnotatedString {
            append(prefix)
            inline(this, node, 0)
        }
        if (text.text.isNotBlank()) blocks.add(LessonTextBlock(kind, text))
    }
    fun block(node: Node, depth: Int, prefix: String = "") {
        if (depth > 20) return
        when(node) {
            is Heading -> add(node, "heading", prefix)
            is Paragraph -> add(node, "body", prefix)
            is FencedCodeBlock -> blocks.add(LessonTextBlock("body", buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(prefix + node.literal) }
            }))
            is IndentedCodeBlock -> blocks.add(LessonTextBlock("body", AnnotatedString(prefix + node.literal)))
            is HtmlBlock -> blocks.add(LessonTextBlock("body", AnnotatedString(prefix + node.literal)))
            is ThematicBreak -> Unit
            is BulletList, is OrderedList -> {
                var child = node.firstChild
                var index = if (node is OrderedList) node.markerStartNumber ?: 1 else 1
                while (child != null) {
                    block(child, depth+1, prefix + if (node is OrderedList) "${index++}. " else "• ")
                    child = child.next
                }
            }
            else -> {
                var child = node.firstChild
                var first = true
                while (child != null) {
                    block(child, depth+1, if (first) prefix else "")
                    first = false
                    child = child.next
                }
            }
        }
    }
    block(root, 0)
    return blocks.ifEmpty { listOf(LessonTextBlock("body", AnnotatedString(content))) }
}
