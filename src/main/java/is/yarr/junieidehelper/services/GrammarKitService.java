package is.yarr.junieidehelper.services;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import is.yarr.junieidehelper.server.MCPServerApplication;
import org.jetbrains.annotations.NotNull;

/**
 * Service for invoking Grammar-Kit actions programmatically.
 * Also handles the MCP server startup.
 */
public final class GrammarKitService {
    
    private static final Logger LOG = Logger.getInstance(GrammarKitService.class);
    private static final String BNF_GENERATE_ACTION_ID = "Grammar.Generate";
    private static final String JFLEX_GENERATE_ACTION_ID = "JFlex.Generate";
    private static boolean serverStarted = false;
    
    /**
     * Static initializer to ensure the service is initialized when the plugin starts
     */
    static {
        LOG.info("GrammarKitService class loaded, initializing service...");
        // Get the service instance, which will trigger the constructor
        ApplicationManager.getApplication().getServiceIfCreated(GrammarKitService.class);
        // If the service wasn't created yet, create it explicitly
        if (!serverStarted) {
            LOG.info("Service not created yet, creating it explicitly...");
            ApplicationManager.getApplication().getService(GrammarKitService.class);
        }
    }
    
    /**
     * Constructor that starts the MCP server
     */
    public GrammarKitService() {
        LOG.info("GrammarKitService constructor called");
        // Start the MCP server when the service is created
        startMCPServer();
    }
    
    /**
     * Starts the MCP server in a background thread
     */
    private void startMCPServer() {
        if (!serverStarted) {
            ApplicationManager.getApplication().executeOnPooledThread(() -> {
                try {
                    // Start the HTTP server
                    MCPServerApplication.run(new String[]{});
                    LOG.info("MCP Server started successfully");
                    serverStarted = true;
                } catch (Exception e) {
                    LOG.error("Failed to start MCP Server", e);
                }
            });
        }
    }
    
    /**
     * Invokes the "Generate Parser Code" action for a BNF file
     * @param filePath Path to the .bnf file
     */
    public void generateParserCode(@NotNull String filePath) {
        openFileAndPerformAction(filePath, BNF_GENERATE_ACTION_ID);
    }
    
    /**
     * Invokes the "Run JFlex Generator" action for a Flex file
     * @param filePath Path to the .flex file
     */
    public void runJFlexGenerator(@NotNull String filePath) {
        openFileAndPerformAction(filePath, JFLEX_GENERATE_ACTION_ID);
    }
    
    /**
     * Opens a file and performs an action on it
     * @param filePath Path to the file
     * @param actionId ID of the action to perform
     */
    private void openFileAndPerformAction(@NotNull String filePath, @NotNull String actionId) {
        ApplicationManager.getApplication().invokeLater(() -> {
            // Find the file
            var file = LocalFileSystem.getInstance().findFileByPath(filePath);
            if (file == null || !file.exists()) {
                LOG.error("File not found: " + filePath);
                return;
            }
            
            // Get the first open project
            var projects = ProjectManager.getInstance().getOpenProjects();
            if (projects.length == 0) {
                LOG.error("No open projects found");
                return;
            }
            
            var project = projects[0];
            
            // Open the file in the editor
            FileEditorManager.getInstance(project).openFile(file, true);
            
            // Get the action and perform it
            performAction(project, actionId);
        });
    }
    
    /**
     * Performs an action in a project
     * @param project The project
     * @param actionId ID of the action to perform
     */
    private void performAction(@NotNull Project project, @NotNull String actionId) {
        var actionManager = ActionManager.getInstance();
        var action = actionManager.getAction(actionId);
        
        if (action == null) {
            LOG.error("Action not found: " + actionId);
            return;
        }
        
        // Execute the action directly
        ApplicationManager.getApplication().invokeLater(() -> {
            actionManager.tryToExecute(action, null, null, null, true);
        });
    }
}