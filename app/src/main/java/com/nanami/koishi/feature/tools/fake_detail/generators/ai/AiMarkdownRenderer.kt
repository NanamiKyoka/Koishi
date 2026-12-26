package com.nanami.koishi.feature.tools.fake_detail.generators.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailIcon
import com.nanami.koishi.feature.tools.fake_detail.canvas.FakeDetailUiIcon

data class AiMarkdownStyle(
    val textColor: Color,
    val mutedColor: Color,
    val linkColor: Color,
    val inlineCodeBg: Color,
    val codeBlockBg: Color,
    val codeBlockInk: Color,
    val codeBlockBorder: Color,
    val dividerColor: Color,
    val bodyFont: FontFamily,
    val bodySizeSp: Float = 15f,
    val lineHeightSp: Float = 22f,
    val codeCorner: Dp = 14.dp,
)

@Composable
fun AiMarkdownContent(
    markdown: String,
    style: AiMarkdownStyle,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { AiMarkdownParser.parseBlocks(markdown) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val sizeSp = when (block.level) {
                        1 -> style.bodySizeSp + 4.5f
                        2 -> style.bodySizeSp + 2.5f
                        else -> style.bodySizeSp + 1f
                    }
                    BasicText(
                        text = buildInlineAnnotated(block.text, style),
                        style = TextStyle(
                            color = style.textColor,
                            fontSize = sizeSp.sp,
                            lineHeight = (sizeSp + 6f).sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = style.bodyFont,
                        ),
                    )
                }

                is MdBlock.Paragraph -> {
                    BasicText(
                        text = buildInlineAnnotated(block.text, style),
                        style = TextStyle(
                            color = style.textColor,
                            fontSize = style.bodySizeSp.sp,
                            lineHeight = style.lineHeightSp.sp,
                            fontFamily = style.bodyFont,
                        ),
                    )
                }

                is MdBlock.BulletList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        block.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                BasicText(
                                    text = "•",
                                    style = TextStyle(
                                        color = style.textColor,
                                        fontSize = style.bodySizeSp.sp,
                                        lineHeight = style.lineHeightSp.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                BasicText(
                                    text = buildInlineAnnotated(item, style),
                                    style = TextStyle(
                                        color = style.textColor,
                                        fontSize = style.bodySizeSp.sp,
                                        lineHeight = style.lineHeightSp.sp,
                                        fontFamily = style.bodyFont,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                is MdBlock.NumberedList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        block.items.forEach { (num, item) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                BasicText(
                                    text = "$num.",
                                    style = TextStyle(
                                        color = style.textColor,
                                        fontSize = style.bodySizeSp.sp,
                                        lineHeight = style.lineHeightSp.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = style.bodyFont,
                                    ),
                                )
                                BasicText(
                                    text = buildInlineAnnotated(item, style),
                                    style = TextStyle(
                                        color = style.textColor,
                                        fontSize = style.bodySizeSp.sp,
                                        lineHeight = style.lineHeightSp.sp,
                                        fontFamily = style.bodyFont,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                is MdBlock.BlockQuote -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(style.dividerColor),
                        )
                        BasicText(
                            text = buildInlineAnnotated(block.text, style),
                            style = TextStyle(
                                color = style.mutedColor,
                                fontSize = style.bodySizeSp.sp,
                                lineHeight = style.lineHeightSp.sp,
                                fontFamily = style.bodyFont,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MdBlock.Table -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            block.headers.forEach { header ->
                                BasicText(
                                    text = buildInlineAnnotated(header, style),
                                    style = TextStyle(
                                        color = style.textColor,
                                        fontSize = (style.bodySizeSp - 1.5f).sp,
                                        lineHeight = (style.lineHeightSp - 2f).sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = style.bodyFont,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(style.dividerColor))
                        block.rows.forEachIndexed { idx, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                block.headers.indices.forEach { colIdx ->
                                    BasicText(
                                        text = buildInlineAnnotated(row.getOrElse(colIdx) { "" }, style),
                                        style = TextStyle(
                                            color = style.textColor,
                                            fontSize = (style.bodySizeSp - 1.5f).sp,
                                            lineHeight = (style.lineHeightSp - 2f).sp,
                                            fontFamily = style.bodyFont,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            if (idx < block.rows.lastIndex) {
                                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(style.dividerColor.copy(alpha = 0.6f)))
                            }
                        }
                    }
                }

                is MdBlock.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(style.codeCorner))
                            .background(style.codeBlockBg)
                            .border(0.8.dp, style.codeBlockBorder, RoundedCornerShape(style.codeCorner)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = block.language.ifBlank { "code" },
                                style = TextStyle(color = style.mutedColor, fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                FakeDetailIcon(FakeDetailUiIcon.COPY, style.mutedColor, 12.dp)
                                BasicText(
                                    text = "Copy",
                                    style = TextStyle(color = style.mutedColor, fontSize = 11.sp),
                                )
                            }
                        }
                        BasicText(
                            text = block.code,
                            style = TextStyle(
                                color = style.codeBlockInk,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                fontFamily = FontFamily.Monospace,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                        )
                    }
                }

                MdBlock.HorizontalRule -> {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(style.dividerColor))
                }
            }
        }
    }
}

private fun buildInlineAnnotated(raw: String, style: AiMarkdownStyle): AnnotatedString {
    val tokens = AiMarkdownParser.parseInline(raw)
    return buildAnnotatedString {
        tokens.forEach { token ->
            when (token) {
                is MdInline.Plain -> append(token.text)
                is MdInline.Bold -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                    append(token.text)
                    pop()
                }
                is MdInline.Italic -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(token.text)
                    pop()
                }
                is MdInline.Code -> {
                    pushStyle(
                        SpanStyle(
                            background = style.inlineCodeBg,
                            fontFamily = FontFamily.Monospace,
                            fontSize = (style.bodySizeSp - 1.2f).sp,
                        ),
                    )
                    append(" ${token.text} ")
                    pop()
                }
                is MdInline.Link -> {
                    pushStyle(SpanStyle(color = style.linkColor, textDecoration = TextDecoration.Underline))
                    append(token.label)
                    pop()
                }
            }
        }
    }
}
