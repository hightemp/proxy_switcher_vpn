package com.hightemp.proxy_switcher_vpn.ui.screens

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.data.local.ProxyEntity
import com.hightemp.proxy_switcher_vpn.i18n.asString
import com.hightemp.proxy_switcher_vpn.ui.viewmodel.RoutingAppRow
import com.hightemp.proxy_switcher_vpn.ui.viewmodel.RoutingCountryRow
import com.hightemp.proxy_switcher_vpn.ui.viewmodel.RoutingUiState
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainListRule
import com.hightemp.proxy_switcher_vpn.vpn.routing.DomainRuleParser
import com.hightemp.proxy_switcher_vpn.vpn.routing.RouteTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Callbacks of the routing screen; each change is saved, then the running VPN re-applies it. */
data class RoutingActions(
    val onBack: () -> Unit = {},
    val onEnabled: (Boolean) -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onShowSystemApps: (Boolean) -> Unit = {},
    val onAppTarget: (String, RouteTarget?) -> Unit = { _, _ -> },
    val onSaveList: (DomainListRule) -> Unit = {},
    val onDeleteList: (Long) -> Unit = {},
    val onMoveList: (Long, Boolean) -> Unit = { _, _ -> },
    val onCountryQuery: (String) -> Unit = {},
    val onCountryTarget: (String, RouteTarget?) -> Unit = { _, _ -> }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutingScreen(
    state: RoutingUiState,
    actions: RoutingActions,
    modifier: Modifier = Modifier
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pickerFor by remember { mutableStateOf<RoutingAppRow?>(null) }
    var countryPickerFor by remember { mutableStateOf<RoutingCountryRow?>(null) }
    var editing by remember { mutableStateOf<DomainListRule?>(null) }
    var deleting by remember { mutableStateOf<DomainListRule?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.routing_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            MasterSwitch(state, actions.onEnabled)
            if (state.rulesWithDeletedProxy > 0) {
                WarningBanner(stringResource(R.string.routing_deleted_warning, state.rulesWithDeletedProxy))
            }
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.routing_tab_apps)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.routing_tab_domains)) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(R.string.routing_tab_countries)) })
            }
            when (tab) {
                0 -> AppsTab(state, actions, onPick = { pickerFor = it })
                2 -> CountriesTab(state, actions, onPick = { countryPickerFor = it })
                else -> DomainsTab(
                    state = state,
                    onAdd = { editing = DomainListRule(0, "", true, RouteTarget.Direct, "") },
                    onEdit = { editing = it },
                    onDelete = { deleting = it },
                    onToggle = { list, enabled -> actions.onSaveList(list.copy(enabled = enabled)) },
                    onMove = actions.onMoveList
                )
            }
        }
    }

    pickerFor?.let { row ->
        TargetPickerDialog(
            title = stringResource(R.string.routing_target_title, row.label),
            current = row.target,
            allowDefault = true,
            forApps = true,
            state = state,
            onDismiss = { pickerFor = null },
            onPick = { target ->
                pickerFor = null
                actions.onAppTarget(row.packageName, target)
            }
        )
    }
    countryPickerFor?.let { row ->
        TargetPickerDialog(
            title = stringResource(R.string.routing_target_title, row.name),
            current = row.target,
            allowDefault = true,
            forApps = false,
            state = state,
            defaultLabel = stringResource(R.string.routing_target_off),
            onDismiss = { countryPickerFor = null },
            onPick = { target ->
                countryPickerFor = null
                actions.onCountryTarget(row.code, target)
            }
        )
    }
    editing?.let { list ->
        DomainListEditor(
            initial = list,
            state = state,
            onDismiss = { editing = null },
            onSave = { saved ->
                editing = null
                actions.onSaveList(saved)
            }
        )
    }
    deleting?.let { list ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.routing_list_delete_title, list.name)) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    actions.onDeleteList(list.id)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun MasterSwitch(state: RoutingUiState, onEnabled: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.diag_routing), style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (state.enabled) {
                    stringResource(R.string.diag_routing_active, state.activeRuleCount)
                } else {
                    stringResource(R.string.routing_enabled_body)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = state.enabled, onCheckedChange = onEnabled)
    }
}

@Composable
private fun WarningBanner(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun AppsTab(state: RoutingUiState, actions: RoutingActions, onPick: (RoutingAppRow) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.routing_apps_direct_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.query,
                    onValueChange = actions.onQuery,
                    label = { Text(stringResource(R.string.routing_apps_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.routing_apps_show_system), modifier = Modifier.weight(1f))
                    Switch(checked = state.showSystemApps, onCheckedChange = actions.onShowSystemApps)
                }
            }
        }
        when {
            state.appsLoading -> item { CenterNote(stringResource(R.string.routing_apps_loading)) }
            state.apps.isEmpty() -> item { CenterNote(stringResource(R.string.routing_apps_empty)) }
            else -> items(state.apps, key = { it.packageName }) { row ->
                AppRow(row = row, state = state, onClick = { onPick(row) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun AppRow(row: RoutingAppRow, state: RoutingUiState, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(row.packageName, row.installed)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(row.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (row.installed) row.packageName else stringResource(R.string.routing_app_not_installed),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TargetChip(target = row.target, state = state, forApps = true, onClick = onClick)
    }
}

@Composable
private fun AppIcon(packageName: String, installed: Boolean) {
    val context = LocalContext.current
    var icon by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packageName, installed) {
        icon = if (installed) {
            withContext(Dispatchers.IO) {
                try {
                    context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96).asImageBitmap()
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            }
        } else {
            null
        }
    }
    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
        val bitmap = icon
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(36.dp))
        } else {
            Icon(Icons.Default.Android, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CountriesTab(state: RoutingUiState, actions: RoutingActions, onPick: (RoutingCountryRow) -> Unit) {
    val uriHandler = LocalUriHandler.current
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.routing_countries_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.routing_countries_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { uriHandler.openUri(DB_IP_URL) }
                )
                OutlinedTextField(
                    value = state.countryQuery,
                    onValueChange = actions.onCountryQuery,
                    label = { Text(stringResource(R.string.routing_countries_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        items(state.countries, key = { it.code }) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(row) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(flagEmoji(row.code), style = MaterialTheme.typography.titleLarge)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(row.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = if (row.extendedDomains) {
                            row.code + " · " + stringResource(R.string.routing_country_extended)
                        } else {
                            row.code
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (row.target == null) {
                    AssistChip(onClick = { onPick(row) }, label = { Text(stringResource(R.string.routing_target_off)) })
                } else {
                    TargetChip(target = row.target, state = state, forApps = false, onClick = { onPick(row) })
                }
            }
            HorizontalDivider()
        }
    }
}

/** Regional indicator symbols render as the country flag on most devices. */
private fun flagEmoji(code: String): String =
    code.uppercase().filter { it in 'A'..'Z' }.map { char -> String(Character.toChars(0x1F1E6 + (char - 'A'))) }.joinToString("")

private const val DB_IP_URL = "https://db-ip.com"

@Composable
private fun DomainsTab(
    state: RoutingUiState,
    onAdd: () -> Unit,
    onEdit: (DomainListRule) -> Unit,
    onDelete: (DomainListRule) -> Unit,
    onToggle: (DomainListRule, Boolean) -> Unit,
    onMove: (Long, Boolean) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.routing_lists_order_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = onAdd) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(stringResource(R.string.routing_lists_add))
                }
            }
        }
        if (state.domainLists.isEmpty()) {
            item { CenterNote(stringResource(R.string.routing_lists_empty)) }
        }
        items(state.domainLists, key = { it.id }) { list ->
            val parsed = remember(list.rules) { DomainRuleParser.parse(list.rules) }
            val ruleCount = parsed.domains.size + parsed.suffixes.size + parsed.keywords.size + parsed.regexes.size
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(list.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (parsed.isUsable) {
                                stringResource(R.string.routing_list_summary, ruleCount)
                            } else {
                                stringResource(R.string.routing_list_errors, parsed.errors.size)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (parsed.isUsable) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    Switch(checked = list.enabled, onCheckedChange = { onToggle(list, it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TargetChip(target = list.target, state = state, forApps = false, onClick = { onEdit(list) })
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { onMove(list.id, true) }) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.routing_list_move_up))
                    }
                    IconButton(onClick = { onMove(list.id, false) }) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.routing_list_move_down))
                    }
                    IconButton(onClick = { onEdit(list) }) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.routing_list_edit_title))
                    }
                    IconButton(onClick = { onDelete(list) }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun TargetChip(target: RouteTarget?, state: RoutingUiState, forApps: Boolean, onClick: () -> Unit) {
    val deleted = state.isDeleted(target)
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = targetLabel(target, state, forApps),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp)
            )
        },
        colors = if (deleted) {
            AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                labelColor = MaterialTheme.colorScheme.onErrorContainer
            )
        } else {
            AssistChipDefaults.assistChipColors()
        }
    )
}

@Composable
private fun targetLabel(target: RouteTarget?, state: RoutingUiState, forApps: Boolean): String = when (target) {
    null -> stringResource(R.string.routing_target_default)
    RouteTarget.Direct -> stringResource(if (forApps) R.string.routing_target_direct_app else R.string.routing_target_direct)
    RouteTarget.Block -> stringResource(R.string.routing_target_block)
    is RouteTarget.Proxy -> state.proxies.firstOrNull { it.id == target.proxyId }?.displayName()
        ?: stringResource(R.string.routing_target_proxy_deleted)
}

private fun ProxyEntity.displayName(): String = label?.takeIf { it.isNotBlank() } ?: "$host:$port"

@Composable
private fun TargetPickerDialog(
    title: String,
    current: RouteTarget?,
    allowDefault: Boolean,
    forApps: Boolean,
    state: RoutingUiState,
    onDismiss: () -> Unit,
    onPick: (RouteTarget?) -> Unit,
    defaultLabel: String = stringResource(R.string.routing_target_default)
) {
    val options = buildList<Pair<RouteTarget?, String>> {
        if (allowDefault) add(null to defaultLabel)
        add(RouteTarget.Direct to stringResource(if (forApps) R.string.routing_target_direct_app else R.string.routing_target_direct))
        state.proxies.forEach { proxy ->
            val group = proxy.groupName?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            add(RouteTarget.Proxy(proxy.id) to proxy.displayName() + group)
        }
        if (current is RouteTarget.Proxy && state.isDeleted(current)) {
            add(current to stringResource(R.string.routing_target_proxy_deleted))
        }
        add(RouteTarget.Block to stringResource(R.string.routing_target_block))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (target, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = target == current, onClick = { onPick(target) })
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = target == current, onClick = { onPick(target) })
                        Text(
                            text = label,
                            color = if (state.isDeleted(target)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun DomainListEditor(
    initial: DomainListRule,
    state: RoutingUiState,
    onDismiss: () -> Unit,
    onSave: (DomainListRule) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var rules by remember { mutableStateOf(initial.rules) }
    var target by remember { mutableStateOf(initial.target) }
    var picking by remember { mutableStateOf(false) }
    val parsed = remember(rules) { DomainRuleParser.parse(rules) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initial.id == 0L) R.string.routing_list_new_title else R.string.routing_list_edit_title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.routing_list_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.routing_list_target), modifier = Modifier.weight(1f))
                    TargetChip(target = target, state = state, forApps = false, onClick = { picking = true })
                }
                OutlinedTextField(
                    value = rules,
                    onValueChange = { rules = it },
                    label = { Text(stringResource(R.string.routing_list_rules)) },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    minLines = 5,
                    isError = !parsed.isUsable,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.routing_list_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                parsed.errors.take(MAX_SHOWN_ERRORS).forEach { error ->
                    Text(error.message.asString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (parsed.errors.size > MAX_SHOWN_ERRORS) {
                    Text(
                        stringResource(R.string.routing_list_errors, parsed.errors.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(initial.copy(name = name.trim(), rules = rules, target = target)) }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )

    if (picking) {
        TargetPickerDialog(
            title = stringResource(R.string.routing_list_target),
            current = target,
            allowDefault = false,
            forApps = false,
            state = state,
            onDismiss = { picking = false },
            onPick = { picked ->
                picking = false
                if (picked != null) target = picked
            }
        )
    }
}

@Composable
private fun CenterNote(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val MAX_SHOWN_ERRORS = 5
