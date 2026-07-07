# 牛九牌在线对战平台 Spec

## Why
牛九牌是中国西北地区传统扑克牌游戏，目前缺乏高质量的线上版本。本项目将其完整数字化，支持3-4人远程实时联机，P2P直连零服务器成本。

## What Changes
- 新建完整牛九牌在线对战平台项目
- P2P直连架构（WebRTC + STUN/TURN）
- 跨平台客户端：PC (Windows/macOS) + Android
- 房间系统：创建/加入/预览/规则配置
- 完整牛九牌V5规则引擎
- 8项可配置游戏规则，房主开局前设定，开局后锁定

## Impact
- Affected specs: 无（全新项目）
- Affected code: 全新代码库

## ADDED Requirements

### Requirement: 跨平台客户端
系统 SHALL 提供 PC (Windows/macOS) 和 Android 客户端，使用统一逻辑层，各平台适配原生UI。

#### Scenario: PC端启动游戏
- **WHEN** 用户在PC上启动应用
- **THEN** 显示主菜单界面（创建房间/加入房间/设置）

#### Scenario: Android端启动游戏
- **WHEN** 用户在Android上启动应用
- **THEN** 显示主菜单界面，适配移动端交互

### Requirement: P2P联机对战
系统 SHALL 通过 WebRTC 实现点对点直连通信，支持 STUN/TURN 协议穿透NAT，目标延迟 <50ms。

#### Scenario: 3人成功联机
- **WHEN** 3名玩家通过房间码加入同一房间
- **THEN** 建立P2P连接，所有玩家可实时同步游戏状态

#### Scenario: NAT穿透失败回退
- **WHEN** 直连无法建立
- **THEN** 自动回退到TURN中继，保证连接可用

### Requirement: 房间系统
系统 SHALL 支持创建房间、房间预览、规则配置、加入房间功能。

#### Scenario: 房主创建并配置房间
- **WHEN** 房主创建房间并设置8项规则参数
- **THEN** 生成房间码，其他玩家可预览规则后加入

#### Scenario: 房间预览
- **WHEN** 玩家输入房间码
- **THEN** 显示该房间的完整规则配置，玩家确认后加入

#### Scenario: 规则锁定
- **WHEN** 游戏开始后
- **THEN** 所有规则参数不可修改

### Requirement: 牛九牌V5规则引擎
系统 SHALL 完整实现牛九牌V5规则体系，包括发牌、叫牌、比牌、计分全流程。

> **注意**：详细游戏规则、UI设计、技术方案待用户提供后补充完善。

### Requirement: 8项可配置规则
系统 SHALL 支持8项游戏规则参数，由房主在开局前配置。

> **注意**：具体8项规则定义待用户提供后补充。

## 技术栈（待确认）
- 网络层：WebRTC (P2P) + STUN/TURN
- 客户端框架：待定（候选：Flutter / Unity / React Native）
- 游戏逻辑：共享核心库（Rust WASM / C++ / Dart）
- 信令服务：轻量WebSocket（仅用于连接建立，非游戏数据中转）