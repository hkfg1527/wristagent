# -*- coding: utf-8 -*-
"""把 PowerShell 写坏（cp936 回写）的源码注释按 HEAD 干净版重建。

用法: python tools/repair_encoding.py
"""
import subprocess
import sys

sys.stdout.reconfigure(encoding="utf-8")

MATH = "wear/src/main/java/com/example/myapplication/presentation/ui/chat/MetaballFieldMath.kt"
GRADLE = "wear/build.gradle.kts"

SMOOTH_OLD = "    private const val SMOOTH_K_RATIO = 0.72f"
SMOOTH_NEW = (
    "    /** 平滑系数比例：必须 >= 1.0×主球半径，真机上才有一整段可辨的液态桥（旧值 0.72 只有 1~2 帧）。 */\n"
    "    private const val SMOOTH_K_RATIO = 1.34f"
)

REVERSE_OLD = "    private const val REVERSE_MERGE_SMOOTH_K_RATIO = 0.80f"
REVERSE_NEW = "    private const val REVERSE_MERGE_SMOOTH_K_RATIO = 1.30f"

ANCHOR = "    private const val MAX_IMPACT_SWELL = 0.07f"
BLOCK = """
    /**
     * 两翼起飞时的视觉尺度：0.86f -> 1.0f，平移为主、轻微放大。
     *
     * 旧实现从 0.45 倍（配合 alpha）淡入，观感是"两个小球凭空变大"，而不是"液滴从主球滑出"。
     */
    const val WING_SCALE_START = 0.86f

    /** 翼进度 -> 视觉尺度：位移吃弹性，尺度只做轻微放大（单调、两端夹取）。 */
    fun wingScaleOf(progress: Float): Float =
        WING_SCALE_START + (1f - WING_SCALE_START) * progress.coerceIn(0f, 1f)

    /**
     * 两翼撞回主球时主球的受击微弹（M3E Expressive 回弹，阻尼比 0.62）。
     *
     * 输入是 0..1 的受击时间轴，输出以 1.0f 为中心的缩放倍率 —— 先外扩、再轻压、最后收稳：
     * 阻尼正弦 e^(-4.2t)·sin(3πt)，第一拍峰值约 +5.5%，随后的负半周轻压约 -1.7%，终点回到 1.0。
     * 只作用于 GPU 图层缩放，不参与布局（翼与主球都没有需要重排的文字）。
     */
    const val IMPACT_DAMPING_RATIO = 0.62f

    fun orbImpactScale(elapsedFraction: Float): Float {
        val t = elapsedFraction.coerceIn(0f, 1f)
        if (t >= 1f) return 1f
        val decay = kotlin.math.exp(-4.2f * t)
        val wave = sin(3f * PI.toFloat() * t)
        return (1f + 0.14f * decay * wave).coerceIn(0.90f, 1.10f)
    }
"""


def head_bytes(path):
    return subprocess.run(["git", "show", "b7d8219:" + path], capture_output=True, check=True).stdout


def write(path, text):
    with open(path, "wb") as f:
        f.write(text.encode("utf-8"))


def repair_math():
    text = head_bytes(MATH).decode("utf-8")
    assert SMOOTH_OLD in text, "SMOOTH_K_RATIO anchor missing"
    assert REVERSE_OLD in text, "REVERSE anchor missing"
    assert ANCHOR in text, "MAX_IMPACT_SWELL anchor missing"
    text = text.replace(SMOOTH_OLD, SMOOTH_NEW)
    text = text.replace(REVERSE_OLD, REVERSE_NEW)
    text = text.replace(ANCHOR, ANCHOR + "\n" + BLOCK.rstrip("\n"))
    write(MATH, text)
    return text


def repair_gradle():
    text = head_bytes(GRADLE).decode("utf-8")
    assert "versionCode = 354" in text
    text = text.replace("versionCode = 354", "versionCode = 355")
    text = text.replace('versionName = "0.0.0.316"', 'versionName = "0.0.0.317"')
    write(GRADLE, text)
    return text


def check(name, text):
    bad = text.count("\ufffd")
    print("%-24s lines=%d replacement_chars=%d" % (name, text.count("\n") + 1, bad))
    return bad == 0


ok = True
ok &= check("MetaballFieldMath.kt", repair_math())
ok &= check("build.gradle.kts", repair_gradle())
print("clean" if ok else "STILL DAMAGED")
