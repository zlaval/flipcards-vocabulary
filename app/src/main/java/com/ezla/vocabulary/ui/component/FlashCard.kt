package com.ezla.vocabulary.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.ezla.vocabulary.data.domain.CardDTO

enum class CardOrientation {
    FRONT,
    BACK
}

private val CARD_HEADER_HEIGHT = 50.dp

@Composable
fun FlashCard(
    modifier: Modifier = Modifier,
    data: CardDTO,
    orientation: CardOrientation = CardOrientation.FRONT,
    indicatorLabel: String? = null,
    indicatorAlpha: Float = 0f,
    showIndicator: Boolean = true
) {

    val topicWord = data.backWord
    val color = when {
        data.isReview() -> Color.DarkGray
        else -> parseTopicColor(topicWord.topic.colorLight)
    }
    val icon = when {
        data.isReview() -> Icons.Filled.Memory
        else -> topicWord.topic.getIcon()
    }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 4.dp,
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CARD_HEADER_HEIGHT)
                        .background(color)
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color.LightGray, RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = topicWord.level.name,
                                color = Color.Black,
                                fontSize = 14.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Color.LightGray, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = topicWord.frequency.toString(),
                                    color = Color.Black,
                                    fontSize = 14.sp
                                )
                            }
                        }

                    }
                    if (showIndicator && !indicatorLabel.isNullOrBlank() && indicatorAlpha > 0f && !data.isReview()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .alpha(indicatorAlpha)
                                .border(
                                    BorderStroke(
                                        2.dp,
                                        Color.White.copy(alpha = indicatorAlpha)
                                    ),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = indicatorLabel,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 12.dp)
                            .size(32.dp)
                    )
                }

                //OK till this
                Spacer(modifier = Modifier.height(16.dp))

                //body
                if (orientation == CardOrientation.FRONT) {
                    //FRONT
                    Text(
                        text = data.frontWord.lexeme,
                        modifier = Modifier.fillMaxWidth(),
                        color = color,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 40.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Diamond,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val example = data.backWord.example
                    if (!example.isNullOrBlank()) {
                        val exampleFontSize = if (example.length > 35) 18.sp else 22.sp
                        Text(
                            text = maskBold(example),
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.Black,
                            fontSize = exampleFontSize,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    val description = data.backWord.definition
                    if (!description.isNullOrBlank()) {
                        Text(
                            text = "[$description]",
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.Black,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    //BACK
                    Text(
                        text = data.backWord.lexeme,
                        modifier = Modifier.fillMaxWidth(),
                        color = color,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 40.sp
                    )

                    val ipaText = data.backWord.ipa
                    if (ipaText?.isNotBlank() == true) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ipaText,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            color = color.copy(alpha = 0.8f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    val courseExample = data.backWord.example
                    if (!courseExample.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val exampleFontSize = if (courseExample.length > 35) 18.sp else 22.sp
                        Text(
                            text = renderBoldExample(courseExample),
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.Black,
                            fontSize = exampleFontSize,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    val translatedExample = data.frontWord.example?.let { stripBoldTags(it).trim() }
                    if (!translatedExample.isNullOrBlank()) {
                        Text(
                            text = "($translatedExample)",
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.Black,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

            }
        }

    }
}

private fun maskBold(raw: String): String {
    val result = StringBuilder()
    var index = 0
    val lower = raw.lowercase()
    while (true) {
        val start = lower.indexOf("<b>", index)
        if (start == -1) {
            result.append(raw.substring(index))
            break
        }
        result.append(raw.substring(index, start))
        val end = lower.indexOf("</b>", start)
        if (end == -1) {
            result.append(raw.substring(start))
            break
        }
       // val contentStart = start + 3
        //val content = raw.substring(contentStart, end)
        val underlineLength = 2// content.length.coerceAtLeast(3)
        result.append("_".repeat(underlineLength))
        index = end + 4
    }
    return result.toString()
}

private fun renderBoldExample(raw: String): androidx.compose.ui.text.AnnotatedString {
    return buildAnnotatedString {
        var index = 0
        val lower = raw.lowercase()
        while (index < raw.length) {
            val start = lower.indexOf("<b>", index)
            if (start == -1) {
                append(raw.substring(index))
                break
            }
            append(raw.substring(index, start))

            val end = lower.indexOf("</b>", start)
            if (end == -1) {
                append(raw.substring(start))
                break
            }

            val contentStart = start + 3
            val content = raw.substring(contentStart, end)
            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                append(content)
            }
            index = end + 4
        }
    }
}

private fun stripBoldTags(raw: String): String {
    return raw
        .replace("<b>", "", ignoreCase = true)
        .replace("</b>", "", ignoreCase = true)
}

private fun parseTopicColor(value: String): Color {
    return runCatching { Color(value.toColorInt()) }
        .getOrElse { Color(0xFFEDEDED) }
}


@Composable
fun FlipCard(
    modifier: Modifier = Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit,
    flipDuration: Int = 400
) {
    var flipped by remember { mutableStateOf(false) }

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = flipDuration),
        label = "flip"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 8 * density
            }
            .clickable { flipped = !flipped }
    ) {
        if (rotation <= 90f) {
            Box(modifier = Modifier.fillMaxSize()) {
                front()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }) {
                back()
            }
        }
    }
}
