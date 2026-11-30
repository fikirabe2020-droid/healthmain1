package app.recoverylab.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.recoverylab.MainViewModel
import app.recoverylab.UiState
import app.recoverylab.data.HealthRepository
import app.recoverylab.domain.Dashboard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private sealed interface Detail {
    data object Sleep : Detail
    data class OfMetric(val metric: Metric) : Detail
}

@Composable
fun RecoveryApp(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val date by vm.selectedDate.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { vm.refresh() }
    val requestAccess = { permissionLauncher.launch(HealthRepository.PERMISSIONS) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }

    fun openHealthConnect() {
        try {
            context.startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
        } catch (e: Exception) {
            // No settings screen available on this device
        }
    }

    fun openPlayStore() {
        try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=${HealthRepository.PROVIDER_PACKAGE}&url=healthconnect%3A%2F%2Fonboarding")
                ).apply { setPackage("com.android.vending") }
            )
        } catch (e: Exception) {
            // Play Store missing
        }
    }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        when (val s = state) {
            UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Palette.Green)

            is UiState.Unavailable -> SetupScreen(
                title = if (s.updateRequired) "Update Health Connect" else "Health Connect isn't available",
                body = if (s.updateRequired)
                    "Recovery Lab reads your watch and workout data through Health Connect. Update it from the Play Store to continue."
                else
                    "This device doesn't support Health Connect, which Recovery Lab needs to read your watch and workout data.",
                button = "Open Play Store",
                onClick = { openPlayStore() }
            )

            UiState.NeedsPermission -> SetupScreen(
                title = "Connect your health data",
                body = "Allow read access to heart rate, sleep, steps, calories, blood oxygen, HRV and workouts. Your data is only read on this phone.",
                button = "Allow access",
                onClick = { requestAccess() },
                secondaryButton = "Open Health Connect",
                onSecondary = { openHealthConnect() }
            )

            is UiState.Error -> SetupScreen(
                title = "Couldn't load your data",
                body = s.message,
                button = "Try again",
                onClick = { vm.refresh() }
            )

            is UiState.Ready -> ReadyContent(
                dash = s.dashboard,
                date = date,
                onPickDate = { vm.selectDate(it) },
                onGrant = { requestAccess() },
                onRefresh = { vm.refresh() },
                onOpenHealthConnect = { openHealthConnect() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadyContent(
    dash: Dashboard,
    date: LocalDate,
    onPickDate: (LocalDate) -> Unit,
    onGrant: () -> Unit,
    onRefresh: () -> Unit,
    onOpenHealthConnect: () -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var detail by remember { mutableStateOf<Detail?>(null) }
    var picker by remember { mutableStateOf(false) }

    BackHandler(enabled = detail != null) { detail = null }

    Box(Modifier.fillMaxSize()) {
        when (val d = detail) {
            Detail.Sleep -> SleepScreen(dash, date) { detail = null }
            is Detail.OfMetric -> MetricDetailScreen(d.metric, dash, date) { detail = null }
            null -> when (tab) {
                Tab.TODAY -> TodayScreen(
                    dash, date,
                    onCalendar = { picker = true },
                    onMetric = { detail = Detail.OfMetric(it) },
                    onSleep = { detail = Detail.Sleep }
                )
                Tab.PROGRESS -> ProgressScreen(dash, date)
                Tab.WORKOUTS -> WorkoutsScreen(dash)
                Tab.SETTINGS -> SettingsScreen(dash, onGrant, onRefresh, onOpenHealthConnect)
            }
        }
        FloatingNav(
            current = tab,
            onSelect = { tab = it; detail = null },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (picker) {
        val earliest = dash.history.first().date
        val latest = LocalDate.now()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !d.isBefore(earliest) && !d.isAfter(latest)
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { picker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onPickDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    picker = false
                }) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { picker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}
