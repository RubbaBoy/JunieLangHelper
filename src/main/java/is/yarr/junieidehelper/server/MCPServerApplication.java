package is.yarr.junieidehelper.server;

import com.intellij.openapi.diagnostic.Logger;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;

/**
 * Spring Boot application that hosts the REST API for Grammar-Kit actions.
 */
@SpringBootApplication
@ComponentScan("is.yarr.junieidehelper")
public class MCPServerApplication {
    
    private static final Logger LOG = Logger.getInstance(MCPServerApplication.class);
    private static ConfigurableApplicationContext applicationContext;
    
    /**
     * Starts the Spring Boot application
     * @param args Command line arguments
     */
    public static void run(String[] args) {
        try {
            // Start the Spring Boot application using properties from application.properties
            applicationContext = new SpringApplicationBuilder(MCPServerApplication.class).run(args);
            
            // Get the server port from the application context
            var serverPort = applicationContext.getEnvironment().getProperty("server.port", "8090");
            LOG.info("Grammar-Kit Server started on port " + serverPort);
        } catch (Exception e) {
            LOG.error("Failed to start Grammar-Kit Server", e);
        }
    }
    
    /**
     * Stops the Spring Boot application
     */
    public static void stop() {
        if (applicationContext != null) {
            SpringApplication.exit(applicationContext, () -> 0);
            LOG.info("Grammar-Kit Server stopped");
        }
    }
}