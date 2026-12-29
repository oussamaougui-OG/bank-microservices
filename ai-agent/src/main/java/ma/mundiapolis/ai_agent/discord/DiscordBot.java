package ma.mundiapolis.ai_agent.discord;

import jakarta.annotation.PreDestroy;
import ma.mundiapolis.ai_agent.AgentService;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Client Discord du chatbot : commande slash /ask et reponse aux messages qui mentionnent le bot.
 * Actif seulement si discord.bot.token est renseigne.
 */
@Component
@ConditionalOnExpression("!'${discord.bot.token:}'.isBlank()")
public class DiscordBot extends ListenerAdapter {
    private static final Logger log = LoggerFactory.getLogger(DiscordBot.class);
    private static final int MAX_LENGTH = 2000;

    private final AgentService agent;
    private final String token;
    private final String guildId;
    private JDA jda;

    public DiscordBot(AgentService agent,
                      @Value("${discord.bot.token}") String token,
                      @Value("${discord.bot.guild-id:}") String guildId) {
        this.agent = agent;
        this.token = token;
        this.guildId = guildId;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() throws InterruptedException {
        jda = JDABuilder.createLight(token, GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES,
                        GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(this)
                .build()
                .awaitReady();
        CommandData ask = Commands.slash("ask", "Poser une question a l'assistant bancaire")
                .addOption(OptionType.STRING, "question", "Votre question", true);
        Guild guild = guildId.isBlank() ? null : jda.getGuildById(guildId);
        if (guild != null) {
            guild.updateCommands().addCommands(ask).queue();   // immediat sur le serveur de test
        } else {
            jda.updateCommands().addCommands(ask).queue();     // global (peut prendre du temps)
        }
        log.info("Bot Discord demarre : {}", jda.getSelfUser().getName());
    }

    @PreDestroy
    public void stop() {
        if (jda != null) jda.shutdown();
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        if (!event.getName().equals("ask")) return;
        String question = event.getOption("question").getAsString();
        String conversationId = "discord-" + event.getUser().getId();
        event.deferReply().queue();
        CompletableFuture.supplyAsync(() -> askSafely(conversationId, question))
                .thenAccept(answer -> split("**" + question + "**\n" + answer)
                        .forEach(part -> event.getHook().sendMessage(part).queue()));
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        boolean isDirect = !event.isFromGuild();
        boolean mentioned = event.getMessage().getMentions().isMentioned(jda.getSelfUser());
        if (!isDirect && !mentioned) return;
        String question = event.getMessage().getContentDisplay()
                .replace("@" + jda.getSelfUser().getName(), "").trim();
        if (question.isEmpty()) return;
        event.getChannel().sendTyping().queue();
        String conversationId = "discord-" + event.getAuthor().getId();
        CompletableFuture.supplyAsync(() -> askSafely(conversationId, question))
                .thenAccept(answer -> split(answer)
                        .forEach(part -> event.getMessage().reply(part).queue()));
    }

    private String askSafely(String conversationId, String question) {
        try {
            return agent.ask(conversationId, question);
        } catch (Exception e) {
            log.error("Erreur Discord", e);
            return "Desole, une erreur est survenue : " + e.getMessage();
        }
    }

    private static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < text.length(); i += MAX_LENGTH) {
            parts.add(text.substring(i, Math.min(text.length(), i + MAX_LENGTH)));
        }
        return parts;
    }
}
