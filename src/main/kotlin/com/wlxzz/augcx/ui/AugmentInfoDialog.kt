package com.wlxzz.augcx.ui

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import com.wlxzz.augcx.model.UserInfo
import com.wlxzz.augcx.service.AugmentTokenService

import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.Font
import java.time.format.DateTimeFormatter
import javax.swing.*

/**
 * Augment信息详细对话框
 * 显示用户的详细Token信息和使用状态
 */
class AugmentInfoDialog(private val project: Project?) : DialogWrapper(project) {

    private val tokenService = AugmentTokenService.getInstance()
    private var mainPanel: JPanel? = null
    private var infoPanel: JPanel? = null
    private var refreshButton: JButton? = null
    private var configButton: JButton? = null


    
    init {
        title = "Augment Token 信息"
        setSize(600, 500)
        init()
        loadUserInfo()
    }
    
    override fun createCenterPanel(): JComponent? {
        // 创建按钮
        refreshButton = JButton("刷新信息").apply {
            addActionListener { loadUserInfo() }
        }
        
        configButton = JButton("打开设置").apply {
            addActionListener { 
                close(OK_EXIT_CODE)
                // 打开设置页面
                com.intellij.openapi.options.ShowSettingsUtil.getInstance()
                    .showSettingsDialog(project, "Augment User Manage")
            }
        }
        
        // 创建按钮面板
        val buttonPanel = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.X_AXIS)
            add(refreshButton)
            add(Box.createHorizontalStrut(10))
            add(configButton)
            add(Box.createHorizontalGlue())
        }
        
        // 创建信息面板
        infoPanel = JPanel().apply {
            layout = BorderLayout()
            border = JBUI.Borders.empty(10)
        }
        
        // 创建主面板
        mainPanel = JPanel(BorderLayout()).apply {
            add(buttonPanel, BorderLayout.NORTH)
            add(JBScrollPane(infoPanel), BorderLayout.CENTER)
            preferredSize = Dimension(580, 450)
        }
        
        return mainPanel
    }
    
    override fun createActions(): Array<Action> {
        return arrayOf(okAction)
    }
    
    override fun getOKAction(): Action {
        return super.getOKAction().apply {
            putValue(Action.NAME, "关闭")
        }
    }
    
    /**
     * 加载用户信息
     */
    private fun loadUserInfo() {
        refreshButton?.isEnabled = false
        refreshButton?.text = "加载中..."
        
        // 清空当前信息
        infoPanel?.removeAll()
        infoPanel?.add(createLoadingPanel(), BorderLayout.CENTER)
        infoPanel?.revalidate()
        infoPanel?.repaint()
        
        Thread {
            try {
                if (!tokenService.isTokenConfigured()) {
                    SwingUtilities.invokeLater { showNotConfiguredInfo() }
                    return@Thread
                }

                val result = tokenService.getUserInfoSync()

                SwingUtilities.invokeLater {
                    if (result.isSuccess) {
                        val userInfo = result.getOrNull()!!
                        showUserInfo(userInfo)
                    } else {
                        showErrorInfo(result.exceptionOrNull()?.message ?: "未知错误")
                    }
                }
            } catch (e: Exception) {
                SwingUtilities.invokeLater {
                    showErrorInfo(e.message ?: "加载失败")
                }
            } finally {
                SwingUtilities.invokeLater {
                    refreshButton?.isEnabled = true
                    refreshButton?.text = "刷新信息"
                }
            }
        }.start()
    }
    
    /**
     * 创建加载面板
     */
    private fun createLoadingPanel(): JPanel {
        return JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(Box.createVerticalGlue())
            add(JBLabel("正在加载用户信息...").apply {
                alignmentX = JComponent.CENTER_ALIGNMENT
                font = font.deriveFont(Font.PLAIN, 14f)
            })
            add(Box.createVerticalGlue())
        }
    }
    
    /**
     * 显示未配置信息
     */
    private fun showNotConfiguredInfo() {
        val panel = createInfoSection("配置状态", listOf(
            "状态" to "❌ 未配置Token",
            "说明" to "请先在设置中配置Portal Token",
            "操作" to "点击下方'打开设置'按钮进行配置"
        ))
        
        infoPanel?.removeAll()
        infoPanel?.add(panel, BorderLayout.CENTER)
        infoPanel?.revalidate()
        infoPanel?.repaint()
    }
    
    /**
     * 显示用户信息
     */
    private fun showUserInfo(userInfo: UserInfo) {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        
        val sections = mutableListOf<JPanel>()
        
        // 基本信息
        val basicInfoList = mutableListOf<Pair<String, String>>()
        basicInfoList.add("客户ID" to userInfo.customerId)
        if (!userInfo.email.isNullOrBlank()) {
            basicInfoList.add("邮箱账号" to userInfo.email)
        }
        basicInfoList.add("账户状态" to "${if (userInfo.isActive) "✅" else "❌"} ${userInfo.getStatusDescription()}")

        sections.add(createInfoSection("基本信息", basicInfoList))
        
        // 使用情况
        sections.add(createInfoSection("使用情况", listOf(
            "剩余次数" to userInfo.creditsBalance.toString(),
            "过期时间" to userInfo.getFormattedExpiryDate(),
            "最后更新" to userInfo.lastUpdated.format(formatter)
        )))
        
        // 配置信息
        val token = tokenService.getToken()
        val tokenDisplay = if (token.isNullOrBlank()) {
            "未配置"
        } else {
            // 只显示token的前几位和后几位，中间用*代替
            if (token.length > 10) {
                "${token.take(4)}****${token.takeLast(4)}"
            } else {
                "****"
            }
        }
        val lastConfigUpdate = if (tokenService.getLastUpdated() > 0) {
            java.time.Instant.ofEpochMilli(tokenService.getLastUpdated())
                .atZone(java.time.ZoneId.systemDefault())
                .format(formatter)
        } else {
            "从未更新"
        }

        sections.add(createInfoSection("配置信息", listOf(
            "Token" to tokenDisplay,
            "配置时间" to lastConfigUpdate,
            "自动刷新间隔" to "${tokenService.getRefreshIntervalMinutes()}分钟"
        )))
        
        // 创建主容器
        val container = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            sections.forEach { section ->
                add(section)
                add(Box.createVerticalStrut(15))
            }
            add(Box.createVerticalGlue())
        }
        
        infoPanel?.removeAll()
        infoPanel?.add(container, BorderLayout.CENTER)
        infoPanel?.revalidate()
        infoPanel?.repaint()
    }
    
    /**
     * 显示错误信息
     */
    private fun showErrorInfo(errorMessage: String) {
        val panel = createInfoSection("错误信息", listOf(
            "状态" to "❌ 加载失败",
            "错误" to errorMessage,
            "建议" to "请检查网络连接和Portal URL配置"
        ))
        
        infoPanel?.removeAll()
        infoPanel?.add(panel, BorderLayout.CENTER)
        infoPanel?.revalidate()
        infoPanel?.repaint()
    }
    
    /**
     * 创建信息区块
     */
    private fun createInfoSection(title: String, items: List<Pair<String, String>>): JPanel {
        val titleLabel = JBLabel(title).apply {
            font = font.deriveFont(Font.BOLD, 16f)
            border = JBUI.Borders.empty(0, 0, 10, 0)
        }
        
        val formBuilder = FormBuilder.createFormBuilder()
        items.forEach { (label, value) ->
            formBuilder.addLabeledComponent("$label:", JBLabel(value))
        }
        
        return JPanel(BorderLayout()).apply {
            add(titleLabel, BorderLayout.NORTH)
            add(formBuilder.panel, BorderLayout.CENTER)
            border = JBUI.Borders.compound(
                JBUI.Borders.customLine(JBUI.CurrentTheme.CustomFrameDecorations.separatorForeground()),
                JBUI.Borders.empty(15)
            )
        }
    }
    
    override fun dispose() {
        super.dispose()
    }
}
