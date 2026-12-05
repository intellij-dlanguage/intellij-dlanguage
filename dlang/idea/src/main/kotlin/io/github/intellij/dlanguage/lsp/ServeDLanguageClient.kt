package io.github.intellij.dlanguage.lsp

import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Pair
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.Lsp4jClient
import com.intellij.platform.lsp.api.LspServerNotificationsHandler
import com.intellij.util.download.DownloadableFileDescription
import com.intellij.util.download.DownloadableFileService
import com.intellij.util.download.impl.DownloadableFileDescriptionImpl
import io.github.intellij.dlanguage.lsp.dto.InteractiveDownloadParams
import io.github.intellij.dlanguage.lsp.dto.UpdateSettingParams
import io.github.intellij.dlanguage.lsp.dto.WorkspaceStateParams
import kotlinx.coroutines.coroutineScope
import org.eclipse.lsp4j.ConfigurationItem
import org.eclipse.lsp4j.MessageParams
import org.eclipse.lsp4j.MessageType
import org.eclipse.lsp4j.jsonrpc.services.JsonNotification
import java.util.concurrent.CompletableFuture


/**
 * Client to handle notifications from the Serve-D language server.
 *
 * We need to extend Lsp4jClient to add custom handlers as the serve-d LSP has custom requests and notifications
 * which are not part of the standard LSP specification. To handle these, we define methods in this class
 * annotated with @JsonRequest or @JsonNotification as appropriate.
 *
 * serve-d defines a variety of custom requests and notifications for better editor integration.
 * All requests starting with 'coded/' are sent from serve-d to the client and all requests starting
 * with 'served/' are sent from client to serve-d at any time.
 *
 * @author Samael Bate (singingbush)
 * created on 2026-04-06
 */
class ServeDLanguageClient(private val project: Project, handler: LspServerNotificationsHandler) : Lsp4jClient(handler) {


    /*
    * todo: implement all the custom requests and notifications defined by serve-d.
    *
    * Some examples of which are:
    *
    * Requests:
    *  - "served/buildTasks" : returns Task[]
    *  - "served/getConfig" : returns the current dub configuration or null
    *  - "served/listDependencies" : returns DubDependency[]
    *
    * Notifications:
    * - "served/doDscanner"
    * - "served/searchFile"
    * - "served/findFilesByModule"
    * - "served/getDscannerConfig"
    * - "served/getActiveDubConfig"
    * - "served/getProfileGCEntries"
    *
    * this is not a complete list, see serve-d source for all custom requests and notifications.
    */


    @JsonNotification("coded/changedSelectedWorkspace")
    fun changedSelectedWorkspace(params: WorkspaceStateParams) {
        thisLogger().info("Received coded/changedSelectedWorkspace notification with params: ${params}")

        // todo: complete implementation to handle workspace change
        if (params.uri != project.basePath) {
            // todo: probably need to normalise these values
            thisLogger().info("LSP workspace: '${params.uri}' != Project base path: '${project.basePath}'")
            // todo: stop server if they truly don't match?? LspServerManager.getInstance(project).stopServers()
        }
    }


    /**
     * Client request coded/interactiveDownload
     * Instructs the client to download a file into a given output path using download UI.
     *
     * Params: InteractiveDownload object:
     * {
     *   url: string;
     * 	 title?: string; The title to show in the UI popup for this download
     * 	 output: string; The file path to write the downloaded file to
     * }
     *
     * Returns: boolean; trust if the download was successful, false otherwise.
     *
     * This must be implemented if '--provide http' is given to serve-d in the command line, otherwise this is not called.
     */
    @JsonNotification("coded/interactiveDownload")
    fun interactiveDownload(params: InteractiveDownloadParams): CompletableFuture<Boolean> {
        // params will be json object like:
        // {
        //   url=https://github.com/dlang-community/DCD/releases/download/v0.15.2/dcd-v0.15.2-linux-x86_64.tar.gz,
        //   title=Downloading DCD...,
        //   output=/home/USER/.local/share/code-d/bin/dcd-v0.15.2-linux-x86_64.tar.gz
        // }
        thisLogger().info("Received coded/interactiveDownload notification with params: ${params}")

        super.showMessage(MessageParams(MessageType.Info, params.title))
        return this.downloadTool(params.url, params.output)
            .thenApply { downloads -> downloads?.all { it?.first?.isInLocalFileSystem ?: false } }
    }

    @JsonNotification("coded/logInstall")
    fun logInstall(message: String) {
        // params will be a string like:
        // "Installing DCD: DCD is outdated. Expected: 0.15.2, got none"
        // "Downloading from https://github.com/dlang-community/DCD/releases/download/v0.15.2/dcd-v0.15.2-linux-x86_64.tar.gz to /home/samael/.local/share/code-d/bin"
        // "Extracting download..."
        // "> tar xvfz dcd-v0.15.2-linux-x86_64.tar.gz"
        // "dcd-client"
        // "dcd-server"
        // "Successfully installed DCD"

        // thisLogger().info("Received coded/logInstall notification: $message")
        logMessage(MessageParams(MessageType.Info, message)) // perhaps trace?
    }


    /**
     * Tells the client to update a user or workspace setting. This is done for updating the dcdClientPath and dcdServerPath on installation.
     */
    @JsonNotification("coded/updateSetting")
    fun updateSetting(params: UpdateSettingParams) {
        // {
        //   section=dcdClientPath,
        //   value=dcd-client,
        //   global=true
        // }
        // could be handy to have serve-d control the location of dcd-client and dcd-server but we'll
        // need to store these in D Tool settings and make sure it's only controlled by serve-d if the
        // user has opted to do so. Some users may want to use their own installation.
        thisLogger().info("Received coded/updateSetting notification with params: ${params}")
        // todo: complete implementation to update plugin settings accordingly

//        val items: List<ConfigurationItem> = listOf(ConfigurationItem())
//        super.configuration(org.eclipse.lsp4j.ConfigurationParams(items))
    }

    /**
     * Tells the client that dub has been loaded and the dependency tree can now be fetched.
     */
    @JsonNotification("coded/initDubTree")
    fun initDubTree() {
        thisLogger().info("Received coded/initDubTree : dub has been loaded and the dependency tree can now be fetched")
        // todo: work out what to do with this notification
        logMessage(MessageParams(MessageType.Info, "dependency tree can now be fetched"))
    }

    /**
     * Tells the client that dub dependencies have been reloaded and should be redisplayed.
     */
    @JsonNotification("coded/updateDubTree")
    fun updateDubTree() {
        thisLogger().info("Received coded/updateDubTree : dub dependencies have been reloaded")
        // todo: work out what to do with this notification
        logMessage(MessageParams(MessageType.Info, "dub dependencies have been reloaded"))
    }

    private fun downloadTool(url: String, outputPath: String): CompletableFuture<List<Pair<VirtualFile?, DownloadableFileDescription?>?>?> {
        // todo: manually handle downloading the file with progress UI and save to output path, then return true if successful
        // note that until we do this "--provide http" has been removed from the command line args in ServeDProvider
        //com.intellij.util.download.FileDownloader()

        val downloadableFiles = listOf<DownloadableFileDescription>(
            DownloadableFileDescriptionImpl(
                url,
                url.substringAfterLast("/"),
                url.substringAfterLast(".")
            )
        )

        val downloader = DownloadableFileService.getInstance().createDownloader(downloadableFiles, "Download D Tool")

        return downloader.downloadWithBackgroundProgress(outputPath, this.project)
    }
}
