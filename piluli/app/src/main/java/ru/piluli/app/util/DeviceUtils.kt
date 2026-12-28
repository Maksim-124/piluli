package ru.piluli.app.util

import android.os.Build

/** Honor/MagicOS в жестовой навигации может отдавать нулевой нижний инсет. */
fun isHonorDevice(): Boolean {
    val manufacturer = Build.MANUFACTURER?.trim()?.lowercase().orEmpty()
    val brand = Build.BRAND?.trim()?.lowercase().orEmpty()
    return manufacturer == "honor" || brand == "honor"
}
