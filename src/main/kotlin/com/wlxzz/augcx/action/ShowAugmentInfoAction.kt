package com.wlxzz.augcx.action

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAware
import com.wlxzz.augcx.ui.AugmentInfoDialog

/**
 * 显示Augment信息的Action
 * 在帮助菜单中显示，打开详细信息对话框
 */
class ShowAugmentInfoAction : AnAction(), DumbAware {
    
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project
        val dialog = AugmentInfoDialog(project)
        dialog.show()
    }
}
