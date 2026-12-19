# Changelog

## 未发布

### Fixed

- 半夜长时间清醒不再把一晚拆成两场：手表会把「起夜两小时」上报成两段睡眠锚点
  夹一条长清醒分期，之前那段清醒既不计入睡眠也不计入清醒，分期构成显示 14 分钟、
  夜间节律图却画了两个多小时，午睡和睡眠效率也跟着算错。现在两段锚点之间只要
  空档基本被清醒分期填满、且整段还像一场睡眠，就并成同一晚；已入库的历史睡眠
  在升级到数据库 v16 时自动重算。
- 准备度不再在整晚没戴手表时用日间数据凑分：睡眠、HRV、静息心率都没有时
  直接显示「数据不足」，不再拿白天的压力或运动恢复算出一个虚高的分数。
  首页环比、准备度详情的 7 日均值与区间统计也只统计真正计算过的日子。

## 0.1.8 — 2026-12-03

### Added

- 睡眠详情的「日」视图支持左右滑动切换前一天/后一天：手势和日期条上的
  左右箭头都能用，最多回看近 30 天；切到没有数据的日子会显示空状态，仍可
  继续滑动。睡眠结构、评分、呼吸暂停记录会一起换成当天的数据。

## 0.1.7 — 2026-12-02

### Changed

- 心率趋势图不再统一按 10 分钟/天聚合：日视图直接画全部原始采样（运动、
  情绪波动造成的尖峰都会保留）；周视图改为 30 分钟均值、月视图 3 小时、
  半年 12 小时、年视图日均，点数从原来的 7/30 个提升到 168–365 个。
- 聚合桶从本地零点对齐，年视图的日桶不会切在早上 8 点；连续几个桶没有
  采样时曲线断开，不把摘表时间画成假横线。

### Fixed

- 修正首页心率趋势在周/月视图只能看到日均的问题。
- 划掉 App 后手表心率仍会由前台服务补推给博客，博客「最后更新」不再停在
  最后一次打开 App 的时间（服务端按时间戳去重，和前台推送重叠也安全）。

## 0.1.6 — 2026-12-02

### Fixed

- 手表不再固定显示「年龄 30、最大心率 195」：断开 Gadgetbridge 里写死的
  `ActivityUser`（30 岁 / 175cm / 70kg / 性别未知），连接时改用本人档案
  （生日、身高、体重、性别）通过 `FitnessData UserInfo (0x07/0x02)` 上报；
  连接就绪后再补发一次，档案或最大心率设置变化时立即重发。
- 心率区间按真实年龄、静息心率与最大心率下发，不再使用固定值。
- 修正 `DebugRequest` 在无 TLV 时的空指针。
- 联系人同步：按列名读取通讯录（不再依赖固定列序），星标联系人/通话记录读取
  失败会记日志而不是静默吞掉；先发空集合清掉手表旧联系人，再写入真实联系人，
  并记录候选数量与手表容量，避免重复条目和假号码残留。
- 通知同步：识别 `com.wenjun.aicallguard` 的来电通知并提取号码，手表来电提醒
  不再显示整段通知文本。

### Added

- adb 协议探针：仅 `android.permission.DUMP` 可触发，用于对照实验华为手表的
  原始命令与应答（抓包/逆向调试用，不参与正常业务）。
- 手表工具页新增联系人同步入口与同步结果提示。

## 0.1.1 — 2026-11-16

### Added

- Added running-dynamics grades and advice for vertical oscillation and left/right
  ground-contact balance, with boundary tests.
- Made workout-detail long screenshots explicit as “分享长图”, capped very tall
  captures at an 18-megapixel budget, and kept the original scroll position after capture.
- Redesigned sleep detail with score hero, stage timeline, composition, HRV and apnea cards.
- Added day/week/month sleep views with responsive two-column layouts.
- Added complete automatic and manual localization for every Flutter page, dialog,
  dynamic message, Android notification, app label and TTS voice.
- Added contributor, security and code-of-conduct documentation.
- Added alternative destination routes and an in-navigation route switcher.
- Added a default MapLibre/Protomaps PMTiles map with Liberty light and dark
  styles, orange tracks, numbered kilometer labels, and road names.

### Changed

- Added light- and dark-theme screenshots and linked the Gadgetbridge
  Huawei/Honor pairing guide from the bilingual READMEs.
- Synced the latest private-repository sleep and sync fixes while keeping the
  public build free of private domains and release credentials.
- Prepared a sanitized public repository with bilingual READMEs, privacy and
  permission documentation, third-party notices, CI, Dependabot, issue/PR
  templates, and environment-based cloud/signing configuration.
- Removed default private cloud and ephemeris endpoints from the public build.
- Documented environment-based Android release signing, arm64 build guidance,
  certificate verification, and the in-place `adb install -r` flow in
  `docs/RELEASE_SIGNING.md`.
- Split sleep data models, controller, style tokens, chart painters and widgets into
  separate files.
- Clarified AGPL-3.0 commercial and network-service obligations.

### Fixed

- Workout screenshots now ask “长图 / 当前页”; long capture includes the map,
  measures the fully expanded lazy list before composing, overlaps each frame,
  waits for cards to render, hides share/export controls, and saves to
  `Pictures/Vitaloop`.
- Confirmed `sportHeartPosture=1` is the standing/upright posture selector, not
  reserve-heart-rate mode; the raw technical field is now hidden from the workout
  summary.
- Moved kilometer splits to the end of workout details, corrected field
  `300010037` to “运动心率表现”, and clarified that “训练积分” is a raw watch
  training-points value rather than load, EPOC or calories.
- Destination navigation now reroutes from the current position after a sustained
  off-route period; imported fixed routes remain unchanged.
- Declared the Android vibrate permission so watch-triggered find-phone alerts
  can ring and vibrate reliably.
- Removed confusing POI dots and dashed administrative boundaries from workout
  maps.
- Prevented translated settings chips and long sleep labels from overflowing narrow screens.
