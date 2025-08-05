package is.yarr.junielanghelper.services;

import com.intellij.ide.DataManager;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionPlaces;
import com.intellij.openapi.actionSystem.ActionUiKind;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectManager;
import com.intellij.openapi.vfs.LocalFileSystem;
import is.yarr.junielanghelper.server.GrammarKitBackendServer;
import is.yarr.junielanghelper.server.MCPServer;
import org.jetbrains.annotations.NotNull;

import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.net.Socket;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.SocketChannel;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Service for invoking Grammar-Kit actions programmatically.
 * Also handles the MCP server and Grammar Kit Backend server startup.
 */
@Service(Service.Level.APP)
public final class GrammarKitService {

    private static final Logger LOG = Logger.getInstance(GrammarKitService.class);
    private static final String BNF_GENERATE_ACTION_ID = "grammar.Generate";
    private static final String JFLEX_GENERATE_ACTION_ID = "grammar.Run.JFlex";
    private static final int MCP_SERVER_PORT = 8090;
    private static final String SERVER_HOST = "localhost"; // Use localhost for verification
    private static final String BACKEND_SERVER_SOCKET_PATH = "/tmp/grammar-kit-backend.sock";
    private static final AtomicBoolean mcpServerStarted = new AtomicBoolean(false);
    private static final AtomicBoolean backendServerStarted = new AtomicBoolean(false);

    /**
     * Constructor that starts the MCP server and the Grammar Kit Backend server.
     * The service is automatically initialized at plugin startup due to the preload="true" attribute in plugin.xml.
     */
    public GrammarKitService() {
//        startMCPServer();
        startBackendServer();
    }

    /**
     * Starts the MCP server in a dedicated non-daemon thread to ensure it stays alive
     */
    private void startMCPServer() {
        if (!mcpServerStarted.get()) {
            // Use compareAndSet to ensure thread safety
            if (mcpServerStarted.compareAndSet(false, true)) {
                // Create a dedicated non-daemon thread
                Thread serverThread = new Thread(() -> {
                    try {
                        // Start the HTTP server
                        MCPServer.run(new String[]{});
                        LOG.info("MCP Server started successfully");
                    } catch (Exception e) {
                        LOG.error("Failed to start MCP Server", e);
                        mcpServerStarted.set(false);
                    }
                }, "MCP-Server-Thread");

                // Set as non-daemon thread to prevent JVM from exiting
                serverThread.setDaemon(false);
                serverThread.start();

                // Verify the server is actually listening
                verifyMCPServerIsListening();
            }
        }
    }

    /**
     * Starts the Grammar Kit Backend server in a dedicated non-daemon thread to ensure it stays alive
     */
    private void startBackendServer() {
        if (!backendServerStarted.get()) {
            // Use compareAndSet to ensure thread safety
            if (backendServerStarted.compareAndSet(false, true)) {
                // Create a dedicated non-daemon thread
                Thread serverThread = new Thread(() -> {
                    try {
                        // Start the HTTP server
                        GrammarKitBackendServer.run();
                        LOG.info("Grammar Kit Backend Server started successfully");
                    } catch (Exception e) {
                        LOG.error("Failed to start Grammar Kit Backend Server", e);
                        backendServerStarted.set(false);
                    }
                }, "Grammar-Kit-Backend-Server-Thread");

                // Set as non-daemon thread to prevent JVM from exiting
                serverThread.setDaemon(false);
                serverThread.start();

                // Verify the server is actually listening
                verifyBackendServerIsListening();
            }
        }
    }

    /**
     * Verifies that the MCP server is actually listening on the specified port
     */
    private void verifyMCPServerIsListening() {
        try {
            // Wait a bit for the server to initialize
            Thread.sleep(2000);

            // Try to connect to the server to verify it's running
            try (Socket socket = new Socket(SERVER_HOST, MCP_SERVER_PORT)) {
                LOG.info("MCP Server verified as running on " + SERVER_HOST + ":" + MCP_SERVER_PORT);
            }
        } catch (IOException | InterruptedException e) {
            LOG.error("MCP Server verification failed for " + SERVER_HOST + ":" + MCP_SERVER_PORT, e);
            LOG.error("This may be due to the server not binding correctly or a firewall blocking the connection");
            LOG.error("Check if the server is running with 'netstat -tuln | grep " + MCP_SERVER_PORT + "'");
            mcpServerStarted.set(false);
        }
    }

    /**
     * Verifies that the Grammar Kit Backend server is actually listening on the Unix domain socket
     */
    private void verifyBackendServerIsListening() {
        try {
            // Wait a bit for the server to initialize
            Thread.sleep(2000);

            // Check if the socket file exists
            var socketFile = new File(BACKEND_SERVER_SOCKET_PATH);
            if (!socketFile.exists()) {
                LOG.error("Grammar Kit Backend Server socket file not found: " + BACKEND_SERVER_SOCKET_PATH);
                backendServerStarted.set(false);
                return;
            }

            // Try to connect to the socket to verify it's running
            var socketAddress = UnixDomainSocketAddress.of(BACKEND_SERVER_SOCKET_PATH);
            try (var socketChannel = SocketChannel.open(StandardProtocolFamily.UNIX)) {
                socketChannel.connect(socketAddress);
                LOG.info("Grammar Kit Backend Server verified as running on socket: " + BACKEND_SERVER_SOCKET_PATH);
            }
        } catch (IOException | InterruptedException e) {
            LOG.error("Grammar Kit Backend Server verification failed for socket: " + BACKEND_SERVER_SOCKET_PATH, e);
            LOG.error("This may be due to the server not binding correctly or permissions issues");
            LOG.error("Check if the socket file exists and has the correct permissions: " + BACKEND_SERVER_SOCKET_PATH);
            backendServerStarted.set(false);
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

        ApplicationManager.getApplication().invokeLater(() -> {
            // Wait a moment to ensure the file is fully loaded in the editor
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                LOG.error("Sleep interrupted", e);
            }

            // Get the currently focused editor
            Editor editor = FileEditorManager.getInstance(project).getSelectedTextEditor();
            if (editor == null) {
                LOG.error("No editor is currently selected");
                return;
            }

            // Get the editor component to use as the context component
            Component component = editor.getComponent();

            // Create an AnActionEvent with the proper DataContext
            DataContext dataContext = DataManager.getInstance().getDataContext(component);
            var event = AnActionEvent.createEvent(dataContext, null, ActionPlaces.UNKNOWN, ActionUiKind.NONE, null);

            // Make sure update is called to enable the action if needed
            ApplicationManager.getApplication().runReadAction(() -> {
                action.update(event);

                if (event.getPresentation().isEnabled()) {
                    action.actionPerformed(event);
                    LOG.info("Action executed: " + actionId + " in project: " + project.getName());
                } else {
                    LOG.warn("Action was disabled: " + actionId + ". Presentation text: " + event.getPresentation().getText());
                }
            });
        });
    }
    
    /**
     * Checks if the MCP server is running
     * @return true if the MCP server is running, false otherwise
     */
    public boolean isMCPServerRunning() {
        return mcpServerStarted.get();
    }
    
    /**
     * Checks if the Grammar Kit Backend server is running
     * @return true if the Grammar Kit Backend server is running, false otherwise
     */
    public boolean isBackendServerRunning() {
        return backendServerStarted.get();
    }
}