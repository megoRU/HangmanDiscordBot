package main.service;

import lombok.AllArgsConstructor;
import main.model.repository.CompetitiveQueueRepository;
import main.model.repository.GamesRepository;
import main.model.repository.HangmanGameRepository;
import main.model.repository.UserSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class UserDataDeletionService {

    private final GamesRepository gamesRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final HangmanGameRepository hangmanGameRepository;
    private final CompetitiveQueueRepository competitiveQueueRepository;

    @Transactional
    public void delete(long userId) {
        hangmanGameRepository.deleteGamesInvolvingUser(userId);
        competitiveQueueRepository.deleteById(userId);
        gamesRepository.deleteGameByUserIdLong(userId);
        gamesRepository.deleteGameByUserIdLong(-userId); // ChatGPT player for this user
        userSettingsRepository.deleteByUserIdLong(userId);
    }
}
