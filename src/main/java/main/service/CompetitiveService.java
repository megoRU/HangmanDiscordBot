package main.service;

import lombok.AllArgsConstructor;
import main.config.BotStartConfig;
import main.game.Hangman;
import main.game.HangmanBuilder;
import main.game.HangmanDataSaving;
import main.game.HangmanPlayer;
import main.game.api.HangmanAPI;
import main.game.core.HangmanRegistry;
import main.game.utils.HangmanUtils;
import main.model.repository.CompetitiveQueueRepository;
import net.dv8tion.jda.api.JDA;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class CompetitiveService {

    private final CompetitiveQueueRepository competitiveQueueRepository;
    private final HangmanDataSaving hangmanDataSaving;
    private final HangmanAPI hangmanAPI;
    private final static HangmanRegistry instance = HangmanRegistry.getInstance();

    private final static Logger LOGGER = LoggerFactory.getLogger(CompetitiveService.class.getName());

    public void startGame(JDA jda) {
        int competitiveQueueSize = instance.getCompetitiveQueueSize();
        if (competitiveQueueSize > 1) {
            HangmanPlayer[] competitivePlayers = instance.getCompetitivePlayers();
            if (competitivePlayers.length > 1) {
                long userId = competitivePlayers[0].getUserId();

                try {
                    String word = hangmanAPI.getWord(userId);
                    startMatch(jda, competitivePlayers, word);
                } catch (Exception e) {
                    jda.retrieveUserById(userId)
                            .queue(user -> user.openPrivateChannel()
                                            .queue(channel -> HangmanUtils.handleAPIException(userId, channel),
                                                    throwable -> LOGGER.error(throwable.getMessage(), throwable)),
                                    throwable -> LOGGER.error(throwable.getMessage(), throwable));
                    LOGGER.error(e.getMessage(), e);
                }
            }
        }
    }

    private void startMatch(JDA jda, HangmanPlayer[] players, String word) {
        synchronized (instance) {
            if (!instance.isQueued(players[0]) || !instance.isQueued(players[1])) return;

            for (HangmanPlayer player : players) {
                long userId = player.getUserId();
                if (!BotStartConfig.userSettingsMap.containsKey(userId)) {
                    competitiveQueueRepository.deleteById(userId);
                    instance.removeFromCompetitiveQueue(userId);
                    return;
                }
            }

            for (HangmanPlayer player : players) {
                long userId = player.getUserId();
                Hangman hangman = new HangmanBuilder.Builder()
                        .addHangmanPlayer(player)
                        .setCompetitive(true)
                        .setAgainstPlayerId(getAnotherUserId(userId, players))
                        .build();
                competitiveQueueRepository.deleteById(userId);
                instance.removeFromCompetitiveQueue(userId);
                instance.setHangman(userId, hangman);

                jda.retrieveUserById(userId)
                        .queue(user -> user.openPrivateChannel()
                                        .queue(channel -> hangman.startGame(channel, word, hangmanDataSaving),
                                                throwable -> LOGGER.error(throwable.getMessage(), throwable)),
                                throwable -> LOGGER.error(throwable.getMessage(), throwable));
            }
        }
    }

    private long getAnotherUserId(long currentUserId, HangmanPlayer[] competitivePlayers) {
        for (HangmanPlayer competitivePlayer : competitivePlayers) {
            long localUserId = competitivePlayer.getUserId();
            if (localUserId != currentUserId) return localUserId;
        }
        throw new IllegalArgumentException();
    }
}
