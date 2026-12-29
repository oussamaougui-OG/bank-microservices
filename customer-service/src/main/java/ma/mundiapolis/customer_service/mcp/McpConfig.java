package ma.mundiapolis.customer_service.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {
    @Bean
    ToolCallbackProvider customerToolCallbacks(CustomerTools tools) {
        return MethodToolCallbackProvider.builder().toolObjects(tools).build();
    }
}