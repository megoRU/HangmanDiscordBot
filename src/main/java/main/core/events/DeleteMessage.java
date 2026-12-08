package main.core.events;

import lombok.AllArgsConstructor;
import main.config.BotStartConfig;
import main.game.core.HangmanRegistry;
import main.jsonparser.JSONParsers;
import main.service.UserDataDeletionService;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@AllArgsConstructor
public class DeleteMessage {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeleteMessage.class);
    private final JSONParsers jsonParsers = new JSONParsers(JSONParsers.Locale.BOT);

    private final UserDataDeletionService userDataDeletionService;
    private static final HangmanRegistry registry = HangmanRegistry.getInstance();

    public void delete(@NotNull MessageReceivedEvent event) {
        long userId = event.getAuthor().getIdLong();
        String confirmation = event.getMessage().getContentRaw().split("\\s", 2)[1];
        String response = jsonParsers.getLocale("errors_title", userId);
        Map<Long, String> codes = BotStartConfig.getSecretCode();

        synchronized (registry) {
            if (confirmation.equals(codes.get(userId))) {
                String success = jsonParsers.getLocale("restore_Data_Success", userId);
                try {
                    userDataDeletionService.delete(userId);
                    registry.removeGamesInvolvingUser(userId);
                    registry.removeFromCompetitiveQueue(userId);
                    BotStartConfig.userSettingsMap.remove(userId);
                    codes.remove(userId, confirmation);
                    response = success;
                } catch (RuntimeException error) {
                    LOGGER.error("User data deletion failed for {}", userId, error);
                }
            }
        }

        event.getChannel().sendMessage(response).queue();
    }
}
