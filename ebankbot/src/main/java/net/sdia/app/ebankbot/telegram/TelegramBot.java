package net.sdia.app.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "telegram.enabled", havingValue = "true")
@Component
public class TelegramBot extends TelegramLongPollingBot {
    @Value("${telegram.api.key}")
    private String telegramBotToken;

    @Value("${telegram.bot.username:ebankbot}")
    private String telegramBotUsername;

    private final TelegramCreditFlow creditFlow;

    public TelegramBot(TelegramCreditFlow creditFlow) {
        this.creditFlow = creditFlow;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);
            telegramBotsApi.registerBot(this);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Could not register Telegram bot", e);
        }
    }

    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String query = update.getMessage().getText().trim();
            long userId = update.getMessage().getFrom().getId();
            String response;
            if (!update.getMessage().getChat().isUserChat()) {
                response = "Use the E-Bank bot in a private chat.";
            } else if (query.equalsIgnoreCase("/start") || query.equalsIgnoreCase("/help")) {
                response = TelegramCreditFlow.linkInstruction() + " After linking, send /credit to start.";
            } else if (query.toLowerCase().startsWith("/link ")) {
                response = creditFlow.link(userId, query.substring(6).trim());
            } else if (query.equalsIgnoreCase("/status")) {
                response = creditFlow.handle(userId, query);
            } else if (query.equalsIgnoreCase("/credit") || creditFlow.hasDraft(userId)) {
                response = creditFlow.handle(userId, query);
            } else if (!creditFlow.isLinked(userId)) {
                response = TelegramCreditFlow.linkInstruction();
            } else {
                response = "Send /credit to submit a request, /status to view yours, or /help for instructions.";
            }

            SendMessage sendMessage = new SendMessage();
            sendMessage.setChatId(update.getMessage().getChatId().toString());
            sendMessage.setText(response);

            try {
                execute(sendMessage);
            } catch (TelegramApiException e) {
                throw new IllegalStateException("Could not send Telegram response", e);
            }
        }
    }
}
