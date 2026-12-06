package io.github.intellij.dub.actions

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.module.ModuleTypeManager
import com.intellij.openapi.module.ModuleUtil
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import io.github.intellij.dlanguage.DLanguage
import io.github.intellij.dub.service.DubBinaryPathProvider
import javax.swing.Icon

/**
 * If you intend to use AnAction with dub, use this base class instead. It will ensure that dub is available
 * @author Samael Bate (singingbush)
 */
abstract class DubAction(text: String? = null, description: String? = null, icon: Icon) : DumbAwareAction(text, description, icon) {

    override fun update(e: AnActionEvent) {
        super.update(e)

        e.presentation.isEnabledAndVisible = canUseDub(e)
    }

    private fun canUseDub(e: AnActionEvent) : Boolean {
        val project = getEventProject(e) ?: return false
        return DubBinaryPathProvider.isDubAvailable() && findDlangModules(project).isNotEmpty()
    }

    private fun findDlangModules(project: Project) = ModuleUtil.getModulesOfType(
        project,
        ModuleTypeManager.getInstance().findByID(DLanguage.MODULE_TYPE_ID)
    )

}
