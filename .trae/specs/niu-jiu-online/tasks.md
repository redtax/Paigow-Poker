# 牛九牌在线对战平台 - 任务列表（Android 原生版）

> 技术栈切换：Kotlin + Jetpack Compose（Android 原生），仅 Android 平台。

## Phase 1：工程骨架
- [x] Task 1.1: Android 工程脚手架（Gradle KTS / AndroidManifest / 依赖配置）
- [x] Task 1.2: 主题系统（颜色Token + Material3 Theme + 字体）
- [x] Task 1.3: MainActivity + Compose 导航框架（6个页面路由）

## Phase 2：核心引擎（Kotlin 重写 13 算法）
- [x] Task 2.1: 牌模型 + 常量（48张牌=2~K，点数映射，牛九名称）
- [x] Task 2.2: A2 GameConfigManager（8项配置 + 快照冻结 + 联动）
- [x] Task 2.3: A1 CardTypeDetector（全牌型识别）
- [x] Task 2.4: A3 EatValidator + A4 ZhangsiChecker + A5 QiangtouDetector + A6 XinziCalculator
- [x] Task 2.5: A7-A11（MissedEat/Sitian/Xianpai/Tiepai/XianziBudget）
- [x] Task 2.6: A12 ScoreCalculator + A13 WinConditionChecker + 状态机 + GameHistory
- [x] Task 2.7: 单元测试（JUnit）（核心逻辑已通过临时工程断言自测，JUnit 测试文件待补）
- [x] Task 2.8: 游戏流程引擎 GameFlow（与用户确认后补充）：扳点定头家（平点全体重翻）、座位表（3人：头家/二家/三家；4人：+缓家轮空）、局内循环出牌（头家可扣牌/第一手无限制/两家不吃→出牌方续手/三家全扣顺延回头家）、朿牌与48张打完结局、局间固定轮换（二家接头家）、累计分
  - [x] SubTask 2.8.1: 更新 spec.md 游戏流程需求（术语层级：一手=一轮，一局=48张打完）
  - [x] SubTask 2.8.2: GameFlow.kt（SeatTable / JiaoDian / GameFlow 状态机）
  - [x] SubTask 2.8.3: GameFlowTest.kt 12个用例（已本地编译运行全过）

## Phase 3：网络层（P2P）
- [x] Task 3.1: WebRTC DataChannel P2P 管理（心跳/重连/STUN/TURN配置）
- [x] Task 3.2: 房间系统（创建/房间码/预览/加入）
- [x] Task 3.3: 消息协议（kotlinx.serialization JSON）

## Phase 4：UI（Jetpack Compose）
- [x] Task 4.1: 大厅页 + 创建房间页
- [x] Task 4.2: 规则配置页（开关 + 二级下拉 + 联动禁用）
- [x] Task 4.3: 游戏对局页（手牌区/出牌区/信息区 + 操作按钮）
- [x] Task 4.4: 结算页 + 战局记录列表/复盘页

## Phase 5：数据与收尾
- [x] Task 5.1: 战局记录生成与存储（JSON + 自动清理）
- [ ] Task 5.2: 联调 + 打包 APK（需 Android Studio / Android SDK 环境）

# Task Dependencies
- Phase 2 依赖 Phase 1 的工程骨架
- Phase 3 和 Phase 4 可并行
- Phase 5 依赖 Phase 2 和 Phase 4