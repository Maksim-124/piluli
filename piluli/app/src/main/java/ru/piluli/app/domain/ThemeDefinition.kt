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
    /** Имя файла во внутреннем хранилище; null — используется встроенный фон. */
    val backgroundImage: String? = null,
    /** Прозрачность карточек: 0.4f — почти прозрачные, 1f — непрозрачные. */
    val cardAlpha: Float = 1f,
    /** Размытие своего фонового изображения: 0f — без размытия, 1f — максимальное. */
    val backgroundBlur: Float = 0f,
    /** Затемнение своего фонового изображения: 0f — оригинал, 1f — максимальное. */
    val backgroundDim: Float = 0f,
    /** Забеление своего фонового изображения: 0f — без забеления, 1f — максимальное. */
    val backgroundWhite: Float = 0f,
)
