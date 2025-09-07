package com.wlxzz.augcx.service

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.*
import com.intellij.openapi.diagnostic.Logger
import com.wlxzz.augcx.model.UserInfo


/**
 * Augment Token管理服务
 * 负责Portal URL的存储和用户信息的获取
 */
@Service(Service.Level.APP)
@State(
    name = "AugmentTokenService",
    storages = [Storage("augment-token.xml")]
)
class AugmentTokenService : PersistentStateComponent<AugmentTokenService.State> {
    
    companion object {
        private val LOG = Logger.getInstance(AugmentTokenService::class.java)
        
        fun getInstance(): AugmentTokenService {
            return ApplicationManager.getApplication().getService(AugmentTokenService::class.java)
        }
    }
    
    private val portalApiService = PortalApiService()
    private var state = State()
    
    /**
     * 持久化状态类
     */
    data class State(
        var token: String? = null,
        var lastUpdated: Long = 0L,
        var refreshIntervalMinutes: Int = 5  // 默认5分钟刷新间隔
    )
    
    override fun getState(): State = state
    
    override fun loadState(state: State) {
        this.state = state
    }
    
    /**
     * 设置Token
     */
    fun setToken(token: String?) {
        state.token = token?.trim()
        state.lastUpdated = System.currentTimeMillis()
        LOG.info("Token updated: ${if (token.isNullOrBlank()) "cleared" else "set"}")
    }

    /**
     * 获取Token
     */
    fun getToken(): String? {
        return state.token
    }

    /**
     * 检查Token是否已配置
     */
    fun isTokenConfigured(): Boolean {
        return !state.token.isNullOrBlank()
    }
    
    /**
     * 获取用户信息
     * 通过Portal API获取用户的详细信息
     */
    suspend fun getUserInfo(portalUrl: String): Result<UserInfo> {
        return try {
            LOG.info("Getting user info for portal URL")
            portalApiService.getUserInfo(portalUrl)
        } catch (e: Exception) {
            LOG.warn("Failed to get user info", e)
            Result.failure(e)
        }
    }

    /**
     * 使用当前配置的Token获取用户信息
     */
    suspend fun getUserInfo(): Result<UserInfo> {
        val token = getToken()
        if (token.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Token not configured"))
        }
        return portalApiService.getUserInfoByToken(token)
    }

    /**
     * 同步版本的获取用户信息方法（通过token）
     */
    fun getUserInfoSyncByToken(token: String): Result<UserInfo> {
        return try {
            LOG.info("Getting user info by token (sync)")
            kotlinx.coroutines.runBlocking {
                portalApiService.getUserInfoByToken(token)
            }
        } catch (e: Exception) {
            LOG.warn("Failed to get user info by token (sync)", e)
            Result.failure(e)
        }
    }

    /**
     * 使用当前配置的Token获取用户信息（同步版本）
     */
    fun getUserInfoSync(): Result<UserInfo> {
        val token = getToken()
        if (token.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Token not configured"))
        }
        return getUserInfoSyncByToken(token)
    }
    
    /**
     * 验证Token格式
     */
    fun validateToken(token: String?): Boolean {
        if (token.isNullOrBlank()) return false

        return try {
            // 简单的token格式验证 - 检查是否为非空字符串且长度合理
            token.trim().length >= 10 // 假设token至少10个字符
        } catch (e: Exception) {
            LOG.warn("Invalid token format: $token", e)
            false
        }
    }

    /**
     * 清除Token配置
     */
    fun clearToken() {
        setToken(null)
        LOG.info("Token configuration cleared")
    }
    
    /**
     * 获取配置的最后更新时间
     */
    fun getLastUpdated(): Long {
        return state.lastUpdated
    }

    /**
     * 设置刷新间隔（分钟）
     */
    fun setRefreshIntervalMinutes(minutes: Int) {
        val validMinutes = when {
            minutes < 1 -> 1  // 最小1分钟
            minutes > 60 -> 60  // 最大60分钟
            else -> minutes
        }
        state.refreshIntervalMinutes = validMinutes
        LOG.info("Refresh interval updated to $validMinutes minutes")
    }

    /**
     * 获取刷新间隔（分钟）
     */
    fun getRefreshIntervalMinutes(): Int {
        return state.refreshIntervalMinutes
    }

    /**
     * 获取刷新间隔（毫秒）
     */
    fun getRefreshIntervalMs(): Long {
        return state.refreshIntervalMinutes * 60 * 1000L
    }

    /**
     * 验证刷新间隔是否有效
     */
    fun validateRefreshInterval(minutes: Int): Boolean {
        return minutes in 1..60
    }
}
