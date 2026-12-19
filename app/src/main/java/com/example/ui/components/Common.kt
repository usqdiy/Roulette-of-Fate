package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.Player
import com.example.ui.theme.Ink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** 큰 제목이 왼쪽에 놓이는 기본 화면 틀. 아래 버튼은 스크롤과 상관없이 늘 보인다. */
@Composable
fun AppScreen(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    interceptBack: Boolean = false,
    snackbar: SnackbarHostState? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // 확인 창이나 선택 해제가 필요할 때만 시스템 뒤로 가기를 대신 처리한다.
    BackHandler(enabled = interceptBack, onBack = onBack)
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back))
                }
                Spacer(Modifier.weight(1f))
                trailing()
            }
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize(), content = content)
                if (snackbar != null) {
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp))
                }
            }
            if (bottomBar != null) {
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = bottomBar
                )
            }
        }
    }
}

/** 누르는 동안 알약 모양이 네모에 가까워지는 큰 버튼 */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    quiet: Boolean = false,
    icon: ImageVector? = null,
    minHeight: Dp = 60.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        if (pressed) 16.dp else 32.dp,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "corner"
    )
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (quiet) colors.surfaceVariant else colors.primary,
            contentColor = if (quiet) colors.onSurface else colors.onPrimary
        ),
        modifier = modifier.heightIn(min = minHeight)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

/** 이어진 목록의 모서리. 묶음의 바깥은 둥글고 안쪽은 거의 직각이다. */
fun groupShape(index: Int, count: Int): Shape {
    val outer = 26.dp
    val inner = 6.dp
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(top, top, bottom, bottom)
}

@Composable
fun GroupItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    padding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = groupShape(index, count)
    val colors = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape, if (selected) colors.surfaceVariant else colors.surface) {
        val press = if (onClick == null) {
            Modifier
        } else {
            Modifier
                .semantics { this.selected = selected }
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        }
        Column(press.fillMaxWidth().padding(padding), content = content)
    }
}

/** 제목이 붙은 설정 묶음. [rows] 하나가 한 줄이 된다. */
@Composable
fun SettingsGroup(title: String, rows: List<@Composable ColumnScope.() -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(start = 4.dp, bottom = 8.dp)
                .semantics { heading() }
        )
        rows.forEachIndexed { i, row -> GroupItem(i, rows.size, content = row) }
    }
}

/** 물결 테두리의 둥근 도형. 당첨자와 1등에게만 쓴다. */
val WavyShape: Shape = GenericShape { size, _ ->
    val radius = min(size.width, size.height) / 2f
    val steps = 180
    for (i in 0 until steps) {
        val angle = 2.0 * PI * i / steps
        val r = radius * (0.93 + 0.07 * cos(angle * 10))
        val x = (size.width / 2 + r * cos(angle)).toFloat()
        val y = (size.height / 2 + r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
fun NumberBadge(number: Int, color: Color, size: Dp = 40.dp, shape: Shape = CircleShape) {
    Box(
        Modifier
            .size(size)
            .background(color, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "$number",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.4f).sp, lineHeight = (size.value * 0.5f).sp),
            color = Ink
        )
    }
}

/** 고른 줄에서는 번호 대신 체크 표시가 나온다. */
@Composable
fun CheckableBadge(number: Int, color: Color, checked: Boolean) {
    if (!checked) return NumberBadge(number, color)
    Box(
        Modifier
            .size(40.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary) }
}

/** 여러 개를 고르는 동안 제목 줄 오른쪽에 나오는 버튼 */
@Composable
fun SelectAllButton(selection: Selection, all: List<Long>) {
    val everything = selection.ids.size == all.size
    TextButton(
        onClick = { if (everything) selection.clear() else selection.selectAll(all) },
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Text(
            stringResource(if (everything) R.string.select_none else R.string.select_all),
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
fun PlayerBadge(player: Player, size: Dp = 40.dp, shape: Shape = CircleShape) =
    NumberBadge(player.seatIndex + 1, Color(player.colorHex), size, shape)

@Composable
fun SwitchRow(
    title: String,
    description: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (description != null) Hint(description)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** 밑줄 없이 면으로만 보이는 입력칸 */
@Composable
fun SoftTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    prefix: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val clear = Color.Transparent
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it, style = textStyle) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = textStyle,
        prefix = prefix?.let { { Text(it, style = textStyle) } },
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            errorContainerColor = container,
            focusedIndicatorColor = clear,
            unfocusedIndicatorColor = clear,
            errorIndicatorColor = clear,
            disabledIndicatorColor = clear
        )
    )
}

/** 범위 안의 숫자가 입력되면 바로 저장한다. */
@Composable
fun NumberField(
    label: String,
    initial: Int,
    range: IntRange,
    onValue: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf(initial.toString()) }
    val valid = text.toIntOrNull()?.let { it in range } == true
    SoftTextField(
        value = text,
        onValueChange = { input ->
            text = input.filter { it.isDigit() }.take(range.last.toString().length)
            text.toIntOrNull()?.takeIf { it in range }?.let(onValue)
        },
        modifier = modifier,
        label = label,
        isError = !valid,
        supportingText = if (valid) null else stringResource(R.string.number_range_hint, range.first, range.last),
        keyboardType = KeyboardType.Number
    )
}

@Composable
fun SavedTextField(label: String, initial: String, maxLength: Int, onValue: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    SoftTextField(
        value = text,
        onValueChange = {
            text = it.take(maxLength)
            onValue(text.trim())
        },
        label = label
    )
}

@Composable
fun AppDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
    danger: Boolean = false,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = onDismiss,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainer,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = content,
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (danger) colors.error else colors.primary,
                    contentColor = if (danger) colors.onError else colors.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dialog_confirm_button")
            ) { Text(confirmLabel, style = MaterialTheme.typography.labelLarge) }
        },
        dismissButton = {
            TextButton(onClick = onSecondary, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(secondaryLabel ?: stringResource(R.string.action_cancel), style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false
) = AppDialog(
    title = title,
    confirmLabel = confirmLabel,
    onConfirm = {
        onDismiss()
        onConfirm()
    },
    onDismiss = onDismiss,
    danger = danger
) { Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }

/** 여러 줄을 한꺼번에 추가한다. 한 줄이 이름 하나가 되고, 나머지 설정은 목록에서 고친다. */
@Composable
fun BulkAddDialog(
    title: String,
    description: String,
    example: String,
    parse: (String) -> List<String>,
    maxCount: Int,
    onAdd: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var raw by remember { mutableStateOf("") }
    val names = remember(raw) { parse(raw) }
    val added = names.take(maxCount)
    AppDialog(
        title = title,
        confirmLabel = if (added.isEmpty()) stringResource(R.string.action_add) else stringResource(R.string.bulk_add_count, added.size),
        onConfirm = {
            onDismiss()
            onAdd(added)
        },
        onDismiss = onDismiss,
        confirmEnabled = added.isNotEmpty()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Hint(description)
            SoftTextField(
                value = raw,
                onValueChange = { raw = it },
                placeholder = example,
                singleLine = false,
                minLines = 6,
                maxLines = 9,
                modifier = Modifier.testTag("bulk_field")
            )
            if (names.size > maxCount) {
                Text(
                    stringResource(R.string.bulk_overflow, names.size - maxCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** 이름과 그 아래 한 줄짜리 보충 설명 */
@Composable
fun TitleAndMeta(title: String, meta: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (meta.isNotEmpty()) {
            Text(
                meta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 저장하지 않은 내용이 있을 때 나가기 전에 묻는다. 돌려주는 함수를 뒤로 가기에 연결한다.
 * [onSave]가 없으면 새 게임을 만드는 중이므로 그만둘지만 묻는다.
 */
@Composable
fun rememberLeaveGuard(
    changed: Boolean,
    canSave: Boolean,
    onSave: (() -> Unit)?,
    onLeave: () -> Unit
): () -> Unit {
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        val body: @Composable () -> Unit = {
            Text(
                stringResource(if (onSave != null) R.string.leave_save_body else R.string.leave_quit_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onSave != null) {
            AppDialog(
                title = stringResource(R.string.leave_save_title),
                confirmLabel = stringResource(R.string.action_save),
                onConfirm = {
                    asking = false
                    onSave()
                },
                onDismiss = { asking = false },
                confirmEnabled = canSave,
                secondaryLabel = stringResource(R.string.leave_discard),
                onSecondary = {
                    asking = false
                    onLeave()
                },
                content = body
            )
        } else {
            AppDialog(
                title = stringResource(R.string.leave_quit_title),
                confirmLabel = stringResource(R.string.leave_quit),
                onConfirm = {
                    asking = false
                    onLeave()
                },
                onDismiss = { asking = false },
                content = body
            )
        }
    }
    return { if (changed) asking = true else onLeave() }
}
