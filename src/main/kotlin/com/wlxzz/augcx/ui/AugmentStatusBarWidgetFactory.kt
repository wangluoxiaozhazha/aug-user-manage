package com.wlxzz.augcx.ui

import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory

/**
 * Augment状态栏组件工厂
 * 用于在IDEA状态栏中注册和创建Augment组件
 */
class AugmentStatusBarWidgetFactory : StatusBarWidgetFactory {
    
    override fun getId(): String = AugmentStatusBarWidget.WIDGET_ID
    
    override fun getDisplayName(): String = "Augment Token Info"
    
    override fun isAvailable(project: Project): Boolean = true
    
    override fun createWidget(project: Project): StatusBarWidget {
        return AugmentStatusBarWidget(project)
    }
    
    override fun disposeWidget(widget: StatusBarWidget) {
        widget.dispose()
    }
    
    override fun canBeEnabledOn(statusBar: StatusBar): Boolean = true
}
