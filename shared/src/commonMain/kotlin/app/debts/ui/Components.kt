package app.debts.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.debts.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun Symbol(
    icon: DrawableResource,
    size: Dp = 20.dp,
    description: String? = null,
    tint: Color = LocalContentColor.current,
) = Icon(painterResource(icon), description, Modifier.size(size), tint)

@Composable
fun IconAction(
    icon: DrawableResource,
    description: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) = IconButton(onClick, Modifier.size(48.dp)) { Symbol(icon, 24.dp, description, tint) }

enum class ButtonKind {
    Primary,
    Outlined,
    Danger,
    Gave,
    Received,
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: DrawableResource? = null,
    enabled: Boolean = true,
) {
    val c = MaterialTheme.colorScheme
    val d = LocalDirectionColors.current
    val (background, content) =
        when (kind) {
            ButtonKind.Primary -> c.primary to c.onPrimary
            ButtonKind.Outlined -> Color.Transparent to c.onSurface
            ButtonKind.Danger -> c.error to c.onError
            ButtonKind.Gave -> d.owedToMeContainer to d.onOwedToMeContainer
            ButtonKind.Received -> d.iOweContainer to d.onIOweContainer
        }
    val border =
        when (kind) {
            ButtonKind.Outlined -> BorderStroke(1.dp, c.outline)
            ButtonKind.Gave,
            ButtonKind.Received -> BorderStroke(1.dp, c.outlineVariant)
            else -> null
        }
    Button(
        onClick,
        modifier.heightIn(min = 48.dp),
        enabled,
        MediumShape,
        ButtonDefaults.buttonColors(containerColor = background, contentColor = content),
        border = border,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            Symbol(icon)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/**
 * Two choices, such as "I gave" and "I received". [first] is true when the positive one is chosen.
 */
@Composable
fun DirectionPicker(
    firstLabel: String,
    secondLabel: String,
    first: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Boolean) -> Unit,
) {
    val d = LocalDirectionColors.current
    Row(modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
        DirectionOption(
            firstLabel,
            Res.drawable.north_east,
            first,
            d.owedToMeContainer,
            d.onOwedToMeContainer,
            d.owedToMe,
        ) {
            onChange(true)
        }
        DirectionOption(
            secondLabel,
            Res.drawable.south_west,
            !first,
            d.iOweContainer,
            d.onIOweContainer,
            d.iOwe,
        ) {
            onChange(false)
        }
    }
}

@Composable
private fun RowScope.DirectionOption(
    label: String,
    icon: DrawableResource,
    chosen: Boolean,
    background: Color,
    content: Color,
    border: Color,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.weight(1f)
            .heightIn(min = 48.dp)
            .clip(MediumShape)
            .background(if (chosen) background else c.surfaceContainerLow)
            .border(
                if (chosen) 2.dp else 1.dp,
                if (chosen) border else c.outlineVariant,
                MediumShape,
            )
            .selectable(chosen, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        Alignment.CenterVertically,
    ) {
        val color = if (chosen) content else c.onSurface
        Symbol(icon, 18.dp, tint = color)
        Text(label, color = color, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun FieldLabel(text: String) =
    Text(
        text,
        Modifier.padding(bottom = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )

@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    placeholder: String = "",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    showLabel: Boolean = true,
    leading: DrawableResource? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Column(modifier) {
        if (showLabel) FieldLabel(label)
        BasicTextField(
            value,
            onChange,
            inputModifier.fillMaxWidth().semantics { contentDescription = label },
            textStyle = style.copy(color = c.onSurface),
            cursorBrush = SolidColor(c.primary),
            keyboardOptions = keyboard,
            singleLine = true,
            interactionSource = source,
        ) { input ->
            Row(
                Modifier.heightIn(min = 48.dp)
                    .clip(MediumShape)
                    .background(c.surfaceContainerLowest)
                    .border(
                        if (focused) 2.dp else 1.dp,
                        if (focused) c.primary else c.outline,
                        MediumShape,
                    )
                    .padding(horizontal = 16.dp),
                Arrangement.spacedBy(8.dp),
                Alignment.CenterVertically,
            ) {
                if (leading != null) Symbol(leading, tint = c.onSurfaceVariant)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty())
                        Text(placeholder, style = style, color = c.onSurfaceVariant, maxLines = 1)
                    input()
                }
                if (suffix.isNotEmpty())
                    Text(
                        suffix,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                    )
                trailing()
            }
        }
    }
}

val DecimalKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

/** Looks like a field but opens a picker. */
@Composable
fun PickerField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    faded: Boolean = false,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Column(modifier) {
        FieldLabel(label)
        Box(
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MediumShape)
                .background(c.surfaceContainerLowest)
                .border(1.dp, c.outline, MediumShape)
                .clickable(role = Role.Button, onClickLabel = "Choose $label", onClick = onClick)
                .padding(horizontal = 12.dp),
            Alignment.CenterStart,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (faded) c.onSurfaceVariant else c.onSurface,
                maxLines = 1,
            )
        }
    }
}

/** Shrinks to stay on one line, so very large balances remain readable. */
@Composable
fun FittedText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) =
    BasicText(
        text,
        modifier,
        style.copy(color = color),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(11.sp, style.fontSize, 0.5.sp),
    )

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

@Composable
fun Tag(text: String, background: Color, content: Color, icon: DrawableResource? = null) =
    Row(
        Modifier.clip(SmallShape)
            .background(background)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        Arrangement.spacedBy(4.dp),
        Alignment.CenterVertically,
    ) {
        if (icon != null) Symbol(icon, 14.dp, tint = content)
        Text(text, style = MaterialTheme.typography.labelSmall, color = content, maxLines = 1)
    }

@Composable
fun Hairline(modifier: Modifier = Modifier) =
    HorizontalDivider(modifier, 1.dp, MaterialTheme.colorScheme.outlineVariant)

@Composable
fun OneLine(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) =
    Text(text, modifier, color, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
