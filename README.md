# ChronoQuest – The Mystery of the Lost Timeline

A console-based mystery adventure game developed in Core Java with MySQL database persistence (JDBC), multithreading, file archiving, and analytics.

## Team Members
- **Harnoor Dhunna** (`harnoordhunna2007`) – Core Game Engine, Story Progression, Session & Menu Integration
- **Taniya** (`taniyatechdev`) – Concurrency, Generics, File I/O Archiving & Game Analytics
- **Nishtha** (`n8392897-code`) – MySQL JDBC Persistence, Player Management & Syllabus Concepts

## Project Structure (`src/`)
- **Game Engine:** `Main.java`, `Game.java`, `Room.java`, `Puzzle.java`, `GameChallenge.java`, `Hintable.java`, `GameTimer.java`, `InvalidGameInputException.java`, `LevelProgress.java`, `SessionManager.java`
- **Database & Persistence:** `Database.java`, `Player.java`, `PlayerRepository.java`, `SyllabusConcepts.java`
- **Advanced Java & Analytics:** `ConcurrencyWorkshop.java`, `FileArchive.java`, `GameAnalytics.java`, `GenericBox.java`

## Prerequisites
- Java JDK 17 or higher
- MySQL Server 8.0+
- MySQL Connector/J (`mysql-connector-j-8.3.0.jar` or compatible)

## Database Setup
1. Open MySQL Workbench or MySQL CLI.
2. Run the `chronoquest_db.sql` script to create the `chronoquest_db` database and required tables (`players`, `game_saves`).
3. Configure database credentials via environment variables (optional; defaults to `localhost:3306/chronoquest_db`):
   - `CHRONOQUEST_DB_URL`
   - `CHRONOQUEST_DB_USER`
   - `CHRONOQUEST_DB_PASSWORD`

## Compile & Run (Windows PowerShell)
```powershell
javac -cp ".;path\to\mysql-connector-j-8.3.0.jar" src\*.java
java -cp "src;path\to\mysql-connector-j-8.3.0.jar" Main
