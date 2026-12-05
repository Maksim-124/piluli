package ru.piluli.app.domain

/**
 * Набор цветов одной темы. Хранится в #RRGGBB, чтобы без потерь сохранять
 * пользовательские значения в DataStore.
 */
data class ThemeColors(
    val background: String,
    val surface: String,
    val primary: String,
    val secondary: String,
    val tertiary: String,
    val text: String,
    val outline: String,
)

data class CustomTheme(
    val id: String,
    val name: String,
    val light: ThemeColors,
    val dark: ThemeColors,
    val photoBackground: Boolean = false,
    /** Имя файла во внутреннем хранилище; null — используется встроенный фон. */
    val backgroundImage: String? = null,
    /** Прозрачность карточек: 0.4f — почти прозрачные, 1f — непрозрачные. */
    val cardAlpha: Float = 1f,
)
