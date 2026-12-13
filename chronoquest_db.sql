CREATE DATABASE IF NOT EXISTS chronoquest_db;
USE chronoquest_db;

CREATE TABLE IF NOT EXISTS players (
    player_name VARCHAR(100) PRIMARY KEY,
    best_score INT DEFAULT 0,
    games_played INT DEFAULT 0,
    last_played TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_saves (
    player_name VARCHAR(100) PRIMARY KEY,
    current_level INT DEFAULT 1,
    current_room INT DEFAULT 1,
    points INT DEFAULT 0,
    clues TEXT,
    saved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (player_name) REFERENCES players(player_name) ON DELETE CASCADE
);
