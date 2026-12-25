package net.sdia.app.ebankbot.discord;

import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.sdia.app.ebankbot.agents.EbankAIAgent;
import org.springframework.stereotype.Component;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;

@org.springframework.context.annotation.Profile("discord")
@Component
@DiscordController
public class DiscordBot {
    @org.springframework.beans.factory.annotation.Value("${discord.allowed-user-id:0}")
    private String allowedUserId;

    private final EbankAIAgent ebankAIAgent;

    public DiscordBot(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @DiscordMapping
    private void perform(MessageReceivedEvent event) {
        if (event.getAuthor().isBot() || event.isFromGuild() || !event.getAuthor().getId().equals(allowedUserId)) {
            return;
        }

        String query = event.getMessage().getContentRaw();
        String response = ebankAIAgent.chat(query, "discord:" + event.getAuthor().getId());
        event.getChannel().sendMessage(response).queue();
    }
}
