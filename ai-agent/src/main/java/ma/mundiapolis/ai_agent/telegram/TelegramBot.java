package ma.mundiapolis.ai_agent.telegram;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.PreDestroy;
import ma.mundiapolis.ai_agent.AgentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Client Telegram en long polling : aucune URL publique n'est necessaire. */
@Component
@ConditionalOnExpression("!'${telegram.bot.token:}'.isBlank()")
public class TelegramBot {
    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int POLL_SECONDS = 30;
    private static final int MAX_MESSAGE_LENGTH = 4096;

    private final AgentService agent;
    private final Set<Long> allowedChatIds;
    private final RestClient telegram;
    private volatile boolean running = true;
    private Thread worker;

    public TelegramBot(AgentService agent,
                       @Value("${telegram.bot.token}") String token,
                       @Value("${telegram.bot.allowed-chat-ids:}") Set<Long> allowedChatIds) {
        this.agent = agent;
        this.allowedChatIds = allowedChatIds;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory();
        factory.setReadTimeout(Duration.ofSeconds(POLL_SECONDS + 15));
        this.telegram = RestClient.builder()
                .baseUrl("https://api.telegram.org/bot" + token.trim())
                .requestFactory(factory)
                .build();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        worker = new Thread(this::poll, "telegram-bot");
        worker.setDaemon(true);
        worker.start();
        log.info("Bot Telegram demarre");
    }

    @PreDestroy
    public void stop() {
        running = false;
        if (worker != null) {
            worker.interrupt();
        }
    }

    private void poll() {
        long offset = 0;
        while (running) {
            try {
                Updates updates = telegram.get()
                        .uri("/getUpdates?offset={offset}&timeout={timeout}", offset, POLL_SECONDS)
                        .retrieve()
                        .body(Updates.class);
                if (updates == null || updates.result() == null) {
                    continue;
                }
                for (Update update : updates.result()) {
                    offset = update.updateId() + 1;
                    handle(update.message());
                }
            } catch (Exception e) {
                if (running) {
                    // On ne journalise pas le message : il peut contenir l'URL, donc le token
                    log.warn("Erreur Telegram ({}), nouvel essai dans 5 s", e.getClass().getSimpleName());
                    pause();
                }
            }
        }
    }

    private void handle(Message message) {
        if (message == null || message.text() == null) {
            return;
        }
        long chatId = message.chat().id();
        if (!allowedChatIds.isEmpty() && !allowedChatIds.contains(chatId)) {
            send(chatId, "Acces refuse. Votre id de chat : " + chatId);
            return;
        }
        if (message.text().startsWith("/start")) {
            send(chatId, "Bonjour, je suis votre assistant bancaire. Posez-moi une question sur les clients ou les comptes.");
            return;
        }
        String answer;
        try {
            answer = agent.ask("telegram-" + chatId, message.text());
        } catch (Exception e) {
            log.error("Erreur de l'agent", e);
            answer = "Desole, une erreur est survenue. Reessayez dans un instant.";
        }
        send(chatId, answer == null || answer.isBlank() ? "Je n'ai pas de reponse." : answer);
    }

    private void send(long chatId, String text) {
        for (int i = 0; i < text.length(); i += MAX_MESSAGE_LENGTH) {
            String part = text.substring(i, Math.min(text.length(), i + MAX_MESSAGE_LENGTH));
            telegram.post()
                    .uri("/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", part))
                    .retrieve()
                    .toBodilessEntity();
        }
    }

    private void pause() {
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    record Updates(boolean ok, List<Update> result) { }

    record Update(@JsonProperty("update_id") long updateId, Message message) { }

    record Message(Chat chat, String text) { }

    record Chat(long id) { }
}
