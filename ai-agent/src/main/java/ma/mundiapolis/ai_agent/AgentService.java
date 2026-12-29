package ma.mundiapolis.ai_agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.stereotype.Service;

@Service
public class AgentService {
    private static final String SYSTEM_PROMPT = """
            Tu es un assistant bancaire. Reponds en francais, de facon claire et concise.
            Pour toute question sur les clients ou les comptes, utilise les outils disponibles.
            N'invente jamais un client, un compte ou un solde : si un outil ne renvoie rien, dis-le.
            Avant de creer un client ou un compte, resume les informations et demande une confirmation.
            Avant d'ouvrir un compte, verifie que le client existe.
            """;

    private final ChatClient chatClient;

    public AgentService(ChatClient.Builder builder, ChatMemory chatMemory, SyncMcpToolCallbackProvider mcpTools) {
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultTools(mcpTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /** Chaque conversationId possede sa propre memoire de conversation. */
    public String ask(String conversationId, String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }
}
