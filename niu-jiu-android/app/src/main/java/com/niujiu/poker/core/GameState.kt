package com.niujiu.poker.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 游戏状态 */
enum class GameState { WAITING, DEALING, PLAYING, ROUND_END, GAME_END }

/** 游戏状态机（单例） */
object GameStateMachine {
    private val _state = MutableStateFlow(GameState.WAITING)

    /** 对外只读状态流 */
    val state: StateFlow<GameState> = _state.asStateFlow()

    /** 别名，兼容不同调用方命名 */
    val stateFlow: StateFlow<GameState> get() = _state.asStateFlow()

    val currentState: GameState get() = _state.value

    fun canTransitionTo(target: GameState): Boolean = canTransitionTo(_state.value, target)

    fun canTransitionTo(from: GameState, to: GameState): Boolean {
        if (from == to) return false
        return when (from) {
            GameState.WAITING -> to == GameState.DEALING
            GameState.DEALING -> to == GameState.PLAYING
            GameState.PLAYING -> to == GameState.ROUND_END || to == GameState.GAME_END
            GameState.ROUND_END -> to == GameState.DEALING || to == GameState.GAME_END
            GameState.GAME_END -> to == GameState.WAITING
        }
    }

    /** 尝试切换状态；非法切换返回 false 且不改变当前状态 */
    fun transitionTo(target: GameState): Boolean {
        if (!canTransitionTo(target)) return false
        _state.value = target
        return true
    }

    /** 重置回 WAITING */
    fun reset() {
        _state.value = GameState.WAITING
    }
}
