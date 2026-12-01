-- Demonstrated queries and data changes. Run after schema.sql and seed.sql.
USE football_db;

-- =====================================================================
-- Q1 (filter): Which forwards aged 22 or younger are we tracking?
-- =====================================================================
-- Age is derived (birth year only is stored), so it can be off by one before a birthday.
SELECT player_id, first_name, last_name, nationality,
       YEAR(CURDATE()) - birth_year AS age
FROM player
WHERE position = 'FWD'
  AND YEAR(CURDATE()) - birth_year <= 22
ORDER BY age;

-- =====================================================================
-- Q2 (JOIN, 4 tables): Show every finished report with the player,
-- the player's club and the scout who wrote it.
-- =====================================================================
SELECT r.report_id, r.match_date,
       CONCAT_WS(' ', p.first_name, p.last_name) AS player,
       COALESCE(c.name, 'Free agent')          AS club,
       CONCAT(s.first_name, ' ', s.last_name) AS scout,
       r.rating, r.status
FROM scouting_report r
JOIN player p     ON p.player_id = r.player_id
LEFT JOIN club c  ON c.club_id   = p.club_id
JOIN scout s      ON s.scout_id  = r.scout_id
WHERE r.status IN ('Submitted', 'Reviewed')
ORDER BY r.match_date DESC;

-- =====================================================================
-- Q3 (GROUP BY + HAVING): Which players have been seen by at least two
-- reports, and what is their average rating? (signing shortlist)
-- =====================================================================
SELECT p.player_id,
       CONCAT_WS(' ', p.first_name, p.last_name) AS player,
       p.position,
       COUNT(*)                AS reports,
       ROUND(AVG(r.rating), 2) AS avg_rating
FROM player p
JOIN scouting_report r ON r.player_id = p.player_id
GROUP BY p.player_id, p.first_name, p.last_name, p.position
HAVING COUNT(*) >= 2
ORDER BY avg_rating DESC;

-- =====================================================================
-- Q4 (GROUP BY + LEFT JOIN): How many reports has each scout written?
-- Scouts with no reports still appear with 0.
-- =====================================================================
SELECT s.scout_id,
       CONCAT(s.first_name, ' ', s.last_name) AS scout,
       COUNT(r.report_id) AS reports_written
FROM scout s
LEFT JOIN scouting_report r ON r.scout_id = s.scout_id
GROUP BY s.scout_id, s.first_name, s.last_name
ORDER BY reports_written DESC, scout;

-- =====================================================================
-- Q5 (nested, NOT EXISTS): Which watchlisted players has the scout
-- watching them not reported on yet? (scouting to-do list)
-- =====================================================================
SELECT CONCAT(s.first_name, ' ', s.last_name) AS scout,
       CONCAT_WS(' ', p.first_name, p.last_name) AS player,
       w.priority, w.date_added
FROM watchlist w
JOIN scout s  ON s.scout_id  = w.scout_id
JOIN player p ON p.player_id = w.player_id
WHERE NOT EXISTS (
  SELECT 1
  FROM scouting_report r
  WHERE r.scout_id  = w.scout_id
    AND r.player_id = w.player_id
)
ORDER BY FIELD(w.priority, 'High', 'Medium', 'Low'), w.date_added;

-- =====================================================================
-- Q6 (nested, scalar subquery): Which players are rated above the
-- average of all reports?
-- =====================================================================
SELECT CONCAT_WS(' ', p.first_name, p.last_name) AS player,
       ROUND(AVG(r.rating), 2) AS avg_rating
FROM player p
JOIN scouting_report r ON r.player_id = p.player_id
GROUP BY p.player_id, p.first_name, p.last_name
HAVING AVG(r.rating) > (SELECT AVG(rating) FROM scouting_report)
ORDER BY avg_rating DESC;

-- =====================================================================
-- Q7 (GROUP BY on watchlist): Which players are on the most watchlists
-- with High priority?
-- =====================================================================
SELECT CONCAT_WS(' ', p.first_name, p.last_name) AS player,
       COUNT(*) AS high_priority_scouts
FROM watchlist w
JOIN player p ON p.player_id = w.player_id
WHERE w.priority = 'High'
GROUP BY p.player_id, p.first_name, p.last_name
ORDER BY high_priority_scouts DESC, player;

-- =====================================================================
-- Q8 (JOIN + derived value): Which midfielders and forwards with at least
-- 450 minutes this season contribute the most goals + assists per 90 minutes?
-- (the Player Search screen runs this kind of query with the scout's filters)
-- =====================================================================
SELECT CONCAT_WS(' ', p.first_name, p.last_name) AS player,
       p.position, c.name AS club,
       s.minutes, s.goals, s.assists,
       ROUND((s.goals + s.assists) * 90 / s.minutes, 2) AS ga_per_90
FROM player p
JOIN player_season_stats s ON s.player_id = p.player_id
JOIN club c                ON c.club_id   = p.club_id
WHERE s.season = '2026-2027'
  AND p.position IN ('MID', 'FWD')
  AND s.minutes >= 450
ORDER BY ga_per_90 DESC
LIMIT 10;


-- =====================================================================
-- DATA CHANGES: run the SELECT, then the statement, then the SELECT again.
-- =====================================================================

-- INSERT: Scout Priya Shah (4) files her first report on Warren Zaïre-Emery (98).
SELECT * FROM scouting_report WHERE scout_id = 4;
INSERT INTO scouting_report (player_id, scout_id, match_date, rating, status, positive_notes, negative_notes)
VALUES (98, 4, '2026-11-22', 8, 'Submitted', 'Controls tempo, smart passing', 'Can drift out of position');
SELECT * FROM scouting_report WHERE scout_id = 4;

-- UPDATE: The head of recruitment marks report 11 as reviewed.
SELECT report_id, player_id, status FROM scouting_report WHERE report_id = 11;
UPDATE scouting_report SET status = 'Reviewed' WHERE report_id = 11;
SELECT report_id, player_id, status FROM scouting_report WHERE report_id = 11;

-- DELETE: Scout Sarah Mitchell (1) stops tracking Francesco Esposito (94).
SELECT * FROM watchlist WHERE scout_id = 1;
DELETE FROM watchlist WHERE scout_id = 1 AND player_id = 94;
SELECT * FROM watchlist WHERE scout_id = 1;


-- =====================================================================
-- FAILING STATEMENTS: each is rejected by a constraint. Run one at a time.
-- =====================================================================

-- Rating must be 1-10 (chk_report_rating) -> Error 3819
-- INSERT INTO scouting_report (player_id, scout_id, match_date, rating) VALUES (1, 1, '2026-11-25', 11);

-- A report must be about an existing player (fk_report_player) -> Error 1452
-- INSERT INTO scouting_report (player_id, scout_id, match_date, rating) VALUES (999, 1, '2026-11-25', 7);

-- A scout cannot watchlist the same player twice (PRIMARY KEY) -> Error 1062
-- INSERT INTO watchlist (scout_id, player_id, priority) VALUES (1, 37, 'Low');

-- Birth year must be realistic (chk_player_birth_year) -> Error 3819
-- INSERT INTO player (first_name, last_name, birth_year, position, nationality) VALUES ('Test', 'Player', 2030, 'MID', 'USA');

-- A player cannot start more matches than they played (chk_stats_starts) -> Error 3819
-- UPDATE player_season_stats SET starts = matches_played + 1 WHERE player_id = 37 AND season = '2026-2027';

-- One stats row per player per season (PRIMARY KEY) -> Error 1062
-- INSERT INTO player_season_stats (player_id, season) VALUES (37, '2026-2027');

-- Scout emails are unique (uq_scout_email) -> Error 1062
-- INSERT INTO scout (first_name, last_name, email, hire_date) VALUES ('Test', 'User', 'sarah.mitchell@fcms.com', '2026-11-01');

-- A player with reports cannot be deleted (fk_report_player, RESTRICT) -> Error 1451
-- DELETE FROM player WHERE player_id = 37;
