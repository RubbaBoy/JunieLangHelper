package is.yarr.junielanghelper.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.diagnostic.Logger;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpStatelessServerFeatures;
import io.modelcontextprotocol.server.McpStatelessSyncServer;
import io.modelcontextprotocol.server.transport.HttpServletStatelessServerTransport;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import is.yarr.junielanghelper.services.GrammarKitService;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * MCP Server implementation using the MCP Java SDK without Spring dependencies.
 * Uses Tomcat embedded as the servlet container.
 */
public class MCPServer {
    
    private static final Logger LOG = Logger.getInstance(MCPServer.class);
    private static final int DEFAULT_PORT = 8090;
    private static final String DEFAULT_HOST = "127.0.0.1"; // Bind to all network interfaces
    private static final String TEMP_DIR_PREFIX = "tomcat-mcp-server";

    private static Tomcat tomcat;
    private static McpStatelessSyncServer mcpServer;
    private static final AtomicBoolean serverStarted = new AtomicBoolean(false);
    
    /**
     * Starts the MCP server
     * @param args Command line arguments (not used)
     */
    public static void run(String[] args) {
        try {
            System.out.println("Starting Grammar-Kit Server...");
            
            // Try multiple variations of system properties that might influence protocol version negotiation
            
            // Create a temporary directory for Tomcat
            var baseDir = createTempDir();
            
            // Create and configure Tomcat
            tomcat = new Tomcat();
            tomcat.setBaseDir(baseDir.getAbsolutePath());
            tomcat.setPort(DEFAULT_PORT);
            tomcat.setHostname(DEFAULT_HOST); // Bind to all network interfaces
            
            // Create a context
            var context = tomcat.addContext("", baseDir.getAbsolutePath());
            
            // Create and configure the MCP server transport
            var transport = createServerTransport();
            
            // Create and configure the MCP server
            mcpServer = createMcpServer(transport);
            
            // Add the transport servlet to Tomcat
            addServletToContext(context, transport);
            
            // Start Tomcat
            tomcat.start();
            
            LOG.warn("Grammar-Kit Server started on " + DEFAULT_HOST + ":" + DEFAULT_PORT);
            LOG.warn("Server is bound to address: " + tomcat.getConnector().getProperty("address"));
            serverStarted.set(true);
            
            // Start the Tomcat server thread
            tomcat.getServer().await();
            
        } catch (Exception e) {
            LOG.error("Failed to start Grammar-Kit Server", e);
        }
    }
    
    /**
     * Stops the MCP server
     */
    public static void stop() {
        if (serverStarted.get() && tomcat != null) {
            try {
                // No explicit close method needed for McpServer
                tomcat.stop();
                tomcat.destroy();
                LOG.warn("Grammar-Kit Server stopped");
                serverStarted.set(false);
            } catch (LifecycleException e) {
                LOG.error("Failed to stop Grammar-Kit Server", e);
            }
        }
    }
    
    /**
     * Creates a temporary directory for Tomcat
     * @return The temporary directory
     * @throws IOException If the directory cannot be created
     */
    private static File createTempDir() throws IOException {
        return Files.createTempDirectory(TEMP_DIR_PREFIX).toFile();
    }
    
    /**
     * Creates and configures the MCP server transport
     * @return The configured transport
     */
    private static HttpServletStatelessServerTransport createServerTransport() {
        return HttpServletStatelessServerTransport.builder()
                .objectMapper(new ObjectMapper())
                .messageEndpoint("/mcp/message")
                .build();
    }
    
    /**
     * Creates and configures the MCP server
     * @param transport The transport to use
     * @return The configured MCP server
     */
    private static McpStatelessSyncServer createMcpServer(HttpServletStatelessServerTransport transport) {
        // Create JSON schemas for the tools
        var generateParserSchema = "{\"type\":\"string\",\"description\":\"Path to the BNF file\"}";
        var runJFlexSchema = "{\"type\":\"string\",\"description\":\"Path to the Flex file\"}";
        
        // Create the tools
        var generateParserTool = new Tool("generate-parser", "Generates parser code from a BNF file", generateParserSchema);
        var runJFlexTool = new Tool("run-jflex", "Runs JFlex generator on a Flex file", runJFlexSchema);
        
        // Create and configure the MCP server
        var builder = McpServer.sync(transport)
                .serverInfo("grammar-kit-server", "1.0.0")
                .capabilities(ServerCapabilities.builder().tools(true).build());
                
        // Try to set protocol versions using reflection
        try {
            var builderClass = builder.getClass();
            var protocolVersionMethod = builderClass.getMethod("protocolVersion", String.class);
            if (protocolVersionMethod != null) {
                LOG.warn("Found protocolVersion method, setting to 2024-11-05");
                protocolVersionMethod.invoke(builder, "2024-11-05");
            }
        } catch (Exception e) {
            LOG.warn("Could not set protocol version using reflection: " + e.getMessage());
        }
        
        return builder
                .tools(
                        // Generate Parser tool
                        new McpStatelessServerFeatures.SyncToolSpecification(
                                generateParserTool,
                                (transportContext, request) -> {
                                    try {
                                        // Get the file path from the request
                                        var filePath = request.arguments().get("filePath").toString();
                                        
                                        // Get the GrammarKitService
                                        var grammarKitService = ApplicationManager.getApplication()
                                                .getService(GrammarKitService.class);
                                        
                                        // Generate the parser code
                                        grammarKitService.generateParserCode(filePath);
                                        
                                        // Return success
                                        return CallToolResult.builder()
                                                .content(List.of(new McpSchema.TextContent("Parser generation triggered for: " + filePath)))
                                                .build();
                                    } catch (Exception e) {
                                        LOG.error("Error generating parser", e);
                                        return CallToolResult.builder()
                                                .content(List.of(new McpSchema.TextContent("Error: " + e.getMessage())))
                                                .isError(true)
                                                .build();
                                    }
                                }
                        ),
                        // Run JFlex tool
                        new McpStatelessServerFeatures.SyncToolSpecification(
                                runJFlexTool,
                                (transportContext, request) -> {
                                    try {
                                        // Get the file path from the request
                                        var filePath = request.arguments().get("filePath").toString();
                                        
                                        // Get the GrammarKitService
                                        var grammarKitService = ApplicationManager.getApplication()
                                                .getService(GrammarKitService.class);
                                        
                                        // Run the JFlex generator
                                        grammarKitService.runJFlexGenerator(filePath);
                                        
                                        // Return success
                                        return CallToolResult.builder()
                                                .content(List.of(new McpSchema.TextContent("JFlex generation triggered for: " + filePath)))
                                                .build();
                                    } catch (Exception e) {
                                        LOG.error("Error running JFlex generator", e);
                                        return CallToolResult.builder()
                                                .isError(true)
                                                .content(List.of(new McpSchema.TextContent("Error: " + e.getMessage())))
                                                .build();
                                    }
                                }
                        )
                )
                .build();
    }
    
    /**
     * Adds the transport servlet to the Tomcat context
     * @param context The Tomcat context
     * @param transport The transport to add
     */
    private static void addServletToContext(Context context, HttpServletStatelessServerTransport transport) {
        var wrapper = context.createWrapper();
        wrapper.setName("mcpServlet");
        wrapper.setServlet(transport);
        wrapper.setLoadOnStartup(1);
        wrapper.setAsyncSupported(true);
        
        context.addChild(wrapper);
        context.addServletMappingDecoded("/*", "mcpServlet");
    }
}