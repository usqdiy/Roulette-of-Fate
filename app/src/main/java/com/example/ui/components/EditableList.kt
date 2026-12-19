package com.example.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** 길게 눌러 여러 개를 고르는 상태. 아무것도 고르지 않으면 저절로 끝난다. */
@Stable
class Selection {
    var ids by mutableStateOf(emptySet<Long>())
        private set
    val active: Boolean get() = ids.isNotEmpty()

    fun toggle(id: Long) {
        ids = if (id in ids) ids - id else ids + id
    }

    fun selectAll(all: Collection<Long>) {
        ids = all.toSet()
    }

    fun clear() {
        ids = emptySet()
    }
}

/** 지운 직후 잠깐 나타나는 실행 취소 */
class UndoHost(val snackbar: SnackbarHostState, private val scope: CoroutineScope, private val label: String) {
    fun show(message: String, undo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(message, label, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) undo()
        }
    }
}

@Composable
fun rememberUndoHost(): UndoHost {
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.action_undo)
    return remember(scope, label) { UndoHost(SnackbarHostState(), scope, label) }
}

/** 손잡이를 끌어 순서를 바꾼다. 끝에 가까워지면 목록이 따라 움직인다. */
@Stable
class ReorderState(
    private val list: LazyListState,
    private val scope: CoroutineScope,
    private val onMove: (Long, Long) -> Unit
) {
    var draggedId by mutableStateOf<Long?>(null)
        private set
    private var top by mutableFloatStateOf(0f)
    private var expectedIndex by mutableIntStateOf(-1)
    private var direction = 0f
    private var scrolling: Job? = null

    private fun info(id: Long?) = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }

    /** 손가락 위치와 실제 줄 위치의 차이 */
    fun offsetOf(id: Long): Float = if (id == draggedId) info(id)?.let { top - it.offset } ?: 0f else 0f

    fun start(id: Long) {
        val item = info(id) ?: return
        draggedId = id
        top = item.offset.toFloat()
        expectedIndex = item.index
        direction = 0f
        scrolling = scope.launch {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val seconds = ((now - last) / 1e9f).coerceAtMost(0.1f)
                last = now
                val size = info(draggedId)?.size ?: continue
                val start = list.layoutInfo.viewportStartOffset + size / 2f
                val end = list.layoutInfo.viewportEndOffset - size / 2f
                // 끝에 가까이 갈수록 빨리 움직이고, 끄는 방향으로만 움직인다.
                val over = when {
                    direction < 0 && top < start -> top - start
                    direction > 0 && top + size > end -> top + size - end
                    else -> 0f
                }
                if (over != 0f) {
                    list.scrollBy((over * 10f).coerceIn(-2600f, 2600f) * seconds)
                    swapIfNeeded()
                }
            }
        }
    }

    fun dragBy(amount: Float) {
        top += amount
        if (amount != 0f) direction = amount
        swapIfNeeded()
    }

    fun stop() {
        scrolling?.cancel()
        draggedId = null
    }

    private fun swapIfNeeded() {
        val id = draggedId ?: return
        val me = info(id) ?: return
        // 앞선 자리 바꿈이 화면에 반영될 때까지 기다린다.
        if (me.index != expectedIndex) return
        val center = top + me.size / 2f
        val target = list.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key is Long && it.key != id && center >= it.offset && center <= it.offset + it.size &&
                if (it.index > me.index) center > it.offset + it.size / 2f else center < it.offset + it.size / 2f
        } ?: return
        expectedIndex = target.index
        // 맨 위 줄이 바뀔 때 목록이 튀지 않게 지금 위치를 붙잡는다.
        if (me.index == list.firstVisibleItemIndex || target.index == list.firstVisibleItemIndex) {
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
        onMove(id, target.key as Long)
    }
}

@Composable
fun rememberReorderState(list: LazyListState, onMove: (Long, Long) -> Unit): ReorderState {
    val scope = rememberCoroutineScope()
    val move by rememberUpdatedState(onMove)
    return remember(list, scope) { ReorderState(list, scope) { a, b -> move(a, b) } }
}

/**
 * 편집 목록의 한 줄. 누르면 열리고, 옆으로 밀면 지워지고, 길게 누르면 여러 개를 고르며,
 * [reorder]가 있으면 손잡이를 끌어 순서를 바꾼다.
 */
@Composable
fun LazyItemScope.EditableRow(
    id: Long,
    index: Int,
    count: Int,
    onOpen: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    selection: Selection? = null,
    reorder: ReorderState? = null,
    canDelete: Boolean = true,
    padding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val selecting = selection?.active == true
    val dragged = reorder?.draggedId == id
    val placement = if (dragged) {
        Modifier
            .zIndex(1f)
            .graphicsLayer {
                translationY = reorder?.offsetOf(id) ?: 0f
                scaleX = 1.02f
                scaleY = 1.02f
            }
    } else {
        Modifier.animateItem()
    }
    SwipeToDelete(canDelete && !selecting && !dragged, index, count, onDelete, placement) {
        GroupItem(
            index, count, modifier,
            onClick = if (selection?.active == true) ({ selection.toggle(id) }) else onOpen,
            onLongClick = selection?.let { { it.toggle(id) } },
            selected = selection != null && id in selection.ids,
            padding = padding
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), content = content)
                if (reorder != null && !selecting) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .testTag("drag_$index")
                            .pointerInput(id) {
                                detectDragGestures(
                                    onDragStart = { reorder.start(id) },
                                    onDragEnd = reorder::stop,
                                    onDragCancel = reorder::stop
                                ) { change, amount ->
                                    change.consume()
                                    reorder.dragBy(amount.y)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            stringResource(R.string.drag_handle),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeToDelete(
    enabled: Boolean,
    index: Int,
    count: Int,
    onDelete: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val delete by rememberUpdatedState(onDelete)
    // 손가락을 따라가는 값은 그 자리에서 바꾼다. 늦게 도착한 이동이 마무리 동작을 끊지 않게 하기 위해서다.
    var offset by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    var width by remember { mutableIntStateOf(1) }
    val deleteLabel = stringResource(R.string.action_delete)
    val swiping by remember { derivedStateOf { offset != 0f } }

    Box(
        modifier
            .onSizeChanged { width = it.width }
            .semantics {
                if (enabled) customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
            }
            .draggable(
                state = rememberDraggableState { delta -> offset += delta },
                orientation = Orientation.Horizontal,
                enabled = enabled,
                onDragStarted = { settling?.cancel() },
                onDragStopped = { velocity ->
                    settling = scope.launch {
                        val far = abs(offset) > width * 0.4f
                        val flung = abs(velocity) > 1800f && velocity.sign == offset.sign && abs(offset) > width * 0.1f
                        if (far || flung) {
                            animate(offset, offset.sign * width) { value, _ -> offset = value }
                            delete()
                            // 지울 수 없는 줄이면 제자리로 돌아온다.
                            delay(400)
                        }
                        animate(offset, 0f) { value, _ -> offset = value }
                    }
                }
            )
    ) {
        if (swiping) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.error, groupShape(index, count))
                    .padding(horizontal = 24.dp),
                contentAlignment = if (offset > 0) Alignment.CenterStart else Alignment.CenterEnd
            ) { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.onError) }
        }
        Box(Modifier.graphicsLayer { translationX = offset }) { content() }
    }
}
