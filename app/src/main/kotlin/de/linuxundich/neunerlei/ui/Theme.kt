// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalTextApi::class)

package de.linuxundich.neunerlei.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.linuxundich.neunerlei.R

/** Roboto Flex mit fester Stärke und Breite. */
fun flex(weight: Int, width: Float = 100f) =
    FontFamily(Font(R.font.roboto_flex, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width))))

object Fonts {
    val body = flex(450); val medium = flex(560); val strong = flex(650); val heavy = flex(730)
    val display = flex(800, 112f); val clock = flex(620, 88f); val big = flex(780, 86f)
}

private fun TextStyle.f(family: FontFamily) = copy(fontFamily = family, fontWeight = null)

private val type = Typography().run {
    copy(
        displayMedium = displayMedium.f(Fonts.display), headlineSmall = headlineSmall.f(Fonts.strong), titleLarge = titleLarge.f(Fonts.strong),
        titleMedium = titleMedium.f(Fonts.strong), titleSmall = titleSmall.f(Fonts.strong), bodyLarge = bodyLarge.f(Fonts.body), bodyMedium = bodyMedium.f(Fonts.body),
        bodySmall = bodySmall.f(Fonts.body), labelLarge = labelLarge.f(Fonts.strong), labelMedium = labelMedium.f(Fonts.medium), labelSmall = labelSmall.f(Fonts.medium),
    )
}

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = LocalContext.current
    MaterialExpressiveTheme(if (dark) dynamicDarkColorScheme(c) else dynamicLightColorScheme(c), MotionScheme.expressive(), typography = type, content = content)
}

object Icons {
    val Undo by lazy { icon("M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16-1.88 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 11.03 17.15 8 12.5 8z") }
    val Redo by lazy { icon("M18.4 10.6C16.55 8.99 14.15 8 11.5 8c-4.65 0-8.58 3.03-9.96 7.22L3.9 16c1.05-3.19 4.05-5.5 7.6-5.5 1.95 0 3.73.72 5.12 1.88L13 16h9V7l-3.6 3.6z") }
    val Hint by lazy { icon("M9 21c0 .55.45 1 1 1h4c.55 0 1-.45 1-1v-1H9v1zm3-19C8.14 2 5 5.14 5 9c0 2.38 1.19 4.47 3 5.74V17c0 .55.45 1 1 1h6c.55 0 1-.45 1-1v-2.26c1.81-1.27 3-3.36 3-5.74 0-3.86-3.14-7-7-7z") }
    val Note by lazy { icon("M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z") }
    val Back by lazy { icon("M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z") }
    val More by lazy { icon("M12 8a2 2 0 1 0 0-4 2 2 0 0 0 0 4zm0 2a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm0 6a2 2 0 1 0 0 4 2 2 0 0 0 0-4z") }
    val Grid by lazy { icon("M5 3h5a1 1 0 0 1 1 1v7H3V5a2 2 0 0 1 2-2zm8 0h6a2 2 0 0 1 2 2v6h-8zM3 13h8v8H5a2 2 0 0 1-2-2zm10 0h8v6a2 2 0 0 1-2 2h-6z") }
    val Bars by lazy { icon("M5 10h3a1 1 0 0 1 1 1v9H4v-9a1 1 0 0 1 1-1zm6-6h2a1 1 0 0 1 1 1v15h-4V5a1 1 0 0 1 1-1zm5 9h3a1 1 0 0 1 1 1v6h-5v-6a1 1 0 0 1 1-1z") }
    val Tune by lazy { icon("M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z") }
    val Magic by lazy { icon("M7.5 5.6 10 7 8.6 4.5 10 2 7.5 3.4 5 2l1.4 2.5L5 7zM19.5 15.4 17 14l1.4 2.5L17 19l2.5-1.4L22 19l-1.4-2.5L22 14zM22 2l-2.5 1.4L17 2l1.4 2.5L17 7l2.5-1.4L22 7l-1.4-2.5zm-7.63 5.29a1 1 0 0 0-1.41 0L1.29 18.96a1 1 0 0 0 0 1.41l2.34 2.34a1 1 0 0 0 1.41 0L16.7 11.05a1 1 0 0 0 0-1.41z") }
    val Open by lazy { icon("M19 19H5V5h7V3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14c1.1 0 2-.9 2-2v-7h-2v7zM14 3v2h3.59l-9.83 9.83 1.41 1.41L19 6.41V10h2V3h-7z") }
    val Trophy by lazy { icon("M19 5h-2V3H7v2H5a2 2 0 0 0-2 2v1c0 2.55 1.92 4.63 4.39 4.94A5.01 5.01 0 0 0 11 15.9V19H7v2h10v-2h-4v-3.1a5.01 5.01 0 0 0 3.61-2.96C19.08 12.63 21 10.55 21 8V7a2 2 0 0 0-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8zm14 0c0 1.3-.84 2.4-2 2.82V7h2v1z") }
    val Check by lazy { icon("M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z") }
    val Play by lazy { icon("M8 5v14l11-7z") }
    val Add by lazy { icon("M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z") }
    val Reset by lazy { icon("M12 5V1L7 6l5 5V7c3.31 0 6 2.69 6 6s-2.69 6-6 6-6-2.69-6-6H4c0 4.42 3.58 8 8 8s8-3.58 8-8-3.58-8-8-8z") }
    val Share by lazy { icon("M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 2.92 2.92 2.92s2.92-1.31 2.92-2.92-1.31-2.92-2.92-2.92z") }
    val Touch by lazy { icon("M9 11.24V7.5a2.5 2.5 0 0 1 5 0v3.74A4.5 4.5 0 1 0 7 7.5c0 1.56.79 2.93 2 3.74zm9.84 4.63-4.54-2.26a1.2 1.2 0 0 0-.54-.11H13v-6a1.5 1.5 0 0 0-3 0v10.74l-3.43-.72a1.1 1.1 0 0 0-1.03.29l-.79.8 4.94 4.94c.27.27.65.44 1.06.44h6.79c.75 0 1.33-.55 1.44-1.28l.75-5.27a1.4 1.4 0 0 0-.89-1.57z") }
    val Bin by lazy { icon("M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z") }
    val Import by lazy { icon("M5 20h14v-2H5v2zM19 9h-4V3H9v6H5l7 7 7-7z") }
    val Backspace by lazy { icon("M22 3H7c-.69 0-1.23.35-1.59.88L0 12l5.41 8.11c.36.53.9.89 1.59.89h15c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm-3 12.59L17.59 17 14 13.41 10.41 17 9 15.59 12.59 12 9 8.41 10.41 7 14 10.59 17.59 7 19 8.41 15.41 12 19 15.59z") }
    private fun icon(path: String) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.Black)).build()
}
