package is.yarr.junielanghelper.server;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import is.yarr.junielanghelper.services.GrammarKitService;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Backend server for Grammar Kit functionality.
 * Provides Unix domain socket endpoints for generating parsers and lexers.
 * Uses a simple text-based protocol for communication.
 */
public class GrammarKitBackendServer {
    
    private static final Logger LOG = Logger.getInstance(GrammarKitBackendServer.class);
    private static final String SOCKET_PATH = "/tmp/grammar-kit-backend.sock";
    private static final String COMMAND_GENERATE_PARSER = "GENERATE_PARSER";
    private static final String COMMAND_RUN_JFLEX = "RUN_JFLEX";
    private static final String RESPONSE_SUCCESS = "SUCCESS";
    private static final String RESPONSE_ERROR = "ERROR";
    
    private static ServerSocketChannel serverSocketChannel;
    private static ExecutorService threadPool;
    private static final AtomicBoolean serverStarted = new AtomicBoolean(false);
    
    /**
     * Starts the Grammar Kit Backend Server
     */
    public static void run() {
        try {
            LOG.info("Starting Grammar Kit Backend Server...");
            
            // Delete the socket file if it exists
            var socketFile = new File(SOCKET_PATH);
            if (socketFile.exists()) {
                socketFile.delete();
            }
            
            // Create the Unix domain socket address
            var socketAddress = UnixDomainSocketAddress.of(SOCKET_PATH);
            
            // Create and configure the server socket channel
            serverSocketChannel = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
            serverSocketChannel.bind(socketAddress);
            
            // Create a thread pool for handling client connections
            threadPool = Executors.newFixedThreadPool(5);
            
            LOG.warn("Grammar Kit Backend Server started on socket: " + SOCKET_PATH);
            serverStarted.set(true);
            
            // Accept client connections in a loop
            while (serverStarted.get()) {
                try {
                    // Accept a client connection
                    var clientChannel = serverSocketChannel.accept();
                    
                    // Handle the client connection in a separate thread
                    threadPool.submit(() -> handleClient(clientChannel));
                } catch (IOException e) {
                    if (serverStarted.get()) {
                        LOG.error("Error accepting client connection", e);
                    }
                }
            }
            
        } catch (Exception e) {
            LOG.error("Failed to start Grammar Kit Backend Server", e);
        }
    }
    
    /**
     * Stops the Grammar Kit Backend Server
     */
    public static void stop() {
        if (serverStarted.get()) {
            try {
                // Set the server as stopped
                serverStarted.set(false);
                
                // Close the server socket channel
                if (serverSocketChannel != null) {
                    serverSocketChannel.close();
                }
                
                // Shutdown the thread pool
                if (threadPool != null) {
                    threadPool.shutdown();
                }
                
                // Delete the socket file
                var socketFile = new File(SOCKET_PATH);
                if (socketFile.exists()) {
                    socketFile.delete();
                }
                
                LOG.warn("Grammar Kit Backend Server stopped");
            } catch (IOException e) {
                LOG.error("Failed to stop Grammar Kit Backend Server", e);
            }
        }
    }
    
    /**
     * Handles a client connection
     * @param clientChannel The client socket channel
     */
    private static void handleClient(@NotNull SocketChannel clientChannel) {
        try (clientChannel;
             var reader = new BufferedReader(new InputStreamReader(Channels.newInputStream(clientChannel)));
             var writer = new PrintWriter(Channels.newOutputStream(clientChannel), true)) {
            
            // Read the command from the client
            var command = reader.readLine();
            if (command == null || command.isEmpty()) {
                writer.println(RESPONSE_ERROR + ": Empty command");
                return;
            }
            
            LOG.info("Received command: " + command);
            
            // Parse the command
            if (command.startsWith(COMMAND_GENERATE_PARSER + ":")) {
                handleGenerateParserCommand(command, writer);
            } else if (command.startsWith(COMMAND_RUN_JFLEX + ":")) {
                handleRunJFlexCommand(command, writer);
            } else {
                writer.println(RESPONSE_ERROR + ": Unknown command: " + command);
            }
            
        } catch (IOException e) {
            LOG.error("Error handling client connection", e);
        }
    }
    
    /**
     * Handles the GENERATE_PARSER command
     * @param command The command string
     * @param writer The writer to send the response to
     */
    private static void handleGenerateParserCommand(@NotNull String command, @NotNull PrintWriter writer) {
        try {
            // Extract the file path from the command
            var filePath = extractFilePath(command, COMMAND_GENERATE_PARSER);
            if (filePath == null || filePath.isEmpty()) {
                writer.println(RESPONSE_ERROR + ": Missing file path");
                return;
            }
            
            // Check if the file exists
            var file = new File(filePath);
            if (!file.exists()) {
                writer.println(RESPONSE_ERROR + ": File not found: " + filePath);
                return;
            }
            
            // Get the GrammarKitService
            var grammarKitService = ApplicationManager.getApplication()
                    .getService(GrammarKitService.class);
            
            // Generate the parser code
            grammarKitService.generateParserCode(filePath);
            
            // Return success
            writer.println(RESPONSE_SUCCESS + ": Parser generation triggered for: " + filePath);
        } catch (Exception e) {
            LOG.error("Error generating parser", e);
            writer.println(RESPONSE_ERROR + ": " + e.getMessage());
        }
    }
    
    /**
     * Handles the RUN_JFLEX command
     * @param command The command string
     * @param writer The writer to send the response to
     */
    private static void handleRunJFlexCommand(@NotNull String command, @NotNull PrintWriter writer) {
        try {
            // Extract the file path from the command
            var filePath = extractFilePath(command, COMMAND_RUN_JFLEX);
            if (filePath == null || filePath.isEmpty()) {
                writer.println(RESPONSE_ERROR + ": Missing file path");
                return;
            }
            
            // Check if the file exists
            var file = new File(filePath);
            if (!file.exists()) {
                writer.println(RESPONSE_ERROR + ": File not found: " + filePath);
                return;
            }
            
            // Get the GrammarKitService
            var grammarKitService = ApplicationManager.getApplication()
                    .getService(GrammarKitService.class);
            
            // Run the JFlex generator
            grammarKitService.runJFlexGenerator(filePath);
            
            // Return success
            writer.println(RESPONSE_SUCCESS + ": JFlex generation triggered for: " + filePath);
        } catch (Exception e) {
            LOG.error("Error running JFlex generator", e);
            writer.println(RESPONSE_ERROR + ": " + e.getMessage());
        }
    }
    
    /**
     * Extracts the file path from a command
     * @param command The command string
     * @param commandPrefix The command prefix to remove
     * @return The file path
     */
    private static String extractFilePath(@NotNull String command, @NotNull String commandPrefix) {
        var prefix = commandPrefix + ":file=";
        if (command.startsWith(prefix)) {
            return command.substring(prefix.length());
        }
        return null;
    }
    
    /**
     * Checks if the server is running
     * @return true if the server is running, false otherwise
     */
    public static boolean isRunning() {
        return serverStarted.get();
    }
}