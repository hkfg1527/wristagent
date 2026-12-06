package com.example.myapplication.presentation.ui.chat

import com.example.myapplication.presentation.ui.settings.LocalAnimationsEnabled
import com.example.myapplication.presentation.ui.theme.Wear

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** 入场位移幅度：新消息从下方 12dp 处上移落位（任务规格上限 12dp）。 */
private val EntranceTravelDp = 12.dp

/**
 * 发送消息与回复卡片的入场动效容器：淡入 + 12dp 上移落位。
 *
 * 只播一次的契约（对应 MessageEntranceState / MessageEntranceTest）：
 * - 动画是否播由两层共同决定 —— 判定层 [enterAnimated]（MessageEntranceState 认定的"新入场"key）
 *   与条目层一次性标记 [hasPlayed]（rememberSaveable）；
 * - [hasPlayed] 与 LazyColumn 条目 key 绑定走 saveable 恢复：ScalingLazyColumn 把条目滚出视口
 *   再滚回来、屏幕旋转重建，都恢复成"已播过"，绝不重播；
 * - 旧版问题：Animatable 用普通 remember(key) 存，视口回收即丢失，旧消息每次滚回来都重弹一次。
 *
 * 开关走全应用唯一真值 LocalAnimationsEnabled（AgentPreferences.animationsEnabled）：
 * 关闭时 alpha 恒 1、位移恒 0，渲染与 0.0.0.298 一致。
 * 时长用项目动效令牌：淡入 Wear.Motion.base()（180ms tween）、位移 Wear.Motion.quick()（140ms tween），
 * 均在 ≤250ms 规格内。只动 graphicsLayer，不改任何布局尺寸。
 */
@Composable
internal fun AnimatedMessageCard(
    key: String,
    /** 判定层认定的"新入场"key（MessageEntranceState.entrancePendingKeys）。 */
    enterAnimated: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animationsEnabled = LocalAnimationsEnabled.current

    // 一次性标记：与条目 key 绑定走 saveable —— 滚动回收/旋转后恢复为已播，不重播。
    var hasPlayed by rememberSaveable(key) { mutableStateOf(false) }

    // 只在条目首次组进组合树时定格一次；此后 recomposition / 视口回归都读旧值。
    var playEntrance by remember(key) {
        mutableStateOf(animationsEnabled && enterAnimated && !hasPlayed)
    }

    val alpha = remember(key) { Animatable(if (playEntrance) 0f else 1f) }
    val offsetYDp = remember(key) {
        Animatable(if (playEntrance) EntranceTravelDp.value else 0f)
    }

    if (playEntrance) {
        LaunchedEffect(key) {
            // 先落标记再动画：动画中途条目被回收也不会在滚回来时重播；
            // 必须包在 coroutineScope 内等两个子动画走完再关 playEntrance，否则 launch 返回后会立刻取消 LaunchedEffect 让条目冻死在 alpha=0。
            hasPlayed = true
            coroutineScope {
                launch { alpha.animateTo(1f, Wear.Motion.base()) }
                launch { offsetYDp.animateTo(0f, Wear.Motion.quick()) }
            }
            playEntrance = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha.value
                translationY = offsetYDp.value * density
            }
    ) {
        content()
    }
}
