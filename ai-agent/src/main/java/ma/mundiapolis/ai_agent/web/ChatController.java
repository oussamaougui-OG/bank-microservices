package ma.mundiapolis.ai_agent.web;

import ma.mundiapolis.ai_agent.AgentService;
import org.springframework.web.bind.annotation.*;

@RestController
public class ChatController {
    private final AgentService agent;

    public ChatController(AgentService agent) { this.agent = agent; }

    @GetMapping("/chat")
    public String chat(@RequestParam String message,
                       @RequestParam(defaultValue = "rest") String conversationId) {
        return agent.ask(conversationId, message);
    }

    @PostMapping("/chat")
    public String chatPost(@RequestBody String message,
                           @RequestParam(defaultValue = "rest") String conversationId) {
        return agent.ask(conversationId, message);
    }
}
