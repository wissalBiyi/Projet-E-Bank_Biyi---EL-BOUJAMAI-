package net.biyi.ebankbot.telegram; // Remplacez par stage.ifm.ebankbot.telegram si nécessaire

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import jakarta.annotation.PostConstruct;
import net.biyi.ebankbot.agents.EbankAIAgent; // Adaptez selon votre structure

@Component
public class TelegramBot extends TelegramLongPollingBot {

    private final String telegramBotToken;
    private final EbankAIAgent aiAgent;
    private final CreditConversation credit;

    public TelegramBot(@Value("${telegram.token}") String telegramBotToken, EbankAIAgent aiAgent,
                       CreditConversation credit) {
        this.credit = credit;
        super(telegramBotToken);
        this.telegramBotToken = telegramBotToken;
        this.aiAgent = aiAgent;
    }

    @Override
    public String getBotUsername() {
        return "ebank_wissal_bot"; // Remplacez par le nom exact de votre bot créé sur Telegram
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        try {
            if (!update.hasMessage() || !update.getMessage().hasText()) return;

            String messageText = update.getMessage().getText();
            Long chatId = update.getMessage().getChatId();

            sendTyping(chatId);

<<<<<<< HEAD
            String answer = aiAgent.chatGroq(messageText);
=======
            // Le parcours crédit est déterministe : le LLM ne peut rien déposer
            String answer = update.getMessage().getChat().isUserChat()
                    ? credit.handle(chatId, messageText.trim()) : null;
            if (answer == null) answer = aiAgent.chat(messageText, "telegram-" + chatId);
>>>>>>> f4882e321abec7c17b8a171444ddeeeadb5cf15a

            sendText(chatId, answer);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendTyping(Long chatId) {
        SendChatAction action = new SendChatAction();
        action.setChatId(chatId.toString());
        action.setAction(ActionType.TYPING);
        try {
            execute(action);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void sendText(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}