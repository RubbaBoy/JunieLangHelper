package is.yarr.junieidehelper.server;

import com.intellij.openapi.application.ApplicationManager;
import is.yarr.junieidehelper.services.GrammarKitService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for Grammar-Kit actions.
 */
@RestController
@RequestMapping("/api/grammar-kit")
public class GrammarKitController {
    
    /**
     * Triggers the parser generation for a BNF file.
     * @param filePath Path to the BNF file
     * @return Response indicating success or failure
     */
    @PostMapping("/generate-parser")
    public ResponseEntity<String> generateParser(@RequestBody String filePath) {
        try {
            // Get the GrammarKitService
            var grammarKitService = ApplicationManager.getApplication().getService(GrammarKitService.class);
            
            // Generate the parser code
            grammarKitService.generateParserCode(filePath);
            
            return ResponseEntity.ok("Parser generation triggered for: " + filePath);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }
    
    /**
     * Triggers the JFlex generator for a Flex file.
     * @param filePath Path to the Flex file
     * @return Response indicating success or failure
     */
    @PostMapping("/run-jflex")
    public ResponseEntity<String> runJFlex(@RequestBody String filePath) {
        try {
            // Get the GrammarKitService
            var grammarKitService = ApplicationManager.getApplication().getService(GrammarKitService.class);
            
            // Run the JFlex generator
            grammarKitService.runJFlexGenerator(filePath);
            
            return ResponseEntity.ok("JFlex generation triggered for: " + filePath);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }
}