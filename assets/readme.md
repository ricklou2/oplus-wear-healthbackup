# OPPO 运动健康 App · health.db 数据库对照表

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
