package com.dotexpc.app.ui.pickup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dotexpc.app.data.AutoClassifyStore
import com.dotexpc.app.data.ClassifySnapshot
import com.dotexpc.app.data.PickupCategory
import com.dotexpc.app.data.PickupCode
import com.dotexpc.app.data.PickupStore
import com.dotexpc.app.data.Platform
import com.dotexpc.app.data.SmsPickup
import com.dotexpc.app.data.syncSmsPickups
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.dotexpc.app.ui.component.AppButton
import com.dotexpc.app.ui.component.AppButtonKind
import com.dotexpc.app.ui.component.AppBottomSheet
import com.dotexpc.app.ui.component.AppCard
import com.dotexpc.app.ui.component.AppCheckbox
import com.dotexpc.app.ui.component.AppDialog
import com.dotexpc.app.ui.component.AppIcons
import com.dotexpc.app.ui.component.AppTextButton
import com.dotexpc.app.ui.component.AppTopBar
import com.dotexpc.app.ui.component.ClickAnchoredPositionProvider
import com.dotexpc.app.ui.component.appScrollBehavior
import com.dotexpc.app.ui.component.trackPressX
import com.dotexpc.app.ui.theme.Ef
import com.dotexpc.app.ui.theme.LocalEfColors
import com.dotexpc.app.ui.theme.LocalEndfield
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 取件码页：手动添加、本机保存，不依赖任何平台接口。 */
@Composable
fun PickupScreen(
    pickups: PickupStore,
    /** 与设置页 / 归类页共用的归类配置（分类模式、两套关键词）。 */
    classifyStore: AutoClassifyStore,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val endfield = LocalEndfield.current
    val ef = LocalEfColors.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scrollBehavior = MiuixScrollBehavior()

    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PickupCode?>(null) }
    var draftCode by remember { mutableStateOf("") }
    // 下拉框选中的分类 id（出库模式为平台 id；地点模式为 location:<小写关键词>；未分类为 unclassified）。
    var draftCategoryId by remember { mutableStateOf(Platform.TAOBAO.id) }
    var draftNote by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showPlatformMenu by remember { mutableStateOf(false) }
    val platformTapX = remember { mutableFloatStateOf(0f) }
    val platformAnchor = remember { ClickAnchoredPositionProvider(platformTapX) }
    // 当前分类模式与关键词（归类页的配置）。分类模式变化或关键词增删时，这里的类别列表随之变化。
    val classifySnapshot = classifyStore.snapshot()
    var showTidyConfirm by remember { mutableStateOf(false) }

    // 右上角加号的 popup：手动添加 / 识别短信。
    var showAddMenu by remember { mutableStateOf(false) }
    val addTapX = remember { mutableFloatStateOf(0f) }
    val addAnchor = remember { ClickAnchoredPositionProvider(addTapX) }
    val scope = rememberCoroutineScope()
    var smsBusy by remember { mutableStateOf(false) }
    // 识别短信：已授权则立即读最近 7 天短信并导入「未分类」；未授权先申请一次 READ_SMS。
    fun runSmsSync() {
        if (smsBusy) return
        scope.launch {
            smsBusy = true
            val result = runCatching { syncSmsPickups(context, pickups) }.getOrNull()
            smsBusy = false
            val message = when {
                result == null -> "读取短信失败"
                result.skipped > 0 -> "已读取最近 7 天短信，新识别 ${result.added} 个取件码，跳过 ${result.skipped} 条已导入过的短信"
                else -> "已读取最近 7 天短信，新识别 ${result.added} 个取件码"
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    val smsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            runSmsSync()
        } else {
            Toast.makeText(context, "未授权读取短信，无法识别取件码", Toast.LENGTH_SHORT).show()
        }
    }

    // 删除确认：勾过「本次打开不再提醒」后只在本进程内直接删除，不写盘。
    var pendingDelete by remember { mutableStateOf<PickupCode?>(null) }
    var rememberSkipDelete by remember { mutableStateOf(false) }
    var skipDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    // 已取件的剩余时间每分钟走一次，顺便把到期的件删掉。
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = System.currentTimeMillis()
            pickups.pruneExpired(now)
        }
    }

    fun openEditor(target: PickupCode?, defaultCategoryId: String) {
        editing = target
        draftCode = target?.code ?: ""
        draftCategoryId = target?.category ?: defaultCategoryId
        draftNote = target?.note ?: ""
        error = null
        showEditor = true
    }

    fun closeEditor() {
        showEditor = false
        editing = null
        error = null
        showPlatformMenu = false
        focusManager.clearFocus()
    }

    fun save() {
        val target = editing
        error = if (target == null) {
            pickups.add(draftCode, draftCategoryId, draftNote)
        } else {
            pickups.update(target, draftCode, draftCategoryId, draftNote)
        }
        if (error == null) closeEditor()
    }

    fun copy(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("取件码", code))
        Toast.makeText(context, "已复制取件码", Toast.LENGTH_SHORT).show()
    }

    fun requestDelete(item: PickupCode) {
        if (skipDeleteConfirm) {
            pickups.remove(item)
        } else {
            rememberSkipDelete = false
            pendingDelete = item
        }
    }

    fun confirmDelete() {
        val target = pendingDelete ?: return
        pickups.remove(target)
        if (rememberSkipDelete) skipDeleteConfirm = true
        pendingDelete = null
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(
                title = "取件码",
                en = "PICKUPS",
                scrollBehavior = scrollBehavior,
                // 标题栏右侧：加号左边是「整理」按钮（按当前归类设置重新分类全部取件码），
                // 加号弹出 popup，提供「手动添加」和「识别短信」两个选项。
                actions = {
                    // 与设置里「分类模式」同一颗图标（Category），示意按分类设置整理。
                    IconButton(onClick = { showTidyConfirm = true }) {
                        Icon(
                            imageVector = AppIcons.CategoryFilled,
                            modifier = Modifier.size(24.dp),
                            contentDescription = "整理取件码",
                            tint = if (endfield) ef.ink else colors.onSurface,
                        )
                    }
                    Box(Modifier.trackPressX(addTapX)) {
                        IconButton(onClick = { showAddMenu = true }) {
                            Icon(
                                imageVector = AppIcons.Add,
                                modifier = Modifier.size(24.dp),
                                contentDescription = "添加取件码",
                                tint = if (endfield) ef.ink else colors.onSurface,
                            )
                        }
                        OverlayListPopup(
                            show = showAddMenu,
                            popupPositionProvider = addAnchor,
                            onDismissRequest = { showAddMenu = false },
                        ) {
                            ListPopupColumn {
                                DropdownImpl(
                                    text = "手动添加",
                                    optionSize = 2,
                                    isSelected = false,
                                    index = 0,
                                    onSelectedIndexChange = {
                                        showAddMenu = false
                                        openEditor(null, classifySnapshot.defaultCategoryId)
                                    },
                                )
                                DropdownImpl(
                                    text = if (smsBusy) "识别短信…" else "识别短信",
                                    optionSize = 2,
                                    isSelected = false,
                                    index = 1,
                                    onSelectedIndexChange = {
                                        showAddMenu = false
                                        if (SmsPickup.hasPermission(context)) {
                                            runSmsSync()
                                        } else {
                                            smsLauncher.launch(SmsPickup.PERMISSION)
                                        }
                                    },
                                )
                            }
                        }
                    }
                },
            )

            if (pickups.codes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 100.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "还没有取件码\n点右上角的加号添加",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .appScrollBehavior(scrollBehavior),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 分组顺序：当前分类模式下的类别（出库方式：四个平台；地点：用户关键词）在前，
                    // 「未分类」始终最后；若某条取件码的分类已不在当前配置里（比如关键词被删了），
                    // 也给它一个分组，保证任何取件码都不会被藏起来。
                    val configured = classifySnapshot.allCategories
                    val configuredIds = configured.mapTo(HashSet()) { it.id }
                    val leftovers = pickups.codes
                        .map { it.category }
                        .distinct()
                        .filter { it !in configuredIds }
                        .map { PickupCategory(it, categoryTitle(classifySnapshot, it)) }
                    (configured + leftovers).forEach { category ->
                        val group = pickups.codes.filter { it.category == category.id }
                        if (group.isEmpty()) return@forEach
                        item(key = "header-${category.id}") {
                            PlatformHeader(title = category.title, count = group.size)
                        }
                        items(group, key = { it.code }) { item ->
                            PickupRow(
                                item = item,
                                now = now,
                                categoryTitle = categoryTitle(classifySnapshot, item.category),
                                onCopy = { copy(item.code) },
                                onEdit = { openEditor(item, item.category) },
                                onTogglePicked = { pickups.togglePicked(item) },
                                onDelete = { requestDelete(item) },
                            )
                        }
                    }
                }
            }
        }

    }


    AppBottomSheet(
        show = showEditor,
        title = if (editing != null) "编辑取件码" else "添加取件码",
        onDismissRequest = { closeEditor() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextField(
                value = draftCode,
                onValueChange = { value ->
                    if (value.length <= CODE_LIMIT) {
                        draftCode = value
                        error = null
                    }
                },
                label = "取件码，如 8-3-2048 或 010953",
                singleLine = true,
                cornerRadius = if (endfield) 0.dp else TextFieldDefaults.CornerRadius,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )

            // 下拉锚点必须和弹层在同一个布局节点里，否则菜单会从别处弹出。
            Box {
                val platformShape = if (endfield) {
                    CutCornerShape(bottomEnd = Ef.cutButton)
                } else {
                    RoundedCornerShape(16.dp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .trackPressX(platformTapX)
                        .clip(platformShape)
                        .then(if (endfield) Modifier.border(Ef.hairline, ef.rule, platformShape) else Modifier)
                        .background(if (endfield) ef.panel else colors.secondaryContainer)
                        .clickable { showPlatformMenu = true }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = categoryTitle(classifySnapshot, draftCategoryId),
                        style = MiuixTheme.textStyles.main,
                    )
                    Spacer(Modifier.weight(1f))
                    DropdownArrowEndAction(actionColor = colors.onSurfaceVariantSummary)
                }
                OverlayListPopup(
                    show = showPlatformMenu,
                    popupPositionProvider = platformAnchor,
                    onDismissRequest = { showPlatformMenu = false },
                ) {
                    ListPopupColumn {
                        // 出库方式模式：淘宝 / 拼多多 / 京东 / 抖音 / 未分类；
                        // 存放地点模式：用户配置的每个关键词各一个类别 + 未分类。
                        classifySnapshot.allCategories.forEachIndexed { index, category ->
                            DropdownImpl(
                                text = category.title,
                                optionSize = classifySnapshot.allCategories.size,
                                isSelected = category.id == draftCategoryId,
                                index = index,
                                onSelectedIndexChange = { selected ->
                                    draftCategoryId = classifySnapshot.allCategories[selected].id
                                    showPlatformMenu = false
                                },
                            )
                        }
                    }
                }
            }

            TextField(
                value = draftNote,
                onValueChange = { value ->
                    if (value.length <= NOTE_LIMIT) {
                        draftNote = value
                        error = null
                    }
                },
                label = "备注（选填，$NOTE_LIMIT 字以内）",
                singleLine = true,
                cornerRadius = if (endfield) 0.dp else TextFieldDefaults.CornerRadius,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )

            if (error != null) {
                Text(
                    text = error!!,
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.error,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // 与右侧主操作同一种按钮，两个键的尺寸才会一致。
                AppButton(
                    label = "取消",
                    onClick = { closeEditor() },
                    modifier = Modifier.weight(1f),
                )
                AppButton(
                    label = if (editing != null) "保存" else "添加",
                    onClick = { save() },
                    modifier = Modifier.weight(1f),
                    kind = AppButtonKind.Primary,
                )
            }
        }
    }

    AppDialog(
        show = pendingDelete != null,
        title = "删除取件码",
        summary = pendingDelete?.code,
        onDismissRequest = { pendingDelete = null },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { rememberSkipDelete = !rememberSkipDelete }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppCheckbox(
                    state = if (rememberSkipDelete) ToggleableState.On else ToggleableState.Off,
                    onClick = { rememberSkipDelete = !rememberSkipDelete },
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "本次打开不再提醒",
                    style = MiuixTheme.textStyles.body1,
                    color = colors.onSurface,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppTextButton(
                    label = "取消",
                    onClick = { pendingDelete = null },
                    modifier = Modifier.weight(1f),
                )
                AppButton(
                    label = "删除",
                    onClick = { confirmDelete() },
                    modifier = Modifier.weight(1f),
                    kind = AppButtonKind.Danger,
                )
            }
        }
    }

    // 整理确认：按下确定直接按当前分类模式的关键词重新分类全部取件码（现有分类会被覆盖）。
    AppDialog(
        show = showTidyConfirm,
        title = "确认整理取件码？",
        summary = "将按照自动分类设置整理取件码，现有分类信息将会丢失",
        onDismissRequest = { showTidyConfirm = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppButton(
                label = "取消",
                onClick = { showTidyConfirm = false },
                modifier = Modifier.weight(1f),
            )
            AppButton(
                label = "确定",
                onClick = {
                    showTidyConfirm = false
                    pickups.reclassify(classifyStore.snapshot())
                },
                modifier = Modifier.weight(1f),
                kind = AppButtonKind.Primary,
            )
        }
    }
}

/**
 * 取件码分类 id 的展示名：当前配置里有的类别用它的标题（地点类别保留用户原始写法）；
 * 已从配置里消失的旧类别按 id 推出一个名字兜底。
 */
private fun categoryTitle(snapshot: ClassifySnapshot, categoryId: String): String {
    snapshot.allCategories.firstOrNull { it.id == categoryId }?.let { return it.title }
    if (categoryId == PickupCategory.ID_UNCLASSIFIED) return PickupCategory.Unclassified.title
    if (PickupCategory.isLocationId(categoryId)) {
        return categoryId.removePrefix(PickupCategory.LOCATION_PREFIX)
    }
    return Platform.fromId(categoryId)?.title ?: categoryId
}

/**
 * 取件码页的分组标题行：「类别名 + 数量」在左，保持原有字号（Miuix body2 / Medium），
 * 不再带任何身份码入口（身份码只从底栏右侧的快捷入口打开）。
 * 类别名在出库方式模式下是平台名，在存放地点模式下是用户配置的地点关键词。
 */
@Composable
private fun PlatformHeader(title: String, count: Int) {
    val colors = MiuixTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariantSummary,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = count.toString(),
            style = MiuixTheme.textStyles.footnote2,
            color = colors.onSurfaceVariantSummary,
        )
    }
}
@Composable
private fun PickupRow(
    item: PickupCode,
    now: Long,
    categoryTitle: String,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onTogglePicked: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val actionTint = colors.onSurface.copy(alpha = 0.65f)

    AppCard(
        onClick = onCopy,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.code,
                    style = MiuixTheme.textStyles.title3,
                    color = if (item.picked) colors.onSurfaceVariantSummary else colors.onSurface,
                    textDecoration = if (item.picked) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (item.note.isEmpty()) categoryTitle else "$categoryTitle | ${item.note}",
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // 短信识别出的取件地点已默认填入备注（备注上限 20 字，超长会截断）；
                // 用户改过备注后，完整地点仍在下方单独一行显示，避免与备注重复。
                if (item.location.isNotEmpty() && item.note != item.location.take(NOTE_LIMIT)) {
                    Text(
                        text = item.location,
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (item.autoDeleteAt > 0L) {
                    Text(
                        text = remainingLabel(item.autoDeleteAt - now),
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onEdit, minWidth = 36.dp, minHeight = 36.dp) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = "编辑",
                        tint = actionTint,
                    )
                }
                IconButton(onClick = onTogglePicked, minWidth = 36.dp, minHeight = 36.dp) {
                    Icon(
                        imageVector = if (item.picked) AppIcons.Undo else AppIcons.Check,
                        contentDescription = if (item.picked) "标记为未取" else "标记为已取",
                        tint = actionTint,
                    )
                }
                IconButton(onClick = onDelete, minWidth = 36.dp, minHeight = 36.dp) {
                    Icon(
                        imageVector = AppIcons.Delete,
                        contentDescription = "删除",
                        tint = actionTint,
                    )
                }
            }
        }
    }
}

/** 剩余时间展示：天/小时/分钟，最多保留两个单位。 */
private fun remainingLabel(remaining: Long): String {
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        remaining >= day -> "将在${remaining / day}天${(remaining % day) / hour}小时后自动删除"
        remaining >= hour -> "将在${remaining / hour}小时后自动删除"
        else -> "将在${(remaining / minute).coerceAtLeast(1)}分钟后自动删除"
    }
}

private const val CODE_LIMIT = 24
private const val NOTE_LIMIT = 20
