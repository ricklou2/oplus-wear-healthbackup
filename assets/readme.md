# OPPO Health App · health.db Database Reference

**Languages:** [English](#english) · [简体中文](#简体中文) · [繁體中文](#繁體中文)

---

# English

> **App**: com.heytap.wearable.health (Health 4.0.1)
> **Database**: health.db (SQLCipher 4 encryption, page size 4096, 7.2 MB)
> **Passphrase format**: a 32-char UUID (hyphens removed) + `db_key`, 38 characters total, wrapped by AndroidKeyStore AES-256-GCM and stored in db_config.xml
> **ORM**: Android Room (entity classes under `com.heytap.wearable.health.database.entity` and `com.heytap.wearable.support.health.common.entity`)
> **This table is based on**: the actual database structure (35 tables) + decompiled entity annotations + sample-data verification

---

## 1. General Conventions

| Item | Description |
|---|---|
| **timestamp** | Most are **Unix seconds** (10 digits); a few fields are milliseconds (13 digits, e.g. sports_type.timestamp and long values in shared_prefs) |
| **date** | Text `YYYY-MM-DD` |
| **user_id** | Defaults to `default_user` (a local, not logged-in account); some detail tables are NULL |
| **upload** | `0` = not uploaded to the cloud, `1` = uploaded |
| **reliability** | Data confidence/quality score, an integer; a larger value means more reliable (heart rate commonly 0/1, stress commonly 16, blood oxygen commonly 3) |
| **type** | A subtype enum whose meaning differs per table; see each table |
| **Comma-separated arrays** | Several `*_detail` and `*_hours` fields are comma-separated integer arrays, usually indexed by hour/minute |
| **distance** | Meters (m) |
| **calories** | Kilocalories (kcal) |
| **weight** | Grams (g), 60000 = 60 kg |
| **height** | Centimeters (cm) |
| **speed** | An integer in about cm/s (e.g. aveSpeed=814 ≈ 8.14 m/s running pace) |
| **time (duration)** | Seconds (s); in sleep statistics it is minutes |

---

## 2. Reference XML Files

All 9 XML files you provided are Android SharedPreferences (app settings) and **contain no plaintext database key**; they are for configuration reference only:

| File | Contents | Relationship to the database |
|---|---|---|
| `db_config.xml` | `db_key` (Base64, the AES-GCM-wrapped passphrase), `db_iv` (12-byte GCM IV), `db_type=user` | Database encryption config; the AndroidKeyStore hardware key is required to recover the passphrase |
| `health_preference.xml` | Daily goals (6000 steps, 300 calories, 30 min exercise, 5 activities), the auto heart-rate switch, stress-monitoring switch, sleep REM switch, the last sync timestamp of each module, heart-rate alarm thresholds (high 120/low 45), unit settings | Corresponds to the goal_* fields in the health_data table; sync timestamps correspond to each table's upload status |
| `heart_settings_preference.xml` | `hr_detection_type=3` (heart-rate detection mode), `af_sw=0` (atrial fibrillation detection off) | Corresponds to the type classification of heartrate_table |
| `settings_preference.xml` | Low blood-oxygen alarm threshold 90, all-day blood-oxygen monitoring on, sedentary reminder, automatic exercise recognition (running/walking/swimming/elliptical on), exercise voice broadcast, daily/weekly report switches, exercise heart-rate alarm 184 | Corresponds to the exercise-type config in sports_type and the monitoring data in oxygen_detail |
| `nearme_setting_com.heytap.wearable.health.xml` | OAF (Open Accessory Framework) service mapping: port numbers for HealthTransferService, SportTransferService, etc. | Watch-phone communication service config; no direct correspondence to database tables |
| `AccessoryPreferences.xml` | `AppSessionId` (accessory session UUID) | A runtime identifier; no database correspondence |
| `sp_altitude.xml` | `sp_sensor_pressure=1006` (current pressure hPa) | Corresponds to the pressure field in the altitude_pressure_stats table |
| `time_store.xml` | Log collection timestamps (crash/ANR/dropbox/mcu dump) | A system log component; unrelated to health data |
| `lfeh.xml` | `ReceiveTime` (log receive time) | The OPPO log component com.oppo.lfeh; unrelated to the database |

---

## 3. Detailed Table Reference

### Category 1: User Information

#### user_info (user profile)
- **Entity class**: `com.heytap.wearable.support.health.common.entity.UserInfo`
- **Rows**: 1
- **Purpose**: the user's basic profile

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | 1 |
| user_id | TEXT | User ID | `default_user` |
| user_name | TEXT | User name | NULL (not set) |
| gender | INTEGER | Gender | `1`=male, `0`=female (sample 1) |
| age | INTEGER | Age | 21 |
| birthday | INTEGER | Birthday (Unix seconds) | 131336472 (note: this value is unusually small; it may be days or not set correctly) |
| height | INTEGER | Height (cm) | 170 |
| weight | INTEGER | Weight (g) | 60000 = 60 kg |
| physical_ability | INTEGER | Fitness level | 0 |
| phone_num | TEXT | Phone number | NULL |
| update_time | INTEGER | Update time (Unix seconds) | 0 |

---

### Category 2: Daily Summary

#### health_data (daily health summary, core table)
- **Entity class**: `com.heytap.wearable.health.database.entity.HealthData`
- **Rows**: 15 (including one initial 1970-01-01 row + 14 days of valid data)
- **Purpose**: one row per day, summarizing steps, calories, distance, activities and goal completion

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | |
| user_id | TEXT | User ID | `default_user` |
| date | TEXT | Date | `2026-08-24` |
| type | INTEGER | Data type | 0 (daily) |
| total_times | INTEGER | Total count | |
| sport_steps | INTEGER | Steps | 3475 ~ 21799 |
| total_calories | INTEGER | Total burn (kcal) | 216 ~ 1211 |
| total_distance | INTEGER | Total distance (m) | 2916 ~ 17597 |
| total_height | INTEGER | Total climbed floors/height | |
| total_exercise | INTEGER | Exercise duration (minutes) | |
| total_activities | INTEGER | Activity count | |
| total_static_calories | INTEGER | Resting burn (kcal) | about 1025/day |
| step_hours | TEXT | Hourly steps (comma array, 48 elements = every half hour) | `0,0,...,444,41,1187,...` |
| calories_hours | TEXT | Hourly calories (comma array) | |
| exercise_hours | TEXT | Hourly exercise duration (comma array) | |
| activities_hours | TEXT | Hourly activity count (comma array) | |
| sedentary_count | INTEGER | Sedentary count | |
| sedentary_time | INTEGER | Sedentary duration (minutes) | |
| week_gold_state | TEXT | Weekly gold-medal state (JSON) | |
| goal_step | INTEGER | Daily step goal | 6000 |
| goal_calories | INTEGER | Daily calorie goal | 300 |
| goal_exercise | INTEGER | Daily exercise goal (minutes) | 30 |
| goal_activity | INTEGER | Daily activity-count goal | 5 |
| exercise_sport_minutes | INTEGER | Exercise minutes | |
| activity_active_percent | INTEGER | Active-time percentage (%) | |
| activity_still_percent | INTEGER | Still-time percentage (%) | |
| achievement_record | INTEGER | Achievement record | |
| upload | INTEGER | Upload status | 0 |

#### daily_detail (daily minute-level detail)
- **Entity class**: `com.heytap.wearable.health.database.entity.DailyDetail`
- **Rows**: 14
- **Purpose**: one row per day, storing step/calorie/distance/height/exercise detail arrays split by minute/hour

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | |
| user_id | TEXT | User ID | |
| date | TEXT | Date | `2026-08-24` |
| type_detail | TEXT | Minute array of activity type (comma-separated, 1440 elements = every minute) | All 0 means no activity |
| step_detail | TEXT | Per-minute step array (comma-separated, 1440 elements) | |
| calorie_detail | TEXT | Per-minute calorie array | |
| distance_detail | TEXT | Per-minute distance array | |
| height_detail | TEXT | Per-minute height array | |
| exercise_detail | TEXT | Per-minute exercise state array | |
| upload | INTEGER | Upload status | |

> **Note**: the `*_detail` fields are 1440 comma-separated integers, corresponding to every minute from 0:00 to 23:59 of that day.

---

### Category 3: Heart Rate

#### heartrate_detail (minute-level heart-rate detail, core table)
- **Entity class**: `com.heytap.wearable.health.database.entity.HeartRateDetail`
- **Rows**: 21,296
- **Purpose**: raw minute-by-minute heart-rate measurements

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| timestamp | INTEGER PK | Measurement time (Unix seconds) | 1787556280 |
| user_id | TEXT | User ID | NULL |
| date | TEXT | Date | `2026-08-24` |
| heartrate | INTEGER | Heart rate (bpm) | 90 (range about 45~180) |
| reliability | INTEGER | Confidence | `0`=unreliable, `1`=reliable |
| upload | INTEGER | Upload status | 0 |

#### heartrate_table (daily heart-rate summary metrics)
- **Entity class**: `com.heytap.wearable.health.database.entity.HeartRateTable`
- **Rows**: 112 (8 types per day × 14 days)
- **Purpose**: heart-rate statistics by type per day (resting, average, max/min, etc.)

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| user_id | TEXT | User ID | |
| s_timedate | INTEGER PK | Statistics date (0:00 Unix seconds of that day) | 1787500800 |
| date | TEXT | Date | `2026-08-24` |
| timestamp | INTEGER | Actual calculation time (Unix seconds) | |
| type | INTEGER PK | Heart-rate metric type | see the enum below |
| heartrate | INTEGER | The heart-rate value for this type (bpm) | 68 |
| reliability | INTEGER | Confidence | |

**type enum** (based on the data distribution, one each per day):

| type | Meaning (inferred) |
|---|---|
| 1 | Resting heart rate |
| 5 | Minimum heart rate |
| 6 | Maximum heart rate |
| 8 | Average heart rate |
| 9 | Average heart rate during exercise |
| 11 | Regular measurement |
| 13 | Heart rate while walking |
| 14 | Heart rate in other scenarios |

#### hrstatisticstable_table (daily heart-rate statistics status)
- **Entity class**: `HrStatisticsTable`
- **Rows**: 14
- **Purpose**: one row per day, marking whether that day's heart-rate statistics are fully calculated

| Field | Type | Meaning |
|---|---|---|
| hrstatisticstable_timeDate | INTEGER PK | Date (0:00 Unix seconds) |
| status | INTEGER | Statistics status (0 = complete) |
| upload | INTEGER | Upload status |

#### hrstatisticsitemtable_table (heart-rate zone statistics detail)
- **Entity class**: `HrStatisticsItemTable`
- **Rows**: 672 (48 time slots per day × 14 days)
- **Purpose**: max/min heart rate statistics by half hour (48 slots) per day

| Field | Type | Meaning |
|---|---|---|
| ss_time | INTEGER PK | Date (0:00 Unix seconds) |
| time_index | INTEGER PK | Time-slot index (0~47, one per half hour) |
| max | INTEGER | Maximum heart rate in that slot |
| min | INTEGER | Minimum heart rate in that slot |

#### HeartRateWarnTable (heart-rate alarm records)
- **Entity class**: `HeartRateWarnTable`
- **Rows**: 0 (no alarm records)

| Field | Type | Meaning |
|---|---|---|
| start_time | INTEGER PK | Alarm start time |
| end_time | INTEGER | Alarm end time |
| warn_type | INTEGER | Alarm type (high/low) |
| hr_type | INTEGER | Heart-rate type |
| hr_min | INTEGER | Minimum heart rate during the period |
| hr_max | INTEGER | Maximum heart rate during the period |
| hr_lowest_threshold | INTEGER | Low alarm threshold (45 in settings) |
| hr_highest_threshold | INTEGER | High alarm threshold (120 in settings) |
| upload | INTEGER | Upload status |

---

### Category 4: Sleep

#### sleep_detail (minute-level sleep detail)
- **Entity class**: `com.heytap.wearable.health.database.entity.SleepDetail`
- **Rows**: 21
- **Purpose**: one row per night, storing the per-minute sleep state array

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | |
| user_id | TEXT | User ID | |
| date | TEXT | Sleep date (the day of falling asleep) | `2026-08-17` |
| sleep | TEXT | Per-minute sleep state (comma array, about 480~720 elements) | `0,0,0,1,1,2,2,3,...` |
| upload | INTEGER | Upload status | |

**sleep state values (inferred)**: `0`=awake/not worn, `1`=light sleep, `2`=deep sleep, `3`=REM (rapid eye movement)

#### sleep_stats (daily sleep statistics, core table)
- **Entity class**: `com.heytap.wearable.health.database.entity.SleepStats`
- **Rows**: 15 (including one all-zero initial row + 14 days)
- **Purpose**: nightly sleep quality summary

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | |
| user_id | TEXT | User ID | |
| date | TEXT | Date | `2026-08-25` |
| allday_sleep | INTEGER | Total all-day sleep (minutes) | 429 ≈ 7h9m |
| lastnight_sleep | INTEGER | Last night's sleep (minutes) | |
| going_sleep_speed | INTEGER | Sleep-onset speed (minutes) | |
| fall_asleep_time | INTEGER | Sleep-onset time (Unix seconds, -1 = no data) | |
| wake_time | INTEGER | Wake time (Unix seconds, -1 = no data) | |
| rollover_times | INTEGER | Rollover count | |
| deep_sleep_time | INTEGER | Deep-sleep duration (minutes) | 66~107 |
| snore_risk_value | INTEGER | Snoring risk value (-1 = no data) | |
| min_oxygen | INTEGER | Minimum sleep blood oxygen (%) | 95 |
| snore_update_time | INTEGER | Snoring data update time | |
| upload | INTEGER | Upload status | |
| sleep_quality | INTEGER | Sleep quality score (0~100) | 75~83 |
| base_hr | INTEGER | Baseline sleep heart rate (bpm) | 55~58 |
| min_hr | INTEGER | Minimum sleep heart rate | |
| max_hr | INTEGER | Maximum sleep heart rate | |
| min_breathe | INTEGER | Minimum sleep breathing rate | |
| max_breathe | INTEGER | Maximum sleep breathing rate | |
| sleep_goal | INTEGER | Sleep goal (minutes) | |
| sleep_fix_data | BLOB | Sleep correction data (binary) | |

#### sleep_breath_detail (sleep breathing-rate detail)
- **Entity class**: `SleepBreathDetail`
- **Rows**: 517
- **Purpose**: minute-by-minute breathing rate during sleep

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| timestamp | INTEGER PK | Time (Unix seconds) | |
| date | TEXT | Date | |
| breath | INTEGER | Breathing rate (breaths/min, stored ×10) | 165 = 16.5 breaths/min |
| confidence | INTEGER | Confidence | 1 |
| upload | INTEGER | Upload status | |

> **Note**: the breath value is scaled by 10; the actual breathing rate = breath / 10.

#### sleep_oxygen_detail (sleep blood-oxygen detail, core table)
- **Entity class**: `SleepOxygenDetail`
- **Rows**: 5,151
- **Purpose**: minute-by-minute blood oxygen and related metric arrays during sleep

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| timestamp | INTEGER PK | Time (Unix seconds) | |
| date | TEXT | Date | |
| types | TEXT | Data-type array (comma-separated) | |
| offsets | TEXT | Time-offset array (seconds) | `0,1,2,3,...` |
| debugs | TEXT | Debug-value array | |
| confidences | TEXT | Confidence array | |
| spo2s | TEXT | Blood-oxygen value array (%) | `97,96,95,...` |
| upload | INTEGER | Upload status | |

> Each row contains continuous blood-oxygen measurements over a period (the time of each point is located via offsets).

#### ahi_detail (sleep apnea-hypopnea index detail, largest table)
- **Entity class**: `AhiDetail`
- **Rows**: 27,697
- **Purpose**: minute-by-minute AHI (Apnea-Hypopnea Index) during sleep

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| timestamp | INTEGER PK | Time (Unix seconds) | |
| user_id | TEXT | User ID | |
| date | TEXT | Date | `2026-08-17` |
| ahi | INTEGER | AHI value (events/hour) | 0 (mostly 0, occasionally >0) |
| upload | INTEGER | Upload status | |

---

### Category 5: Blood Oxygen (Daytime)

#### oxygen_detail (daytime blood-oxygen detail)
- **Entity class**: `DailyOxygenDetail`
- **Rows**: 265
- **Purpose**: single daytime blood-oxygen measurement records

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| timeStamp | INTEGER PK | Measurement time (Unix seconds) | |
| user_id | TEXT | User ID | |
| date | TEXT | Date | |
| spo2 | INTEGER | Blood oxygen saturation (%) | 90~99 |
| type | INTEGER | Measurement type | `1`=manual/single, `2`=automatic/all-day monitoring |
| reliability | INTEGER | Confidence | 3 |
| status | INTEGER | Measurement status | 0 = normal |
| r_value | INTEGER | Correlation coefficient (debug) | 0 |
| debug | INTEGER | Debug value | 0 |
| upload | INTEGER | Upload status | |

#### oxygen_stats (daily blood-oxygen statistics)
- **Entity class**: `DailyOxygenStats`
- **Rows**: 14
- **Purpose**: daily max/min/latest blood-oxygen summary

| Field | Type | Meaning |
|---|---|---|
| date | TEXT PK | Date |
| user_id | TEXT | User ID |
| latest_oxygen_timestamp | INTEGER | Latest measurement time |
| latest_oxygen | INTEGER | Latest blood-oxygen value |
| min_oxygen_timestamp | INTEGER | Minimum blood-oxygen time |
| min_oxygen | INTEGER | Minimum blood-oxygen value (%) |
| max_oxygen_timestamp | INTEGER | Maximum blood-oxygen time |
| max_oxygen | INTEGER | Maximum blood-oxygen value |
| detail | TEXT | Hourly blood-oxygen array (`value-count` format, e.g. `96-2,95-5`) |
| upload | INTEGER | Upload status |

#### oxygen_warn_detail (blood-oxygen alarm records)
- **Entity class**: `OxygenWarnDetail`
- **Rows**: 0 (no alarm)

| Field | Type | Meaning |
|---|---|---|
| date | TEXT | Date |
| start_time | INTEGER | Alarm start |
| end_time | INTEGER PK | Alarm end |
| min_spo2 | INTEGER | Minimum blood oxygen during the period |
| max_spo2 | INTEGER | Maximum blood oxygen during the period |
| upload | INTEGER | Upload status |

---

### Category 6: Stress

#### stress_detail (minute-level stress detail, core table)
- **Entity class**: `StressDetail`
- **Rows**: 6,671
- **Purpose**: minute-by-minute stress values and heart-rate variability metrics

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| timestamp | INTEGER PK | Measurement time (Unix seconds) | |
| user_id | TEXT | User ID | |
| type | INTEGER | Measurement type | `10`=resting calibration (1 row), `11`=regular measurement (6670 rows) |
| stress | INTEGER | Stress value (0~100) | 50 (<30 relaxed, 30~60 normal, 60~80 medium-high, >80 high) |
| reliability | INTEGER | Confidence | 16 |
| upload | INTEGER | Upload status | |
| sdnn | INTEGER | SDNN heart-rate variability (ms) | 21 |
| rmssd | INTEGER | RMSSD heart-rate variability (ms) | 28 |

#### stress_stats (daily stress statistics)
- **Entity class**: `StressStats`
- **Rows**: 14
- **Purpose**: daily stress-level distribution and mean

| Field | Type | Meaning |
|---|---|---|
| _id | INTEGER PK | Auto-increment primary key |
| day_time | INTEGER | Date (0:00 Unix seconds) |
| latest_stress_timestamp | INTEGER | Latest stress measurement time |
| latest_stress | INTEGER | Latest stress value |
| detail | TEXT | Half-hourly stress value array (48 elements) |
| date | TEXT | Date |
| stress_balance | REAL | Stress balance score |
| high_stress_duration | INTEGER | High-stress duration (minutes) |
| relax_duration | INTEGER | Relaxed duration (minutes) |
| normal_duration | INTEGER | Normal duration (minutes) |
| medium_duration | INTEGER | Medium-stress duration (minutes) |
| high_duration | INTEGER | High-stress duration (minutes, a duplicate of high_stress_duration) |
| avg_stress_val | INTEGER | Daily average stress value |
| low_stress | INTEGER | Minimum stress value |
| high_stress | INTEGER | Maximum stress value |
| upload | INTEGER | Upload status |

---

### Category 7: Exercise

#### sport_record (exercise record summary, core table)
- **Entity class**: `com.heytap.wearable.support.health.common.entity.SportRecord`
- **Rows**: 22
- **Purpose**: one summary row per exercise session

| Field | Type | Meaning | Format/sample |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | |
| user_id | TEXT | User ID | `default_user` |
| sport_id | TEXT | Unique exercise ID | `6a8d4ee7_0001_0000_01fdd4b7_04f` |
| sport_type | INTEGER | Exercise type ID (same as the sports_type table; full mapping in sports_type) | `54`=auto-detected walk, `32`=elliptical, `35`=free training |
| sport_name | TEXT | Exercise name (empty; mapped via sport_type) | |
| start_time | INTEGER | Start time (Unix seconds) | |
| end_time | INTEGER | End time (Unix seconds) | |
| total_time | INTEGER | Exercise duration (seconds) | 660 = 11 minutes |
| total_calories | INTEGER | Burn (kcal) | 50 |
| avg_heartrate | INTEGER | Average heart rate (bpm) | 113 |
| max_heartrate | INTEGER | Maximum heart rate (bpm) | 124 |
| heartrate_zone | TEXT | Heart-rate zone duration array (5 elements, seconds) | `642,0,0,0,0` |
| time_zone | TEXT | Time zone | `+0800` |
| data_version | INTEGER | Data version | 0 |
| extra | TEXT | **Extension field JSON** (26 fields, see below) | |
| sync_state | INTEGER | Sync status | 0 |
| upload | INTEGER | Upload status | 0 |

**sport_type enum** (based on the decompiled `SportConstants.Type` constant class, correcting earlier wrong inferences):

| sport_type | Exercise name | Parent type |
|---|---|---|
| 54 | Auto-detected walk | Walk (4) |
| 32 | Elliptical machine | Fitness (1) |
| 35 | Free training | Fitness (1) |

> **Note**: the earlier "54=outdoor running, 32=walk, 35=cycling" in the document was a wrong inference and has been corrected against the decompiled source. The full mapping of 106 exercise types is in the `sports_type` table below.

**extra JSON field description**:

| Field | Meaning | Sample |
|---|---|---|
| distance | Distance (m) | 811 |
| steps | Steps | 993 |
| aveSpeed | Average speed (cm/s) | 814 |
| fastestSpeed | Fastest speed | 544 |
| avgStepRate | Average step rate (steps/min) | 90 |
| fastestStepRate | Fastest step rate | 149 |
| avgStride | Average stride (cm) | 81 |
| fastestStride | Maximum stride | 91 |
| avgStance | Average ground contact time | 0 |
| avgVertical | Average vertical oscillation | 0 |
| height | Climb (m) | 80 |
| maxElevation | Maximum elevation (m) | 420 |
| cumulativeDecline | Cumulative decline (m) | 196 |
| relativeHeight | Relative height | 5 |
| fatTime | Fat-burning duration (seconds) | 399 |
| runwayLength | Runway length (m) | 400 |
| numberOfTurns | Turn count | 0 |
| paceType | Pace type | 0 |
| recordGrade | Record grade | 0 |
| barometerStatus | Barometer status | 2 |
| avgPower | Average power | 0 |
| stanceBalance | Stance balance | 0 |
| stanceTimeEvaluate | Stance-time evaluation | 0 |
| verticalEvaluate | Vertical oscillation evaluation | 0 |
| imperialDistance | Imperial distance | 50 |
| kmPace | Kilometer pace array (sec/km) | `[807]` |

#### sport_detail (exercise process detail)
- **Entity class**: `SportDetail`
- **Rows**: 22
- **Purpose**: process data for each exercise (per-second arrays of pace, heart rate, step rate, etc.)

| Field | Type | Meaning | Format |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | |
| user_id | TEXT | User ID | |
| sport_id | TEXT | Relates to sport_record.sport_id | |
| time_stamp | TEXT | **GZIP-compressed timestamp array** | Binary (starts with 1f8b); after decompression a comma-separated Unix-second array |
| heart_rate_detail | TEXT | Per-second heart-rate array (comma-separated) | |
| state_detail | TEXT | Exercise state array | |
| data_version | INTEGER | Data version | |
| extra | TEXT | Extension field | |

> **Important**: the `time_stamp` field is **GZIP-compressed binary** (magic `1f8b`), not text. After decompression it is a comma-separated Unix-second timestamp array, one-to-one in length with arrays such as heart_rate_detail. It must be gzip-decompressed before reading.
>
> Fields in the same table such as `pace_detail`, `frequency_detail`, `elevation_detail`, `distance_detail`, `stamina_detail`, `lap_detail`, `stroke_detail`, `swim_type_detail` and `swim_time_detail` are NULL in the current database (not collected for that exercise type).

#### sport_gps (exercise GPS track)
- **Entity class**: `SportGps`
- **Rows**: 12 (only 12 exercises have GPS data)
- **Purpose**: GPS track points for outdoor exercise

| Field | Type | Meaning | Format |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | |
| user_id | TEXT | User ID | |
| sport_id | TEXT | Relates to sport_record.sport_id | |
| time_stamp | TEXT | **GZIP-compressed timestamp array** | same as sport_detail |
| longitude | TEXT | Longitude array (comma-separated, scaled) | |
| latitude | TEXT | Latitude array (comma-separated) | |
| speed | TEXT | Speed array | |
| state | TEXT | GPS state array | |

> Longitude/latitude are stored as scaled integers (usually ×10^6 or ×10^7); divide by the corresponding factor when using.

#### sport_goal (exercise goals)
- **Entity class**: `SportGoal`
- **Rows**: 2

| Field | Type | Meaning |
|---|---|---|
| _id | INTEGER PK | Auto-increment primary key |
| user_id | TEXT | User ID |
| sport_type | INTEGER | Exercise type |
| goal_type | INTEGER | Goal type |
| goal_value | INTEGER | Goal value |
| distance | INTEGER | Goal distance |

#### sports_type (exercise type configuration table)
- **Entity class**: `com.heytap.wearable.support.health.common.entity.SportsType`
- **Rows**: 106
- **Purpose**: all exercise types supported by the watch and their configuration (the name is mapped by `sport_type`; the `sport_name` field is always `-1`)
- **Mapping source**: the decompiled `com.heytap.wearable.support.health.common.sports.constants.SportConstants` constant class (the `FatherType` + `Type` inner classes) + `res/values-zh-rCN/strings.xml` Chinese resources

| Field | Type | Meaning |
|---|---|---|
| sport_father_type | INTEGER | Parent type (major category; see the enum below) |
| sport_type | INTEGER | Exercise type ID (see the full mapping table below) |
| sport_uuid | TEXT PK | Unique exercise identifier (32 hex chars, no hyphens), e.g. `9ae28f29324e44fbad1d3b6ffb5ee74f` |
| sport_name | TEXT | Exercise name (always `-1`; the actual name is dynamically mapped by sport_type) |
| sport_source | INTEGER | Source: `0`=system preset (added/configurable), `3`=system preset (not added/hidden) |
| sport_add_state | INTEGER | Add state: `1`=not added (not enabled by the user), `2`=added (enabled by the user; appears in the exercise list) |
| selected_data | TEXT | Selected data-field ID array (comma-separated), `-1`=none |
| support_data | TEXT | Supported data-field ID array (comma-separated), `-1`=none |
| timestamp | INTEGER | Update time (**milliseconds**, 13-digit Unix timestamp) |
| sports_default_position | INTEGER | Default sort position (a smaller number is earlier; 200=first, 95=last) |

**sport_father_type enum** (from `SportConstants.FatherType`):

| Value | Constant name | Category | Number of types in the CSV |
|---|---|---|---|
| 1 | FATHER_TYPE_FITNESS | Fitness | 31 |
| 2 | FATHER_TYPE_RUN | Running | 5 |
| 4 | FATHER_TYPE_WALK | Walk | 2 |
| 5 | FATHER_TYPE_CYCLING | Cycling | 2 |
| 6 | FATHER_TYPE_SWIM | Swim | 1 |
| 7 | FATHER_TYPE_CUSTOM_SPORTS | Custom sports | 0 (not in the CSV) |
| 8 | FATHER_TYPE_YOGA | Yoga | 14 |
| 9 | FATHER_TYPE_DANCE | Dance | 10 |
| 10 | FATHER_TYPE_OUTDOOR | Outdoor | 8 |
| 11 | FATHER_TYPE_BALL | Ball sports | 13 |
| 12 | FATHER_TYPE_SNOW | Snow & ice | 7 |
| 13 | FATHER_TYPE_WATER | Water sports | 7 |
| 14 | FATHER_TYPE_LEISURE | Leisure | 7 |
| 19 | FATHER_TYPE_WARMUP_STRETCH | Warm-up & stretch | 0 (not in the CSV) |

**Full sport_type mapping table** (grouped by parent type, 106 total, from `SportConstants.Type` + resources):

**Parent type 1 · Fitness (31 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 32 | ELLIPTICAL_MACHINE | Elliptical machine | 0 | 2 |
| 33 | ROWING_MACHINE | Rowing machine | 0 | 2 |
| 35 | FREE_TRAINING | Free training | 0 | 2 |
| 55 | PHYSICAL_TRAINING | General physical training | 3 | 1 |
| 201 | POWER_TRAINING | Power training | 3 | 1 |
| 202 | BACK_EXTENSION | Back extension | 3 | 1 |
| 204 | MOUNTAIN_CLIMBING_MACHINE | Mountain climber machine | 3 | 1 |
| 205 | BELLY_EXERCISE | Belly exercise | 3 | 1 |
| 206 | CORE_EXERCISE | Core exercise | 3 | 1 |
| 207 | FENCING | Fencing | 3 | 1 |
| 208 | SHOULDER_TRAINING | Shoulder training | 3 | 1 |
| 209 | BODYBUILDING_EXERCISE | Bodybuilding / aerobics | 3 | 1 |
| 210 | NECK_TRAINING | Neck training | 3 | 1 |
| 211 | STRENGTH_TRAINING | Strength training | 3 | 1 |
| 213 | SENSITIVITY_TRAINING | Agility training | 3 | 1 |
| 214 | FIT_BALL_TRAINING | Balance / fit-ball training | 3 | 1 |
| 215 | BOXING | Boxing | 3 | 1 |
| 216 | JUDO | Judo | 3 | 1 |
| 217 | FLEXIBILITY_TRAINING | Flexibility training | 3 | 1 |
| 218 | UPPER_LIMB_TRAINING | Upper-limb training | 3 | 1 |
| 219 | SHOOTING | Shooting | 3 | 1 |
| 220 | ARCHERY | Archery | 3 | 1 |
| 222 | STEP_TRAINING_MACHINE | Step machine | 3 | 1 |
| 223 | TAEKWONDO | Taekwondo | 3 | 1 |
| 224 | SUPREME_POLE | Tai Chi | 3 | 1 |
| 225 | GYMNASTICS | Gymnastics | 3 | 1 |
| 227 | WUSHU | Wushu | 3 | 1 |
| 228 | LOWER_LIMB_TRAINING | Lower-limb training | 3 | 1 |
| 229 | CHEST_TRAINING | Chest training | 3 | 1 |
| 230 | THE_WAIST_TRAINING | Waist training | 3 | 1 |

> Fitness has 4 more types defined in the constants but absent from the CSV: 203=horizontal bar (HORIZONTAL_BAR), 212=face training (TRAINING_OF_FACE), 221=parallel bars (PARALLEL_BARS), 226=hip training (HIP_TRAINING)

**Parent type 2 · Running (5 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 13 | OUTDOOR_PHYSICAL_RUN | Outdoor physical run | 0 | 2 |
| 14 | INDOOR_PHYSICAL_RUN | Indoor physical run | 0 | 2 |
| 17 | OUTDOOR_FAT_REDUCE_RUN | Outdoor fat-reduction run | 0 | 2 |
| 18 | INDOOR_FAT_REDUCE_RUN | Indoor fat-reduction run | 1 | 2 |
| 909 | PLAYGROUND_RUN | Playground run | 0 | 2 |

**Parent type 4 · Walk (2 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 1 | WALK | Outdoor brisk walk | 0 | 2 |
| 19 | INDOOR_FITNESS_WALK | Indoor fitness walk | 0 | 2 |

> 54=AUTO_DETECT_WALK (auto-detected walk) also appears in the sport_record table but is not in the sports_type configuration table

**Parent type 5 · Cycling (2 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 3 | RIDE | Outdoor cycling | 0 | 2 |
| 34 | INDOOR_MOTION_BIKE | Indoor stationary bike | 3 | 1 |

**Parent type 6 · Swim (1 type)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 7 | SWIM | Pool swimming | 0 | 2 |

> 1200=OPEN_WATER_SWIMMING (open-water swimming) is also defined in the constants but absent from the CSV

**Parent type 8 · Yoga (14 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 56 | YOGA | Yoga | 3 | 1 |
| 301 | ANUSARA | Anusara | 3 | 1 |
| 302 | ASHTANGA_YOGA | Ashtanga yoga | 3 | 1 |
| 303 | IYENGAR_YOGA | Iyengar yoga | 3 | 1 |
| 304 | FLIGHT_YOGA | Flight yoga | 3 | 1 |
| 305 | HATHA_YOGA | Hatha yoga | 3 | 1 |
| 306 | AERIAL_YOGA | Aerial yoga | 3 | 1 |
| 307 | PHYSIASTRICS_YOGA | Physical-therapy yoga | 3 | 1 |
| 308 | FLOW_YOGA | Flow yoga | 3 | 1 |
| 309 | MEDITATION | Meditation | 3 | 1 |
| 310 | VIPASSANA_YOGA | Vipassana | 3 | 1 |
| 311 | PILATES | Pilates | 3 | 1 |
| 312 | YIN_YOGA | Yin yoga | 3 | 1 |
| 313 | PREGNANCY_YOGA | Pregnancy yoga | 3 | 1 |

**Parent type 9 · Dance (10 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 401 | BALLET | Ballet | 3 | 1 |
| 402 | DISCO | Disco | 3 | 1 |
| 403 | BELLY_DANCE | Belly dance | 3 | 1 |
| 404 | SQUARE_DANCING | Square dancing | 3 | 1 |
| 405 | WALTZ | Waltz | 3 | 1 |
| 406 | STREET_DANCE | Street dance | 3 | 1 |
| 407 | JAZZINESS | Jazz dance | 3 | 1 |
| 408 | LATIN_DANCE | Latin dance | 3 | 1 |
| 409 | TANGO | Tango | 3 | 1 |
| 410 | TAP_DANCE | Tap dance | 3 | 1 |

**Parent type 10 · Outdoor (8 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 36 | MOUNTAINEERING | Mountaineering | 0 | 2 |
| 37 | OVERLAND | Cross-country / overland | 3 | 1 |
| 501 | BUNGEE_JUMPING | Bungee jumping | 3 | 1 |
| 502 | SLIDING_PLATE | Skateboarding | 3 | 1 |
| 503 | ROLLER_SKATING | Roller skating | 3 | 1 |
| 504 | ROCK_CLIMBING | Rock climbing | 3 | 1 |
| 505 | PARKOUR | Parkour | 3 | 1 |
| 506 | PEDESTRIANISM | Hiking / pedestrianism | 3 | 1 |

**Parent type 11 · Ball sports (13 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 8 | GOLF | Golf | 3 | 1 |
| 31 | BADMINTON | Badminton | 0 | 2 |
| 601 | CRICKET | Cricket | 3 | 1 |
| 602 | BASEBALL | Baseball | 3 | 1 |
| 603 | RUGBY | Rugby | 3 | 1 |
| 604 | BASKETBALL | Basketball | 3 | 1 |
| 605 | SOFTBALL | Softball | 3 | 1 |
| 606 | GATEBALL | Gateball | 3 | 1 |
| 607 | VOLLEYBALL | Volleyball | 3 | 1 |
| 608 | TABLE_TENNIS | Table tennis | 3 | 1 |
| 609 | HOCKEY | Hockey | 3 | 1 |
| 610 | TENNIS | Tennis | 0 | 2 |
| 611 | FOOTBALL | Football / soccer | 3 | 1 |

**Parent type 12 · Snow & ice (7 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 701 | CURLING | Curling | 3 | 1 |
| 702 | ICE_HOCKEY | Ice hockey | 3 | 1 |
| 703 | BIATHLON | Biathlon | 3 | 1 |
| 704 | SKATING | Skating | 3 | 1 |
| 705 | SKIING | Skiing | 0 | 2 |
| 706 | BOBSLEIGH | Bobsleigh | 3 | 1 |
| 707 | SLEIGH | Sleigh | 3 | 1 |

**Parent type 13 · Water sports (7 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 801 | SURFING | Surfing | 3 | 1 |
| 802 | SAILBOAT | Sailboat | 3 | 1 |
| 803 | MOTORBOAT | Motorboat | 3 | 1 |
| 804 | CANOE_AND_KAYAK | Canoe and kayak | 3 | 1 |
| 805 | DRIFTING | Drifting | 3 | 1 |
| 806 | ROWING | Rowing | 3 | 1 |
| 807 | WATER_POLO | Water polo | 3 | 1 |

> 808=DIVING (diving) is also defined in the constants but absent from the CSV

**Parent type 14 · Leisure (7 types)**

| sport_type | Constant name | English name | sport_source | sport_add_state |
|---|---|---|---|---|
| 901 | TUG_OF_WAR | Tug of war | 3 | 1 |
| 902 | FLY_A_KITE | Kite flying | 3 | 1 |
| 903 | DARTS | Darts | 3 | 1 |
| 904 | FRISBEE | Frisbee | 3 | 1 |
| 905 | WALK_THE_DOG | Dog walking | 3 | 1 |
| 906 | HORSE_RIDING | Horse riding | 3 | 1 |
| 908 | ROPE_SKIPPING | Rope skipping | 0 | 2 |

> 907=SHUTTLECOCK_KICKING (shuttlecock kicking) is also defined in the constants but absent from the CSV

**sport_uuid note**: each exercise type has a fixed 32-hex UUID (no hyphens), used for exercise-type synchronization between the watch and phone. The sport_uuid of the same sport_type is identical across devices (e.g. the UUID of outdoor physical run 13 is always `9ae28f29324e44fbad1d3b6ffb5ee74f`).

**sport_type numbering pattern**:
- Small numbers (1~56): core exercise types, distributed across parent types
- 201~230: fitness subdivisions
- 301~313: yoga subdivisions
- 401~410: dance subdivisions
- 501~506: outdoor subdivisions
- 601~611: ball-sport subdivisions
- 701~707: snow & ice subdivisions
- 801~808: water-sport subdivisions
- 901~909: leisure subdivisions
- 1001~1003: custom sports (outdoor/indoor/water)
- 1200: open-water swimming (special number)

---

### Category 8: Altitude & Pressure

#### altitude_pressure_stats (current altitude & pressure statistics)
- **Entity class**: `CurAltitudePressureDetail` (note the class name differs from the table name)
- **Rows**: 1
- **Purpose**: the current/most recent altitude & pressure measurement summary

| Field | Type | Meaning | Sample |
|---|---|---|---|
| _id | INTEGER PK | Auto-increment primary key | 4429 |
| error_code | INTEGER | Sensor error code | 0 = normal |
| altitude | INTEGER | Current altitude (m) | 40 |
| pressure | INTEGER | Current pressure (hPa) | 1006 |
| max_altitude | INTEGER | Maximum altitude | 66 |
| max_altitude_time | INTEGER | Maximum altitude time | |
| min_altitude | INTEGER | Minimum altitude | 16 |
| min_altitude_time | INTEGER | Minimum altitude time | |
| max_pressure | INTEGER | Maximum pressure | 1013 |
| max_pressure_time | INTEGER | Maximum pressure time | |
| min_pressure | INTEGER | Minimum pressure | 1004 |
| min_pressure_time | INTEGER | Minimum pressure time | |
| start_time | INTEGER | Statistics start time | |
| end_time | INTEGER | Statistics end time | |

#### altitude_pressure_detail (altitude & pressure detail)
- **Entity class**: `DailyAltitudePressureDetail`
- **Rows**: 0 (no detail data)

| Field | Type | Meaning |
|---|---|---|
| _id | INTEGER PK | Auto-increment primary key |
| altitude | INTEGER | Altitude |
| pressure | INTEGER | Pressure |
| point_id | INTEGER | Point ID |

---

### Category 9: System & Other

#### room_master_table (Room metadata)
- **Purpose**: an internal Android Room ORM table storing the database identity hash

| Field | Type | Meaning | Sample |
|---|---|---|---|
| id | INTEGER PK | Fixed value 42 | 42 |
| identity_hash | TEXT | Database schema hash | `ebb344ed0195d5b71a49994aae165889` |

#### sqlite_sequence (auto-increment sequence)
- **Purpose**: an internal SQLite table recording the current maximum of each auto-increment primary-key table

| Field | Type | Meaning |
|---|---|---|
| name | TEXT | Table name |
| seq | INTEGER | Current maximum auto-increment value |

#### The following tables are currently empty (0 rows); their structure is kept for future use:

| Table name | Purpose |
|---|---|
| daily_minor_text | Daily tips / copy |
| daily_target_record | Daily goal achievement records |
| fall_detail | Fall detection records |
| health_record | Health records (manual entry) |
| insight_record | Health insight / advice records |
| mcu_sync_record | MCU (watch firmware) sync records |
| medal_group_data | Medal groups |
| medal_table | Medal award records |

---

## 4. Special Field Handling Guide

### 1. GZIP-compressed fields
`sport_detail.time_stamp` and `sport_gps.time_stamp` are GZIP-compressed binary:
```python
import gzip
raw = row['time_stamp']  # bytes, starting with 1f 8b
timestamps = gzip.decompress(raw).decode().split(',')
```

### 2. JSON fields
`sport_record.extra` is standard JSON; parse it directly with `json.loads()`. It contains 26 exercise extension metrics.

### 3. Comma-separated arrays
Fields such as `health_data.step_hours`, `daily_detail.step_detail`, `sleep_detail.sleep` and `stress_stats.detail` are comma-separated integer arrays:
- `*_hours`: 48 elements = one value per half hour
- `daily_detail.*_detail`: 1440 elements = one value per minute
- `sleep_detail.sleep`: the number of elements = total sleep minutes

### 4. Scaled values
- `sleep_breath_detail.breath`: actual breathing rate = value / 10
- `sport_gps.longitude/latitude`: actual coordinates = value / 10^7 (or 10^6; judge by range)
- `user_info.weight`: actual weight = value / 1000 (kg)
- `sport_record.extra.aveSpeed`: actual speed = value / 100 (m/s)

### 5. Timestamps
- Most `timestamp` fields are **Unix seconds** (10 digits)
- `sports_type.timestamp` is **milliseconds** (13 digits)
- `sleep_stats.fall_asleep_time / wake_time` of -1 means no data

---

## 5. Table Relationship Diagram

```
user_info (1) ──┐
                ├── health_data (daily summary) ── daily_detail (minute detail)
                ├── heartrate_detail ── heartrate_table (daily metrics) ── hrstatistics* (zones)
                ├── sleep_detail ── sleep_stats ── sleep_breath_detail / sleep_oxygen_detail / ahi_detail
                ├── oxygen_detail ── oxygen_stats
                ├── stress_detail ── stress_stats
                └── sport_record ── sport_detail / sport_gps
                                    └── sports_type (type dictionary)
```

All business tables are related via `user_id` (default `default_user`) and `date`; exercise tables are related via `sport_id`.

---

*Document updated: 2026-09-08 | Based on Health 4.0.1 + Sports 4.0.22 decompilation (the SportConstants constant class) + health.db actual structure verification | The 106 exercise-type mapping in sports_type is corrected and completed*

---

# 简体中文

> **App**：com.heytap.wearable.health（运动健康 4.0.1）
> **数据库**：health.db（SQLCipher 4 加密，页大小 4096，7.2 MB）
> **口令格式**：32 位 UUID（去横线）+ `db_key`，共 38 字符，由 AndroidKeyStore AES-256-GCM 包裹后存于 db_config.xml
> **ORM**：Android Room（实体类位于 `com.heytap.wearable.health.database.entity` 及 `com.heytap.wearable.support.health.common.entity`）
> **本表基于**：实际数据库结构（35 张表）+ 反编译实体类注解 + 样例数据验证

---

## 一、通用约定

| 项目 | 说明 |
|---|---|
| **时间戳 timestamp** | 绝大多数为 **Unix 秒**（10 位）；少数字段为毫秒（13 位，如 sports_type.timestamp、shared_prefs 中的 long 值） |
| **日期 date** | 文本 `YYYY-MM-DD` |
| **user_id** | 默认 `default_user`（本地未登录账号）；部分明细表为 NULL |
| **upload** | `0`=未上传云端，`1`=已上传 |
| **reliability** | 数据可信度/质量评分，整数；值越大越可靠（心率常见 0/1，压力常见 16，血氧常见 3） |
| **type** | 子类型枚举，各表含义不同，详见各表说明 |
| **逗号分隔数组** | 多个 `*_detail`、`*_hours` 字段为逗号分隔的整数数组，通常按小时/分钟索引 |
| **距离 distance** | 米（m） |
| **卡路里 calories** | 千卡（kcal） |
| **体重 weight** | 克（g），60000 = 60 kg |
| **身高 height** | 厘米（cm） |
| **速度 speed** | 整数，单位约为 cm/s（如 aveSpeed=814 ≈ 8.14 m/s 跑步配速） |
| **时长 time** | 秒（s），睡眠统计中为分钟 |

---

## 二、参考 XML 文件说明

你提供的 9 个 XML 均为 Android SharedPreferences（应用设置），**不包含数据库密钥明文**，仅作配置参考：

| 文件 | 内容 | 与数据库关系 |
|---|---|---|
| `db_config.xml` | `db_key`（Base64，AES-GCM 包裹的口令）、`db_iv`（12 字节 GCM IV）、`db_type=user` | 数据库加密配置，需 AndroidKeyStore 硬件密钥才能解出口令 |
| `health_preference.xml` | 每日目标（步数 6000、卡路里 300、运动 30min、活动 5 次）、心率自动测量开关、压力监测开关、睡眠 REM 开关、各模块最后同步时间戳、心率告警阈值（高 120/低 45）、单位设置 | 对应 health_data 表中的 goal_* 字段；同步时间戳对应各表 upload 状态 |
| `heart_settings_preference.xml` | `hr_detection_type=3`（心率检测模式）、`af_sw=0`（房颤检测关） | 对应 heartrate_table 的 type 分类 |
| `settings_preference.xml` | 血氧低告警阈值 90、全天血氧监测开、久坐提醒、运动自动识别（跑步/走路/游泳/椭圆机开）、运动语音播报、每日/周报开关、运动心率告警 184 | 对应 sports_type 表的运动类型配置、oxygen_detail 的监测数据 |
| `nearme_setting_com.heytap.wearable.health.xml` | OAF（Open Accessory Framework）服务映射：HealthTransferService、SportTransferService 等端口号 | 手表与手机通信服务配置，与数据库表无直接对应 |
| `AccessoryPreferences.xml` | `AppSessionId`（配件会话 UUID） | 运行时标识，无数据库对应 |
| `sp_altitude.xml` | `sp_sensor_pressure=1006`（当前气压 hPa） | 对应 altitude_pressure_stats 表的 pressure 字段 |
| `time_store.xml` | 日志采集时间戳（crash/ANR/dropbox/mcu dump） | 系统日志组件，与健康数据无关 |
| `lfeh.xml` | `ReceiveTime`（日志接收时间） | OPPO 日志组件 com.oppo.lfeh，与数据库无关 |

---

## 三、数据表详细对照

### 分类 1：用户信息

#### user_info（用户档案）
- **实体类**：`com.heytap.wearable.support.health.common.entity.UserInfo`
- **行数**：1
- **用途**：用户基本档案

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | 1 |
| user_id | TEXT | 用户 ID | `default_user` |
| user_name | TEXT | 用户名 | NULL（未设置） |
| gender | INTEGER | 性别 | `1`=男，`0`=女（样例 1） |
| age | INTEGER | 年龄 | 21 |
| birthday | INTEGER | 生日（Unix 秒） | 131336472（注意：此值异常偏小，可能为天数或未正确设置） |
| height | INTEGER | 身高（cm） | 170 |
| weight | INTEGER | 体重（g） | 60000 = 60 kg |
| physical_ability | INTEGER | 体能等级 | 0 |
| phone_num | TEXT | 手机号 | NULL |
| update_time | INTEGER | 更新时间（Unix 秒） | 0 |

---

### 分类 2：每日汇总

#### health_data（每日健康汇总，核心表）
- **实体类**：`com.heytap.wearable.health.database.entity.HealthData`
- **行数**：15（含 1 行 1970-01-01 初始行 + 14 天有效数据）
- **用途**：每天一行，汇总步数、卡路里、距离、活动、目标完成情况

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | |
| user_id | TEXT | 用户 ID | `default_user` |
| date | TEXT | 日期 | `2026-08-24` |
| type | INTEGER | 数据类型 | 0（日常） |
| total_times | INTEGER | 总次数 | |
| sport_steps | INTEGER | 步数 | 3475 ~ 21799 |
| total_calories | INTEGER | 总消耗（kcal） | 216 ~ 1211 |
| total_distance | INTEGER | 总距离（m） | 2916 ~ 17597 |
| total_height | INTEGER | 总爬升楼层/高度 | |
| total_exercise | INTEGER | 运动时长（分钟） | |
| total_activities | INTEGER | 活动次数 | |
| total_static_calories | INTEGER | 静息消耗（kcal） | 约 1025/天 |
| step_hours | TEXT | 每小时步数（逗号数组，48 元素=每半小时） | `0,0,...,444,41,1187,...` |
| calories_hours | TEXT | 每小时卡路里（逗号数组） | |
| exercise_hours | TEXT | 每小时运动时长（逗号数组） | |
| activities_hours | TEXT | 每小时活动次数（逗号数组） | |
| sedentary_count | INTEGER | 久坐次数 | |
| sedentary_time | INTEGER | 久坐时长（分钟） | |
| week_gold_state | TEXT | 周金牌状态（JSON） | |
| goal_step | INTEGER | 当日步数目标 | 6000 |
| goal_calories | INTEGER | 当日卡路里目标 | 300 |
| goal_exercise | INTEGER | 当日运动目标（分钟） | 30 |
| goal_activity | INTEGER | 当日活动次数目标 | 5 |
| exercise_sport_minutes | INTEGER | 运动分钟数 | |
| activity_active_percent | INTEGER | 活动时间占比（%） | |
| activity_still_percent | INTEGER | 静止时间占比（%） | |
| achievement_record | INTEGER | 成就记录 | |
| upload | INTEGER | 上传状态 | 0 |

#### daily_detail（每日分钟级明细）
- **实体类**：`com.heytap.wearable.health.database.entity.DailyDetail`
- **行数**：14
- **用途**：每天一行，存储按分钟/小时切分的步数、卡路里、距离、高度、运动明细数组

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | |
| user_id | TEXT | 用户 ID | |
| date | TEXT | 日期 | `2026-08-24` |
| type_detail | TEXT | 活动类型分钟数组（逗号分隔，1440 元素=每分钟） | 全 0 表示无活动 |
| step_detail | TEXT | 每分钟步数数组（逗号分隔，1440 元素） | |
| calorie_detail | TEXT | 每分钟卡路里数组 | |
| distance_detail | TEXT | 每分钟距离数组 | |
| height_detail | TEXT | 每分钟高度数组 | |
| exercise_detail | TEXT | 每分钟运动状态数组 | |
| upload | INTEGER | 上传状态 | |

> **注意**：`*_detail` 字段为 1440 个逗号分隔整数，对应当天 0:00~23:59 每分钟的数据。

---

### 分类 3：心率

#### heartrate_detail（心率分钟级明细，核心表）
- **实体类**：`com.heytap.wearable.health.database.entity.HeartRateDetail`
- **行数**：21,296
- **用途**：逐分钟心率原始测量值

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| timestamp | INTEGER PK | 测量时间（Unix 秒） | 1787556280 |
| user_id | TEXT | 用户 ID | NULL |
| date | TEXT | 日期 | `2026-08-24` |
| heartrate | INTEGER | 心率（bpm） | 90（范围约 45~180） |
| reliability | INTEGER | 可信度 | `0`=不可靠，`1`=可靠 |
| upload | INTEGER | 上传状态 | 0 |

#### heartrate_table（心率日汇总指标）
- **实体类**：`com.heytap.wearable.health.database.entity.HeartRateTable`
- **行数**：112（每天 8 个 type × 14 天）
- **用途**：每天按 type 分类的心率统计值（静息心率、平均心率、最高/最低等）

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| user_id | TEXT | 用户 ID | |
| s_timedate | INTEGER PK | 统计日期（当天 0 点 Unix 秒） | 1787500800 |
| date | TEXT | 日期 | `2026-08-24` |
| timestamp | INTEGER | 实际计算时间（Unix 秒） | |
| type | INTEGER PK | 心率指标类型 | 见下方枚举 |
| heartrate | INTEGER | 该类型的心率值（bpm） | 68 |
| reliability | INTEGER | 可信度 | |

**type 枚举**（基于数据分布，每天各 1 条）：

| type | 含义（推断） |
|---|---|
| 1 | 静息心率（resting） |
| 5 | 最低心率 |
| 6 | 最高心率 |
| 8 | 平均心率 |
| 9 | 运动时平均心率 |
| 11 | 常规测量值 |
| 13 | 步行时心率 |
| 14 | 其他场景心率 |

#### hrstatisticstable_table（心率统计日状态）
- **实体类**：`HrStatisticsTable`
- **行数**：14
- **用途**：每天一行，标记该日心率统计是否计算完成

| 字段 | 类型 | 含义 |
|---|---|---|
| hrstatisticstable_timeDate | INTEGER PK | 日期（0 点 Unix 秒） |
| status | INTEGER | 统计状态（0=完成） |
| upload | INTEGER | 上传状态 |

#### hrstatisticsitemtable_table（心率区间统计明细）
- **实体类**：`HrStatisticsItemTable`
- **行数**：672（每天 48 个时间片 × 14 天）
- **用途**：每天按半小时（48 片）统计心率最高/最低值

| 字段 | 类型 | 含义 |
|---|---|---|
| ss_time | INTEGER PK | 日期（0 点 Unix 秒） |
| time_index | INTEGER PK | 时间片索引（0~47，每半小时一片） |
| max | INTEGER | 该时段最高心率 |
| min | INTEGER | 该时段最低心率 |

#### HeartRateWarnTable（心率告警记录）
- **实体类**：`HeartRateWarnTable`
- **行数**：0（无告警记录）

| 字段 | 类型 | 含义 |
|---|---|---|
| start_time | INTEGER PK | 告警开始时间 |
| end_time | INTEGER | 告警结束时间 |
| warn_type | INTEGER | 告警类型（高/低） |
| hr_type | INTEGER | 心率类型 |
| hr_min | INTEGER | 期间最低心率 |
| hr_max | INTEGER | 期间最高心率 |
| hr_lowest_threshold | INTEGER | 低告警阈值（设置中为 45） |
| hr_highest_threshold | INTEGER | 高告警阈值（设置中为 120） |
| upload | INTEGER | 上传状态 |

---

### 分类 4：睡眠

#### sleep_detail（睡眠分钟级明细）
- **实体类**：`com.heytap.wearable.health.database.entity.SleepDetail`
- **行数**：21
- **用途**：每晚一行，存储每分钟睡眠状态数组

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | |
| user_id | TEXT | 用户 ID | |
| date | TEXT | 睡眠日期（入睡当天） | `2026-08-17` |
| sleep | TEXT | 每分钟睡眠状态（逗号数组，约 480~720 元素） | `0,0,0,1,1,2,2,3,...` |
| upload | INTEGER | 上传状态 | |

**sleep 状态值（推断）**：`0`=清醒/未戴，`1`=浅睡，`2`=深睡，`3`=REM（快速眼动）

#### sleep_stats（睡眠日统计，核心表）
- **实体类**：`com.heytap.wearable.health.database.entity.SleepStats`
- **行数**：15（含 1 行全零初始行 + 14 天）
- **用途**：每晚睡眠质量汇总

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | |
| user_id | TEXT | 用户 ID | |
| date | TEXT | 日期 | `2026-08-25` |
| allday_sleep | INTEGER | 全天总睡眠（分钟） | 429 ≈ 7h9m |
| lastnight_sleep | INTEGER | 昨晚睡眠（分钟） | |
| going_sleep_speed | INTEGER | 入睡速度（分钟） | |
| fall_asleep_time | INTEGER | 入睡时间（Unix 秒，-1=无数据） | |
| wake_time | INTEGER | 醒来时间（Unix 秒，-1=无数据） | |
| rollover_times | INTEGER | 翻身次数 | |
| deep_sleep_time | INTEGER | 深睡时长（分钟） | 66~107 |
| snore_risk_value | INTEGER | 打鼾风险值（-1=无数据） | |
| min_oxygen | INTEGER | 睡眠最低血氧（%） | 95 |
| snore_update_time | INTEGER | 打鼾数据更新时间 | |
| upload | INTEGER | 上传状态 | |
| sleep_quality | INTEGER | 睡眠质量评分（0~100） | 75~83 |
| base_hr | INTEGER | 睡眠基础心率（bpm） | 55~58 |
| min_hr | INTEGER | 睡眠最低心率 | |
| max_hr | INTEGER | 睡眠最高心率 | |
| min_breathe | INTEGER | 睡眠最低呼吸率 | |
| max_breathe | INTEGER | 睡眠最高呼吸率 | |
| sleep_goal | INTEGER | 睡眠目标（分钟） | |
| sleep_fix_data | BLOB | 睡眠修正数据（二进制） | |

#### sleep_breath_detail（睡眠呼吸率明细）
- **实体类**：`SleepBreathDetail`
- **行数**：517
- **用途**：睡眠期间逐分钟呼吸率

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| timestamp | INTEGER PK | 时间（Unix 秒） | |
| date | TEXT | 日期 | |
| breath | INTEGER | 呼吸率（次/分钟，×10 倍存储） | 165 = 16.5 次/分 |
| confidence | INTEGER | 置信度 | 1 |
| upload | INTEGER | 上传状态 | |

> **注意**：breath 值放大了 10 倍，实际呼吸率 = breath / 10。

#### sleep_oxygen_detail（睡眠血氧明细，核心表）
- **实体类**：`SleepOxygenDetail`
- **行数**：5,151
- **用途**：睡眠期间逐分钟血氧及相关指标数组

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| timestamp | INTEGER PK | 时间（Unix 秒） | |
| date | TEXT | 日期 | |
| types | TEXT | 数据类型数组（逗号分隔） | |
| offsets | TEXT | 时间偏移数组（秒） | `0,1,2,3,...` |
| debugs | TEXT | 调试值数组 | |
| confidences | TEXT | 置信度数组 | |
| spo2s | TEXT | 血氧值数组（%） | `97,96,95,...` |
| upload | INTEGER | 上传状态 | |

> 每行包含一段时间内的连续血氧测量（通过 offsets 定位每个点的时间）。

#### ahi_detail（睡眠呼吸暂停指数明细，最大表）
- **实体类**：`AhiDetail`
- **行数**：27,697
- **用途**：睡眠期间逐分钟 AHI（Apnea-Hypopnea Index，呼吸暂停低通气指数）

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| timestamp | INTEGER PK | 时间（Unix 秒） | |
| user_id | TEXT | 用户 ID | |
| date | TEXT | 日期 | `2026-08-17` |
| ahi | INTEGER | AHI 值（次/小时） | 0（多数为 0，偶发 >0） |
| upload | INTEGER | 上传状态 | |

---

### 分类 5：血氧（白天）

#### oxygen_detail（白天血氧明细）
- **实体类**：`DailyOxygenDetail`
- **行数**：265
- **用途**：白天单次血氧测量记录

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| timeStamp | INTEGER PK | 测量时间（Unix 秒） | |
| user_id | TEXT | 用户 ID | |
| date | TEXT | 日期 | |
| spo2 | INTEGER | 血氧饱和度（%） | 90~99 |
| type | INTEGER | 测量类型 | `1`=手动/单次，`2`=自动/全天监测 |
| reliability | INTEGER | 可信度 | 3 |
| status | INTEGER | 测量状态 | 0=正常 |
| r_value | INTEGER | 相关系数（调试用） | 0 |
| debug | INTEGER | 调试值 | 0 |
| upload | INTEGER | 上传状态 | |

#### oxygen_stats（血氧日统计）
- **实体类**：`DailyOxygenStats`
- **行数**：14
- **用途**：每天血氧最高/最低/最新汇总

| 字段 | 类型 | 含义 |
|---|---|---|
| date | TEXT PK | 日期 |
| user_id | TEXT | 用户 ID |
| latest_oxygen_timestamp | INTEGER | 最新测量时间 |
| latest_oxygen | INTEGER | 最新血氧值 |
| min_oxygen_timestamp | INTEGER | 最低血氧时间 |
| min_oxygen | INTEGER | 最低血氧值（%） |
| max_oxygen_timestamp | INTEGER | 最高血氧时间 |
| max_oxygen | INTEGER | 最高血氧值 |
| detail | TEXT | 每小时血氧数组（`值-计数` 格式，如 `96-2,95-5`） |
| upload | INTEGER | 上传状态 |

#### oxygen_warn_detail（血氧告警记录）
- **实体类**：`OxygenWarnDetail`
- **行数**：0（无告警）

| 字段 | 类型 | 含义 |
|---|---|---|
| date | TEXT | 日期 |
| start_time | INTEGER | 告警开始 |
| end_time | INTEGER PK | 告警结束 |
| min_spo2 | INTEGER | 期间最低血氧 |
| max_spo2 | INTEGER | 期间最高血氧 |
| upload | INTEGER | 上传状态 |

---

### 分类 6：压力

#### stress_detail（压力分钟级明细，核心表）
- **实体类**：`StressDetail`
- **行数**：6,671
- **用途**：逐分钟压力值及心率变异性指标

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| timestamp | INTEGER PK | 测量时间（Unix 秒） | |
| user_id | TEXT | 用户 ID | |
| type | INTEGER | 测量类型 | `10`=静息校准（1 条），`11`=常规测量（6670 条） |
| stress | INTEGER | 压力值（0~100） | 50（<30 放松，30~60 正常，60~80 中高，>80 高压） |
| reliability | INTEGER | 可信度 | 16 |
| upload | INTEGER | 上传状态 | |
| sdnn | INTEGER | SDNN 心率变异性（ms） | 21 |
| rmssd | INTEGER | RMSSD 心率变异性（ms） | 28 |

#### stress_stats（压力日统计）
- **实体类**：`StressStats`
- **行数**：14
- **用途**：每天压力等级分布和均值

| 字段 | 类型 | 含义 |
|---|---|---|
| _id | INTEGER PK | 自增主键 |
| day_time | INTEGER | 日期（0 点 Unix 秒） |
| latest_stress_timestamp | INTEGER | 最新压力测量时间 |
| latest_stress | INTEGER | 最新压力值 |
| detail | TEXT | 每半小时压力值数组（48 元素） |
| date | TEXT | 日期 |
| stress_balance | REAL | 压力平衡分数 |
| high_stress_duration | INTEGER | 高压时长（分钟） |
| relax_duration | INTEGER | 放松时长（分钟） |
| normal_duration | INTEGER | 正常时长（分钟） |
| medium_duration | INTEGER | 中压时长（分钟） |
| high_duration | INTEGER | 高压时长（分钟，与 high_stress_duration 重复字段） |
| avg_stress_val | INTEGER | 日均压力值 |
| low_stress | INTEGER | 最低压力值 |
| high_stress | INTEGER | 最高压力值 |
| upload | INTEGER | 上传状态 |

---

### 分类 7：运动

#### sport_record（运动记录汇总，核心表）
- **实体类**：`com.heytap.wearable.support.health.common.entity.SportRecord`
- **行数**：22
- **用途**：每次运动一行的汇总数据

| 字段 | 类型 | 含义 | 格式/样例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | |
| user_id | TEXT | 用户 ID | `default_user` |
| sport_id | TEXT | 运动唯一 ID | `6a8d4ee7_0001_0000_01fdd4b7_04f` |
| sport_type | INTEGER | 运动类型 ID（与 sports_type 表一致，完整映射见 sports_type 表） | `54`=自动识别步行，`32`=椭圆机，`35`=自由训练 |
| sport_name | TEXT | 运动名称（空，由 sport_type 映射） | |
| start_time | INTEGER | 开始时间（Unix 秒） | |
| end_time | INTEGER | 结束时间（Unix 秒） | |
| total_time | INTEGER | 运动时长（秒） | 660 = 11 分钟 |
| total_calories | INTEGER | 消耗（kcal） | 50 |
| avg_heartrate | INTEGER | 平均心率（bpm） | 113 |
| max_heartrate | INTEGER | 最高心率（bpm） | 124 |
| heartrate_zone | TEXT | 心率区间时长数组（5 元素，秒） | `642,0,0,0,0` |
| time_zone | TEXT | 时区 | `+0800` |
| data_version | INTEGER | 数据版本 | 0 |
| extra | TEXT | **扩展字段 JSON**（26 个字段，见下方） | |
| sync_state | INTEGER | 同步状态 | 0 |
| upload | INTEGER | 上传状态 | 0 |

**sport_type 枚举**（基于反编译 `SportConstants.Type` 常量类，更正此前错误推断）：

| sport_type | 运动名称 | 父类型 |
|---|---|---|
| 54 | 自动识别步行 | 步行(4) |
| 32 | 椭圆机 | 健身(1) |
| 35 | 自由训练 | 健身(1) |

> **注意**：此前文档中"54=户外跑步、32=步行、35=骑行"为错误推断，已根据反编译源码更正。完整 106 种运动类型映射见下方 `sports_type` 表。

**extra JSON 字段说明**：

| 字段 | 含义 | 样例 |
|---|---|---|
| distance | 距离（m） | 811 |
| steps | 步数 | 993 |
| aveSpeed | 平均速度（cm/s） | 814 |
| fastestSpeed | 最快速度 | 544 |
| avgStepRate | 平均步频（步/分钟） | 90 |
| fastestStepRate | 最快步频 | 149 |
| avgStride | 平均步幅（cm） | 81 |
| fastestStride | 最大步幅 | 91 |
| avgStance | 平均触地时间 | 0 |
| avgVertical | 平均垂直幅度 | 0 |
| height | 爬升（m） | 80 |
| maxElevation | 最高海拔（m） | 420 |
| cumulativeDecline | 累计下降（m） | 196 |
| relativeHeight | 相对高度 | 5 |
| fatTime | 燃脂时长（秒） | 399 |
| runwayLength | 跑道长度（m） | 400 |
| numberOfTurns | 转弯次数 | 0 |
| paceType | 配速类型 | 0 |
| recordGrade | 记录等级 | 0 |
| barometerStatus | 气压计状态 | 2 |
| avgPower | 平均功率 | 0 |
| stanceBalance | 触地平衡 | 0 |
| stanceTimeEvaluate | 触地时间评估 | 0 |
| verticalEvaluate | 垂直幅度评估 | 0 |
| imperialDistance | 英制距离 | 50 |
| kmPace | 公里配速数组（秒/km） | `[807]` |

#### sport_detail（运动过程明细）
- **实体类**：`SportDetail`
- **行数**：22
- **用途**：每次运动的过程数据（配速、心率、步频等逐秒数组）

| 字段 | 类型 | 含义 | 格式 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | |
| user_id | TEXT | 用户 ID | |
| sport_id | TEXT | 关联 sport_record.sport_id | |
| time_stamp | TEXT | **GZIP 压缩的时间戳数组** | 二进制（1f8b 开头），解压后为逗号分隔的 Unix 秒数组 |
| heart_rate_detail | TEXT | 逐秒心率数组（逗号分隔） | |
| state_detail | TEXT | 运动状态数组 | |
| data_version | INTEGER | 数据版本 | |
| extra | TEXT | 扩展字段 | |

> **重要**：`time_stamp` 字段是 **GZIP 压缩的二进制**（魔数 `1f8b`），不是文本。解压后为逗号分隔的 Unix 秒时间戳数组，长度与 heart_rate_detail 等数组一一对应。读取时需先 gzip 解压。
>
> 同表中 `pace_detail`、`frequency_detail`、`elevation_detail`、`distance_detail`、`stamina_detail`、`lap_detail`、`stroke_detail`、`swim_type_detail`、`swim_time_detail` 等字段在当前数据库中为 NULL（该运动类型未采集）。

#### sport_gps（运动 GPS 轨迹）
- **实体类**：`SportGps`
- **行数**：12（仅 12 次运动有 GPS 数据）
- **用途**：户外运动的 GPS 轨迹点

| 字段 | 类型 | 含义 | 格式 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | |
| user_id | TEXT | 用户 ID | |
| sport_id | TEXT | 关联 sport_record.sport_id | |
| time_stamp | TEXT | **GZIP 压缩的时间戳数组** | 同 sport_detail |
| longitude | TEXT | 经度数组（逗号分隔，放大存储） | |
| latitude | TEXT | 纬度数组（逗号分隔） | |
| speed | TEXT | 速度数组 | |
| state | TEXT | GPS 状态数组 | |

> 经纬度为整数放大存储（通常 ×10^6 或 ×10^7），使用时需除以对应倍数。

#### sport_goal（运动目标）
- **实体类**：`SportGoal`
- **行数**：2

| 字段 | 类型 | 含义 |
|---|---|---|
| _id | INTEGER PK | 自增主键 |
| user_id | TEXT | 用户 ID |
| sport_type | INTEGER | 运动类型 |
| goal_type | INTEGER | 目标类型 |
| goal_value | INTEGER | 目标值 |
| distance | INTEGER | 目标距离 |

#### sports_type（运动类型配置表）
- **实体类**：`com.heytap.wearable.support.health.common.entity.SportsType`
- **行数**：106
- **用途**：手表支持的所有运动类型及配置（名称由 `sport_type` 映射，`sport_name` 字段恒为 `-1`）
- **映射来源**：反编译 `com.heytap.wearable.support.health.common.sports.constants.SportConstants` 常量类（`FatherType` + `Type` 内部类）+ `res/values-zh-rCN/strings.xml` 中文资源

| 字段 | 类型 | 含义 |
|---|---|---|
| sport_father_type | INTEGER | 父类型（大类，见下方枚举） |
| sport_type | INTEGER | 运动类型 ID（见下方完整映射表） |
| sport_uuid | TEXT PK | 运动唯一标识（32 位 hex，无横线），如 `9ae28f29324e44fbad1d3b6ffb5ee74f` |
| sport_name | TEXT | 运动名称（恒为 `-1`，实际名称由 sport_type 动态映射） |
| sport_source | INTEGER | 来源：`0`=系统预置（已添加/可配置），`3`=系统预置（未添加/隐藏） |
| sport_add_state | INTEGER | 添加状态：`1`=未添加（用户未启用），`2`=已添加（用户已启用，出现在运动列表中） |
| selected_data | TEXT | 已选数据字段 ID 数组（逗号分隔），`-1`=无 |
| support_data | TEXT | 支持的数据字段 ID 数组（逗号分隔），`-1`=无 |
| timestamp | INTEGER | 更新时间（**毫秒**，13 位 Unix 时间戳） |
| sports_default_position | INTEGER | 默认排序位置（数字越小越靠前，200=最前，95=最后） |

**sport_father_type 枚举**（来自 `SportConstants.FatherType`）：

| 值 | 常量名 | 中文分类 | CSV 中包含的类型数 |
|---|---|---|---|
| 1 | FATHER_TYPE_FITNESS | 健身 | 31 |
| 2 | FATHER_TYPE_RUN | 跑步 | 5 |
| 4 | FATHER_TYPE_WALK | 步行 | 2 |
| 5 | FATHER_TYPE_CYCLING | 骑行 | 2 |
| 6 | FATHER_TYPE_SWIM | 游泳 | 1 |
| 7 | FATHER_TYPE_CUSTOM_SPORTS | 定制运动 | 0（CSV 中无此类型） |
| 8 | FATHER_TYPE_YOGA | 瑜伽 | 14 |
| 9 | FATHER_TYPE_DANCE | 舞蹈 | 10 |
| 10 | FATHER_TYPE_OUTDOOR | 户外 | 8 |
| 11 | FATHER_TYPE_BALL | 球类 | 13 |
| 12 | FATHER_TYPE_SNOW | 冰雪 | 7 |
| 13 | FATHER_TYPE_WATER | 水上 | 7 |
| 14 | FATHER_TYPE_LEISURE | 休闲 | 7 |
| 19 | FATHER_TYPE_WARMUP_STRETCH | 热身拉伸 | 0（CSV 中无此类型） |

**sport_type 完整映射表**（按父类型分组，共 106 种，来自 `SportConstants.Type` + 中文资源）：

**父类型 1 · 健身（31 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 32 | ELLIPTICAL_MACHINE | 椭圆机 | 0 | 2 |
| 33 | ROWING_MACHINE | 划船机 | 0 | 2 |
| 35 | FREE_TRAINING | 自由训练 | 0 | 2 |
| 55 | PHYSICAL_TRAINING | 综合体能训练 | 3 | 1 |
| 201 | POWER_TRAINING | 爆发力训练 | 3 | 1 |
| 202 | BACK_EXTENSION | 背部训练 | 3 | 1 |
| 204 | MOUNTAIN_CLIMBING_MACHINE | 登山机 | 3 | 1 |
| 205 | BELLY_EXERCISE | 腹部训练 | 3 | 1 |
| 206 | CORE_EXERCISE | 核心训练 | 3 | 1 |
| 207 | FENCING | 击剑 | 3 | 1 |
| 208 | SHOULDER_TRAINING | 肩部训练 | 3 | 1 |
| 209 | BODYBUILDING_EXERCISE | 健身操 | 3 | 1 |
| 210 | NECK_TRAINING | 颈部训练 | 3 | 1 |
| 211 | STRENGTH_TRAINING | 力量训练 | 3 | 1 |
| 213 | SENSITIVITY_TRAINING | 灵敏性训练 | 3 | 1 |
| 214 | FIT_BALL_TRAINING | 平衡性训练 | 3 | 1 |
| 215 | BOXING | 拳击 | 3 | 1 |
| 216 | JUDO | 柔道 | 3 | 1 |
| 217 | FLEXIBILITY_TRAINING | 柔韧性训练 | 3 | 1 |
| 218 | UPPER_LIMB_TRAINING | 上肢训练 | 3 | 1 |
| 219 | SHOOTING | 射击 | 3 | 1 |
| 220 | ARCHERY | 射箭 | 3 | 1 |
| 222 | STEP_TRAINING_MACHINE | 踏步机 | 3 | 1 |
| 223 | TAEKWONDO | 跆拳道 | 3 | 1 |
| 224 | SUPREME_POLE | 太极 | 3 | 1 |
| 225 | GYMNASTICS | 体操 | 3 | 1 |
| 227 | WUSHU | 武术 | 3 | 1 |
| 228 | LOWER_LIMB_TRAINING | 下肢训练 | 3 | 1 |
| 229 | CHEST_TRAINING | 胸部训练 | 3 | 1 |
| 230 | THE_WAIST_TRAINING | 腰部训练 | 3 | 1 |

> 健身类另有 4 种在常量中定义但 CSV 中未出现：203=单杠(HORIZONTAL_BAR)、212=面部训练(TRAINING_OF_FACE)、221=双杠(PARALLEL_BARS)、226=髋部训练(HIP_TRAINING)

**父类型 2 · 跑步（5 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 13 | OUTDOOR_PHYSICAL_RUN | 户外体能跑步 | 0 | 2 |
| 14 | INDOOR_PHYSICAL_RUN | 室内体能跑步 | 0 | 2 |
| 17 | OUTDOOR_FAT_REDUCE_RUN | 户外减脂跑步 | 0 | 2 |
| 18 | INDOOR_FAT_REDUCE_RUN | 室内减脂跑步 | 1 | 2 |
| 909 | PLAYGROUND_RUN | 操场跑步 | 0 | 2 |

**父类型 4 · 步行（2 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 1 | WALK | 户外健走 | 0 | 2 |
| 19 | INDOOR_FITNESS_WALK | 室内健走 | 0 | 2 |

> 另有 54=AUTO_DETECT_WALK（自动识别步行）出现在 sport_record 表中，但不在 sports_type 配置表内

**父类型 5 · 骑行（2 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 3 | RIDE | 户外骑行 | 0 | 2 |
| 34 | INDOOR_MOTION_BIKE | 室内骑行 | 3 | 1 |

**父类型 6 · 游泳（1 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 7 | SWIM | 泳池游泳 | 0 | 2 |

> 另有 1200=OPEN_WATER_SWIMMING（开放水域游泳）在常量中定义但 CSV 中未出现

**父类型 8 · 瑜伽（14 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 56 | YOGA | 瑜伽 | 3 | 1 |
| 301 | ANUSARA | 阿奴萨拉 | 3 | 1 |
| 302 | ASHTANGA_YOGA | 阿斯汤加瑜伽 | 3 | 1 |
| 303 | IYENGAR_YOGA | 艾扬格瑜伽 | 3 | 1 |
| 304 | FLIGHT_YOGA | 飞行瑜伽 | 3 | 1 |
| 305 | HATHA_YOGA | 哈他瑜伽 | 3 | 1 |
| 306 | AERIAL_YOGA | 空中瑜伽 | 3 | 1 |
| 307 | PHYSIASTRICS_YOGA | 理疗瑜伽 | 3 | 1 |
| 308 | FLOW_YOGA | 流瑜伽 | 3 | 1 |
| 309 | MEDITATION | 冥想 | 3 | 1 |
| 310 | VIPASSANA_YOGA | 内观流瑜伽 | 3 | 1 |
| 311 | PILATES | 普拉提 | 3 | 1 |
| 312 | YIN_YOGA | 阴瑜伽 | 3 | 1 |
| 313 | PREGNANCY_YOGA | 孕瑜伽 | 3 | 1 |

**父类型 9 · 舞蹈（10 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 401 | BALLET | 芭蕾舞 | 3 | 1 |
| 402 | DISCO | 迪斯科 | 3 | 1 |
| 403 | BELLY_DANCE | 肚皮舞 | 3 | 1 |
| 404 | SQUARE_DANCING | 广场舞 | 3 | 1 |
| 405 | WALTZ | 华尔兹 | 3 | 1 |
| 406 | STREET_DANCE | 街舞 | 3 | 1 |
| 407 | JAZZINESS | 爵士舞 | 3 | 1 |
| 408 | LATIN_DANCE | 拉丁舞 | 3 | 1 |
| 409 | TANGO | 探戈 | 3 | 1 |
| 410 | TAP_DANCE | 踢踏舞 | 3 | 1 |

**父类型 10 · 户外（8 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 36 | MOUNTAINEERING | 登山 | 0 | 2 |
| 37 | OVERLAND | 越野 | 3 | 1 |
| 501 | BUNGEE_JUMPING | 蹦极 | 3 | 1 |
| 502 | SLIDING_PLATE | 滑板 | 3 | 1 |
| 503 | ROLLER_SKATING | 轮滑 | 3 | 1 |
| 504 | ROCK_CLIMBING | 攀岩 | 3 | 1 |
| 505 | PARKOUR | 跑酷 | 3 | 1 |
| 506 | PEDESTRIANISM | 徒步 | 3 | 1 |

**父类型 11 · 球类（13 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 8 | GOLF | 高尔夫 | 3 | 1 |
| 31 | BADMINTON | 羽毛球 | 0 | 2 |
| 601 | CRICKET | 板球 | 3 | 1 |
| 602 | BASEBALL | 棒球 | 3 | 1 |
| 603 | RUGBY | 橄榄球 | 3 | 1 |
| 604 | BASKETBALL | 篮球 | 3 | 1 |
| 605 | SOFTBALL | 垒球 | 3 | 1 |
| 606 | GATEBALL | 门球 | 3 | 1 |
| 607 | VOLLEYBALL | 排球 | 3 | 1 |
| 608 | TABLE_TENNIS | 乒乓球 | 3 | 1 |
| 609 | HOCKEY | 曲棍球 | 3 | 1 |
| 610 | TENNIS | 网球 | 0 | 2 |
| 611 | FOOTBALL | 足球 | 3 | 1 |

**父类型 12 · 冰雪（7 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 701 | CURLING | 冰壶 | 3 | 1 |
| 702 | ICE_HOCKEY | 冰球 | 3 | 1 |
| 703 | BIATHLON | 冬季两项 | 3 | 1 |
| 704 | SKATING | 滑冰 | 3 | 1 |
| 705 | SKIING | 滑雪 | 0 | 2 |
| 706 | BOBSLEIGH | 雪车 | 3 | 1 |
| 707 | SLEIGH | 雪橇 | 3 | 1 |

**父类型 13 · 水上（7 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 801 | SURFING | 冲浪 | 3 | 1 |
| 802 | SAILBOAT | 帆船 | 3 | 1 |
| 803 | MOTORBOAT | 摩托艇 | 3 | 1 |
| 804 | CANOE_AND_KAYAK | 皮划艇 | 3 | 1 |
| 805 | DRIFTING | 漂流 | 3 | 1 |
| 806 | ROWING | 赛艇 | 3 | 1 |
| 807 | WATER_POLO | 水球 | 3 | 1 |

> 另有 808=DIVING（跳水）在常量中定义但 CSV 中未出现

**父类型 14 · 休闲（7 种）**

| sport_type | 常量名 | 中文名称 | sport_source | sport_add_state |
|---|---|---|---|---|
| 901 | TUG_OF_WAR | 拔河 | 3 | 1 |
| 902 | FLY_A_KITE | 放风筝 | 3 | 1 |
| 903 | DARTS | 飞镖 | 3 | 1 |
| 904 | FRISBEE | 飞盘 | 3 | 1 |
| 905 | WALK_THE_DOG | 遛狗 | 3 | 1 |
| 906 | HORSE_RIDING | 骑马 | 3 | 1 |
| 908 | ROPE_SKIPPING | 跳绳 | 0 | 2 |

> 另有 907=SHUTTLECOCK_KICKING（踢毽子）在常量中定义但 CSV 中未出现

**sport_uuid 说明**：每个运动类型有一个固定的 32 位 hex UUID（无横线），用于手表与手机之间的运动类型同步。同一 sport_type 在不同设备上的 sport_uuid 相同（如户外体能跑步 13 的 UUID 恒为 `9ae28f29324e44fbad1d3b6ffb5ee74f`）。

**sport_type 编号规律**：
- 小数字（1~56）：核心运动类型，跨父类型分布
- 201~230：健身类细分
- 301~313：瑜伽类细分
- 401~410：舞蹈类细分
- 501~506：户外类细分
- 601~611：球类细分
- 701~707：冰雪类细分
- 801~808：水上类细分
- 901~909：休闲类细分
- 1001~1003：定制运动（户外/室内/水上）
- 1200：开放水域游泳（特殊编号）

---

### 分类 8：海拔气压

#### altitude_pressure_stats（当前海拔气压统计）
- **实体类**：`CurAltitudePressureDetail`（注意类名与表名不同）
- **行数**：1
- **用途**：当前/最近一次海拔气压测量汇总

| 字段 | 类型 | 含义 | 样例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主键 | 4429 |
| error_code | INTEGER | 传感器错误码 | 0=正常 |
| altitude | INTEGER | 当前海拔（m） | 40 |
| pressure | INTEGER | 当前气压（hPa） | 1006 |
| max_altitude | INTEGER | 最高海拔 | 66 |
| max_altitude_time | INTEGER | 最高海拔时间 | |
| min_altitude | INTEGER | 最低海拔 | 16 |
| min_altitude_time | INTEGER | 最低海拔时间 | |
| max_pressure | INTEGER | 最高气压 | 1013 |
| max_pressure_time | INTEGER | 最高气压时间 | |
| min_pressure | INTEGER | 最低气压 | 1004 |
| min_pressure_time | INTEGER | 最低气压时间 | |
| start_time | INTEGER | 统计开始时间 | |
| end_time | INTEGER | 统计结束时间 | |

#### altitude_pressure_detail（海拔气压明细）
- **实体类**：`DailyAltitudePressureDetail`
- **行数**：0（无明细数据）

| 字段 | 类型 | 含义 |
|---|---|---|
| _id | INTEGER PK | 自增主键 |
| altitude | INTEGER | 海拔 |
| pressure | INTEGER | 气压 |
| point_id | INTEGER | 点 ID |

---

### 分类 9：系统与其他

#### room_master_table（Room 元数据）
- **用途**：Android Room ORM 内部表，存储数据库身份哈希

| 字段 | 类型 | 含义 | 样例 |
|---|---|---|---|
| id | INTEGER PK | 固定值 42 | 42 |
| identity_hash | TEXT | 数据库 Schema 哈希 | `ebb344ed0195d5b71a49994aae165889` |

#### sqlite_sequence（自增序列）
- **用途**：SQLite 内部表，记录各自增主键表的当前最大值

| 字段 | 类型 | 含义 |
|---|---|---|
| name | TEXT | 表名 |
| seq | INTEGER | 当前最大自增值 |

#### 以下表当前为空（0 行），保留结构供未来使用：

| 表名 | 用途 |
|---|---|
| daily_minor_text | 每日小提示/文案 |
| daily_target_record | 每日目标达成记录 |
| fall_detail | 跌倒检测记录 |
| health_record | 健康记录（手动录入） |
| insight_record | 健康洞察/建议记录 |
| mcu_sync_record | MCU（手表固件）同步记录 |
| medal_group_data | 勋章分组 |
| medal_table | 勋章获得记录 |

---

## 四、特殊字段处理指南

### 1. GZIP 压缩字段
`sport_detail.time_stamp` 和 `sport_gps.time_stamp` 为 GZIP 压缩二进制：
```python
import gzip
raw = row['time_stamp']  # bytes，以 1f 8b 开头
timestamps = gzip.decompress(raw).decode().split(',')
```

### 2. JSON 字段
`sport_record.extra` 为标准 JSON，直接 `json.loads()` 解析即可，包含 26 个运动扩展指标。

### 3. 逗号分隔数组
`health_data.step_hours`、`daily_detail.step_detail`、`sleep_detail.sleep`、`stress_stats.detail` 等字段为逗号分隔整数数组：
- `*_hours`：48 元素 = 每半小时一个值
- `daily_detail.*_detail`：1440 元素 = 每分钟一个值
- `sleep_detail.sleep`：元素个数 = 睡眠总分钟数

### 4. 放大存储的值
- `sleep_breath_detail.breath`：实际呼吸率 = 值 / 10
- `sport_gps.longitude/latitude`：实际坐标 = 值 / 10^7（或 10^6，需根据范围判断）
- `user_info.weight`：实际体重 = 值 / 1000（kg）
- `sport_record.extra.aveSpeed`：实际速度 = 值 / 100（m/s）

### 5. 时间戳
- 绝大多数 `timestamp` 为 **Unix 秒**（10 位）
- `sports_type.timestamp` 为 **毫秒**（13 位）
- `sleep_stats.fall_asleep_time / wake_time` 为 -1 表示无数据

---

## 五、表关系图

```
user_info (1) ──┐
                ├── health_data (每日汇总) ── daily_detail (分钟明细)
                ├── heartrate_detail ── heartrate_table(日指标) ── hrstatistics*(区间)
                ├── sleep_detail ── sleep_stats ── sleep_breath_detail / sleep_oxygen_detail / ahi_detail
                ├── oxygen_detail ── oxygen_stats
                ├── stress_detail ── stress_stats
                └── sport_record ── sport_detail / sport_gps
                                    └── sports_type (类型字典)
```

所有业务表通过 `user_id`（默认 `default_user`）和 `date` 关联；运动表通过 `sport_id` 关联。

---

*文档更新时间：2026-09-08 | 基于运动健康 4.0.1 + 运动 4.0.22 反编译（SportConstants 常量类）+ health.db 实际结构验证 | sports_type 表 106 种运动类型映射已更正完善*

---

# 繁體中文

> **App**：com.heytap.wearable.health（運動健康 4.0.1）
> **資料庫**：health.db（SQLCipher 4 加密，頁大小 4096，7.2 MB）
> **口令格式**：32 位 UUID（去橫線）+ `db_key`，共 38 字元，由 AndroidKeyStore AES-256-GCM 包裹後存於 db_config.xml
> **ORM**：Android Room（實體類位於 `com.heytap.wearable.health.database.entity` 及 `com.heytap.wearable.support.health.common.entity`）
> **本表基於**：實際資料庫結構（35 張表）+ 反編譯實體類註解 + 樣例資料驗證

---

## 一、通用約定

| 專案 | 說明 |
|---|---|
| **時間戳 timestamp** | 絕大多數為 **Unix 秒**（10 位）；少數字段為毫秒（13 位，如 sports_type.timestamp、shared_prefs 中的 long 值） |
| **日期 date** | 文字 `YYYY-MM-DD` |
| **user_id** | 預設 `default_user`（本地未登入賬號）；部分明細表為 NULL |
| **upload** | `0`=未上傳雲端，`1`=已上傳 |
| **reliability** | 資料可信度/質量評分，整數；值越大越可靠（心率常見 0/1，壓力常見 16，血氧常見 3） |
| **type** | 子型別列舉，各表含義不同，詳見各表說明 |
| **逗號分隔陣列** | 多個 `*_detail`、`*_hours` 欄位為逗號分隔的整數陣列，通常按小時/分鐘索引 |
| **距離 distance** | 米（m） |
| **卡路里 calories** | 千卡（kcal） |
| **體重 weight** | 克（g），60000 = 60 kg |
| **身高 height** | 釐米（cm） |
| **速度 speed** | 整數，單位約為 cm/s（如 aveSpeed=814 ≈ 8.14 m/s 跑步配速） |
| **時長 time** | 秒（s），睡眠統計中為分鐘 |

---

## 二、參考 XML 檔案說明

你提供的 9 個 XML 均為 Android SharedPreferences（應用設定），**不包含資料庫金鑰明文**，僅作配置參考：

| 檔案 | 內容 | 與資料庫關係 |
|---|---|---|
| `db_config.xml` | `db_key`（Base64，AES-GCM 包裹的口令）、`db_iv`（12 位元組 GCM IV）、`db_type=user` | 資料庫加密配置，需 AndroidKeyStore 硬體金鑰才能解出口令 |
| `health_preference.xml` | 每日目標（步數 6000、卡路里 300、運動 30min、活動 5 次）、心率自動測量開關、壓力監測開關、睡眠 REM 開關、各模組最後同步時間戳、心率告警閾值（高 120/低 45）、單位設定 | 對應 health_data 表中的 goal_* 欄位；同步時間戳對應各表 upload 狀態 |
| `heart_settings_preference.xml` | `hr_detection_type=3`（心率檢測模式）、`af_sw=0`（房顫檢測關） | 對應 heartrate_table 的 type 分類 |
| `settings_preference.xml` | 血氧低告警閾值 90、全天血氧監測開、久坐提醒、運動自動識別（跑步/走路/游泳/橢圓機開）、運動語音播報、每日/週報開關、運動心率告警 184 | 對應 sports_type 表的運動型別配置、oxygen_detail 的監測資料 |
| `nearme_setting_com.heytap.wearable.health.xml` | OAF（Open Accessory Framework）服務對映：HealthTransferService、SportTransferService 等埠號 | 手錶與手機通訊服務配置，與資料庫表無直接對應 |
| `AccessoryPreferences.xml` | `AppSessionId`（配件會話 UUID） | 執行時標識，無資料庫對應 |
| `sp_altitude.xml` | `sp_sensor_pressure=1006`（當前氣壓 hPa） | 對應 altitude_pressure_stats 表的 pressure 欄位 |
| `time_store.xml` | 日誌採集時間戳（crash/ANR/dropbox/mcu dump） | 系統日誌元件，與健康資料無關 |
| `lfeh.xml` | `ReceiveTime`（日誌接收時間） | OPPO 日誌元件 com.oppo.lfeh，與資料庫無關 |

---

## 三、資料表詳細對照

### 分類 1：使用者資訊

#### user_info（使用者檔案）
- **實體類**：`com.heytap.wearable.support.health.common.entity.UserInfo`
- **行數**：1
- **用途**：使用者基本檔案

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | 1 |
| user_id | TEXT | 使用者 ID | `default_user` |
| user_name | TEXT | 使用者名稱 | NULL（未設定） |
| gender | INTEGER | 性別 | `1`=男，`0`=女（樣例 1） |
| age | INTEGER | 年齡 | 21 |
| birthday | INTEGER | 生日（Unix 秒） | 131336472（注意：此值異常偏小，可能為天數或未正確設定） |
| height | INTEGER | 身高（cm） | 170 |
| weight | INTEGER | 體重（g） | 60000 = 60 kg |
| physical_ability | INTEGER | 體能等級 | 0 |
| phone_num | TEXT | 手機號 | NULL |
| update_time | INTEGER | 更新時間（Unix 秒） | 0 |

---

### 分類 2：每日彙總

#### health_data（每日健康彙總，核心表）
- **實體類**：`com.heytap.wearable.health.database.entity.HealthData`
- **行數**：15（含 1 行 1970-01-01 初始行 + 14 天有效資料）
- **用途**：每天一行，彙總步數、卡路里、距離、活動、目標完成情況

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | |
| user_id | TEXT | 使用者 ID | `default_user` |
| date | TEXT | 日期 | `2026-08-24` |
| type | INTEGER | 資料型別 | 0（日常） |
| total_times | INTEGER | 總次數 | |
| sport_steps | INTEGER | 步數 | 3475 ~ 21799 |
| total_calories | INTEGER | 總消耗（kcal） | 216 ~ 1211 |
| total_distance | INTEGER | 總距離（m） | 2916 ~ 17597 |
| total_height | INTEGER | 總爬升樓層/高度 | |
| total_exercise | INTEGER | 運動時長（分鐘） | |
| total_activities | INTEGER | 活動次數 | |
| total_static_calories | INTEGER | 靜息消耗（kcal） | 約 1025/天 |
| step_hours | TEXT | 每小時步數（逗號陣列，48 元素=每半小時） | `0,0,...,444,41,1187,...` |
| calories_hours | TEXT | 每小時卡路里（逗號陣列） | |
| exercise_hours | TEXT | 每小時運動時長（逗號陣列） | |
| activities_hours | TEXT | 每小時活動次數（逗號陣列） | |
| sedentary_count | INTEGER | 久坐次數 | |
| sedentary_time | INTEGER | 久坐時長（分鐘） | |
| week_gold_state | TEXT | 周金牌狀態（JSON） | |
| goal_step | INTEGER | 當日步數目標 | 6000 |
| goal_calories | INTEGER | 當日卡路里目標 | 300 |
| goal_exercise | INTEGER | 當日運動目標（分鐘） | 30 |
| goal_activity | INTEGER | 當日活動次數目標 | 5 |
| exercise_sport_minutes | INTEGER | 運動分鐘數 | |
| activity_active_percent | INTEGER | 活動時間佔比（%） | |
| activity_still_percent | INTEGER | 靜止時間佔比（%） | |
| achievement_record | INTEGER | 成就記錄 | |
| upload | INTEGER | 上傳狀態 | 0 |

#### daily_detail（每日分鐘級明細）
- **實體類**：`com.heytap.wearable.health.database.entity.DailyDetail`
- **行數**：14
- **用途**：每天一行，儲存按分鐘/小時切分的步數、卡路里、距離、高度、運動明細陣列

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | |
| user_id | TEXT | 使用者 ID | |
| date | TEXT | 日期 | `2026-08-24` |
| type_detail | TEXT | 活動型別分鐘陣列（逗號分隔，1440 元素=每分鐘） | 全 0 表示無活動 |
| step_detail | TEXT | 每分鐘步數陣列（逗號分隔，1440 元素） | |
| calorie_detail | TEXT | 每分鐘卡路里陣列 | |
| distance_detail | TEXT | 每分鐘距離陣列 | |
| height_detail | TEXT | 每分鐘高度陣列 | |
| exercise_detail | TEXT | 每分鐘運動狀態陣列 | |
| upload | INTEGER | 上傳狀態 | |

> **注意**：`*_detail` 欄位為 1440 個逗號分隔整數，對應當天 0:00~23:59 每分鐘的資料。

---

### 分類 3：心率

#### heartrate_detail（心率分鐘級明細，核心表）
- **實體類**：`com.heytap.wearable.health.database.entity.HeartRateDetail`
- **行數**：21,296
- **用途**：逐分鐘心率原始測量值

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| timestamp | INTEGER PK | 測量時間（Unix 秒） | 1787556280 |
| user_id | TEXT | 使用者 ID | NULL |
| date | TEXT | 日期 | `2026-08-24` |
| heartrate | INTEGER | 心率（bpm） | 90（範圍約 45~180） |
| reliability | INTEGER | 可信度 | `0`=不可靠，`1`=可靠 |
| upload | INTEGER | 上傳狀態 | 0 |

#### heartrate_table（心率日彙總指標）
- **實體類**：`com.heytap.wearable.health.database.entity.HeartRateTable`
- **行數**：112（每天 8 個 type × 14 天）
- **用途**：每天按 type 分類的心率統計值（靜息心率、平均心率、最高/最低等）

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| user_id | TEXT | 使用者 ID | |
| s_timedate | INTEGER PK | 統計日期（當天 0 點 Unix 秒） | 1787500800 |
| date | TEXT | 日期 | `2026-08-24` |
| timestamp | INTEGER | 實際計算時間（Unix 秒） | |
| type | INTEGER PK | 心率指標型別 | 見下方列舉 |
| heartrate | INTEGER | 該型別的心率值（bpm） | 68 |
| reliability | INTEGER | 可信度 | |

**type 列舉**（基於資料分佈，每天各 1 條）：

| type | 含義（推斷） |
|---|---|
| 1 | 靜息心率（resting） |
| 5 | 最低心率 |
| 6 | 最高心率 |
| 8 | 平均心率 |
| 9 | 運動時平均心率 |
| 11 | 常規測量值 |
| 13 | 步行時心率 |
| 14 | 其他場景心率 |

#### hrstatisticstable_table（心率統計日狀態）
- **實體類**：`HrStatisticsTable`
- **行數**：14
- **用途**：每天一行，標記該日心率統計是否計算完成

| 欄位 | 型別 | 含義 |
|---|---|---|
| hrstatisticstable_timeDate | INTEGER PK | 日期（0 點 Unix 秒） |
| status | INTEGER | 統計狀態（0=完成） |
| upload | INTEGER | 上傳狀態 |

#### hrstatisticsitemtable_table（心率區間統計明細）
- **實體類**：`HrStatisticsItemTable`
- **行數**：672（每天 48 個時間片 × 14 天）
- **用途**：每天按半小時（48 片）統計心率最高/最低值

| 欄位 | 型別 | 含義 |
|---|---|---|
| ss_time | INTEGER PK | 日期（0 點 Unix 秒） |
| time_index | INTEGER PK | 時間片索引（0~47，每半小時一片） |
| max | INTEGER | 該時段最高心率 |
| min | INTEGER | 該時段最低心率 |

#### HeartRateWarnTable（心率告警記錄）
- **實體類**：`HeartRateWarnTable`
- **行數**：0（無告警記錄）

| 欄位 | 型別 | 含義 |
|---|---|---|
| start_time | INTEGER PK | 告警開始時間 |
| end_time | INTEGER | 告警結束時間 |
| warn_type | INTEGER | 告警型別（高/低） |
| hr_type | INTEGER | 心率型別 |
| hr_min | INTEGER | 期間最低心率 |
| hr_max | INTEGER | 期間最高心率 |
| hr_lowest_threshold | INTEGER | 低告警閾值（設定中為 45） |
| hr_highest_threshold | INTEGER | 高告警閾值（設定中為 120） |
| upload | INTEGER | 上傳狀態 |

---

### 分類 4：睡眠

#### sleep_detail（睡眠分鐘級明細）
- **實體類**：`com.heytap.wearable.health.database.entity.SleepDetail`
- **行數**：21
- **用途**：每晚一行，儲存每分鐘睡眠狀態陣列

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | |
| user_id | TEXT | 使用者 ID | |
| date | TEXT | 睡眠日期（入睡當天） | `2026-08-17` |
| sleep | TEXT | 每分鐘睡眠狀態（逗號陣列，約 480~720 元素） | `0,0,0,1,1,2,2,3,...` |
| upload | INTEGER | 上傳狀態 | |

**sleep 狀態值（推斷）**：`0`=清醒/未戴，`1`=淺睡，`2`=深睡，`3`=REM（快速眼動）

#### sleep_stats（睡眠日統計，核心表）
- **實體類**：`com.heytap.wearable.health.database.entity.SleepStats`
- **行數**：15（含 1 行全零初始行 + 14 天）
- **用途**：每晚睡眠質量彙總

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | |
| user_id | TEXT | 使用者 ID | |
| date | TEXT | 日期 | `2026-08-25` |
| allday_sleep | INTEGER | 全天總睡眠（分鐘） | 429 ≈ 7h9m |
| lastnight_sleep | INTEGER | 昨晚睡眠（分鐘） | |
| going_sleep_speed | INTEGER | 入睡速度（分鐘） | |
| fall_asleep_time | INTEGER | 入睡時間（Unix 秒，-1=無資料） | |
| wake_time | INTEGER | 醒來時間（Unix 秒，-1=無資料） | |
| rollover_times | INTEGER | 翻身次數 | |
| deep_sleep_time | INTEGER | 深睡時長（分鐘） | 66~107 |
| snore_risk_value | INTEGER | 打鼾風險值（-1=無資料） | |
| min_oxygen | INTEGER | 睡眠最低血氧（%） | 95 |
| snore_update_time | INTEGER | 打鼾資料更新時間 | |
| upload | INTEGER | 上傳狀態 | |
| sleep_quality | INTEGER | 睡眠質量評分（0~100） | 75~83 |
| base_hr | INTEGER | 睡眠基礎心率（bpm） | 55~58 |
| min_hr | INTEGER | 睡眠最低心率 | |
| max_hr | INTEGER | 睡眠最高心率 | |
| min_breathe | INTEGER | 睡眠最低呼吸率 | |
| max_breathe | INTEGER | 睡眠最高呼吸率 | |
| sleep_goal | INTEGER | 睡眠目標（分鐘） | |
| sleep_fix_data | BLOB | 睡眠修正資料（二進位制） | |

#### sleep_breath_detail（睡眠呼吸率明細）
- **實體類**：`SleepBreathDetail`
- **行數**：517
- **用途**：睡眠期間逐分鐘呼吸率

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| timestamp | INTEGER PK | 時間（Unix 秒） | |
| date | TEXT | 日期 | |
| breath | INTEGER | 呼吸率（次/分鐘，×10 倍儲存） | 165 = 16.5 次/分 |
| confidence | INTEGER | 置信度 | 1 |
| upload | INTEGER | 上傳狀態 | |

> **注意**：breath 值放大了 10 倍，實際呼吸率 = breath / 10。

#### sleep_oxygen_detail（睡眠血氧明細，核心表）
- **實體類**：`SleepOxygenDetail`
- **行數**：5,151
- **用途**：睡眠期間逐分鐘血氧及相關指標陣列

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| timestamp | INTEGER PK | 時間（Unix 秒） | |
| date | TEXT | 日期 | |
| types | TEXT | 資料型別陣列（逗號分隔） | |
| offsets | TEXT | 時間偏移陣列（秒） | `0,1,2,3,...` |
| debugs | TEXT | 除錯值陣列 | |
| confidences | TEXT | 置信度陣列 | |
| spo2s | TEXT | 血氧值陣列（%） | `97,96,95,...` |
| upload | INTEGER | 上傳狀態 | |

> 每行包含一段時間內的連續血氧測量（透過 offsets 定位每個點的時間）。

#### ahi_detail（睡眠呼吸暫停指數明細，最大表）
- **實體類**：`AhiDetail`
- **行數**：27,697
- **用途**：睡眠期間逐分鐘 AHI（Apnea-Hypopnea Index，呼吸暫停低通氣指數）

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| timestamp | INTEGER PK | 時間（Unix 秒） | |
| user_id | TEXT | 使用者 ID | |
| date | TEXT | 日期 | `2026-08-17` |
| ahi | INTEGER | AHI 值（次/小時） | 0（多數為 0，偶發 >0） |
| upload | INTEGER | 上傳狀態 | |

---

### 分類 5：血氧（白天）

#### oxygen_detail（白天血氧明細）
- **實體類**：`DailyOxygenDetail`
- **行數**：265
- **用途**：白天單次血氧測量記錄

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| timeStamp | INTEGER PK | 測量時間（Unix 秒） | |
| user_id | TEXT | 使用者 ID | |
| date | TEXT | 日期 | |
| spo2 | INTEGER | 血氧飽和度（%） | 90~99 |
| type | INTEGER | 測量型別 | `1`=手動/單次，`2`=自動/全天監測 |
| reliability | INTEGER | 可信度 | 3 |
| status | INTEGER | 測量狀態 | 0=正常 |
| r_value | INTEGER | 相關係數（除錯用） | 0 |
| debug | INTEGER | 除錯值 | 0 |
| upload | INTEGER | 上傳狀態 | |

#### oxygen_stats（血氧日統計）
- **實體類**：`DailyOxygenStats`
- **行數**：14
- **用途**：每天血氧最高/最低/最新彙總

| 欄位 | 型別 | 含義 |
|---|---|---|
| date | TEXT PK | 日期 |
| user_id | TEXT | 使用者 ID |
| latest_oxygen_timestamp | INTEGER | 最新測量時間 |
| latest_oxygen | INTEGER | 最新血氧值 |
| min_oxygen_timestamp | INTEGER | 最低血氧時間 |
| min_oxygen | INTEGER | 最低血氧值（%） |
| max_oxygen_timestamp | INTEGER | 最高血氧時間 |
| max_oxygen | INTEGER | 最高血氧值 |
| detail | TEXT | 每小時血氧陣列（`值-計數` 格式，如 `96-2,95-5`） |
| upload | INTEGER | 上傳狀態 |

#### oxygen_warn_detail（血氧告警記錄）
- **實體類**：`OxygenWarnDetail`
- **行數**：0（無告警）

| 欄位 | 型別 | 含義 |
|---|---|---|
| date | TEXT | 日期 |
| start_time | INTEGER | 告警開始 |
| end_time | INTEGER PK | 告警結束 |
| min_spo2 | INTEGER | 期間最低血氧 |
| max_spo2 | INTEGER | 期間最高血氧 |
| upload | INTEGER | 上傳狀態 |

---

### 分類 6：壓力

#### stress_detail（壓力分鐘級明細，核心表）
- **實體類**：`StressDetail`
- **行數**：6,671
- **用途**：逐分鐘壓力值及心率變異性指標

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| timestamp | INTEGER PK | 測量時間（Unix 秒） | |
| user_id | TEXT | 使用者 ID | |
| type | INTEGER | 測量型別 | `10`=靜息校準（1 條），`11`=常規測量（6670 條） |
| stress | INTEGER | 壓力值（0~100） | 50（<30 放鬆，30~60 正常，60~80 中高，>80 高壓） |
| reliability | INTEGER | 可信度 | 16 |
| upload | INTEGER | 上傳狀態 | |
| sdnn | INTEGER | SDNN 心率變異性（ms） | 21 |
| rmssd | INTEGER | RMSSD 心率變異性（ms） | 28 |

#### stress_stats（壓力日統計）
- **實體類**：`StressStats`
- **行數**：14
- **用途**：每天壓力等級分佈和均值

| 欄位 | 型別 | 含義 |
|---|---|---|
| _id | INTEGER PK | 自增主鍵 |
| day_time | INTEGER | 日期（0 點 Unix 秒） |
| latest_stress_timestamp | INTEGER | 最新壓力測量時間 |
| latest_stress | INTEGER | 最新壓力值 |
| detail | TEXT | 每半小時壓力值陣列（48 元素） |
| date | TEXT | 日期 |
| stress_balance | REAL | 壓力平衡分數 |
| high_stress_duration | INTEGER | 高壓時長（分鐘） |
| relax_duration | INTEGER | 放鬆時長（分鐘） |
| normal_duration | INTEGER | 正常時長（分鐘） |
| medium_duration | INTEGER | 中壓時長（分鐘） |
| high_duration | INTEGER | 高壓時長（分鐘，與 high_stress_duration 重複欄位） |
| avg_stress_val | INTEGER | 日均壓力值 |
| low_stress | INTEGER | 最低壓力值 |
| high_stress | INTEGER | 最高壓力值 |
| upload | INTEGER | 上傳狀態 |

---

### 分類 7：運動

#### sport_record（運動記錄彙總，核心表）
- **實體類**：`com.heytap.wearable.support.health.common.entity.SportRecord`
- **行數**：22
- **用途**：每次運動一行的彙總資料

| 欄位 | 型別 | 含義 | 格式/樣例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | |
| user_id | TEXT | 使用者 ID | `default_user` |
| sport_id | TEXT | 運動唯一 ID | `6a8d4ee7_0001_0000_01fdd4b7_04f` |
| sport_type | INTEGER | 運動型別 ID（與 sports_type 表一致，完整對映見 sports_type 表） | `54`=自動識別步行，`32`=橢圓機，`35`=自由訓練 |
| sport_name | TEXT | 運動名稱（空，由 sport_type 對映） | |
| start_time | INTEGER | 開始時間（Unix 秒） | |
| end_time | INTEGER | 結束時間（Unix 秒） | |
| total_time | INTEGER | 運動時長（秒） | 660 = 11 分鐘 |
| total_calories | INTEGER | 消耗（kcal） | 50 |
| avg_heartrate | INTEGER | 平均心率（bpm） | 113 |
| max_heartrate | INTEGER | 最高心率（bpm） | 124 |
| heartrate_zone | TEXT | 心率區間時長陣列（5 元素，秒） | `642,0,0,0,0` |
| time_zone | TEXT | 時區 | `+0800` |
| data_version | INTEGER | 資料版本 | 0 |
| extra | TEXT | **擴充套件欄位 JSON**（26 個欄位，見下方） | |
| sync_state | INTEGER | 同步狀態 | 0 |
| upload | INTEGER | 上傳狀態 | 0 |

**sport_type 列舉**（基於反編譯 `SportConstants.Type` 常量類，更正此前錯誤推斷）：

| sport_type | 運動名稱 | 父型別 |
|---|---|---|
| 54 | 自動識別步行 | 步行(4) |
| 32 | 橢圓機 | 健身(1) |
| 35 | 自由訓練 | 健身(1) |

> **注意**：此前文件中"54=戶外跑步、32=步行、35=騎行"為錯誤推斷，已根據反編譯原始碼更正。完整 106 種運動型別對映見下方 `sports_type` 表。

**extra JSON 欄位說明**：

| 欄位 | 含義 | 樣例 |
|---|---|---|
| distance | 距離（m） | 811 |
| steps | 步數 | 993 |
| aveSpeed | 平均速度（cm/s） | 814 |
| fastestSpeed | 最快速度 | 544 |
| avgStepRate | 平均步頻（步/分鐘） | 90 |
| fastestStepRate | 最快步頻 | 149 |
| avgStride | 平均步幅（cm） | 81 |
| fastestStride | 最大步幅 | 91 |
| avgStance | 平均觸地時間 | 0 |
| avgVertical | 平均垂直幅度 | 0 |
| height | 爬升（m） | 80 |
| maxElevation | 最高海拔（m） | 420 |
| cumulativeDecline | 累計下降（m） | 196 |
| relativeHeight | 相對高度 | 5 |
| fatTime | 燃脂時長（秒） | 399 |
| runwayLength | 跑道長度（m） | 400 |
| numberOfTurns | 轉彎次數 | 0 |
| paceType | 配速型別 | 0 |
| recordGrade | 記錄等級 | 0 |
| barometerStatus | 氣壓計狀態 | 2 |
| avgPower | 平均功率 | 0 |
| stanceBalance | 觸地平衡 | 0 |
| stanceTimeEvaluate | 觸地時間評估 | 0 |
| verticalEvaluate | 垂直幅度評估 | 0 |
| imperialDistance | 英制距離 | 50 |
| kmPace | 公里配速陣列（秒/km） | `[807]` |

#### sport_detail（運動過程明細）
- **實體類**：`SportDetail`
- **行數**：22
- **用途**：每次運動的過程資料（配速、心率、步頻等逐秒陣列）

| 欄位 | 型別 | 含義 | 格式 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | |
| user_id | TEXT | 使用者 ID | |
| sport_id | TEXT | 關聯 sport_record.sport_id | |
| time_stamp | TEXT | **GZIP 壓縮的時間戳陣列** | 二進位制（1f8b 開頭），解壓後為逗號分隔的 Unix 秒陣列 |
| heart_rate_detail | TEXT | 逐秒心率陣列（逗號分隔） | |
| state_detail | TEXT | 運動狀態陣列 | |
| data_version | INTEGER | 資料版本 | |
| extra | TEXT | 擴充套件欄位 | |

> **重要**：`time_stamp` 欄位是 **GZIP 壓縮的二進位制**（魔數 `1f8b`），不是文字。解壓後為逗號分隔的 Unix 秒時間戳陣列，長度與 heart_rate_detail 等陣列一一對應。讀取時需先 gzip 解壓。
>
> 同表中 `pace_detail`、`frequency_detail`、`elevation_detail`、`distance_detail`、`stamina_detail`、`lap_detail`、`stroke_detail`、`swim_type_detail`、`swim_time_detail` 等欄位在當前資料庫中為 NULL（該運動型別未採集）。

#### sport_gps（運動 GPS 軌跡）
- **實體類**：`SportGps`
- **行數**：12（僅 12 次運動有 GPS 資料）
- **用途**：戶外運動的 GPS 軌跡點

| 欄位 | 型別 | 含義 | 格式 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | |
| user_id | TEXT | 使用者 ID | |
| sport_id | TEXT | 關聯 sport_record.sport_id | |
| time_stamp | TEXT | **GZIP 壓縮的時間戳陣列** | 同 sport_detail |
| longitude | TEXT | 經度陣列（逗號分隔，放大儲存） | |
| latitude | TEXT | 緯度陣列（逗號分隔） | |
| speed | TEXT | 速度陣列 | |
| state | TEXT | GPS 狀態陣列 | |

> 經緯度為整數放大儲存（通常 ×10^6 或 ×10^7），使用時需除以對應倍數。

#### sport_goal（運動目標）
- **實體類**：`SportGoal`
- **行數**：2

| 欄位 | 型別 | 含義 |
|---|---|---|
| _id | INTEGER PK | 自增主鍵 |
| user_id | TEXT | 使用者 ID |
| sport_type | INTEGER | 運動型別 |
| goal_type | INTEGER | 目標型別 |
| goal_value | INTEGER | 目標值 |
| distance | INTEGER | 目標距離 |

#### sports_type（運動型別配置表）
- **實體類**：`com.heytap.wearable.support.health.common.entity.SportsType`
- **行數**：106
- **用途**：手錶支援的所有運動型別及配置（名稱由 `sport_type` 對映，`sport_name` 欄位恆為 `-1`）
- **對映來源**：反編譯 `com.heytap.wearable.support.health.common.sports.constants.SportConstants` 常量類（`FatherType` + `Type` 內部類）+ `res/values-zh-rCN/strings.xml` 中文資源

| 欄位 | 型別 | 含義 |
|---|---|---|
| sport_father_type | INTEGER | 父型別（大類，見下方列舉） |
| sport_type | INTEGER | 運動型別 ID（見下方完整對映表） |
| sport_uuid | TEXT PK | 運動唯一標識（32 位 hex，無橫線），如 `9ae28f29324e44fbad1d3b6ffb5ee74f` |
| sport_name | TEXT | 運動名稱（恆為 `-1`，實際名稱由 sport_type 動態對映） |
| sport_source | INTEGER | 來源：`0`=系統預置（已新增/可配置），`3`=系統預置（未新增/隱藏） |
| sport_add_state | INTEGER | 新增狀態：`1`=未新增（使用者未啟用），`2`=已新增（使用者已啟用，出現在運動列表中） |
| selected_data | TEXT | 已選資料欄位 ID 陣列（逗號分隔），`-1`=無 |
| support_data | TEXT | 支援的資料欄位 ID 陣列（逗號分隔），`-1`=無 |
| timestamp | INTEGER | 更新時間（**毫秒**，13 位 Unix 時間戳） |
| sports_default_position | INTEGER | 預設排序位置（數字越小越靠前，200=最前，95=最後） |

**sport_father_type 列舉**（來自 `SportConstants.FatherType`）：

| 值 | 常量名 | 中文分類 | CSV 中包含的型別數 |
|---|---|---|---|
| 1 | FATHER_TYPE_FITNESS | 健身 | 31 |
| 2 | FATHER_TYPE_RUN | 跑步 | 5 |
| 4 | FATHER_TYPE_WALK | 步行 | 2 |
| 5 | FATHER_TYPE_CYCLING | 騎行 | 2 |
| 6 | FATHER_TYPE_SWIM | 游泳 | 1 |
| 7 | FATHER_TYPE_CUSTOM_SPORTS | 定製運動 | 0（CSV 中無此型別） |
| 8 | FATHER_TYPE_YOGA | 瑜伽 | 14 |
| 9 | FATHER_TYPE_DANCE | 舞蹈 | 10 |
| 10 | FATHER_TYPE_OUTDOOR | 戶外 | 8 |
| 11 | FATHER_TYPE_BALL | 球類 | 13 |
| 12 | FATHER_TYPE_SNOW | 冰雪 | 7 |
| 13 | FATHER_TYPE_WATER | 水上 | 7 |
| 14 | FATHER_TYPE_LEISURE | 休閒 | 7 |
| 19 | FATHER_TYPE_WARMUP_STRETCH | 熱身拉伸 | 0（CSV 中無此型別） |

**sport_type 完整對映表**（按父型別分組，共 106 種，來自 `SportConstants.Type` + 中文資源）：

**父型別 1 · 健身（31 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 32 | ELLIPTICAL_MACHINE | 橢圓機 | 0 | 2 |
| 33 | ROWING_MACHINE | 划船機 | 0 | 2 |
| 35 | FREE_TRAINING | 自由訓練 | 0 | 2 |
| 55 | PHYSICAL_TRAINING | 綜合體能訓練 | 3 | 1 |
| 201 | POWER_TRAINING | 爆發力訓練 | 3 | 1 |
| 202 | BACK_EXTENSION | 背部訓練 | 3 | 1 |
| 204 | MOUNTAIN_CLIMBING_MACHINE | 登山機 | 3 | 1 |
| 205 | BELLY_EXERCISE | 腹部訓練 | 3 | 1 |
| 206 | CORE_EXERCISE | 核心訓練 | 3 | 1 |
| 207 | FENCING | 擊劍 | 3 | 1 |
| 208 | SHOULDER_TRAINING | 肩部訓練 | 3 | 1 |
| 209 | BODYBUILDING_EXERCISE | 健身操 | 3 | 1 |
| 210 | NECK_TRAINING | 頸部訓練 | 3 | 1 |
| 211 | STRENGTH_TRAINING | 力量訓練 | 3 | 1 |
| 213 | SENSITIVITY_TRAINING | 靈敏性訓練 | 3 | 1 |
| 214 | FIT_BALL_TRAINING | 平衡性訓練 | 3 | 1 |
| 215 | BOXING | 拳擊 | 3 | 1 |
| 216 | JUDO | 柔道 | 3 | 1 |
| 217 | FLEXIBILITY_TRAINING | 柔韌性訓練 | 3 | 1 |
| 218 | UPPER_LIMB_TRAINING | 上肢訓練 | 3 | 1 |
| 219 | SHOOTING | 射擊 | 3 | 1 |
| 220 | ARCHERY | 射箭 | 3 | 1 |
| 222 | STEP_TRAINING_MACHINE | 踏步機 | 3 | 1 |
| 223 | TAEKWONDO | 跆拳道 | 3 | 1 |
| 224 | SUPREME_POLE | 太極 | 3 | 1 |
| 225 | GYMNASTICS | 體操 | 3 | 1 |
| 227 | WUSHU | 武術 | 3 | 1 |
| 228 | LOWER_LIMB_TRAINING | 下肢訓練 | 3 | 1 |
| 229 | CHEST_TRAINING | 胸部訓練 | 3 | 1 |
| 230 | THE_WAIST_TRAINING | 腰部訓練 | 3 | 1 |

> 健身類另有 4 種在常量中定義但 CSV 中未出現：203=單槓(HORIZONTAL_BAR)、212=面部訓練(TRAINING_OF_FACE)、221=雙槓(PARALLEL_BARS)、226=髖部訓練(HIP_TRAINING)

**父型別 2 · 跑步（5 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 13 | OUTDOOR_PHYSICAL_RUN | 戶外體能跑步 | 0 | 2 |
| 14 | INDOOR_PHYSICAL_RUN | 室內體能跑步 | 0 | 2 |
| 17 | OUTDOOR_FAT_REDUCE_RUN | 戶外減脂跑步 | 0 | 2 |
| 18 | INDOOR_FAT_REDUCE_RUN | 室內減脂跑步 | 1 | 2 |
| 909 | PLAYGROUND_RUN | 操場跑步 | 0 | 2 |

**父型別 4 · 步行（2 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 1 | WALK | 戶外健走 | 0 | 2 |
| 19 | INDOOR_FITNESS_WALK | 室內健走 | 0 | 2 |

> 另有 54=AUTO_DETECT_WALK（自動識別步行）出現在 sport_record 表中，但不在 sports_type 配置表內

**父型別 5 · 騎行（2 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 3 | RIDE | 戶外騎行 | 0 | 2 |
| 34 | INDOOR_MOTION_BIKE | 室內騎行 | 3 | 1 |

**父型別 6 · 游泳（1 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 7 | SWIM | 泳池游泳 | 0 | 2 |

> 另有 1200=OPEN_WATER_SWIMMING（開放水域游泳）在常量中定義但 CSV 中未出現

**父型別 8 · 瑜伽（14 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 56 | YOGA | 瑜伽 | 3 | 1 |
| 301 | ANUSARA | 阿奴薩拉 | 3 | 1 |
| 302 | ASHTANGA_YOGA | 阿斯湯加瑜伽 | 3 | 1 |
| 303 | IYENGAR_YOGA | 艾揚格瑜伽 | 3 | 1 |
| 304 | FLIGHT_YOGA | 飛行瑜伽 | 3 | 1 |
| 305 | HATHA_YOGA | 哈他瑜伽 | 3 | 1 |
| 306 | AERIAL_YOGA | 空中瑜伽 | 3 | 1 |
| 307 | PHYSIASTRICS_YOGA | 理療瑜伽 | 3 | 1 |
| 308 | FLOW_YOGA | 流瑜伽 | 3 | 1 |
| 309 | MEDITATION | 冥想 | 3 | 1 |
| 310 | VIPASSANA_YOGA | 內觀流瑜伽 | 3 | 1 |
| 311 | PILATES | 普拉提 | 3 | 1 |
| 312 | YIN_YOGA | 陰瑜伽 | 3 | 1 |
| 313 | PREGNANCY_YOGA | 孕瑜伽 | 3 | 1 |

**父型別 9 · 舞蹈（10 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 401 | BALLET | 芭蕾舞 | 3 | 1 |
| 402 | DISCO | 迪斯科 | 3 | 1 |
| 403 | BELLY_DANCE | 肚皮舞 | 3 | 1 |
| 404 | SQUARE_DANCING | 廣場舞 | 3 | 1 |
| 405 | WALTZ | 華爾茲 | 3 | 1 |
| 406 | STREET_DANCE | 街舞 | 3 | 1 |
| 407 | JAZZINESS | 爵士舞 | 3 | 1 |
| 408 | LATIN_DANCE | 拉丁舞 | 3 | 1 |
| 409 | TANGO | 探戈 | 3 | 1 |
| 410 | TAP_DANCE | 踢踏舞 | 3 | 1 |

**父型別 10 · 戶外（8 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 36 | MOUNTAINEERING | 登山 | 0 | 2 |
| 37 | OVERLAND | 越野 | 3 | 1 |
| 501 | BUNGEE_JUMPING | 高空彈跳 | 3 | 1 |
| 502 | SLIDING_PLATE | 滑板 | 3 | 1 |
| 503 | ROLLER_SKATING | 輪滑 | 3 | 1 |
| 504 | ROCK_CLIMBING | 攀巖 | 3 | 1 |
| 505 | PARKOUR | 跑酷 | 3 | 1 |
| 506 | PEDESTRIANISM | 徒步 | 3 | 1 |

**父型別 11 · 球類（13 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 8 | GOLF | 高爾夫 | 3 | 1 |
| 31 | BADMINTON | 羽毛球 | 0 | 2 |
| 601 | CRICKET | 板球 | 3 | 1 |
| 602 | BASEBALL | 棒球 | 3 | 1 |
| 603 | RUGBY | 橄欖球 | 3 | 1 |
| 604 | BASKETBALL | 籃球 | 3 | 1 |
| 605 | SOFTBALL | 壘球 | 3 | 1 |
| 606 | GATEBALL | 門球 | 3 | 1 |
| 607 | VOLLEYBALL | 排球 | 3 | 1 |
| 608 | TABLE_TENNIS | 乒乓球 | 3 | 1 |
| 609 | HOCKEY | 曲棍球 | 3 | 1 |
| 610 | TENNIS | 網球 | 0 | 2 |
| 611 | FOOTBALL | 足球 | 3 | 1 |

**父型別 12 · 冰雪（7 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 701 | CURLING | 冰壺 | 3 | 1 |
| 702 | ICE_HOCKEY | 冰球 | 3 | 1 |
| 703 | BIATHLON | 冬季兩項 | 3 | 1 |
| 704 | SKATING | 滑冰 | 3 | 1 |
| 705 | SKIING | 滑雪 | 0 | 2 |
| 706 | BOBSLEIGH | 雪車 | 3 | 1 |
| 707 | SLEIGH | 雪橇 | 3 | 1 |

**父型別 13 · 水上（7 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 801 | SURFING | 衝浪 | 3 | 1 |
| 802 | SAILBOAT | 帆船 | 3 | 1 |
| 803 | MOTORBOAT | 摩托艇 | 3 | 1 |
| 804 | CANOE_AND_KAYAK | 皮划艇 | 3 | 1 |
| 805 | DRIFTING | 漂流 | 3 | 1 |
| 806 | ROWING | 賽艇 | 3 | 1 |
| 807 | WATER_POLO | 水球 | 3 | 1 |

> 另有 808=DIVING（跳水）在常量中定義但 CSV 中未出現

**父型別 14 · 休閒（7 種）**

| sport_type | 常量名 | 中文名稱 | sport_source | sport_add_state |
|---|---|---|---|---|
| 901 | TUG_OF_WAR | 拔河 | 3 | 1 |
| 902 | FLY_A_KITE | 放風箏 | 3 | 1 |
| 903 | DARTS | 飛鏢 | 3 | 1 |
| 904 | FRISBEE | 飛盤 | 3 | 1 |
| 905 | WALK_THE_DOG | 遛狗 | 3 | 1 |
| 906 | HORSE_RIDING | 騎馬 | 3 | 1 |
| 908 | ROPE_SKIPPING | 跳繩 | 0 | 2 |

> 另有 907=SHUTTLECOCK_KICKING（踢毽子）在常量中定義但 CSV 中未出現

**sport_uuid 說明**：每個運動型別有一個固定的 32 位 hex UUID（無橫線），用於手錶與手機之間的運動型別同步。同一 sport_type 在不同裝置上的 sport_uuid 相同（如戶外體能跑步 13 的 UUID 恆為 `9ae28f29324e44fbad1d3b6ffb5ee74f`）。

**sport_type 編號規律**：
- 小數字（1~56）：核心運動型別，跨父型別分佈
- 201~230：健身類細分
- 301~313：瑜伽類細分
- 401~410：舞蹈類細分
- 501~506：戶外類細分
- 601~611：球類細分
- 701~707：冰雪類細分
- 801~808：水上類細分
- 901~909：休閒類細分
- 1001~1003：定製運動（戶外/室內/水上）
- 1200：開放水域游泳（特殊編號）

---

### 分類 8：海拔氣壓

#### altitude_pressure_stats（當前海拔氣壓統計）
- **實體類**：`CurAltitudePressureDetail`（注意類名與表名不同）
- **行數**：1
- **用途**：當前/最近一次海拔氣壓測量彙總

| 欄位 | 型別 | 含義 | 樣例 |
|---|---|---|---|
| _id | INTEGER PK | 自增主鍵 | 4429 |
| error_code | INTEGER | 感測器錯誤碼 | 0=正常 |
| altitude | INTEGER | 當前海拔（m） | 40 |
| pressure | INTEGER | 當前氣壓（hPa） | 1006 |
| max_altitude | INTEGER | 最高海拔 | 66 |
| max_altitude_time | INTEGER | 最高海拔時間 | |
| min_altitude | INTEGER | 最低海拔 | 16 |
| min_altitude_time | INTEGER | 最低海拔時間 | |
| max_pressure | INTEGER | 最高氣壓 | 1013 |
| max_pressure_time | INTEGER | 最高氣壓時間 | |
| min_pressure | INTEGER | 最低氣壓 | 1004 |
| min_pressure_time | INTEGER | 最低氣壓時間 | |
| start_time | INTEGER | 統計開始時間 | |
| end_time | INTEGER | 統計結束時間 | |

#### altitude_pressure_detail（海拔氣壓明細）
- **實體類**：`DailyAltitudePressureDetail`
- **行數**：0（無明細資料）

| 欄位 | 型別 | 含義 |
|---|---|---|
| _id | INTEGER PK | 自增主鍵 |
| altitude | INTEGER | 海拔 |
| pressure | INTEGER | 氣壓 |
| point_id | INTEGER | 點 ID |

---

### 分類 9：系統與其他

#### room_master_table（Room 後設資料）
- **用途**：Android Room ORM 內部表，儲存資料庫身份雜湊

| 欄位 | 型別 | 含義 | 樣例 |
|---|---|---|---|
| id | INTEGER PK | 固定值 42 | 42 |
| identity_hash | TEXT | 資料庫 Schema 雜湊 | `ebb344ed0195d5b71a49994aae165889` |

#### sqlite_sequence（自增序列）
- **用途**：SQLite 內部表，記錄各自增主鍵表的當前最大值

| 欄位 | 型別 | 含義 |
|---|---|---|
| name | TEXT | 表名 |
| seq | INTEGER | 當前最大自增值 |

#### 以下表當前為空（0 行），保留結構供未來使用：

| 表名 | 用途 |
|---|---|
| daily_minor_text | 每日小提示/文案 |
| daily_target_record | 每日目標達成記錄 |
| fall_detail | 跌倒檢測記錄 |
| health_record | 健康記錄（手動錄入） |
| insight_record | 健康洞察/建議記錄 |
| mcu_sync_record | MCU（手錶韌體）同步記錄 |
| medal_group_data | 勳章分組 |
| medal_table | 勳章獲得記錄 |

---

## 四、特殊欄位處理指南

### 1. GZIP 壓縮欄位
`sport_detail.time_stamp` 和 `sport_gps.time_stamp` 為 GZIP 壓縮二進位制：
```python
import gzip
raw = row['time_stamp']  # bytes，以 1f 8b 開頭
timestamps = gzip.decompress(raw).decode().split(',')
```

### 2. JSON 欄位
`sport_record.extra` 為標準 JSON，直接 `json.loads()` 解析即可，包含 26 個運動擴充套件指標。

### 3. 逗號分隔陣列
`health_data.step_hours`、`daily_detail.step_detail`、`sleep_detail.sleep`、`stress_stats.detail` 等欄位為逗號分隔整數陣列：
- `*_hours`：48 元素 = 每半小時一個值
- `daily_detail.*_detail`：1440 元素 = 每分鐘一個值
- `sleep_detail.sleep`：元素個數 = 睡眠總分鐘數

### 4. 放大儲存的值
- `sleep_breath_detail.breath`：實際呼吸率 = 值 / 10
- `sport_gps.longitude/latitude`：實際座標 = 值 / 10^7（或 10^6，需根據範圍判斷）
- `user_info.weight`：實際體重 = 值 / 1000（kg）
- `sport_record.extra.aveSpeed`：實際速度 = 值 / 100（m/s）

### 5. 時間戳
- 絕大多數 `timestamp` 為 **Unix 秒**（10 位）
- `sports_type.timestamp` 為 **毫秒**（13 位）
- `sleep_stats.fall_asleep_time / wake_time` 為 -1 表示無資料

---

## 五、表關係圖

```
user_info (1) ──┐
                ├── health_data (每日彙總) ── daily_detail (分鐘明細)
                ├── heartrate_detail ── heartrate_table(日指標) ── hrstatistics*(區間)
                ├── sleep_detail ── sleep_stats ── sleep_breath_detail / sleep_oxygen_detail / ahi_detail
                ├── oxygen_detail ── oxygen_stats
                ├── stress_detail ── stress_stats
                └── sport_record ── sport_detail / sport_gps
                                    └── sports_type (型別字典)
```

所有業務表透過 `user_id`（預設 `default_user`）和 `date` 關聯；運動表透過 `sport_id` 關聯。

---

*文件更新時間：2026-09-08 | 基於運動健康 4.0.1 + 運動 4.0.22 反編譯（SportConstants 常量類）+ health.db 實際結構驗證 | sports_type 表 106 種運動型別對映已更正完善*
