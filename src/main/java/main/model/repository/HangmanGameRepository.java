package main.model.repository;

import main.model.entity.ActiveHangman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface HangmanGameRepository extends JpaRepository<ActiveHangman, Long> {

    @Modifying
    @Transactional
    @Query(value = "UPDATE ActiveHangman ah SET " +
            "ah.currentHiddenWord = :currentHiddenWord, " +
            "ah.guesses = :guesses, " +
            "ah.hangmanErrors = :hangmanErrors " +
            "WHERE ah.userIdLong = :userId")
    void updateGame(@Param("userId") Long userId,
                    @Param("currentHiddenWord") String currentHiddenWord,
                    @Param("guesses") String guesses,
                    @Param("hangmanErrors") Integer hangmanErrors);

    @Modifying
    @Transactional
    @Query(value = "UPDATE ActiveHangman ah SET " +
            "ah.isOpponentLose = true " +
            "WHERE ah.userIdLong = :userId")
    void updateGameOpponent(@Param("userId") Long userId);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM ActiveHangman ah WHERE ah.userIdLong = :userIdLong")
    void deleteActiveGame(@Param("userIdLong") Long userIdLong);

    @Modifying
    @Query(value = """
            DELETE FROM active_hangman
            WHERE user_id_long = :userId OR user_id_long = (0 - :userId)
               OR against_player_id = :userId
               OR FIND_IN_SET(CAST(:userId AS CHAR), REPLACE(TRIM(players_list), ' ', ',')) > 0
            """, nativeQuery = true)
    void deleteGamesInvolvingUser(@Param("userId") long userId);

    @Query(value = "SELECT ah FROM ActiveHangman ah")
    List<ActiveHangman> getAllActiveGames();

}
