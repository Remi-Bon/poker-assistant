package com.pokerassistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pokerassistant.ui.theme.ErrorInk
import com.pokerassistant.ui.theme.GlassFill
import com.pokerassistant.ui.theme.Ink
import com.pokerassistant.ui.theme.InkSoft

private const val MAX_DIGITS = 12

internal fun digitsOnly(text: String) = text.filter { it in '0'..'9' }.take(MAX_DIGITS)

private val FieldShape = RoundedCornerShape(14.dp)

// Material draws a floating label over the top border (the overhang above the container).
internal val LabelOverhang = 8.dp

/**
 * Single-line outlined text field on glass. The glass fill is painted on the whole field box rather than by the
 * Material container: Material cuts a rectangle out of its container around the floating label, which would
 * show the raw gradient as a darker patch behind the label.
 * [error] is written under the field; [isError] alone only marks it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GlassTextField(
    value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, error: String? = null, isError: Boolean = error != null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colors = fieldColors()
    val field = @Composable { fieldModifier: Modifier -> BasicTextField(
        value, onValueChange,
        modifier = fieldModifier.padding(top = LabelOverhang).semantics(mergeDescendants = true) { if (isError) error(error.orEmpty()) }
            .background(GlassFill, FieldShape).defaultMinSize(minWidth = OutlinedTextFieldDefaults.MinWidth, minHeight = OutlinedTextFieldDefaults.MinHeight),
        textStyle = LocalTextStyle.current.merge(TextStyle(color = Ink)),
        keyboardOptions = keyboardOptions,
        singleLine = true,
        cursorBrush = SolidColor(Ink),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value, innerTextField = innerTextField, enabled = true, singleLine = true,
                visualTransformation = VisualTransformation.None, interactionSource = interactionSource, isError = isError,
                label = { Text(label) }, colors = colors,
                container = { OutlinedTextFieldDefaults.Container(true, isError, interactionSource, colors = colors, shape = FieldShape) },
            )
        },
    ) }
    if (error == null) return field(modifier)
    Column {
        field(modifier)
        Text(error, Modifier.padding(start = 4.dp, top = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = ErrorInk, fontSize = 14.sp)
    }
}

/** Glass text-field colours: `Ink` text and cursor, `Ink` border only while focused, `InkSoft` label; no container fill. */
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Ink, unfocusedTextColor = Ink, cursorColor = Ink,
    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
    focusedBorderColor = Ink, unfocusedBorderColor = Ink.copy(alpha = 0.7f), // 3:1 on every gradient colour
    errorTextColor = Ink, errorCursorColor = Ink, errorBorderColor = ErrorInk, errorLabelColor = ErrorInk, errorContainerColor = Color.Transparent,
    focusedLabelColor = InkSoft, unfocusedLabelColor = InkSoft,
)
