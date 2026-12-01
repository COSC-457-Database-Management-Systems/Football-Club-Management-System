# Football Club Scouting System

COSC 457 team project. A MySQL database and Java Swing application for a football club's
scouting department.

**Users**
- **Scouts** search real players by profile and season stats, keep a watchlist of the promising ones, and file a scouting report each time they watch one play.
- **The head of recruitment** reviews reports and ranks players to decide who to sign.

## Database (6 tables)

| Table | Purpose |
|---|---|
| `club` | Clubs a player can belong to |
| `player` | Real players (`club_id` is NULL for free agents). Read-only in the app: scouts find players, they do not create them |
| `player_season_stats` | A player's stats for one season (matches, minutes, goals, assists, tackles, …). Key: `(player_id, season)` |
| `scout` | Scouts employed by the club |
| `scouting_report` | One scout's rating of one player at one match |
| `watchlist` | Players each scout is tracking (M:N between scout and player) |

### Sample data

- **Clubs, players and season stats are real 2026–2027 data.** They come from FBref player statistics, via a Kaggle CSV (`players_data_light-2026_2027.csv`). The subset is 10 clubs (two per top-5 league), with each club's 12 players by minutes played.
- **Scouts, scouting reports and watchlist entries are fictional sample data.**
- **Two fields differ from a typical player record.** Birth year is stored instead of a full date of birth, because that is all the source provides. Nationality is a 3-letter country code (e.g. `ESP`).
- **`db/seed.sql` is generated.** To change the clubs, the players per club or the fictional data, edit `scripts/build_seed.py` and regenerate the file:

```bash
python3 scripts/build_seed.py players_data_light-2026_2027.csv > db/seed.sql
```

Graders and teammates do not need the CSV or Python. `schema.sql` and `seed.sql` are enough.

## Setup

Requirements: MySQL 8.0.13+ (with MySQL Workbench) and Java 17+. The MySQL JDBC driver is included in `lib/`.

### 1. Create the database

Run the SQL scripts in this order, in MySQL Workbench (File > Open SQL Script, then Execute) or from a terminal:

| Order | Script | What it does |
|---|---|---|
| 1 | `db/schema.sql` | Drops and recreates `football_db` with all tables and constraints |
| 2 | `db/seed.sql` | Loads the sample data |
| 3 | `db/queries.sql` | Demonstrated queries, INSERT/UPDATE/DELETE examples, and (commented) failing statements |

```bash
mysql -u root -p < db/schema.sql
mysql -u root -p < db/seed.sql
```

Running `schema.sql` then `seed.sql` again at any time resets the database to the sample data.

### 2. Configure the connection

```bash
cp db.properties.example db.properties
```

Edit `db.properties` with your MySQL username and password. The file is git-ignored, so personal
passwords are never committed.

### 3. Run the application

**VS Code:** install the "Extension Pack for Java", open this folder, and run the `SwingApp` launch
configuration (Run and Debug panel).

**Terminal** (from the project root, so `db.properties` is found):

```bash
javac -d out -cp lib/mysql-connector-j-26.10.0.jar $(find src -name '*.java')
java -cp "out:lib/mysql-connector-j-26.10.0.jar" fcms.ui.SwingApp
```

On Windows, use `;` instead of `:` in the classpath.

## Application screens

| Tab | Table | Operations |
|---|---|---|
| Player Search | `player` + `player_season_stats` + `club` | Search by name, position, age, nationality, league, club, minutes, goals, assists; add a result to a scout's watchlist |
| Scouting Reports | `scouting_report` (list joins `player` and `scout`) | Add, view, update, delete |
| Watchlist | `watchlist` | Add, view, change priority, remove |
| Player Rankings | JOIN + GROUP BY + HAVING over reports | View, filtered by minimum report count |

Failed operations (constraint violations, bad dates, missing fields) are shown in an error dialog
instead of crashing the app.

## Project structure

```
db/                 SQL scripts (schema, seed, queries)
lib/                MySQL Connector/J driver
src/fcms/db/        Database.java: reads db.properties and opens connections
src/fcms/model/     One record class per table (+ PlayerRanking, PlayerSearchCriteria, PlayerSearchResult for queries)
src/fcms/dao/       One DAO class per table, all SQL uses PreparedStatement
src/fcms/ui/        SwingApp.java (main window) and one panel per screen
```
