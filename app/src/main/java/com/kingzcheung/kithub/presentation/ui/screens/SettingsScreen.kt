package com.kingzcheung.kithub.presentation.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kingzcheung.kithub.LocalStrings
import com.kingzcheung.kithub.data.store.AppLanguage
import com.kingzcheung.kithub.data.store.ThemeMode
import com.kingzcheung.kithub.data.store.ThemeColor
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.kingzcheung.kithub.presentation.ui.components.CollapsingGlassTopBar
import com.kingzcheung.kithub.presentation.ui.components.GlassTopBarExpandedHeight
import com.kingzcheung.kithub.presentation.ui.components.rememberGlassLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kingzcheung.kithub.presentation.viewmodel.AppSettings
import com.kingzcheung.kithub.presentation.viewmodel.AuthViewModel
import com.kingzcheung.kithub.presentation.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onLogout: () -> Unit = {},
    authViewModel: AuthViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val listBackdrop = rememberGlassLayerBackdrop(MaterialTheme.colorScheme.background)
    val settings by settingsViewModel.settings.collectAsState()
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showThemeColorDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCodeOptionsDialog by remember { mutableStateOf(false) }
    
    val topBarHeight = with(density) { WindowInsets.statusBars.getTop(density).toDp() } + GlassTopBarExpandedHeight
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(listBackdrop)
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                .padding(top = 0.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = topBarHeight,
                end = 16.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SettingsSectionHeader(title = strings.getGeneral(context))
            }
            
            item {
                SettingsGroupCard {
                    SettingsItemClickable(
                        icon = Icons.Default.Palette,
                        title = strings.getTheme(context),
                        subtitle = getThemeDisplayText(settings.themeMode, context, strings),
                        onClick = { showThemeDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsItemClickable(
                        icon = Icons.Default.ColorLens,
                        title = strings.getThemeColor(context),
                        subtitle = strings.getThemeColorName(context, settings.themeColor),
                        onClick = { showThemeColorDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsItemClickable(
                        icon = Icons.Default.Language,
                        title = strings.getLanguage(context),
                        subtitle = getLanguageDisplayText(settings.appLanguage, context, strings),
                        onClick = { showLanguageDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsItemClickable(
                        icon = Icons.Default.Code,
                        title = strings.getCodeOptions(context),
                        subtitle = strings.getCodeOptionsSubtitle(context),
                        onClick = { showCodeOptionsDialog = true }
                    )
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SettingsSectionHeader(title = strings.getAccount(context))
            }
            
            item {
                SettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Person, contentDescription = strings.getAccount(context))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.getGithubAccount(context),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = strings.getLoggedIn(context),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLogoutDialog = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = strings.getLogout(context),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.getLogout(context),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                SettingsSectionHeader(title = strings.getAbout(context))
            }
            
            item {
                SettingsGroupCard {
                    SettingsItemClickable(
                        icon = Icons.Default.Code,
                        title = strings.getSourceCode(context),
                        subtitle = strings.getViewOnGithub(context),
                        onClick = { openUrl(context, "https://github.com/kingzcheung/kithub") }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsItemClickable(
                        icon = Icons.Default.BugReport,
                        title = strings.getReportBug(context),
                        subtitle = strings.getSubmitIssue(context),
                        onClick = { openUrl(context, "https://github.com/kingzcheung/kithub/issues") }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    SettingsItemClickable(
                        icon = Icons.Default.Info,
                        title = strings.getGithubApiDocs(context),
                        subtitle = strings.getRestApiDocs(context),
                        onClick = { openUrl(context, "https://docs.github.com/en/rest") }
                    )
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.getVersion(context, "1.0.0"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 可折叠大标题玻璃顶栏：下滑收缩、紧凑条吸附顶部
        CollapsingGlassTopBar(
            modifier = Modifier.align(Alignment.TopStart),
            backdrop = listBackdrop,
            scrollBehavior = topAppBarScrollBehavior,
            title = { Text(strings.getSettings(context)) }
        )
    }
    
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(strings.getLogoutConfirmTitle(context)) },
            text = { Text(strings.getLogoutConfirmMessage(context)) },
            confirmButton = {
                Button(
                    onClick = {
                        authViewModel.logout()
                        onLogout()
                        showLogoutDialog = false
                    }
                ) {
                    Text(strings.getLogout(context))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(strings.getCancel(context))
                }
            }
        )
    }
    
    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentTheme = settings.themeMode,
            onThemeSelected = { mode ->
                settingsViewModel.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
            context = context,
            strings = strings
        )
    }
    
    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = settings.appLanguage,
            onLanguageSelected = { lang ->
                showLanguageDialog = false
                if (lang != settings.appLanguage) {
                    // 写完后重建 Activity，让 attachBaseContext 用新语言包装上下文
                    val activity = context as? android.app.Activity
                    settingsViewModel.setAppLanguage(lang) { activity?.recreate() }
                }
            },
            onDismiss = { showLanguageDialog = false },
            context = context,
            strings = strings
        )
    }
    
    if (showCodeOptionsDialog) {
        CodeOptionsDialog(
            currentSettings = settings,
            onWrapChanged = { settingsViewModel.setCodeWrap(it) },
            onLineNumbersChanged = { settingsViewModel.setCodeLineNumbers(it) },
            onDismiss = { showCodeOptionsDialog = false },
            context = context,
            strings = strings
        )
    }
    
    if (showThemeColorDialog) {
        ThemeColorSelectionDialog(
            currentColor = settings.themeColor,
            onColorSelected = { color ->
                settingsViewModel.setThemeColor(color)
                showThemeColorDialog = false
            },
            onDismiss = { showThemeColorDialog = false },
            context = context,
            strings = strings
        )
    }
}

@Composable
fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun SettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Column(content = content)
    }
}

@Composable
fun SettingsItemClickable(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ThemeSelectionDialog(
    currentTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
    context: Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    val modes = ThemeMode.values()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.getTheme(context)) },
        text = {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                modes.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = mode == currentTheme,
                        onClick = { onThemeSelected(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = modes.size
                        ),
                        label = {
                            Text(
                                text = getThemeDisplayText(mode, context, strings),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.getDone(context))
            }
        }
    )
}

@Composable
fun LanguageSelectionDialog(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
    context: Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.getLanguage(context)) },
        text = {
            Column {
                // 展示顺序：先具体语言，"跟随系统"放最后
                val orderedLanguages = listOf(
                    AppLanguage.ENGLISH,
                    AppLanguage.CHINESE,
                    AppLanguage.CHINESE_TRADITIONAL_HK,
                    AppLanguage.CHINESE_TRADITIONAL_TW,
                    AppLanguage.JAPANESE,
                    AppLanguage.KOREAN,
                    AppLanguage.SYSTEM
                )
                orderedLanguages.forEach { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = (lang == currentLanguage),
                                onClick = { onLanguageSelected(lang) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (lang == currentLanguage),
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = getLanguageDisplayText(lang, context, strings),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.getDone(context))
            }
        }
    )
}

@Composable
fun CodeOptionsDialog(
    currentSettings: AppSettings,
    onWrapChanged: (Boolean) -> Unit,
    onLineNumbersChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    context: Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    var wrap by remember { mutableStateOf(currentSettings.codeWrap) }
    var lineNumbers by remember { mutableStateOf(currentSettings.codeLineNumbers) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.getCodeOptions(context)) },
        text = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            wrap = !wrap
                            onWrapChanged(wrap)
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = wrap,
                        onCheckedChange = {
                            wrap = it
                            onWrapChanged(it)
                        }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.getWordWrap(context),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            lineNumbers = !lineNumbers
                            onLineNumbersChanged(lineNumbers)
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = lineNumbers,
                        onCheckedChange = {
                            lineNumbers = it
                            onLineNumbersChanged(it)
                        }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.getLineNumbers(context),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.getDone(context))
            }
        }
    )
}

@Composable
fun ThemeColorSelectionDialog(
    currentColor: ThemeColor,
    onColorSelected: (ThemeColor) -> Unit,
    onDismiss: () -> Unit,
    context: Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.getThemeColor(context)) },
        text = {
            // 固定 4 列 2 行，行内 SpaceEvenly 居中
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val allColors = ThemeColor.values().toList()
                var rowStart = 0
                while (rowStart < allColors.size) {
                    val rowColors = allColors.subList(rowStart, minOf(rowStart + 4, allColors.size))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowColors.forEach { color ->
                            ThemeSwatchItem(
                                color = color,
                                selected = color == currentColor,
                                onClick = { onColorSelected(color) },
                                context = context,
                                strings = strings
                            )
                        }
                    }
                    rowStart += 4
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.getDone(context))
            }
        }
    )
}

@Composable
private fun ThemeSwatchItem(
    color: ThemeColor,
    selected: Boolean,
    onClick: () -> Unit,
    context: Context,
    strings: com.kingzcheung.kithub.util.Strings
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            // 选中环：未选中时透明占位保持对齐
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .border(
                        width = 2.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .then(
                        if (color == ThemeColor.DYNAMIC) {
                            Modifier.background(Brush.sweepGradient(DYNAMIC_SWATCH_COLORS))
                        } else {
                            Modifier.background(color.seedColor)
                        }
                    )
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = strings.getThemeColorName(context, color),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val DYNAMIC_SWATCH_COLORS = listOf(
    Color(0xFFC44E52), Color(0xFFC87F42), Color(0xFFC9A24B), Color(0xFF5F9E62),
    Color(0xFF4C9A8E), Color(0xFF4E79A7), Color(0xFF7E6BA8), Color(0xFFB56587),
    Color(0xFFC44E52)
)


fun getThemeDisplayText(mode: ThemeMode, context: Context, strings: com.kingzcheung.kithub.util.Strings): String {
    return when (mode) {
        ThemeMode.LIGHT -> strings.getLight(context)
        ThemeMode.DARK -> strings.getDark(context)
        ThemeMode.SYSTEM -> strings.getFollowSystem(context)
    }
}

fun getLanguageDisplayText(lang: AppLanguage, context: Context, strings: com.kingzcheung.kithub.util.Strings): String {
    return when (lang) {
        AppLanguage.ENGLISH -> strings.getEnglish(context)
        AppLanguage.CHINESE -> strings.getChinese(context)
        AppLanguage.CHINESE_TRADITIONAL_HK -> strings.getChineseTraditionalHK(context)
        AppLanguage.CHINESE_TRADITIONAL_TW -> strings.getChineseTraditionalTW(context)
        AppLanguage.JAPANESE -> strings.getJapanese(context)
        AppLanguage.KOREAN -> strings.getKorean(context)
        AppLanguage.SYSTEM -> strings.getFollowSystem(context)
    }
}

fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    context.startActivity(intent)
}