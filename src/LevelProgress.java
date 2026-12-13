/** 08-12-2026: Local CSV persistence for highest unlocked story level. */
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Local fallback progression record: remembers the highest unlocked story level per player. */
public class LevelProgress {
    private static final Path FILE = Paths.get("data", "level_progress.csv");
    public int getUnlockedLevel(String player) {
        try {
            if (!Files.exists(FILE)) return 1;
            for (String line : Files.readAllLines(FILE)) {
                String[] p = line.split(",", -1);
                if (p.length == 2 && p[0].equalsIgnoreCase(clean(player))) return Math.max(1, Integer.parseInt(p[1]));
            }
        } catch (Exception e) { System.out.println("Progress file could not be read; starting at Level 1."); }
        return 1;
    }
    public void unlockNext(String player, int completedLevel) {
        int next = Math.min(3, completedLevel + 1);
        Map<String,Integer> all = new LinkedHashMap<>();
        try {
            if (Files.exists(FILE)) for (String line : Files.readAllLines(FILE)) {
                String[] p = line.split(",", -1);
                if (p.length == 2) all.put(p[0], Integer.parseInt(p[1]));
            }
        } catch (Exception ignored) { }
        String key = clean(player);
        all.put(key, Math.max(all.getOrDefault(key, 1), next));
        try {
            Files.createDirectories(FILE.getParent());
            List<String> lines = new ArrayList<>();
            for (Map.Entry<String,Integer> e : all.entrySet()) lines.add(e.getKey()+","+e.getValue());
            Files.write(FILE, lines);
            System.out.println("[PROGRESS] Level progression saved locally.");
        } catch (IOException e) { System.out.println("Could not save level progression: " + e.getMessage()); }
    }
    private String clean(String s) { return s.replace(",", "_").trim(); }
}
