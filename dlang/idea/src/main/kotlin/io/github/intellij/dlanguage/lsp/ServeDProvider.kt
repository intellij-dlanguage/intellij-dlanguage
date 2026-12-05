package io.github.intellij.dlanguage.lsp

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectRootManager
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.*
import com.intellij.platform.lsp.api.lsWidget.LspClientWidgetItem
import com.intellij.platform.lsp.api.lsWidget.LspWidgetInternalService
import io.github.intellij.dlanguage.DLanguage
import io.github.intellij.dlanguage.DlangFileType
import io.github.intellij.dlanguage.lsp.settings.ServeDSettings
import io.github.intellij.dlanguage.lsp.settings.ServeDSettingsState

/**
 * Support for LSP using serve-d added for 2025.3 onward as Jetbrains now include LSP in the base platform.
 * See related IntelliJ Platform Plugin SDK docs: <a href="https://plugins.jetbrains.com/docs/intellij/language-server-protocol.html">Language Server Protocol (LSP)</a>.
 *
 * Development is done with serve-d v0.8.0-beta.18 (not going to test older versions)
 *
 * This extension is defined in serve-d.xml in :plugin-impl
 *
 * @author Samael Bate (singingbush)
 * created on 2026-04-06
 */
class ServeDProvider : LspIntegrationProvider {

    override fun fileOpened(
        project: Project,
        file: VirtualFile,
        clientStarter: LspIntegrationProvider.LspClientStarter
    ) {
        val application = ApplicationManager.getApplication()

        if (application.isUnitTestMode) {
            return // don't start LSP servers during unit tests
        }
        val isDlangSourceFile = ProjectRootManager.getInstance(project)
            .fileIndex.isInProject(file)
            .and(file.fileType == DlangFileType)

        val settingsState: ServeDSettingsState = application.getService(ServeDSettingsState::class.java)
        val canStart = settingsState.state.acceptedPreviewFeature && settingsState.state.binaryPath.isNotEmpty()

        if (isDlangSourceFile && canStart) {
            clientStarter.ensureClientStarted(
                descriptor = ServeDDescriptor(project)
            )
        }
    }

    override fun createWidgetItem(
        lspClient: LspClient,
        currentFile: VirtualFile?
    ): LspClientWidgetItem? {
        return object : LspClientWidgetItem(
            lspClient=lspClient,
            currentFile=currentFile,
            icon=DLanguage.Icons.DTOOL_SERVE_D,
            settingsPageClass=ServeDSettings::class.java
        ) {
            override fun createAdditionalInlineActions(): List<AnAction> {
                val showErrorOutputAction = com.intellij.openapi.components.service<LspWidgetInternalService>().createShowErrorOutputAction(lspClient)

                return showErrorOutputAction?.let { showServeDstdOut -> listOf(showServeDstdOut) } ?: emptyList()
            }
        }
    }

}
