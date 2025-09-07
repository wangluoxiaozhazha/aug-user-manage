package com.wlxzz.augcx.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.impl.status.EditorBasedWidget
import com.intellij.util.Consumer
import com.wlxzz.augcx.model.UserInfo
import com.wlxzz.augcx.service.AugmentTokenService
import com.wlxzz.augcx.ui.AugmentInfoDialog
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.awt.event.MouseEvent
import javax.swing.Icon

/**
 * Augment状态栏组件
 * 在IDEA右下角显示剩余次数信息
 */
class AugmentStatusBarWidget(project: Project) : EditorBasedWidget(project), StatusBarWidget.TextPresentation {
    
    companion object {
        private val LOG = Logger.getInstance(AugmentStatusBarWidget::class.java)
        const val WIDGET_ID = "AugmentStatusBar"
        private const val DEFAULT_TEXT = "Augment: --"
        private const val LOADING_TEXT = "Augment: 加载中..."
        private const val ERROR_TEXT = "Augment: 错误"
    }
    
    private val tokenService by lazy {
        LOG.info("Initializing tokenService for project: ${project.name}")
        AugmentTokenService.getInstance()
    }
    private var currentUserInfo: UserInfo? = null
    private var scheduler: ScheduledExecutorService? = null
    
    override fun ID(): String = WIDGET_ID
    
    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this
    
    override fun getText(): String {
        return currentUserInfo?.getFormattedBalance() ?: DEFAULT_TEXT
    }
    
    fun getMaxPossibleText(): String = "Augment: 剩余: 999999"

    /**
     * 公共的强制刷新方法，供外部调用
     */
    fun forceRefresh() {
        refreshUserInfo()
    }

    /**
     * 重新启动定期刷新（当配置更改时调用）
     */
    fun restartPeriodicRefresh() {
        LOG.info("Restarting periodic refresh due to configuration change")
        startPeriodicRefresh()
    }
    
    override fun getAlignment(): Float = 0.5f
    
    override fun getTooltipText(): String? {
        return currentUserInfo?.let { userInfo ->
            buildString {
                append("Augment Token 信息\n")
                append("客户ID: ${userInfo.customerId}\n")
                if (!userInfo.email.isNullOrBlank()) {
                    append("邮箱: ${userInfo.email}\n")
                }
                append("剩余次数: ${userInfo.creditsBalance}\n")
                append("状态: ${userInfo.getStatusDescription()}\n")
                append("过期时间: ${userInfo.getFormattedExpiryDate()}\n")
                append("最后更新: ${userInfo.lastUpdated}\n\n")
                append("💡 左键点击查看详细信息，右键点击刷新")
            }
        } ?: "💡 左键点击查看详细信息，右键点击刷新"
    }
    
    override fun getClickConsumer(): Consumer<MouseEvent>? {
        return Consumer { mouseEvent ->
            // 左键点击打开详细信息对话框
            if (mouseEvent.button == MouseEvent.BUTTON1) {
                ApplicationManager.getApplication().invokeLater {
                    val dialog = AugmentInfoDialog(project)
                    dialog.show()
                }
            }
            // 右键点击刷新信息
            else if (mouseEvent.button == MouseEvent.BUTTON3) {
                refreshUserInfo()
            }
        }
    }
    
    override fun install(statusBar: StatusBar) {
        super.install(statusBar)
        startPeriodicRefresh()
        // 初始加载 - 延迟一点以确保服务已初始化
        ApplicationManager.getApplication().invokeLater {
            refreshUserInfo()
        }
    }
    
    override fun dispose() {
        stopPeriodicRefresh()
        super.dispose()
    }
    
    /**
     * 刷新用户信息
     */
    private fun refreshUserInfo() {
        LOG.info("refreshUserInfo() called")
        // 更新UI显示加载状态
        ApplicationManager.getApplication().invokeLater {
            updateStatusBar(LOADING_TEXT)
        }

        // 在后台线程中执行
        Thread {
            try {
                val token = tokenService.getToken()
                LOG.info("Token from service: ${if (token.isNullOrBlank()) "null/blank" else "configured"}")
                if (token.isNullOrBlank()) {
                    LOG.info("Token is null or blank, showing default text")
                    ApplicationManager.getApplication().invokeLater {
                        updateStatusBar(DEFAULT_TEXT)
                    }
                    return@Thread
                }

                val result = tokenService.getUserInfoSync()

                ApplicationManager.getApplication().invokeLater {
                    if (result.isSuccess) {
                        currentUserInfo = result.getOrNull()
                        updateStatusBar(currentUserInfo?.getFormattedBalance() ?: DEFAULT_TEXT)
                        LOG.info("Successfully updated user info: ${currentUserInfo?.creditsBalance} credits")
                    } else {
                        updateStatusBar(ERROR_TEXT)
                        LOG.warn("Failed to get user info", result.exceptionOrNull())
                    }
                }
            } catch (e: Exception) {
                LOG.warn("Error refreshing user info", e)
                ApplicationManager.getApplication().invokeLater {
                    updateStatusBar(ERROR_TEXT)
                }
            }
        }.start()
    }
    
    /**
     * 更新状态栏显示
     */
    private fun updateStatusBar(text: String) {
        myStatusBar?.updateWidget(ID())
    }
    
    /**
     * 开始定期刷新
     */
    private fun startPeriodicRefresh() {
        stopPeriodicRefresh() // 先停止现有的调度器

        scheduler = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "AugmentStatusBarRefresh").apply {
                isDaemon = true
            }
        }

        val refreshIntervalMs = tokenService.getRefreshIntervalMs()
        LOG.info("Starting periodic refresh with interval: ${refreshIntervalMs}ms (${tokenService.getRefreshIntervalMinutes()} minutes)")

        scheduler?.scheduleWithFixedDelay(
            { refreshUserInfo() },
            refreshIntervalMs,
            refreshIntervalMs,
            TimeUnit.MILLISECONDS
        )
    }

    /**
     * 停止定期刷新
     */
    private fun stopPeriodicRefresh() {
        scheduler?.shutdown()
        scheduler = null
    }
    
    /**
     * 获取当前用户信息
     */
    fun getCurrentUserInfo(): UserInfo? = currentUserInfo
}
