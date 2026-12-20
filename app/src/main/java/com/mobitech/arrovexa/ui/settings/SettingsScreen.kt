package com.mobitech.arrovexa.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.BuildConfig
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.domain.models.ArrowColorOption
import com.mobitech.arrovexa.domain.models.DarkModeOption
import com.mobitech.arrovexa.domain.models.Settings
import com.mobitech.arrovexa.domain.models.SupportedLanguages
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.monetization.consent.ConsentManager
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.MenuCard
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.components.SectionTitle
import com.mobitech.arrovexa.utils.AppIntents
import com.mobitech.arrovexa.utils.findActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: PreferencesStore,
    private val repo: GameRepository,
    val consent: ConsentManager,
) : ViewModel() {
    val settings: StateFlow<Settings> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val privacyOptionsRequired = consent.privacyOptionsRequired

    fun setSound(v: Boolean) = viewModelScope.launch { prefs.setSound(v) }
    fun setMusic(v: Boolean) = viewModelScope.launch { prefs.setMusic(v) }
    fun setVibration(v: Boolean) = viewModelScope.launch { prefs.setVibration(v) }
    fun setDarkMode(v: DarkModeOption) = viewModelScope.launch { prefs.setDarkMode(v) }
    fun setArrowColor(v: ArrowColorOption) = viewModelScope.launch { prefs.setArrowColor(v) }
    fun setReducedMotion(v: Boolean) = viewModelScope.launch { prefs.setReducedMotion(v) }
    fun setGuideLines(v: Boolean) = viewModelScope.launch { prefs.setGuideLines(v) }
    fun setLanguage(tag: String) = viewModelScope.launch { prefs.setLanguage(tag) }
    fun resetProgress(done: () -> Unit) = viewModelScope.launch {
        repo.resetAllProgress()
        done()
    }
}

@Composable
fun SettingToggle(label: String, checked: Boolean, description: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingLink(label: String, value: String? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (value != null) Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onReplayTutorial: () -> Unit,
    onOpenDocument: (String) -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val privacyRequired by vm.privacyOptionsRequired.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var languageDialog by rememberSaveable { mutableStateOf(false) }
    var resetDone by rememberSaveable { mutableStateOf(false) }

    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(R.string.settings), onBack)
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                SectionTitle(stringResource(R.string.settings_audio))
                MenuCard(Modifier.fillMaxWidth()) {
                    Column {
                        SettingToggle(stringResource(R.string.settings_sound), s.sound) { vm.setSound(it) }
                        HorizontalDivider()
                        SettingToggle(stringResource(R.string.settings_music), s.music) { vm.setMusic(it) }
                        HorizontalDivider()
                        SettingToggle(stringResource(R.string.settings_vibration), s.vibration) { vm.setVibration(it) }
                    }
                }
                SectionTitle(stringResource(R.string.settings_display))
                MenuCard(Modifier.fillMaxWidth()) {
                    Column {
                        Text(stringResource(R.string.settings_dark_mode), style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                            DarkModeOption.entries.forEach { opt ->
                                FilterChip(selected = s.darkMode == opt, onClick = { vm.setDarkMode(opt) }, label = { Text(stringResource(opt.label)) })
                            }
                        }
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.settings_arrow_color), style = MaterialTheme.typography.bodyLarge)
                        Row(
                            Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ArrowColorOption.entries.forEach { opt ->
                                FilterChip(selected = s.arrowColor == opt, onClick = { vm.setArrowColor(opt) }, label = { Text(stringResource(opt.label)) })
                            }
                        }
                        HorizontalDivider()
                        SettingToggle(stringResource(R.string.settings_reduced_motion), s.reducedMotion, stringResource(R.string.settings_reduced_motion_desc)) { vm.setReducedMotion(it) }
                        HorizontalDivider()
                        SettingToggle(stringResource(R.string.settings_guide_lines), s.guideLines, stringResource(R.string.settings_guide_lines_desc)) { vm.setGuideLines(it) }
                        HorizontalDivider()
                        val lang = SupportedLanguages.firstOrNull { it.tag == s.language } ?: SupportedLanguages.first()
                        SettingLink(stringResource(R.string.settings_language), stringResource(lang.label)) { languageDialog = true }
                    }
                }
                SectionTitle(stringResource(R.string.settings_game))
                MenuCard(Modifier.fillMaxWidth()) {
                    Column {
                        SettingLink(stringResource(R.string.settings_replay_tutorial), onClick = onReplayTutorial)
                        HorizontalDivider()
                        SettingLink(stringResource(R.string.settings_rate)) { AppIntents.rate(context) }
                        HorizontalDivider()
                        SettingLink(stringResource(R.string.settings_share)) { AppIntents.share(context) }
                        HorizontalDivider()
                        SettingLink(stringResource(R.string.settings_reset_progress)) { confirmReset = true }
                    }
                }
                SectionTitle(stringResource(R.string.settings_about))
                MenuCard(Modifier.fillMaxWidth()) {
                    Column {
                        SettingLink(stringResource(R.string.settings_privacy_policy)) { onOpenDocument("privacy") }
                        HorizontalDivider()
                        SettingLink(stringResource(R.string.settings_terms)) { onOpenDocument("terms") }
                        if (privacyRequired) {
                            HorizontalDivider()
                            SettingLink(stringResource(R.string.settings_privacy_options)) {
                                context.findActivity()?.let { vm.consent.showPrivacyOptions(it) }
                            }
                        }
                        HorizontalDivider()
                        SettingLink(stringResource(R.string.settings_version), BuildConfig.VERSION_NAME) {}
                        Text(
                            stringResource(R.string.developer_credit),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (languageDialog) {
        AlertDialog(
            onDismissRequest = { languageDialog = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column {
                    SupportedLanguages.forEach { lang ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.setLanguage(lang.tag); languageDialog = false }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = s.language == lang.tag, onClick = { vm.setLanguage(lang.tag); languageDialog = false })
                            Text(stringResource(lang.label))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { languageDialog = false }) { Text(stringResource(R.string.done)) } },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_title)) },
            text = { Text(stringResource(R.string.reset_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    vm.resetProgress { resetDone = true }
                }) { Text(stringResource(R.string.reset_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (resetDone) {
        AlertDialog(
            onDismissRequest = { resetDone = false },
            text = { Text(stringResource(R.string.reset_done)) },
            confirmButton = { TextButton(onClick = { resetDone = false }) { Text(stringResource(R.string.done)) } },
        )
    }
}
