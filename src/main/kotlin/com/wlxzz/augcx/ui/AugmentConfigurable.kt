package com.wlxzz.augcx.ui

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import com.wlxzz.augcx.service.AugmentTokenService
import java.awt.BorderLayout
import java.awt.Dimension
import javax.swing.*

/**
 * Augment插件配置面板
 * 在IDEA设置中显示，允许用户配置Portal URL
 */
class AugmentConfigurable : Configurable {
    
    private var mainPanel: JPanel? = null
    private var tokenField: JBTextField? = null
    private var refreshIntervalField: JBTextField? = null
    private var statusLabel: JBLabel? = null
    private var testButton: JButton? = null
    
    private val tokenService = AugmentTokenService.getInstance()
    
    override fun getDisplayName(): String = "Augment User Manage"
    
    override fun createComponent(): JComponent? {
        // 创建Token输入字段
        tokenField = JBTextField().apply {
            preferredSize = Dimension(400, preferredSize.height)
            toolTipText = "输入您的Portal Token"
        }

        // 创建刷新间隔输入字段
        refreshIntervalField = JBTextField().apply {
            preferredSize = Dimension(100, preferredSize.height)
            toolTipText = "设置自动刷新间隔（分钟），范围：1-60"
        }

        // 创建状态标签
        statusLabel = JBLabel().apply {
            foreground = JBUI.CurrentTheme.Label.disabledForeground()
        }
        
        // 创建测试按钮
        testButton = JButton("测试连接").apply {
            addActionListener { testConnection() }
        }
        
        // 创建说明文本
        val instructionText = """
            <html>
            <body style="width: 500px;">
            <h3>Portal Token 配置说明</h3>
            <p>请输入您的 Augment Portal Token。这是一个用于访问您账户信息的认证令牌。</p>
            <br>
            <p><b>如何获取Portal Token：</b></p>
            <ol>
            <li>登录到您的 Augment 账户</li>
            <li>访问账户管理页面</li>
            <li>找到Portal链接，格式类似：<code>https://portal.withorb.com/dashboard?token=your_token_here</code></li>
            <li>复制URL中<code>token=</code>后面的部分（即token值）</li>
            <li>将token粘贴到上面的输入框中</li>
            </ol>
            <br>
            <p><b>自动刷新间隔：</b></p>
            <ul>
            <li>设置状态栏信息的自动刷新频率</li>
            <li>范围：1-60分钟，默认5分钟</li>
            <li>较短的间隔会更及时更新信息，但会增加网络请求</li>
            </ul>
            <br>
            <p><b>注意：</b>Token包含敏感信息，请妥善保管。</p>
            </body>
            </html>
        """.trimIndent()
        
        val instructionLabel = JLabel(instructionText)
        
        // 创建按钮面板
        val buttonPanel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            add(testButton)
            add(Box.createHorizontalGlue())
        }
        
        // 创建刷新间隔面板
        val refreshIntervalPanel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            add(refreshIntervalField)
            add(Box.createHorizontalStrut(5))
            add(JBLabel("分钟"))
            add(Box.createHorizontalGlue())
        }

        // 使用FormBuilder构建表单
        mainPanel = FormBuilder.createFormBuilder()
            .addLabeledComponent("Portal Token:", tokenField!!)
            .addLabeledComponent("自动刷新间隔:", refreshIntervalPanel)
            .addComponent(statusLabel!!)
            .addComponent(buttonPanel)
            .addVerticalGap(20)
            .addComponent(instructionLabel)
            .addComponentFillVertically(JPanel(), 0)
            .panel
        
        // 加载当前配置
        reset()
        updateStatus()
        
        return mainPanel
    }
    
    override fun isModified(): Boolean {
        val currentToken = tokenService.getToken() ?: ""
        val inputToken = tokenField?.text?.trim() ?: ""

        val currentRefreshInterval = tokenService.getRefreshIntervalMinutes()
        val inputRefreshInterval = refreshIntervalField?.text?.trim()?.toIntOrNull() ?: currentRefreshInterval

        return currentToken != inputToken || currentRefreshInterval != inputRefreshInterval
    }
    
    override fun apply() {
        val token = tokenField?.text?.trim()
        val refreshIntervalText = refreshIntervalField?.text?.trim()

        // 验证刷新间隔
        val refreshInterval = refreshIntervalText?.toIntOrNull()
        if (refreshInterval == null || !tokenService.validateRefreshInterval(refreshInterval)) {
            Messages.showErrorDialog(
                mainPanel!!,
                "无效的刷新间隔。请输入1-60之间的数字（分钟）。",
                "配置错误"
            )
            return
        }

        if (token.isNullOrBlank()) {
            tokenService.clearToken()
            tokenService.setRefreshIntervalMinutes(refreshInterval)
            updateStatus("Token已清除，刷新间隔已更新")
            notifyStatusBarRefresh()
            return
        }

        if (!tokenService.validateToken(token)) {
            Messages.showErrorDialog(
                mainPanel!!,
                "无效的Token格式。请确保Token是有效的。",
                "配置错误"
            )
            return
        }

        tokenService.setToken(token)
        tokenService.setRefreshIntervalMinutes(refreshInterval)
        updateStatus("配置已保存")

        // 通知所有状态栏组件刷新
        notifyStatusBarRefresh()

        Messages.showInfoMessage(
            mainPanel!!,
            "配置已保存。状态栏将立即显示最新信息，并使用新的刷新间隔（${refreshInterval}分钟）。",
            "配置成功"
        )
    }
    
    override fun reset() {
        tokenField?.text = tokenService.getToken() ?: ""
        refreshIntervalField?.text = tokenService.getRefreshIntervalMinutes().toString()
        updateStatus()
    }
    
    /**
     * 更新状态显示
     */
    private fun updateStatus(message: String? = null) {
        statusLabel?.text = when {
            message != null -> message
            tokenService.isTokenConfigured() -> "✓ Token已配置，刷新间隔：${tokenService.getRefreshIntervalMinutes()}分钟"
            else -> "⚠ 未配置Token，刷新间隔：${tokenService.getRefreshIntervalMinutes()}分钟"
        }
    }
    
    /**
     * 测试连接
     */
    private fun testConnection() {
        val token = tokenField?.text?.trim()

        if (token.isNullOrBlank()) {
            Messages.showWarningDialog(
                mainPanel!!,
                "请先输入Token",
                "测试连接"
            )
            return
        }

        if (!tokenService.validateToken(token)) {
            Messages.showErrorDialog(
                mainPanel!!,
                "无效的Token格式。请检查Token是否有效。",
                "测试连接"
            )
            return
        }
        
        testButton?.isEnabled = false
        testButton?.text = "测试中..."
        
        // 在后台线程中测试连接
        Thread {
            try {
                val result = tokenService.getUserInfoSyncByToken(token)
                
                SwingUtilities.invokeLater {
                    testButton?.isEnabled = true
                    testButton?.text = "测试连接"
                    
                    if (result.isSuccess) {
                        val userInfo = result.getOrNull()!!
                        Messages.showInfoMessage(
                            mainPanel!!,
                            "连接成功！\n\n客户ID: ${userInfo.customerId}\n剩余次数: ${userInfo.creditsBalance}\n状态: ${userInfo.getStatusDescription()}",
                            "测试连接"
                        )
                    } else {
                        Messages.showErrorDialog(
                            mainPanel!!,
                            "连接失败：${result.exceptionOrNull()?.message ?: "未知错误"}",
                            "测试连接"
                        )
                    }
                }
            } catch (e: Exception) {
                SwingUtilities.invokeLater {
                    testButton?.isEnabled = true
                    testButton?.text = "测试连接"
                    Messages.showErrorDialog(
                        mainPanel!!,
                        "连接测试失败：${e.message}",
                        "测试连接"
                    )
                }
            }
        }.start()
    }

    /**
     * 通知状态栏组件刷新
     */
    private fun notifyStatusBarRefresh() {
        // 获取所有打开的项目并刷新其状态栏
        com.intellij.openapi.project.ProjectManager.getInstance().openProjects.forEach { project ->
            val statusBar = com.intellij.openapi.wm.WindowManager.getInstance().getStatusBar(project)
            statusBar?.getWidget(com.wlxzz.augcx.ui.AugmentStatusBarWidget.WIDGET_ID)?.let { widget ->
                if (widget is com.wlxzz.augcx.ui.AugmentStatusBarWidget) {
                    widget.forceRefresh()
                    widget.restartPeriodicRefresh() // 重新启动定期刷新以使用新的间隔
                }
            }
        }
    }
}
