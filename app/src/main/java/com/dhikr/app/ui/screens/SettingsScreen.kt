package com.dhikr.app.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShortText
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhikr.app.BuildConfig
import com.dhikr.app.data.AdhkarPeriod
import com.dhikr.app.data.DhikrLimits
import com.dhikr.app.data.REMINDER_PERIODS
import com.dhikr.app.data.TasbeehTheme
import com.dhikr.app.data.ThemeMode
import com.dhikr.app.data.VibrationStrength
import com.dhikr.app.data.isReminderEnabled
import com.dhikr.app.data.reminderMinute
import com.dhikr.app.ui.DhikrViewModel
import com.dhikr.app.ui.components.ConfirmDialog
import com.dhikr.app.ui.components.DhikrTopBar
import com.dhikr.app.ui.components.ReminderTimePickerDialog
import com.dhikr.app.ui.components.SectionCard
import com.dhikr.app.ui.components.TargetPickerDialog
import com.dhikr.app.update.CheckOutcome
import com.dhikr.app.update.UpdateManager
import com.dhikr.app.update.UpdateState
import com.dhikr.app.util.ArabicText
import com.dhikr.app.util.HijriDate
import com.dhikr.app.util.HijriDateInfo
import com.dhikr.app.util.Occasions
import com.dhikr.app.util.UpcomingOccasion

/** Short feedback form opened from Settings → تواصل معنا. */
internal const val CONTACT_FORM_URL = "https://forms.gle/6jvRKBXp6rBVhTg69"

@Composable
fun SettingsScreen(
    viewModel: DhikrViewModel,
    isDark: Boolean,
    onOpenThemes: () -> Unit,
    onMessage: (String) -> Unit
) {
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val settings = settingsState ?: return
    val active by viewModel.active.collectAsStateWithLifecycle()
    val updateManager = viewModel.graph.updateManager
    val updateState by updateManager.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDefaultTarget by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }
    // Reminder flows: time picker, notification-permission rationale and the "denied" explanation.
    var timePickerPeriod by rememberSaveable { mutableStateOf<String?>(null) }
    var rationalePeriod by rememberSaveable { mutableStateOf<String?>(null) }
    var deniedPeriod by rememberSaveable { mutableStateOf<String?>(null) }
    var awaitingPermissionPeriod by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingAfterSettingsPeriod by rememberSaveable { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val key = awaitingPermissionPeriod
        awaitingPermissionPeriod = null
        val period = AdhkarPeriod.fromKeyOrNull(key)
        if (period != null) {
            if (granted) {
                viewModel.setReminderEnabled(period, true) {
                    onMessage(
                        "تم تفعيل ${reminderTitle(period)} يوميًا الساعة ${ArabicText.formatTimeOfDay(settings.reminderMinute(period))}"
                    )
                }
            } else {
                deniedPeriod = key
            }
        }
    }

    // Coming back from the system notification settings after granting the permission: switch the
    // reminder on automatically so the user does not have to repeat the toggle.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val key = pendingAfterSettingsPeriod ?: return@LifecycleEventEffect
        pendingAfterSettingsPeriod = null
        val period = AdhkarPeriod.fromKeyOrNull(key) ?: return@LifecycleEventEffect
        if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            viewModel.setReminderEnabled(period, true) {
                onMessage(
                    "تم تفعيل ${reminderTitle(period)} يوميًا الساعة ${ArabicText.formatTimeOfDay(settings.reminderMinute(period))}"
                )
            }
        }
    }

    val onReminderToggle: (AdhkarPeriod, Boolean) -> Unit = { period, enabled ->
        if (!enabled) {
            viewModel.setReminderEnabled(period, false) {
                onMessage("تم إيقاف ${reminderTitle(period)}")
            }
        } else {
            val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            when {
                needsRuntimePermission -> rationalePeriod = period.key
                !NotificationManagerCompat.from(context).areNotificationsEnabled() -> deniedPeriod = period.key
                else -> viewModel.setReminderEnabled(period, true) {
                    onMessage(
                        "تم تفعيل ${reminderTitle(period)} يوميًا الساعة ${ArabicText.formatTimeOfDay(settings.reminderMinute(period))}"
                    )
                }
            }
        }
    }

    // Spacing system for the whole page:
    //  • page inset 16dp, card inner inset 16dp, divider inset 16dp;
    //  • every row is at least 64dp tall with 12dp vertical padding (comfortable touch target);
    //  • label → card 10dp, card → next label 26dp, footnote 8dp under its card.
    Column(modifier = Modifier.fillMaxSize()) {
        DhikrTopBar(title = "الإعدادات")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ── Appearance ─────────────────────────────────────────────────────
            SettingsSectionLabel("المظهر", top = 0.dp)
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.SettingsBrightness,
                    title = "وضع الألوان",
                    subtitle = when (settings.themeMode) {
                        ThemeMode.LIGHT -> "الواجهة فاتحة دائمًا"
                        ThemeMode.DARK -> "الواجهة داكنة دائمًا"
                        ThemeMode.SYSTEM -> "يتبع إعداد الوضع الداكن في الجهاز"
                    }
                )
                Spacer(Modifier.height(2.dp))
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    val modes = listOf(
                        ThemeMode.LIGHT to Icons.Rounded.LightMode,
                        ThemeMode.DARK to Icons.Rounded.DarkMode,
                        ThemeMode.SYSTEM to Icons.Rounded.SettingsBrightness
                    )
                    modes.forEachIndexed { index, (mode, icon) ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            icon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        ) {
                            Text(mode.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SettingsDivider()
                SettingsNavigationRow(
                    icon = Icons.Rounded.Palette,
                    title = "ثيم المسبحة",
                    subtitle = settings.tasbeehTheme.title,
                    onClick = onOpenThemes
                )
            }

            // ── Interaction ────────────────────────────────────────────────────
            SettingsSectionLabel("التفاعل")
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = "الاهتزاز عند كل ذكر",
                    subtitle = "اهتزاز مع كل ضغطة على المسبحة",
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { viewModel.setVibrationEnabled(it) }
                )
                if (settings.vibrationEnabled) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "قوة الاهتزاز",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        val strengths = VibrationStrength.entries
                        strengths.forEachIndexed { index, strength ->
                            SegmentedButton(
                                selected = settings.vibrationStrength == strength,
                                onClick = { viewModel.setVibrationStrength(strength) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = strengths.size)
                            ) {
                                Text(strength.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "صوت النقر",
                    subtitle = "نقرة صوتية هادئة مع كل ذكر (مغلقة افتراضيًا)",
                    checked = settings.soundEnabled,
                    onCheckedChange = { viewModel.setSoundEnabled(it) }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Rounded.Celebration,
                    title = "اهتزاز بلوغ الهدف",
                    subtitle = "تنبيه مزدوج عند الوصول إلى العدد المستهدف",
                    checked = settings.goalHapticEnabled && settings.vibrationEnabled,
                    enabled = settings.vibrationEnabled,
                    onCheckedChange = { viewModel.setGoalHapticEnabled(it) }
                )
            }

            // ── Reminders ──────────────────────────────────────────────────────
            SettingsSectionLabel("التذكيرات")
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                REMINDER_PERIODS.forEachIndexed { index, period ->
                    if (index > 0) SettingsDivider()
                    val enabled = settings.isReminderEnabled(period)
                    val minute = settings.reminderMinute(period)
                    SettingsSwitchRow(
                        icon = if (period == AdhkarPeriod.MORNING) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                        title = reminderTitle(period),
                        subtitle = if (enabled) {
                            "يصلك تنبيه يومي في الوقت المحدد"
                        } else {
                            "مغلق — فعّله ليصلك تنبيه يومي"
                        },
                        checked = enabled,
                        onCheckedChange = { onReminderToggle(period, it) },
                        switchTestTag = "reminder_switch_${period.key}"
                    )
                    if (enabled) {
                        ReminderTimeRow(
                            timeLabel = "يوميًا الساعة ${ArabicText.formatTimeOfDay(minute)}",
                            onClick = { timePickerPeriod = period.key },
                            modifier = Modifier.testTag("reminder_time_${period.key}")
                        )
                    }
                }
            }
            SettingsFootnote("تذكيرات محلية تعمل دون إنترنت، ويفتح الضغط عليها الورد المحدد مباشرة.")

            // ── Display ────────────────────────────────────────────────────────
            SettingsSectionLabel("العرض في المسبحة")
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsSwitchRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "إظهار التاريخ الهجري",
                    subtitle = "تقويم أم القرى، مخفي افتراضيًا",
                    checked = settings.showHijriDate,
                    onCheckedChange = { viewModel.setShowHijriDate(it) }
                )
                if (settings.showHijriDate) {
                    HijriPreview(offsetDays = settings.hijriOffsetDays)
                    HijriOffsetStepper(
                        offset = settings.hijriOffsetDays,
                        onDecrease = { viewModel.adjustHijriOffset(-1) },
                        onIncrease = { viewModel.adjustHijriOffset(1) },
                        onReset = { viewModel.resetHijriOffset() }
                    )
                }
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.AutoMirrored.Rounded.ShortText,
                    title = "إظهار عنوان الذكر",
                    subtitle = if (settings.showTitle) {
                        val currentTitle = active.title.trim()
                        if (currentTitle.isEmpty()) {
                            "مفعّل — أضف عنوانًا من أعلى المسبحة"
                        } else {
                            "يظهر حاليًا: $currentTitle"
                        }
                    } else {
                        "مستقل عن التاريخ، مخفي افتراضيًا"
                    },
                    checked = settings.showTitle,
                    onCheckedChange = { viewModel.setShowTitle(it) }
                )
            }

            // ── Counting ───────────────────────────────────────────────────────
            SettingsSectionLabel("العدّ")
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsNavigationRow(
                    icon = Icons.Rounded.Flag,
                    title = "الهدف الافتراضي للذكر الجديد",
                    subtitle = when (val target = settings.defaultTarget) {
                        null -> "بلا عدد مستهدف"
                        else -> ArabicText.formatNumber(target)
                    },
                    onClick = { showDefaultTarget = true },
                    modifier = Modifier.testTag("settings_default_target")
                )
            }

            // ── Updates ────────────────────────────────────────────────────────
            SettingsSectionLabel("التحديثات")
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsNavigationRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "التحقق من التحديثات",
                    subtitle = when (updateState) {
                        is UpdateState.Checking -> "جارٍ التحقق من وجود إصدار جديد…"
                        is UpdateState.Downloading -> "جارٍ تنزيل التحديث…"
                        is UpdateState.ReadyToInstall -> "التحديث جاهز للتثبيت"
                        else -> "الإصدار الحالي ${ArabicText.toArabicDigits(BuildConfig.VERSION_NAME)} • يُفحص تلقائيًا عند فتح التطبيق"
                    },
                    onClick = {
                        updateManager.checkNow { outcome ->
                            when (outcome) {
                                CheckOutcome.UP_TO_DATE -> onMessage("أنت تستخدم أحدث إصدار")
                                CheckOutcome.AVAILABLE -> Unit // the update dialog opens on its own
                                CheckOutcome.FAILED -> onMessage(UpdateManager.MESSAGE_CHECK_FAILED)
                            }
                        }
                    }
                )
            }

            // ── Contact ────────────────────────────────────────────────────────
            SettingsSectionLabel("تواصل معنا")
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsNavigationRow(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = "إرسال ملاحظة أو اقتراح",
                    subtitle = "نموذج قصير لمساعدتنا على تطوير التطبيق",
                    onClick = {
                        if (!openContactForm(context)) onMessage("تعذّر فتح المتصفح")
                    },
                    modifier = Modifier.testTag("settings_contact")
                )
            }

            // ── Data & about ───────────────────────────────────────────────────
            SettingsSectionLabel("البيانات")
            SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsNavigationRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "إعادة ضبط الإعدادات",
                    subtitle = "يعيد كل الإعدادات إلى الوضع الافتراضي فقط",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = { showResetConfirm = true }
                )
            }

            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ذِكْر • الإصدار ${ArabicText.toArabicDigits(BuildConfig.VERSION_NAME)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "بياناتك محفوظة على جهازك فقط • لا يُستخدم الإنترنت إلا للتحقق من التحديثات",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showDefaultTarget) {
        TargetPickerDialog(
            currentTarget = settings.defaultTarget,
            onDismiss = { showDefaultTarget = false },
            onConfirm = { target ->
                showDefaultTarget = false
                viewModel.setDefaultTarget(target)
                onMessage(
                    if (target == null) "تم تعيين الهدف الافتراضي: بلا هدف"
                    else "تم تعيين الهدف الافتراضي: ${ArabicText.formatNumber(target)}"
                )
            }
        )
    }

    if (showResetConfirm) {
        ConfirmDialog(
            title = "إعادة ضبط الإعدادات؟",
            message = "ستعود كل الإعدادات إلى قيمتها الافتراضية (المظهر، الثيم، الاهتزاز، الصوت، التاريخ، العنوان، الهدف الافتراضي، وتذكيرات الأذكار).\n\nلن تتأثر الجلسات المحفوظة في السجل ولا العداد الحالي.",
            confirmLabel = "إعادة الضبط",
            icon = Icons.Rounded.RestartAlt,
            destructive = true,
            onConfirm = {
                showResetConfirm = false
                viewModel.resetSettings { onMessage("تمت إعادة ضبط الإعدادات") }
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    timePickerPeriod?.let { key ->
        val period = AdhkarPeriod.fromKeyOrNull(key)
        if (period != null) {
            ReminderTimePickerDialog(
                title = "وقت تذكير ${period.title}",
                subtitle = "اختر الوقت الذي يصلك فيه التنبيه يوميًا.",
                initialMinute = settings.reminderMinute(period),
                onDismiss = { timePickerPeriod = null },
                onConfirm = { minute ->
                    timePickerPeriod = null
                    viewModel.setReminderMinute(period, minute)
                    onMessage("تم ضبط وقت التذكير: ${ArabicText.formatTimeOfDay(minute)}")
                }
            )
        }
    }

    rationalePeriod?.let { key ->
        val period = AdhkarPeriod.fromKeyOrNull(key)
        if (period != null) {
            ConfirmDialog(
                title = "السماح بالإشعارات؟",
                message = "ليصلك ${reminderTitle(period)} في وقته نحتاج إذن عرض الإشعارات.\n\nيستخدم التطبيق الإشعارات لهذا التذكير فقط، ولا يرسل أي شيء آخر.",
                confirmLabel = "متابعة",
                icon = Icons.Rounded.NotificationsActive,
                onConfirm = {
                    rationalePeriod = null
                    awaitingPermissionPeriod = key
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onDismiss = { rationalePeriod = null }
            )
        }
    }

    deniedPeriod?.let { key ->
        val period = AdhkarPeriod.fromKeyOrNull(key)
        if (period != null) {
            ConfirmDialog(
                title = "الإشعارات غير مسموحة",
                message = "لم يُسمح للتطبيق بعرض الإشعارات، لذلك لن يصل ${reminderTitle(period)}.\n\nيمكنك تفعيلها من إعدادات التطبيق ← الإشعارات، ثم العودة لتشغيل التذكير.",
                confirmLabel = "فتح الإعدادات",
                dismissLabel = "لاحقًا",
                icon = Icons.Rounded.NotificationsOff,
                onConfirm = {
                    deniedPeriod = null
                    pendingAfterSettingsPeriod = key
                    openNotificationSettings(context)
                },
                onDismiss = { deniedPeriod = null }
            )
        }
    }
}

private fun reminderTitle(period: AdhkarPeriod): String = when (period) {
    AdhkarPeriod.MORNING -> "تذكير أذكار الصباح"
    AdhkarPeriod.EVENING -> "تذكير أذكار المساء"
    AdhkarPeriod.MISCELLANEOUS -> ""
}

private fun openNotificationSettings(context: Context) {
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        details
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(details)
    }
}

private fun openContactForm(context: Context): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_FORM_URL)))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private data class HijriPreviewState(val info: HijriDateInfo, val occasion: UpcomingOccasion?)

@Composable
private fun HijriPreview(offsetDays: Int) {
    val state by produceState(
        initialValue = HijriPreviewState(HijriDate.today(offsetDays), Occasions.upcoming(offsetDays)),
        key1 = offsetDays
    ) {
        while (true) {
            value = HijriPreviewState(HijriDate.today(offsetDays), Occasions.upcoming(offsetDays))
            kotlinx.coroutines.delay(60_000L)
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 2.dp, bottom = 10.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "معاينة التاريخ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = HijriDate.format(state.info),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            val occasion = state.occasion
            if (occasion != null) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f))
                )
                Spacer(Modifier.height(10.dp))
                // Small, quiet line under the date: how many days are left until the next occasion.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassEmpty,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = Occasions.label(occasion),
                        modifier = Modifier.testTag("hijri_occasion"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun HijriOffsetStepper(
    offset: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onReset: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "تعديل اليوم يدويًا",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        offset == 0 -> "مطابق لتقويم أم القرى"
                        offset == 1 -> "متقدّم يومًا واحدًا"
                        offset == 2 -> "متقدّم يومين"
                        offset > 2 -> "متقدّم ${ArabicText.formatNumber(offset)} أيام"
                        offset == -1 -> "متأخر يومًا واحدًا"
                        offset == -2 -> "متأخر يومين"
                        else -> "متأخر ${ArabicText.formatNumber(-offset)} أيام"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StepperButton(
                icon = Icons.Rounded.Remove,
                description = "إنقاص يوم",
                enabled = offset > -DhikrLimits.HIJRI_OFFSET_LIMIT,
                onClick = onDecrease
            )
            Text(
                text = signedOffsetLabel(offset),
                modifier = Modifier.widthIn(min = 44.dp).padding(horizontal = 2.dp),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            StepperButton(
                icon = Icons.Rounded.Add,
                description = "زيادة يوم",
                enabled = offset < DhikrLimits.HIJRI_OFFSET_LIMIT,
                onClick = onIncrease
            )
        }
        if (offset != 0) {
            Spacer(Modifier.height(2.dp))
            TextButton(
                onClick = onReset,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Text("إعادة التعديل إلى الصفر", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private fun signedOffsetLabel(offset: Int): String = when {
    offset == 0 -> "٠"
    offset > 0 -> "+${ArabicText.formatNumber(offset)}"
    else -> "−${ArabicText.formatNumber(-offset)}"
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(46.dp).alpha(if (enabled) 1f else 0.35f),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String, top: Dp = 18.dp) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 6.dp, top = top, bottom = 2.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingsFootnote(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 6.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    )
}

/** Nested, pill-shaped row for "وقت التذكير" so it reads as a sub-setting of its reminder. */
@Composable
private fun ReminderTimeRow(
    timeLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "وقت التذكير",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            RtlChevron()
        }
    }
}

/** The app is RTL-only: a plain left chevron is the intended "go to page" arrow. */
@Suppress("DEPRECATION")
@Composable
private fun RtlChevron(tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Icon(
        imageVector = Icons.Rounded.KeyboardArrowLeft,
        contentDescription = null,
        modifier = Modifier.size(22.dp),
        tint = tint
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean? = null,
    enabled: Boolean = true,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    switchTestTag: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIcon(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (checked != null && onCheckedChange != null) {
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIcon(icon = icon, tint = tint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        RtlChevron()
    }
}

@Composable
private fun SettingIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.padding(9.dp).size(19.dp),
            tint = tint
        )
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
    )
}
