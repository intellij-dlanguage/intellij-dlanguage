package io.github.intellij.dlanguage.run;

import com.intellij.execution.BeforeRunTask;
import com.intellij.execution.BeforeRunTaskProvider;
import com.intellij.execution.configurations.ConfigurationTypeUtil;
import com.intellij.execution.configurations.RunConfiguration;
import com.intellij.execution.runners.ExecutionEnvironment;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.actionSystem.DataKeys;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectUtil;
import com.intellij.openapi.util.Key;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.packaging.impl.run.BuildArtifactsBeforeRunTaskBase;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class DlangCompileBeforeRunProvider extends BeforeRunTaskProvider<DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask> {

    public static final Key<DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask> ID = Key.create("dlangCompileBeforeRun");

//    private final @NotNull Project project;
//
//    protected DlangCompileBeforeRunProvider(
//        @NotNull Key<DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask> providerId,
//        @NotNull Project project
//    ) {
//        this.project = project;
//    }

    @Override
    public Key<DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask> getId() {
        return ID; // Key.create("ThisIsId");
    }

    @Override
    public @Nls(capitalization = Nls.Capitalization.Title) String getName() {
        return "Compile Before Run"; // todo i18n
    }

    @Override
    public @Nls(capitalization = Nls.Capitalization.Sentence) String getDescription(DlangCompileBeforeRunTask task) {
        return "Runs the project's D compiler prior to running the binary";
    }

    @Override
    public @Nullable DlangCompileBeforeRunTask createTask(@NotNull RunConfiguration runConfiguration) {
        return new DlangCompileBeforeRunTask(ID, (DlangRunAppConfiguration) runConfiguration);
    }

    @Override
    public boolean executeTask(@NotNull DataContext dataContext, @NotNull RunConfiguration runConfiguration, @NotNull ExecutionEnvironment executionEnvironment, @NotNull DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask dlangCompileBeforeRunTask) {
        var runAppConfig = (DlangRunAppConfiguration) runConfiguration;

        var project = dataContext.getData(CommonDataKeys.PROJECT);
        // or runAppConfig.getProject()
        if (project == null) {
            // should never happen
            return false;
        }

        if (FileUtil.exists(runAppConfig.getExecutablePath())) {
            // already built
            return true;
        } else {
            // needs compiling
            dlangCompileBeforeRunTask.run(executionEnvironment);
        }

        return true;
    }

    // should we extend BuildArtifactsBeforeRunTaskBase<DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask> ???
    public static class DlangCompileBeforeRunTask extends BeforeRunTask<DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask> {

        private @NotNull final DlangRunAppConfiguration runAppConfiguration;

        public DlangCompileBeforeRunTask(
            @NotNull final Key<DlangCompileBeforeRunProvider.DlangCompileBeforeRunTask> id,
            @NotNull final DlangRunAppConfiguration runAppConfiguration
        ) {
            super(id);
            setEnabled(true);
            this.runAppConfiguration = runAppConfiguration;
        }

        public void run(@NotNull final ExecutionEnvironment env) {
            final DlangRunDmdConfigurationType runDmd = ConfigurationTypeUtil.findConfigurationType(DlangRunDmdConfigurationType.class);
//            new DlangRunDmdConfigurationType.DLanguageFactory(runDmd);
            this.runAppConfiguration.getProject();

            // todo: most of what needs doing will go here
        }
    }
}
