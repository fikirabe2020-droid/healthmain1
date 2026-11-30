# Recovery Lab

Android health-tracking app. Reads Tecno Watch 3 Active data (via Gadgetbridge) and Hevy workouts
from **Health Connect** and scores daily recovery with your algorithm.

## Run it
1. Android Studio Ladybug (2024.2) or newer -> **Open** this folder -> let Gradle sync.
2. Run on a physical Android 9+ phone (Health Connect is built in on Android 14+; on older versions install it from Play Store).
3. In Gadgetbridge, enable the option that writes data to Health Connect and sync the watch. In Hevy, enable Health Connect.
4. Open the app, tap **Allow access**, then check **Settings > Data check** to see what is actually arriving.

## Where things are
| File | What it does |
|---|---|
| `Config.kt` | Every weight, window and threshold |
| `domain/RecoveryEngine.kt` | Your `calculateRecovery` ported line for line |
| `domain/Analytics.kt` | Builds the algorithm's inputs from Health Connect data, for any date |
| `data/HealthRepository.kt` | All Health Connect reads |
| `ui/` | Compose screens and components: Today, Sleep, metric detail, Progress, Workouts, Settings |

## Input definitions (change in Config.kt / Analytics.kt)
- **lowActivityHR**: median heart rate during the night's sleep session (fallback: median of the quietest 20% of the day). Baseline: median of the previous 14 days.
- **sleepDeviationHours**: |last night - median of previous 14 nights|.
- **Stress**: Health Connect has no stress type, so it is derived from HRV (RMSSD) against your 14-day HRV median. highStressBurden = % of readings with stress above 60.
- **Training load**: per session, minutes x (avg session HR / resting HR); fallback intensity 1.6 when a session has no HR. Recent = 3-day mean, baseline = 28-day mean.
- **Steps**: steps so far today vs the median of the previous 14 days.

Health Connect only lets a new app read 30 days back, so baselines build up over the first two weeks.
