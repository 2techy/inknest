package dev.twotechy.inknest.model

internal data class AppAppearance(
    val packId: String = "",
    val style: IconStyle = IconStyle.Outline,
    val shape: IconShape = IconShape.RoundedSquare,
    val sizePercent: Int = 100,
    val normalize: Boolean = false,
    val columns: Int = 0,
    val horizontalGap: Int = 12,
    val verticalGap: Int = 16,
    val labelGap: Int = 6,
    val showLabels: Boolean = true,
    val labelSize: Int = 100,
    val maxLines: Int = 2,
    val medium: Boolean = true,
    val switchMode: IconSwitchMode = IconSwitchMode.FillMissing,
) {
    fun encode(): String = listOf(
        "v3", packId, style.name, shape.name, sizePercent, normalize, columns,
        horizontalGap, verticalGap, labelGap, showLabels, labelSize, maxLines, medium,
        switchMode.name,
    ).joinToString("|")

    companion object {
        private fun decodeStyle(name: String) =
            if (name == "Tile") IconStyle.Outline else IconStyle.valueOf(name)

        private fun decodeMode(fields: List<String>): IconSwitchMode = when (fields.first()) {
            "v1" -> IconSwitchMode.FillMissing

            "v2" -> if (fields[14].toBooleanStrict()) {
                IconSwitchMode.KeepAll
            } else {
                IconSwitchMode.PackOnly
            }

            else -> IconSwitchMode.valueOf(fields[14])
        }

        fun decode(value: String): AppAppearance? {
            val fields = value.split('|', limit = 16)
            val count = when (fields.first()) {
                "v1" -> 14
                "v2", "v3" -> 15
                else -> return null
            }
            if (fields.size != count) return null
            return try {
                AppAppearance(
                    packId = fields[1],
                    style = decodeStyle(fields[2]),
                    switchMode = decodeMode(fields),
                    shape = IconShape.valueOf(fields[3]),
                    sizePercent = fields[4].toInt().coerceIn(80, 130),
                    normalize = fields[5].toBooleanStrict(),
                    columns = fields[6].toInt().takeIf { it in 3..8 } ?: 0,
                    horizontalGap = fields[7].toInt().coerceIn(4, 24),
                    verticalGap = fields[8].toInt().coerceIn(4, 32),
                    labelGap = fields[9].toInt().coerceIn(4, 12),
                    showLabels = fields[10].toBooleanStrict(),
                    labelSize = fields[11].toInt().coerceIn(75, 150),
                    maxLines = fields[12].toInt().coerceIn(1, 2),
                    medium = fields[13].toBooleanStrict(),
                )
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
}
