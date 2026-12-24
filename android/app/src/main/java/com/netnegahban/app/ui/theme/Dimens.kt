package com.netnegahban.app.ui.theme

import androidx.compose.ui.unit.dp

/** Spacing scale — spacious by default (AGENTS.md product law #2). */
object NnSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 40.dp

    val screenHorizontal = 20.dp
    val screenTop = 20.dp
    val cardPadding = 22.dp
    val cardGap = 14.dp
}

/** Corner radii tokens. */
object NnRadius {
    val sm = 12.dp
    val md = 18.dp
    val lg = 24.dp
    val xl = 28.dp
    val hero = 28.dp
    val pill = 999.dp
}

/** Motion tokens — animation explains state and never delays the user. */
object NnMotion {
    const val PRESS_MS = 110
    const val MICRO_MS = 160
    const val STANDARD_MS = 240
    const val TRANSITION_MS = 300
    const val EMPHASIS_MS = 420
    const val GAUGE_MS = 180
    const val WELCOME_RING_MS = 9000
    const val PRESS_DAMPING = 0.7f
    const val PRESS_STIFFNESS = 700f
    const val LEVEL_DAMPING = 0.7f
    const val LEVEL_STIFFNESS = 500f

    const val STAGGER_STEP_MS = 45
    const val STAGGER_MAX_ITEMS = 5
}
