/** 08-12-2026: DAO-style JDBC repository for profiles, leaderboard and saved games. */
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

/** JDBC repository. Writes are queued on one background database thread. */
public class PlayerRepository implements AutoCloseable {
    private final Database db;
    private final ExecutorService databaseWriter = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ChronoQuest-DB-Writer");
        t.setDaemon(false);
        return t;
    });

    public PlayerRepository(Database db) { this.db = db; ensureSaveLevelColumn(); }

    /** Upgrade an older ChronoQuest database without deleting existing saves. */
    private void ensureSaveLevelColumn() {
        if (!db.isConfigured()) return;
        try (Connection c = db.connect(); Statement st = c.createStatement()) {
            try { st.executeUpdate("ALTER TABLE game_saves ADD COLUMN story_level INT NOT NULL DEFAULT 1"); }
            catch (SQLException alreadyExists) {
                if (!alreadyExists.getMessage().toLowerCase(Locale.ROOT).contains("duplicate column"))
                    System.out.println("[DB] Save schema check: " + alreadyExists.getMessage());
            }
        } catch (SQLException e) {
            System.out.println("[DB] Schema upgrade skipped while MySQL is offline: " + e.getMessage());
        }
    }

    public void loadBestScore(Player p) {
        flushPendingWrites();
        try (Connection c = db.connect();
             PreparedStatement s = c.prepareStatement("SELECT best_score FROM players WHERE player_name=?")) {
            s.setString(1, p.getName());
            try (ResultSet r = s.executeQuery()) {
                if (r.next()) System.out.println("Welcome back! Best score: " + r.getInt(1));
            }
        } catch (SQLException e) {
            System.out.println("[MySQL offline] Game can still run. Configure Connector/J and database credentials.");
        }
    }

    /** Snapshot values now, then save them on ChronoQuest-DB-Writer. */
    public void save(Player p) {
        final String name = p.getName();
        final int points = p.getPoints();
        final int solved = p.getSolved();
        final int attempts = p.getAttempts();
        submitWrite(() -> savePlayerNow(name, points, solved, attempts));
    }

    private void savePlayerNow(String name, int points, int solved, int attempts) {
        String q = "INSERT INTO players(player_name,best_score,total_solved,total_attempts) VALUES(?,?,?,?) " +
                "ON DUPLICATE KEY UPDATE best_score=GREATEST(best_score,VALUES(best_score))," +
                "total_solved=total_solved+VALUES(total_solved),total_attempts=total_attempts+VALUES(total_attempts)";
        try (Connection c = db.connect(); PreparedStatement s = c.prepareStatement(q)) {
            s.setString(1, name); s.setInt(2, points); s.setInt(3, solved); s.setInt(4, attempts);
            s.executeUpdate();
            System.out.println("[DB THREAD] Score saved to MySQL for " + name + ".");
        } catch (SQLException e) {
            System.out.println("[DB THREAD] MySQL score save unavailable: " + e.getMessage());
        }
    }

    public void leaderboard() {
        flushPendingWrites();
        String q = "SELECT player_name,best_score,total_solved,total_attempts FROM players";
        try (Connection c = db.connect();
             PreparedStatement statement = c.prepareStatement(q);
             ResultSet result = statement.executeQuery()) {
            List<Player> ranking = new ArrayList<>();
            while (result.next()) {
                Player record = new Player(result.getString("player_name"));
                record.restore(result.getInt("best_score"), result.getInt("total_solved"),
                        result.getInt("total_attempts"), 0);
                ranking.add(record); // ResultSet row mapped into a Java Player object.
            }
            Collections.sort(ranking); // Player Comparable: descending best score.
            ranking.sort(Comparator.comparingInt(Player::getPoints).reversed()
                    .thenComparing(Comparator.comparingInt(Player::getSolved).reversed()));
            System.out.println("\n========== CHRONOQUEST LEADERBOARD ==========");
            for (int i = 0; i < Math.min(10, ranking.size()); i++) {
                Player record = ranking.get(i);
                System.out.println((i + 1) + ". " + record.getName() + " | "
                        + record.getPoints() + " points | solved " + record.getSolved());
            }
            if (ranking.isEmpty()) System.out.println("No scores yet. Play a game to appear here!");
        } catch (SQLException e) {
            System.out.println("Leaderboard unavailable: " + e.getMessage() + ". Check MySQL connection and run the SQL setup.");
        }
    }


    /** Displays the persistent profile statistics for the active player. */
    public void showPlayerProfile(String playerName) {
        flushPendingWrites();
        String q = "SELECT player_name,best_score,total_solved,total_attempts FROM players WHERE player_name=?";
        try (Connection c = db.connect(); PreparedStatement s = c.prepareStatement(q)) {
            s.setString(1, playerName);
            try (ResultSet r = s.executeQuery()) {
                System.out.println("\n============== PLAYER PROFILE ==============");
                if (r.next()) {
                    int solved = r.getInt("total_solved");
                    int attempts = r.getInt("total_attempts");
                    double accuracy = attempts == 0 ? 0.0 : (solved * 100.0 / attempts);
                    System.out.println("Detective name : " + r.getString("player_name"));
                    System.out.println("Best score     : " + r.getInt("best_score"));
                    System.out.println("Puzzles solved : " + solved);
                    System.out.println("Total attempts : " + attempts);
                    System.out.printf("Accuracy       : %.2f%%%n", accuracy);
                } else {
                    System.out.println("No saved profile yet. Complete a game to create profile statistics.");
                }
            }
        } catch (SQLException e) {
            System.out.println("Persistent profile unavailable: " + e.getMessage());
            System.out.println("The current session profile is still available.");
        }
    }

    public void showAllDatabaseRecords() {
        flushPendingWrites();
        System.out.println("\n================ DATABASE: PLAYERS TABLE ================");
        String qPlayers = "SELECT player_id, player_name, best_score, total_solved, total_attempts FROM players ORDER BY player_id ASC";
        try (Connection c = db.connect();
             PreparedStatement s = c.prepareStatement(qPlayers);
             ResultSet r = s.executeQuery()) {
            boolean hasPlayers = false;
            while (r.next()) {
                hasPlayers = true;
                System.out.printf("ID: %d | Name: %s | Best Score: %d | Solved: %d | Attempts: %d%n",
                        r.getInt("player_id"), r.getString("player_name"),
                        r.getInt("best_score"), r.getInt("total_solved"), r.getInt("total_attempts"));
            }
            if (!hasPlayers) System.out.println("No records in 'players' table yet.");

            System.out.println("\n============== DATABASE: GAME_SAVES TABLE ==============");
            String qSaves = "SELECT player_name, story_level, room_index, clues, points, solved, attempts, rooms_cleared, remaining_seconds, saved_at FROM game_saves ORDER BY saved_at DESC";
            try (PreparedStatement s2 = c.prepareStatement(qSaves);
                 ResultSet r2 = s2.executeQuery()) {
                boolean hasSaves = false;
                while (r2.next()) {
                    hasSaves = true;
                    System.out.printf("Player: %s | Level: %d | Room: %d | Clues: [%s] | Points: %d | Solved: %d | Attempts: %d | Rooms Cleared: %d | Time Left: %ds | Saved At: %s%n",
                            r2.getString("player_name"), r2.getInt("story_level"), r2.getInt("room_index") + 1,
                            r2.getString("clues"), r2.getInt("points"),
                            r2.getInt("solved"), r2.getInt("attempts"),
                            r2.getInt("rooms_cleared"), r2.getInt("remaining_seconds"),
                            r2.getTimestamp("saved_at"));
                }
                if (!hasSaves) System.out.println("No active saved games in 'game_saves' table.");
            }
        } catch (SQLException e) {
            System.out.println("Could not fetch database records: " + e.getMessage());
        }
    }

    /** Save-game writes also run in the background. */
    public void saveGame(Player p, int storyLevel, int roomIndex, List<String> clues, int remainingSeconds) {
        final String name = p.getName();
        final int points = p.getPoints(), solved = p.getSolved(), attempts = p.getAttempts();
        final int roomsCleared = p.getRoomsCleared();
        final List<String> cluesSnapshot = new ArrayList<>(clues);
        submitWrite(() -> saveGameNow(name, storyLevel, roomIndex, cluesSnapshot, points, solved, attempts, roomsCleared, remainingSeconds));
    }

    private void saveGameNow(String name, int storyLevel, int roomIndex, List<String> clues, int points,
                             int solved, int attempts, int roomsCleared, int remainingSeconds) {
        String q = "INSERT INTO game_saves(player_name,story_level,room_index,clues,points,solved,attempts,rooms_cleared,remaining_seconds) VALUES(?,?,?,?,?,?,?,?,?) " +
                "ON DUPLICATE KEY UPDATE story_level=VALUES(story_level),room_index=VALUES(room_index),clues=VALUES(clues),points=VALUES(points)," +
                "solved=VALUES(solved),attempts=VALUES(attempts),rooms_cleared=VALUES(rooms_cleared)," +
                "remaining_seconds=VALUES(remaining_seconds),saved_at=CURRENT_TIMESTAMP";
        try (Connection c = db.connect()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement playerRow = c.prepareStatement(
                        "INSERT IGNORE INTO players(player_name,best_score,total_solved,total_attempts) VALUES(?,?,0,0)")) {
                    playerRow.setString(1, name); playerRow.setInt(2, points); playerRow.executeUpdate();
                }
                try (PreparedStatement s = c.prepareStatement(q)) {
                    s.setString(1, name); s.setInt(2, storyLevel); s.setInt(3, roomIndex); s.setString(4, String.join("~", clues));
                    s.setInt(5, points); s.setInt(6, solved); s.setInt(7, attempts);
                    s.setInt(8, roomsCleared); s.setInt(9, remainingSeconds); s.executeUpdate();
                }
                c.commit();
                System.out.println("[DB THREAD] Game progress saved successfully (transaction committed)!");
            } catch (SQLException e) {
                c.rollback();
                System.out.println("[DB THREAD] Save transaction rolled back: " + e.getMessage());
            } finally { c.setAutoCommit(true); }
        } catch (SQLException e) {
            System.out.println("[DB THREAD] Could not save game: " + e.getMessage());
        }
    }

    public void deleteSavedGame(String playerName) {
        flushPendingWrites();
        if (!db.isConfigured()) {
            System.out.println("[OFFLINE MODE] No MySQL credentials set; local gameplay will continue.");
            return;
        }
        try (Connection c = db.connect(); PreparedStatement s = c.prepareStatement("DELETE FROM game_saves WHERE player_name=?")) {
            s.setString(1, playerName);
            s.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Could not clear old save: " + e.getMessage());
        }
    }

    /** CREATE: add a profile row if it does not already exist. */
    public void createPlayerProfile(String playerName) {
        String q = "INSERT IGNORE INTO players(player_name,best_score,total_solved,total_attempts) VALUES(?,0,0,0)";
        executeProfileUpdate(q, playerName, null);
    }

    /** UPDATE: update the stored best score for an existing profile. */
    public void updatePlayerBestScore(String playerName, int bestScore) {
        String q = "UPDATE players SET best_score=? WHERE player_name=?";
        executeProfileUpdate(q, playerName, bestScore);
    }

    /** DELETE: deleting a player cascades to that player's saved game via the schema foreign key. */
    public void deletePlayerProfile(String playerName) {
        String q = "DELETE FROM players WHERE player_name=?";
        executeProfileUpdate(q, playerName, null);
    }

    private void executeProfileUpdate(String sql, String playerName, Integer score) {
        flushPendingWrites();
        try (Connection c = db.connect(); PreparedStatement statement = c.prepareStatement(sql)) {
            if (score == null) statement.setString(1, playerName);
            else {
                statement.setInt(1, score);
                statement.setString(2, playerName);
            }
            int changed = statement.executeUpdate();
            System.out.println("Database rows affected: " + changed);
        } catch (SQLException e) {
            System.out.println("Profile CRUD operation failed: " + e.getMessage());
        }
    }

    public boolean loadGame(Player p, Game game) {
        flushPendingWrites();
        String q = "SELECT story_level,room_index,clues,points,solved,attempts,rooms_cleared,remaining_seconds FROM game_saves WHERE player_name=?";
        try (Connection c = db.connect(); PreparedStatement s = c.prepareStatement(q)) {
            s.setString(1, p.getName());
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) { System.out.println("No saved game found for this player."); return false; }
                String clueText = r.getString("clues");
                List<String> clues = new ArrayList<>();
                if (clueText != null && !clueText.isEmpty()) clues.addAll(Arrays.asList(clueText.split("~", -1)));
                p.restore(r.getInt("points"), r.getInt("solved"), r.getInt("attempts"), r.getInt("rooms_cleared"));
                game.restore(r.getInt("story_level"), r.getInt("room_index"), clues, r.getInt("remaining_seconds"));
                System.out.println("Saved game loaded! Continuing from your last saved room.");
                return true;
            }
        } catch (SQLException e) {
            System.out.println("Could not load game: " + e.getMessage());
            return false;
        }
    }

    private void submitWrite(Runnable task) {
        try {
            databaseWriter.submit(task);
            System.out.println("[MAIN THREAD] Database operation queued in background.");
        } catch (RejectedExecutionException e) {
            System.out.println("Database writer is already closed; operation was not queued.");
        }
    }

    /** Wait before a dependent read or application shutdown so queued writes are not lost. */
    public void flushPendingWrites() {
        try {
            databaseWriter.submit(() -> { }).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | RejectedExecutionException e) {
            // A previous write reports its own SQL error; continue safely.
        }
    }

    @Override
    public void close() {
        databaseWriter.shutdown();
        try {
            if (!databaseWriter.awaitTermination(10, TimeUnit.SECONDS)) databaseWriter.shutdownNow();
        } catch (InterruptedException e) {
            databaseWriter.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}