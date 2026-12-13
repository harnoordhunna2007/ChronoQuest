/** 08-12-2026: CSV import/export, character streams, byte-stream backup and tokenizer validation. */
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Player record export/import using exception-safe text and byte streams. */
public class FileArchive {
    private static final Path DIR = Paths.get("data", "exports");
    private static final String HEADER = "player,score,solved,attempts,rooms_cleared,accuracy_percent";

    public static Path exportPlayer(Player player) throws IOException {
        Files.createDirectories(DIR);
        Path csv = DIR.resolve("player_" + safe(player.getName()) + ".csv");
        String row = csv(player.getName()) + "," + player.getPoints() + "," + player.getSolved() + ","
                + player.getAttempts() + "," + player.getRoomsCleared() + ","
                + (player.getAttempts() == 0 ? 0.0 : player.getSolved() * 100.0 / player.getAttempts());

        // Character output with buffering; try-with-resources closes the writer safely.
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(csv.toFile()))) {
            writer.write(HEADER);
            writer.newLine();
            writer.write(row);
            writer.newLine();
        }

        // Validate that the exported file can be read and has the expected structure.
        List<String[]> importedRows = importCsvRows(csv);
        if (importedRows.size() != 2 || importedRows.get(0).length != 6 || importedRows.get(1).length != 6) {
            throw new IOException("CSV validation failed: expected one header and one six-column player row.");
        }
        try {
            Integer.parseInt(importedRows.get(1)[1]);
            Integer.parseInt(importedRows.get(1)[2]);
            Integer.parseInt(importedRows.get(1)[3]);
            Integer.parseInt(importedRows.get(1)[4]);
            Double.parseDouble(importedRows.get(1)[5]);
        } catch (NumberFormatException ex) {
            throw new IOException("CSV contains an invalid numeric player field.", ex);
        }

        // StreamTokenizer scans the exported text; numeric fields are parsed as numbers.
        try (FileReader reader = new FileReader(csv.toFile())) {
            StreamTokenizer tokenizer = new StreamTokenizer(reader);
            tokenizer.parseNumbers();
            while (tokenizer.nextToken() != StreamTokenizer.TT_EOF) {
                // Token scan validates that the text stream can be consumed.
            }
        }

        // Byte-stream backup of the validated CSV file.
        Path backup = DIR.resolve("player_" + safe(player.getName()) + ".csv.bak");
        try (FileInputStream input = new FileInputStream(csv.toFile());
             FileOutputStream output = new FileOutputStream(backup.toFile())) {
            byte[] buffer = new byte[1024];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        }
        return csv;
    }

    public static List<String[]> importCsvRows(Path file) throws IOException {
        if (!Files.exists(file) || !Files.isRegularFile(file)) {
            throw new FileNotFoundException("CSV file does not exist: " + file);
        }
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file.toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) rows.add(parseCsvLine(line));
        }
        if (rows.isEmpty() || !String.join(",", rows.get(0)).equals(HEADER)) {
            throw new IOException("Invalid ChronoQuest CSV header.");
        }
        return rows;
    }

    /** Imports a validated CSV row into a strongly typed Player object. */
    public static Player importPlayer(Path file) throws IOException {
        List<String[]> rows = importCsvRows(file);
        if (rows.size() < 2 || rows.get(1).length != 6) {
            throw new IOException("CSV does not contain a complete player record.");
        }
        String[] row = rows.get(1);
        try {
            Player player = new Player(row[0]);
            player.restore(Integer.parseInt(row[1]), Integer.parseInt(row[2]),
                    Integer.parseInt(row[3]), Integer.parseInt(row[4]));
            return player;
        } catch (NumberFormatException ex) {
            throw new IOException("CSV player record contains invalid numeric values.", ex);
        }
    }

    public static String readExport(Path file) throws IOException {
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file.toFile()))) {
            String line;
            while ((line = reader.readLine()) != null) text.append(line).append(System.lineSeparator());
        }
        return text.toString();
    }

    private static String csv(String value) {
        String safeValue = value == null ? "" : value;
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }

    /** Small CSV parser that supports quoted values and escaped double quotes. */
    private static String[] parseCsvLine(String line) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(ch);
            }
        }
        if (quoted) throw new IOException("CSV contains an unterminated quoted field.");
        fields.add(field.toString());
        return fields.toArray(new String[0]);
    }

    private static String safe(String name) {
        return name.replaceAll("[^A-Za-z0-9_-]", "_");
    }
}