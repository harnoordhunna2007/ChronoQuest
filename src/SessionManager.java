/** 08-12-2026: In-memory session details and current-player activity tracking. */
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Session storage for the current application run.
 * Values stay in memory and disappear when ChronoQuest closes.
 */
public class SessionManager {
    private final Map<String, Object> session = new HashMap<>();
    public void startSession(String playerName) {
        session.clear();
        session.put("playerName", playerName);
        session.put("loginTime", LocalDateTime.now());
        session.put("gamesStarted", 0);
        session.put("lastAction", "Logged in");
    }
    public void set(String key, Object value) { session.put(key, value); }
    public Object get(String key) { return session.get(key); }
    public void incrementGamesStarted() {
        int count = (Integer) session.getOrDefault("gamesStarted", 0);
        session.put("gamesStarted", count + 1);
    }
    public void showSession() {
        System.out.println("\n========== CURRENT PLAYER SESSION ==========");
        System.out.println("Player: " + session.get("playerName"));
        System.out.println("Login time: " + session.get("loginTime"));
        System.out.println("Games started this session: " + session.get("gamesStarted"));
        System.out.println("Last action: " + session.get("lastAction"));
        System.out.println("Session storage is in memory and resets when the application closes.");
    }
    public void endSession() { session.clear(); }
}
