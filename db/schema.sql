-- Football Club Management System (scouting)
-- Fresh setup: drops and recreates the database. Run seed.sql afterwards.

DROP DATABASE IF EXISTS football_db;
CREATE DATABASE football_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
USE football_db;

-- A club a player can currently belong to.
CREATE TABLE club (
  club_id  INT          NOT NULL AUTO_INCREMENT,
  name     VARCHAR(100) NOT NULL,
  country  VARCHAR(50)  NOT NULL,
  PRIMARY KEY (club_id),
  CONSTRAINT uq_club_name UNIQUE (name)
);

-- A player being tracked. club_id is NULL for free agents.
-- first_name is NULL for players known by a single name (e.g. 'Pedri').
-- nationality is a 3-letter country code (e.g. 'ESP'), as in the source data.
CREATE TABLE player (
  player_id    INT         NOT NULL AUTO_INCREMENT,
  first_name   VARCHAR(50) NULL,
  last_name    VARCHAR(50) NOT NULL,
  birth_year   SMALLINT    NOT NULL,
  position     VARCHAR(3)  NOT NULL,
  nationality  CHAR(3)     NOT NULL,
  club_id      INT         NULL,
  PRIMARY KEY (player_id),
  CONSTRAINT chk_player_position CHECK (position IN ('GK', 'DEF', 'MID', 'FWD')),
  CONSTRAINT chk_player_birth_year CHECK (birth_year BETWEEN 1950 AND 2015),
  CONSTRAINT fk_player_club FOREIGN KEY (club_id)
    REFERENCES club (club_id)
    ON DELETE SET NULL
);

-- A player's statistics for one season. Kept apart from player because these values
-- depend on the player AND the season, not on the player alone.
-- clean_sheets only applies to goalkeepers (NULL for outfield players).
CREATE TABLE player_season_stats (
  player_id        INT      NOT NULL,
  season           CHAR(9)  NOT NULL,
  matches_played   SMALLINT NOT NULL DEFAULT 0,
  starts           SMALLINT NOT NULL DEFAULT 0,
  minutes          SMALLINT NOT NULL DEFAULT 0,
  goals            SMALLINT NOT NULL DEFAULT 0,
  assists          SMALLINT NOT NULL DEFAULT 0,
  shots_on_target  SMALLINT NOT NULL DEFAULT 0,
  tackles_won      SMALLINT NOT NULL DEFAULT 0,
  interceptions    SMALLINT NOT NULL DEFAULT 0,
  yellow_cards     SMALLINT NOT NULL DEFAULT 0,
  red_cards        SMALLINT NOT NULL DEFAULT 0,
  clean_sheets     SMALLINT NULL,
  PRIMARY KEY (player_id, season),
  CONSTRAINT chk_stats_season_format CHECK (season REGEXP '^[0-9]{4}-[0-9]{4}$'),
  CONSTRAINT chk_stats_non_negative CHECK (
    matches_played >= 0 AND starts >= 0 AND minutes >= 0 AND goals >= 0 AND assists >= 0
    AND shots_on_target >= 0 AND tackles_won >= 0 AND interceptions >= 0
    AND yellow_cards >= 0 AND red_cards >= 0 AND (clean_sheets IS NULL OR clean_sheets >= 0)),
  CONSTRAINT chk_stats_starts CHECK (starts <= matches_played),
  CONSTRAINT fk_stats_player FOREIGN KEY (player_id)
    REFERENCES player (player_id)
    ON DELETE CASCADE
);

-- An employee who watches players and writes reports.
CREATE TABLE scout (
  scout_id      INT          NOT NULL AUTO_INCREMENT,
  first_name    VARCHAR(50)  NOT NULL,
  last_name     VARCHAR(50)  NOT NULL,
  email         VARCHAR(255) NOT NULL,
  phone_number  VARCHAR(15)  NULL,
  hire_date     DATE         NOT NULL,
  PRIMARY KEY (scout_id),
  CONSTRAINT uq_scout_email UNIQUE (email),
  CONSTRAINT uq_scout_phone UNIQUE (phone_number),
  CONSTRAINT chk_scout_email CHECK (email LIKE '%_@_%._%')
);

-- One scout's evaluation of one player at one match.
CREATE TABLE scouting_report (
  report_id       INT         NOT NULL AUTO_INCREMENT,
  player_id       INT         NOT NULL,
  scout_id        INT         NOT NULL,
  match_date      DATE        NOT NULL,
  rating          TINYINT     NOT NULL,
  status          VARCHAR(10) NOT NULL DEFAULT 'Draft',
  positive_notes  TEXT        NULL,
  negative_notes  TEXT        NULL,
  PRIMARY KEY (report_id),
  CONSTRAINT uq_report_per_match UNIQUE (player_id, scout_id, match_date),
  CONSTRAINT chk_report_rating CHECK (rating BETWEEN 1 AND 10),
  CONSTRAINT chk_report_status CHECK (status IN ('Draft', 'Submitted', 'Reviewed')),
  CONSTRAINT fk_report_player FOREIGN KEY (player_id)
    REFERENCES player (player_id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_report_scout FOREIGN KEY (scout_id)
    REFERENCES scout (scout_id)
    ON DELETE RESTRICT
);

-- Players a scout is tracking (M:N between scout and player).
CREATE TABLE watchlist (
  scout_id    INT        NOT NULL,
  player_id   INT        NOT NULL,
  date_added  DATE       NOT NULL DEFAULT (CURRENT_DATE),
  priority    VARCHAR(6) NOT NULL DEFAULT 'Medium',
  PRIMARY KEY (scout_id, player_id),
  CONSTRAINT chk_watchlist_priority CHECK (priority IN ('Low', 'Medium', 'High')),
  CONSTRAINT fk_watchlist_scout FOREIGN KEY (scout_id)
    REFERENCES scout (scout_id)
    ON DELETE CASCADE,
  CONSTRAINT fk_watchlist_player FOREIGN KEY (player_id)
    REFERENCES player (player_id)
    ON DELETE CASCADE
);
