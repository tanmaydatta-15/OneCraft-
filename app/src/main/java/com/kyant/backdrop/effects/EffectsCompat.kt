package com.kyant.backdrop.effects

import com.kyant.backdrop.BackdropEffectScope

fun BackdropEffectScope.blur(radiusPx: Float) {
    blurPx = radiusPx.coerceAtLeast(0f)
}

fun BackdropEffectScope.vibrancy() {
    saturation = maxOf(saturation, 1.25f)
}

fun BackdropEffectScope.colorControls(
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
) {
    this.brightness = brightness
    this.saturation = saturation
}

fun BackdropEffectScope.lens(
    refractionHeight: Float,
    refractionAmount: Float,
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false,
) {
    hasLens = true
    lensDepthPx = refractionHeight.coerceAtLeast(0f)
}
