package main.game;

import main.config.BotStartConfig;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

@Service
public class MessageDeleting extends TimerTask {

    private static final Logger LOGGER = LoggerFactory.getLogger(MessageDeleting.class);
    private static final Duration MAX_QUEUE_AGE = Duration.ofSeconds(30);
    private static final int MAX_PENDING = 1000;
    private static final int MAX_BATCH_SIZE = 100;
    private static final BlockingQueue<PendingDeletion> pending = new ArrayBlockingQueue<>(MAX_PENDING);

    private record PendingDeletion(long channelId, String messageId, Instant queuedAt) {
    }

    static {
        Timer timer = new Timer("hangman-message-deletion", true);
        timer.schedule(new MessageDeleting(), 0, 5000);
    }

    @Override
    public void run() {
        List<PendingDeletion> snapshot = new ArrayList<>();
        pending.drainTo(snapshot);
        JDA jda = BotStartConfig.jda;
        if (jda == null) return;

        Instant cutoff = Instant.now().minus(MAX_QUEUE_AGE);
        Map<Long, List<String>> byChannel = new HashMap<>();
        for (PendingDeletion deletion : snapshot) {
            if (!deletion.queuedAt().isBefore(cutoff)) {
                byChannel.computeIfAbsent(deletion.channelId(), id -> new ArrayList<>()).add(deletion.messageId());
            }
        }

        byChannel.forEach((channelId, messages) -> {
            try {
                if (!(jda.getGuildChannelById(channelId) instanceof GuildMessageChannel channel)
                        || !canDelete(channel)) return;

                for (int start = 0; start < messages.size(); start += MAX_BATCH_SIZE) {
                    List<String> batch = messages.subList(start, Math.min(start + MAX_BATCH_SIZE, messages.size()));
                    var action = batch.size() == 1
                            ? channel.deleteMessageById(batch.getFirst())
                            : channel.deleteMessagesByIds(batch);
                    action.queue(null, error -> LOGGER.debug("Could not delete game messages in channel {}", channelId, error));
                }
            } catch (RuntimeException error) {
                LOGGER.debug("Could not queue deletion of game messages in channel {}", channelId, error);
            }
        });
    }

    public static void addMessageToDelete(Message message) {
        if (message.isFromGuild() && canDelete(message.getGuildChannel())) {
            pending.offer(new PendingDeletion(message.getChannel().getIdLong(), message.getId(), Instant.now()));
        }
    }

    private static boolean canDelete(GuildMessageChannel channel) {
        return channel.getGuild().getSelfMember().hasPermission(channel, Permission.MESSAGE_MANAGE);
    }
}
