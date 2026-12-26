# 牛九牌在线对战平台 Spec (Android 原生版)

## Why
牛九牌是中国西北地区传统扑克牌游戏，目前缺乏高质量线上版本。本项目将其完整数字化，支持3-4人远程实时联机，P2P直连零服务器成本。

## What Changes
- **BREAKING**：技术栈从 Unity 2022 LTS 切换为 **Kotlin + Jetpack Compose（Android 原生）**
- **BREAKING**：平台范围缩窄为 **仅 Android**（取消 PC/Windows/macOS/iOS）
- P2P全互联（webrtc-android DataChannel + STUN/TURN）
- 房间系统：创建/加入/预览/规则配置，开局后锁定
- 完整牛九牌V5规则引擎：13个核心算法 + GameConfigManager动态适配
- 8项可配置游戏规则，含二级限制选项
- 本地战局记录与复盘（JSON存储）
- 国风典雅UI主题（暗金配色，Jetpack Compose 实现）

## Impact
- Affected specs: 全部（技术栈与平台范围变更）
- Affected code: 新增 Android 工程 `niu-jiu-android/`；旧 Unity 工程 `niu-jiu-poker/` 保留作参考不再迭代

---

## ADDED Requirements

### Requirement: 技术架构
系统 SHALL 基于 Kotlin + Jetpack Compose 构建 Android 原生应用，采用 Client-Client P2P 架构，房主即主机。

| 层级 | 技术选择 | 说明 |
|------|----------|------|
| 语言 | Kotlin | Android 原生首选 |
| UI框架 | Jetpack Compose + Material3 | 声明式UI，适配设计稿 |
| 最小SDK | minSdk 26 / targetSdk 34 | 覆盖 Android 8.0+ |
| 联机方案 | org.webrtc (webrtc-android) DataChannel | P2P直连，低延迟 |
| NAT穿透 | STUN + TURN | STUN基础穿透，TURN中继兜底 |
| 序列化 | kotlinx.serialization (JSON) | 消息与战局记录 |
| 本地存储 | 应用私有目录 JSON 文件 | 战局记录 |
| 异步 | Kotlin Coroutines + StateFlow | 状态管理与同步 |

#### Scenario: 房主承载游戏逻辑
- **WHEN** 房主创建房间并开始游戏
- **THEN** 房主作为权威服务器计算所有游戏逻辑（13个算法），通过 DataChannel 广播状态

#### Scenario: 客机仅发送指令
- **WHEN** 客机玩家出牌
- **THEN** 客机发送操作指令给房主，房主验证后广播结果

### Requirement: P2P联机通信
系统 SHALL 通过 WebRTC DataChannel 实现 P2P 通信，三层 NAT 穿透：直连 > STUN > TURN 中继，目标延迟 <50ms。

#### Scenario: 信令交换
- **WHEN** 房主创建房间生成8位房间码，客机输入房间码加入
- **THEN** 双方通过信令通道（手动复制SDP/轻量信令）交换连接信息后建立 DataChannel

#### Scenario: TURN 兜底
- **WHEN** 对称 NAT 无法打洞
- **THEN** 自动切换 TURN 中继，用户无感知

#### Scenario: 心跳保活
- **WHEN** 连接建立后
- **THEN** 每5秒心跳，断线自动重连（最多3次）

### Requirement: 房间系统
系统 SHALL 支持创建房间、房间预览、8项规则配置、加入房间、开局锁定。

#### Scenario: 房间预览
- **WHEN** 玩家输入房间码
- **THEN** 显示房间ID、房主昵称、在线人数、8项规则配置快照

#### Scenario: 规则锁定
- **WHEN** 房主点击"开始游戏"
- **THEN** 规则配置快照冻结，整局不可修改，对局结束后重置

### Requirement: 牛九牌V5规则引擎（13个核心算法）
系统 SHALL 实现全部13个算法，纯 Kotlin 逻辑层，通过 GameConfigManager 动态适配。

- **A1 CardTypeDetector**：牌型识别（单牌/对子/三张/鱼/摆/亮子/鱼亮子/摆亮子/神鱼/神摆/四道三/三道四/双龙保珠/八对十六朿），区分公母
- **A2 GameConfigManager**：8项配置 + 快照冻结
- **A3 EatValidator**：吃牌验证（同类型比较 + 公牛吃虎/摆吃鱼/摆亮子吃鱼亮子等跨类型规则）
- **A4 ZhangsiChecker**：桌面牌数 + 出牌数 ≤ 16
- **A5 QiangtouDetector**：抢头出牌权检测（四道三/三道四/双龙保珠/八对十六朿）
- **A6 XinziCalculator**：信子值与得分计算
- **A7 MissedEatTracker**：漏吃追踪（前不吃后不打，**整局内**不可恢复，不跨局；新一局开始时重置）
- **A8 SitianTracker**：四天不破亮追踪
- **A9 XianpaiValidator**：掀牌验证（上家扣牌 + 桌面≤11）
- **A10 TiepaiCalculator**：上下八贴牌计算
- **A11 XianziBudgetSettler**：掀朿包朿信子预算结算
- **A12 ScoreCalculator**：总分汇总
- **A13 WinConditionChecker**：胜利判定（≥11叶朿牌，≥6叶够牌）

> 牌具修正：48张 = 扑克 2~K（12个点数 × 4花色），去掉A和大小王。地眼=2、长三=3(6点)、板凳=4 ··· 天=K。

### Requirement: 8项可配置游戏规则
| 编号 | 配置项 | 类型 | 默认值 |
|------|--------|------|--------|
| C1 | 神鱼神摆启用 | 开关 | 关闭 |
| C2 | 鱼亮子与摆亮子启用 | 开关 | 关闭 |
| C3 | 鱼亮子二级限制 | A/B | 选项A |
| C4 | 摆亮子二级限制 | A/B | 选项A |
| C5 | 四道三启用 | 开关 | 启用 |
| C6 | 三道四启用 | 开关 | 启用 |
| C7 | 双龙保珠启用 | 开关 | 启用 |
| C8 | 八对十六朿启用 | 开关 | 启用 |
| C8b | 八对十六朿二级限制 | A/B | 选项A |

### Requirement: 游戏流程（已与用户确认）

**术语层级**：一手（轮）＝一次出牌到两家不吃之间的过程；一局＝发完48张牌打完（或朿牌提前结束）。

**开桌扳点**：
- 每次开桌，每人从牌堆随机翻一张比点，点数最大者为头家
- 平点（任意两人同点）→ **全体重翻**，直到分出唯一头家
- 扳点只定头家，其余座位按**玩家进房顺序**依次坐 二家、三家（4人局再加缓家）

**座位**：
- 3人局：头家、二家、三家
- 4人局：头家、二家、三家、缓家。缓家整局轮空（无牌、不出牌）
- “末家”指三家

**发牌**：一局发完 48 张牌，每位在座玩家 16 张（缓家不发）

**出牌顺序（局内循环）**：
- 头家起手先出牌；**头家可以直接扣牌，第一手没有任何牌型限制**
- 固定顺序 头家→二家→三家→头家…… 循环：能吃的必须吃（可吃时按规则吃牌），直到某家出牌后其余两家都不要牌
- 某家出牌后两家都不吃 → 本手结束，**由出牌方获得下一手起手权继续起手**
- 三家全扣（无人出牌）→ 顺延开下一手，仍由头家起手（座位顺序自然循环回起点）
- 局内按 13 算法继续执行胀死（桌面累计+出牌≤16）、前不吃后不打、掀牌/贴牌、信子计分等规则

**局结束与结算**：
- 局结束条件：有人朿牌（≥11 叶直接胜）或 48 张牌打完（全部手牌出尽）
- 每局结束结算本局叶数/信子得分；**累计分从开桌起持续累加，直到散桌**

**局间换座（固定轮转，无“得分最高当头家”）**：
- 3人局：二家→头家，三家→二家，头家→三家
- 4人局：二家→头家，三家→二家，缓家→三家，本局头家→缓家
- 一局打完（不论输赢、是否全扣）结算完毕后按上述规则换座再开下一局

### Requirement: UI设计（国风典雅主题）
Jetpack Compose 实现，品牌色 #B8860B 金色主色、#1A1410 深棕背景。五个核心页面：大厅、创建房间、规则配置、游戏对局、对局结算 + 战局记录列表/复盘。手牌区横向排列支持选中上浮，出牌区居中，信息区顶部。

### Requirement: 本地战局记录与复盘
每局结束自动生成 JSON 记录（元数据+配置快照+出牌序列），记录列表按日期排序、按玩家筛选，复盘详情纯文本展示，超过200局自动清理。

## REMOVED Requirements
### Requirement: 跨平台客户端（PC/Windows/macOS/iOS）
**Reason**: 用户决策改为 Android 原生，只做 Android 端
**Migration**: 原 Unity C# 代码（niu-jiu-poker/）保留作算法逻辑参考，Kotlin 版重写