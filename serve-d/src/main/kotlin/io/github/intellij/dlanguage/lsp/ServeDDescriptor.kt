package io.github.intellij.dlanguage.lsp

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectRootManager
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.Lsp4jClient
import com.intellij.platform.lsp.api.LspServerNotificationsHandler
import com.intellij.platform.lsp.api.ProjectWideLspClientDescriptor
import com.intellij.platform.lsp.api.customization.LspCustomization
import io.github.intellij.dlanguage.DlangFileType
import io.github.intellij.dlanguage.lsp.settings.ServeDSettingsState
import java.util.Locale

/*
* Serve-D comes bundled with dub, DCD-Client, Dfmt and DScanner compiled in but DCD-Server is still stand-alone.
* However, Serve-D will download and use its own DCD-Server so we no longer need users to configure it manually.
*
* @author Samael Bate (singingbush)
* created on 2026-04-06
*/
class ServeDDescriptor(project: Project, /* val cmdBuilder: ServeDCommandLineBuilder */) : ProjectWideLspClientDescriptor(project, "Serve-D") {

//        private val serveDCommands = ServeDCommands()
//
//        // todo: implement custom commands if needed, or get rid of this
//        private class ServeDCommands : LspCommandsSupport() {
//            override fun executeCommand(server: LspServer, contextFile: VirtualFile, command: Command) {
//                thisLogger().info("Serve-D command: ${command.command}")
//                super.executeCommand(server, contextFile, command)
//            }
//        }

    override fun isSupportedFile(file: VirtualFile) = ProjectRootManager.getInstance(this.project)
        .fileIndex.isInProject(file)
        .and(file.fileType == DlangFileType)

    // binary path for serve-d is configured in ServeDSettings.kt
    override fun createCommandLine() = GeneralCommandLine(
            ApplicationManager.getApplication().getService(ServeDSettingsState::class.java).state.binaryPath,
            "--require", "D",
            "--loglevel", ApplicationManager.getApplication().getService(ServeDSettingsState::class.java).state.loglevel, // can accept "all|trace|info|warning|error|critical|fatal|off"
            "--lang", (Locale.getDefault() ?: Locale.UK).language,
            "--provide", "http", // needed for downloading tools
//                "--provide", "implement-snippets", // made for vscode so would need changes to support intellij
//                "--provide", "context-snippets", // now default in serve-d
//                "--provide", "default-snippets", // now default in serve-d
//                "--provide", "tasks-current",
//                "--provide", "async-ask-load"
        )

    // potentially could have some LSP setting specific to the workspace
//    override fun getWorkspaceConfiguration(item: ConfigurationItem): Any? {
//        return super.getWorkspaceConfiguration(item)
//    }

    /**
     * Required to handle custom requests and notifications from the serve-d LSP server.
     */
    override fun createLsp4jClient(handler: LspServerNotificationsHandler): Lsp4jClient = ServeDLanguageClient(project, handler)

    // code highlighting, references resolution, and hover info are implemented without using the LSP server
    override val lspCustomization: LspCustomization = ServeDCustomization()

}
