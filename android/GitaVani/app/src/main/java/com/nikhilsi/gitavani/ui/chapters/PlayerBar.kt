package com.nikhilsi.gitavani.ui.chapters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikhilsi.gitavani.logic.ReadingLogic
import com.nikhilsi.gitavani.theme.AppTheme

/**
 * The chapter's player bar (PT 1.3): the position, then speed, Previous, Play or Pause, Next and Follow, all in the
 * bar color. One row in a window under 480 dp tall. The controls stay off until the player connects. The screen stays
 * on while playing.
 */
@Composable
fun PlayerBar(
    position: String,
    playing: Boolean,
    enabled: Boolean,
    hasNext: Boolean,
    speed: Float,
    follow: Boolean,
    theme: AppTheme,
    onSpeed: (Float) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onFollow: (Boolean) -> Unit,
) {
    val view = LocalView.current
    DisposableEffect(playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }
    val fontScale = LocalDensity.current.fontScale
    val color = theme.highlightBarColor
    // One row in a window under 480 dp tall (spec 7.1.8), measured from the window itself.
    val compact = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < 480.dp
    val positionText: @Composable () -> Unit = {
        // Tabular digits, so the text doesn't shift as the verse number changes (spec 10.4).
        Text(position, style = TextStyle(fontSize = 12.sp, fontFeatureSettings = "tnum"), color = theme.secondaryTextColor)
    }

    Column(
        Modifier
            .testTag("player.bar")
            .fillMaxWidth()
            .background(theme.backgroundColor)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = theme.secondaryTextColor.copy(alpha = 0.3f))
        if (!compact) {
            Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) { positionText() }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (compact) positionText()
            SpeedMenu(speed, enabled, color, fontScale, onSpeed)
            IconButton(onClick = onPrevious, enabled = enabled, modifier = Modifier.semantics { contentDescription = "Previous verse" }) {
                Icon(Icons.Default.SkipPrevious, null, tint = color, modifier = Modifier.size(32.dp).alpha(if (enabled) 1f else 0.4f))
            }
            // 48 dp, growing with the font scale up to 64 dp (spec 10.5).
            val playSize = minOf(48f * fontScale, 64f).dp
            IconButton(
                onClick = onPlayPause,
                enabled = enabled,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .sizeIn(minWidth = playSize, minHeight = playSize)
                    .semantics {
                        contentDescription = if (playing) "Pause" else "Play"
                        stateDescription = position
                    },
            ) {
                Icon(
                    if (playing) Icons.Default.PauseCircle else Icons.Default.PlayCircle, null, tint = color,
                    modifier = Modifier.size(playSize).alpha(if (enabled) 1f else 0.4f),
                )
            }
            IconButton(onClick = onNext, enabled = enabled && hasNext, modifier = Modifier.semantics { contentDescription = "Next verse" }) {
                Icon(Icons.Default.SkipNext, null, tint = color, modifier = Modifier.size(32.dp).alpha(if (enabled && hasNext) 1f else 0.4f))
            }
            FollowToggle(follow, color, fontScale, onFollow)
        }
    }
}

/** The seven speeds. The label stops growing at font scale 1.5 (spec 10.5). */
@Composable
private fun SpeedMenu(speed: Float, enabled: Boolean, color: androidx.compose.ui.graphics.Color, fontScale: Float, onSpeed: (Float) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(
            onClick = { open = true },
            enabled = enabled,
            // Plain semantics here: a clearing block on the button's modifier would also drop its click and disabled
            // state, which sit inside it. The label's own text is cleared instead, so "Speed, 1 times" is read once.
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics {
                    role = Role.DropdownList
                    contentDescription = "Speed"
                    stateDescription = ReadingLogic.speedSpoken(speed)
                },
        ) {
            Text(
                ReadingLogic.speedLabel(speed),
                modifier = Modifier.clearAndSetSemantics {},
                fontSize = (15f * minOf(fontScale, 1.5f) / fontScale).sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false,
                color = color.copy(alpha = if (enabled) 1f else 0.4f),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ReadingLogic.speeds.forEach { option ->
                DropdownMenuItem(
                    text = { Text(ReadingLogic.speedLabel(option)) },
                    leadingIcon = { if (option == speed) Icon(Icons.Default.CheckCircle, null) else Spacer(Modifier.width(24.dp)) },
                    onClick = {
                        open = false
                        onSpeed(option)
                    },
                    modifier = Modifier.semantics { contentDescription = ReadingLogic.speedSpoken(option) },
                )
            }
        }
    }
}

/** Follow along: icon and word, the icon alone at font scale 1.5 or more (spec 10.5). */
@Composable
private fun FollowToggle(follow: Boolean, color: androidx.compose.ui.graphics.Color, fontScale: Float, onFollow: (Boolean) -> Unit) {
    Column(
        Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .toggleable(value = follow, role = Role.Switch, onValueChange = onFollow)
            .clearAndSetSemantics {
                contentDescription = "Follow along"
                stateDescription = if (follow) "On" else "Off"
            }
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(if (follow) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null, tint = color, modifier = Modifier.size(24.dp))
        if (fontScale < 1.5f) Text("Follow", fontSize = 12.sp, color = color)
    }
}
