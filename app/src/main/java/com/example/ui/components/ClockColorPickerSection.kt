package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClockColorOption
import com.example.ui.theme.TrueOledBlack
import com.example.ui.theme.toColor

private data class ClockColorPreset(
    val id: String,
    @StringRes val labelRes: Int,
    val hoursColor: ClockColorOption,
    val minutesColor: ClockColorOption
)

private val BrightColorPresets = listOf(
    ClockColorPreset(
        id = "miami",
        labelRes = R.string.preset_miami,
        hoursColor = ClockColorOption.CYAN_PULSE,
        minutesColor = ClockColorOption.HOT_CORAL
    ),
    ClockColorPreset(
        id = "citrus",
        labelRes = R.string.preset_citrus,
        hoursColor = ClockColorOption.LIME_ZING,
        minutesColor = ClockColorOption.SOLAR_YELLOW
    ),
    ClockColorPreset(
        id = "vapor",
        labelRes = R.string.preset_vapor,
        hoursColor = ClockColorOption.HYPER_VIOLET,
        minutesColor = ClockColorOption.NEON_MAGENTA
    ),
    ClockColorPreset(
        id = "sunset",
        labelRes = R.string.preset_sunset,
        hoursColor = ClockColorOption.SOLAR_YELLOW,
        minutesColor = ClockColorOption.TANGERINE
    ),
    ClockColorPreset(
        id = "mint",
        labelRes = R.string.preset_matrix,
        hoursColor = ClockColorOption.ALABASTER,
        minutesColor = ClockColorOption.ELECTRIC_MINT
    ),
    ClockColorPreset(
        id = "classic",
        labelRes = R.string.preset_classic,
        hoursColor = ClockColorOption.ALABASTER,
        minutesColor = ClockColorOption.ALABASTER
    )
)

@Composable
fun ClockColorPickerSection(
    selectedHoursColor: ClockColorOption,
    selectedMinutesColor: ClockColorOption,
    onHoursColorSelected: (ClockColorOption) -> Unit,
    onMinutesColorSelected: (ClockColorOption) -> Unit,
    onPresetSelected: (ClockColorOption, ClockColorOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.pref_colors_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        // Curated two-tone bright combo presets
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.pref_color_presets_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(BrightColorPresets, key = { it.id }) { preset ->
                    val isSelected = selectedHoursColor == preset.hoursColor &&
                        selectedMinutesColor == preset.minutesColor
                    DualColorPresetChip(
                        label = stringResource(preset.labelRes),
                        hoursColor = preset.hoursColor.toColor(),
                        minutesColor = preset.minutesColor.toColor(),
                        selected = isSelected,
                        onClick = { onPresetSelected(preset.hoursColor, preset.minutesColor) },
                        testTag = "color_preset_${preset.id}"
                    )
                }
            }
        }

        // Independent Hours color picker
        ColorSwatchRow(
            label = stringResource(R.string.pref_hours_color_label),
            selectedColor = selectedHoursColor,
            onColorSelected = onHoursColorSelected,
            contentDescriptionRes = R.string.cd_hours_color_swatch,
            tagPrefix = "hours_color"
        )

        // Independent Minutes color picker
        ColorSwatchRow(
            label = stringResource(R.string.pref_minutes_color_label),
            selectedColor = selectedMinutesColor,
            onColorSelected = onMinutesColorSelected,
            contentDescriptionRes = R.string.cd_minutes_color_swatch,
            tagPrefix = "minutes_color"
        )
    }
}

@Composable
private fun DualColorPresetChip(
    label: String,
    hoursColor: Color,
    minutesColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(hoursColor)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(minutesColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    selectedColor: ClockColorOption,
    onColorSelected: (ClockColorOption) -> Unit,
    @StringRes contentDescriptionRes: Int,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(selectedColor.toColor())
                )
                Text(
                    text = stringResource(selectedColor.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(ClockColorOption.entries, key = { it.name }) { option ->
                val colorName = stringResource(option.labelRes())
                val swatchDescription = stringResource(contentDescriptionRes, colorName)
                val isSelected = option == selectedColor
                val swatchColor = option.toColor()

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.RadioButton,
                            onClick = { onColorSelected(option) }
                        )
                        .semantics {
                            contentDescription = swatchDescription
                            selected = isSelected
                        }
                        .testTag("${tagPrefix}_${option.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(if (isSelected) 3.dp else 0.dp)
                            .clip(CircleShape)
                            .background(swatchColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = TrueOledBlack,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@StringRes
private fun ClockColorOption.labelRes(): Int = when (this) {
    ClockColorOption.ALABASTER -> R.string.color_alabaster
    ClockColorOption.CYAN_PULSE -> R.string.color_cyan_pulse
    ClockColorOption.HOT_CORAL -> R.string.color_hot_coral
    ClockColorOption.ELECTRIC_MINT -> R.string.color_electric_mint
    ClockColorOption.SOLAR_YELLOW -> R.string.color_solar_yellow
    ClockColorOption.TANGERINE -> R.string.color_tangerine
    ClockColorOption.NEON_MAGENTA -> R.string.color_neon_magenta
    ClockColorOption.HYPER_VIOLET -> R.string.color_hyper_violet
    ClockColorOption.LIME_ZING -> R.string.color_lime_zing
    ClockColorOption.SKY_GLOW -> R.string.color_sky_glow
}
