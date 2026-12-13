/** 08-12-2026: Console entry point and navigation menu for ChronoQuest. */
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        PlayerRepository repo = new PlayerRepository(new Database());
        SessionManager session = new SessionManager();
        try {
            System.out.println("==========================================================");
            System.out.println("       CHRONOQUEST – The Mystery of the Lost Timeline");
            System.out.println("==========================================================");
            System.out.print("Enter detective/player name: ");
            String name = sc.nextLine().trim();
            if (name.isEmpty()) name = "Player";
            Player player = new Player(name);
            session.startSession(name);
            repo.loadBestScore(player);
            LevelProgress progress = new LevelProgress();
            boolean exit = false;
            while (!exit) {
                int unlocked = progress.getUnlockedLevel(name);
                System.out.println("\n============== MAIN MENU ==============");
                System.out.println("Detective: " + name + " | Highest unlocked story level: " + unlocked);
                System.out.println("1. Start / Replay Unlocked Story Level");
                System.out.println("2. Continue Saved Game");
                System.out.println("3. Leaderboard (Top 10)");
                System.out.println("4. Player Profile");
                System.out.println("5. Current Session Details");
                System.out.println("6. View Full Database Records");
                System.out.println("7. View Story Level Progress");
                System.out.println("8. Exit Game");
                System.out.println("9. Performance Report + Export CSV");
                System.out.println("10. Java Concepts Demonstration");
                System.out.println("11. Concurrency Demonstration");
                System.out.println("12. Player Profile CRUD (Create/Read/Update/Delete)");
                System.out.print("Choose option: ");
                String choice = sc.nextLine().trim();
                switch (choice) {
                    case "1":
                        repo.deleteSavedGame(player.getName());
                        player.reset();
                        session.incrementGamesStarted();
                        session.set("lastAction", "Started/replayed story level " + unlocked);
                        new Game(sc, player, repo).start();
                        break;
                    case "2": {
                        Game game = new Game(sc, player, repo);
                        if (repo.loadGame(player, game)) {
                            session.incrementGamesStarted();
                            session.set("lastAction", "Loaded saved story progress");
                            game.start();
                        }
                        break;
                    }
                    case "3": session.set("lastAction", "Viewed leaderboard"); repo.leaderboard(); break;
                    case "4": session.set("lastAction", "Viewed player profile"); repo.showPlayerProfile(player.getName()); break;
                    case "5": session.showSession(); break;
                    case "6": session.set("lastAction", "Viewed database records"); repo.showAllDatabaseRecords(); break;
                    case "7":
                        session.set("lastAction", "Viewed story progression");
                        System.out.println("\n========== STORY PROGRESS ==========");
                        for (int i = 1; i <= 3; i++) System.out.println("Level " + i + ": " + (i <= unlocked ? "UNLOCKED" : "LOCKED"));
                        System.out.println("Each level contains four rooms with mixed puzzles/mini-challenges, followed by a final mystery chamber.");
                        break;
                    case "8": exit = true; System.out.println("Thanks for playing ChronoQuest!"); break;
                    case "9":
                        session.set("lastAction", "Generated performance report and exported CSV");
                        System.out.println(GameAnalytics.buildReport(player));
                        try {
                            java.nio.file.Path export = FileArchive.exportPlayer(player);
                            System.out.println("CSV exported to: " + export.toAbsolutePath());
                            System.out.println("Byte-stream backup created beside the CSV file.");
                            System.out.println("CSV rows imported into a collection for validation: " + FileArchive.importCsvRows(export).size());
                            Player importedPlayer = FileArchive.importPlayer(export);
                            System.out.println("Imported player object: " + importedPlayer.getName()
                                    + " | score " + importedPlayer.getPoints());
                        } catch (java.io.IOException | SecurityException e) {
                            System.out.println("Export failed: " + e.getMessage());
                        }
                        break;
                    case "10": session.set("lastAction", "Viewed Java concepts demonstration"); SyllabusConcepts.show(); break;
                    case "11": session.set("lastAction", "Ran concurrency demonstration"); ConcurrencyWorkshop.runDemo(); break;
                    case "12": session.set("lastAction", "Managed player profile records"); managePlayerProfile(sc, repo, player.getName()); break;
                    default: System.out.println("Invalid option. Enter a number from 1 to 12.");
                }
            }
        } finally {
            repo.close();
            session.endSession();
            sc.close();
        }
    }

    /** Small menu to demonstrate JDBC Create, Read, Update and Delete operations. */
    private static void managePlayerProfile(Scanner sc, PlayerRepository repo, String activeName) {
        boolean back = false;
        while (!back) {
            System.out.println("\n========== PLAYER PROFILE DATABASE CRUD ==========");
            System.out.println("1. Create profile for current detective");
            System.out.println("2. Read current detective profile");
            System.out.println("3. Update current detective best score");
            System.out.println("4. Delete current detective profile and saved game");
            System.out.println("5. Back to main menu");
            System.out.print("Choose: ");
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1":
                    repo.createPlayerProfile(activeName);
                    break;
                case "2":
                    repo.showPlayerProfile(activeName);
                    break;
                case "3":
                    System.out.print("Enter the new best score value: ");
                    try {
                        int score = Integer.parseInt(sc.nextLine().trim());
                        if (score < 0) {
                            System.out.println("Score cannot be negative.");
                        } else {
                            repo.updatePlayerBestScore(activeName, score);
                        }
                    } catch (NumberFormatException ex) {
                        System.out.println("Invalid score. Enter a whole number.");
                    }
                    break;
                case "4":
                    System.out.print("Type DELETE to confirm profile deletion: ");
                    if (sc.nextLine().trim().equals("DELETE")) {
                        repo.deletePlayerProfile(activeName);
                    } else {
                        System.out.println("Deletion cancelled.");
                    }
                    break;
                case "5":
                    back = true;
                    break;
                default:
                    System.out.println("Invalid option. Enter 1 to 5.");
            }
        }
    }

}
