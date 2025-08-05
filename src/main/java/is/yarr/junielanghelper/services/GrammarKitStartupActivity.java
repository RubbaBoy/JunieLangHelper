package is.yarr.junielanghelper.services;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Startup activity that ensures GrammarKitService is initialized when the plugin starts.
 * This is necessary because application services are lazy-loaded by default.
 */
public class GrammarKitStartupActivity implements ProjectActivity {

    private static final Logger LOG = Logger.getInstance(GrammarKitStartupActivity.class);

    @Override
    public @Nullable Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        LOG.info("Initializing GrammarKitService...");

        // Get the GrammarKitService instance, which will trigger its constructor
        ApplicationManager.getApplication().getService(GrammarKitService.class);

        LOG.info("GrammarKitService initialized");

        return Unit.INSTANCE;
    }
}
