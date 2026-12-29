// AgentService.java
package ma.mundiapolis.ai_agent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AgentService {
    private final ChatClient chatClient;

    public AgentService(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultSystem("Tu es un assistant bancaire. Reponds en francais, de facon claire et concise.")
                .build();
    }

    public String ask(String message) {
        return chatClient.prompt().user(message).call().content();
    }
}