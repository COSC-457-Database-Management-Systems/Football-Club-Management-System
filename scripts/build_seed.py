"""Generate db/seed.sql from the FBref/Kaggle 2026-2027 player CSV.

Usage (from the project root):
    python3 scripts/build_seed.py players_data_light-2026_2027.csv > db/seed.sql

Clubs and players are real data from the CSV (a subset: TOP_N players by minutes
from each club in CLUBS). Scouts, scouting reports and watchlist entries are
fictional sample data; they refer to players by name and are resolved to IDs here.
"""

import csv
import sys

CLUBS = [
    "Arsenal", "Manchester City",
    "Real Madrid", "Barcelona",
    "Bayern Munich", "Dortmund",
    "Juventus", "Inter",
    "Paris SG", "Marseille",
]
TOP_N = 12
SEASON = "2026-2027"

# player_season_stats column -> CSV column. clean_sheets is NULL for outfield players.
STAT_COLUMNS = [
    ("matches_played", "MP"), ("starts", "Starts"), ("minutes", "Min"),
    ("goals", "Gls"), ("assists", "Ast"), ("shots_on_target", "SoT"),
    ("tackles_won", "TklW"), ("interceptions", "Int"),
    ("yellow_cards", "CrdY"), ("red_cards", "CrdR"), ("clean_sheets", "CS"),
]

COUNTRY_BY_COMP_PREFIX = {"eng": "England", "es": "Spain", "de": "Germany", "it": "Italy", "fr": "France"}
POSITION_MAP = {"GK": "GK", "DF": "DEF", "MF": "MID", "FW": "FWD"}

SCOUTS = [
    # (first_name, last_name, email, phone_number, hire_date)
    ("Sarah", "Mitchell", "sarah.mitchell@fcms.com", "4105550101", "2019-08-01"),
    ("Diego", "Alvarez", "diego.alvarez@fcms.com", "4105550102", "2020-01-15"),
    ("Elena", "Rossi", "elena.rossi@fcms.com", "4105550103", "2022-09-05"),
    ("Priya", "Shah", "priya.shah@fcms.com", None, "2026-10-01"),  # new hire: no reports yet
    ("Marcus", "Johnson", "marcus.johnson@fcms.com", "4105550105", "2021-03-22"),
    ("Kofi", "Boateng", "kofi.boateng@fcms.com", "4105550106", "2017-11-30"),
    ("Julien", "Moreau", "julien.moreau@fcms.com", "4105550107", "2023-02-01"),
    ("Ana", "Pereira", "ana.pereira@fcms.com", "4105550108", "2020-07-12"),
    ("Liam", "O'Brien", "liam.obrien@fcms.com", "4105550109", "2024-04-18"),
    ("Sofia", "Jansen", "sofia.jansen@fcms.com", "4105550110", "2019-01-07"),
]

REPORTS = [
    # (player name as in CSV, scout_id, match_date, rating, status, positive_notes, negative_notes)
    ("Lamine Yamal", 3, "2026-09-14", 9, "Reviewed", "Creates chances from the right wing", "Defensive work rate varies"),
    ("Lamine Yamal", 2, "2026-10-05", 9, "Reviewed", "Excellent close control in tight spaces", None),
    ("Lamine Yamal", 1, "2026-10-26", 8, "Submitted", "Decisive in the final third", "Less involved in the second half"),
    ("Désiré Doué", 3, "2026-09-20", 8, "Reviewed", "Direct running, comfortable on both feet", "Final ball inconsistent"),
    ("Désiré Doué", 5, "2026-10-18", 7, "Submitted", "Presses well from the front", "Limited aerial presence"),
    ("Pau Cubarsí", 2, "2026-09-28", 8, "Reviewed", "Accurate line-breaking passes", "Can be caught on the turn"),
    ("Pau Cubarsí", 3, "2026-11-02", 8, "Submitted", "Composed under pressure", None),
    ("Jobe Bellingham", 1, "2026-09-07", 7, "Reviewed", "Good box-to-box energy", "Passing range still developing"),
    ("Jobe Bellingham", 6, "2026-10-12", 7, "Submitted", "Wins second balls", None),
    ("Elliot Anderson", 7, "2026-10-01", 7, "Reviewed", "Strong ball carrier", "Positioning out of possession"),
    ("Kerim Alajbegović", 3, "2026-10-19", 7, "Draft", "Inventive in the half-spaces", "Physically light"),
    ("Francesco Esposito", 8, "2026-09-24", 6, "Reviewed", "Good movement in the box", "Hold-up play needs work"),
    ("Arda Güler", 9, "2026-10-08", 8, "Submitted", "Excellent set-piece delivery", "Rarely tracks runners"),
    ("Francesco Esposito", 1, "2026-09-15", 6, "Reviewed", "Sharp first touch", "Few shots on target"),
    ("Francesco Esposito", 2, "2026-11-09", 7, "Draft", "Improved link-up play", None),
    ("Dean Huijsen", 3, "2026-10-22", 8, "Submitted", "Comfortable stepping into midfield", "Recovery pace"),
    ("Kouakou Gadou", 1, "2026-11-05", 7, "Submitted", "Strong in the air", "Distribution under pressure"),
    ("Xavi Espart", 10, "2026-11-12", 6, "Draft", "Reads the game well", "Limited experience at this level"),
    ("Tochukwu Nnadi", 3, "2026-10-29", 5, "Reviewed", "Aggressive in the tackle", "Positioning when the press is broken"),
]

WATCHLIST = [
    # (scout_id, player name as in CSV, date_added, priority)
    (1, "Lamine Yamal", "2026-08-20", "High"),
    (1, "Pau Cubarsí", "2026-09-01", "High"),
    (1, "Abdukodir Khusanov", "2026-10-20", "Low"),
    (1, "Kouakou Gadou", "2026-10-20", "High"),
    (1, "Jobe Bellingham", "2026-08-30", "Medium"),
    (1, "Francesco Esposito", "2026-09-05", "Low"),
    (2, "Lamine Yamal", "2026-09-10", "High"),
    (2, "Arda Güler", "2026-09-15", "Medium"),
    (2, "Xavi Espart", "2026-11-01", "High"),
    (2, "Yan Diomandé", "2026-10-02", "Low"),
    (3, "Lamine Yamal", "2026-09-01", "High"),
    (3, "Désiré Doué", "2026-08-25", "Medium"),
    (3, "Pau Cubarsí", "2026-10-15", "High"),
    (3, "Francesco Esposito", "2026-09-01", "Low"),
    (3, "Dean Huijsen", "2026-10-10", "Medium"),
    (3, "Kerim Alajbegović", "2026-10-01", "Medium"),
    (4, "Warren Zaïre-Emery", "2026-11-15", "Medium"),
    (5, "Désiré Doué", "2026-09-30", "High"),
    (5, "Rayan Cherki", "2026-10-25", "Medium"),
    (6, "Jobe Bellingham", "2026-09-20", "Medium"),
    (7, "Elliot Anderson", "2026-09-12", "Medium"),
    (8, "Francesco Esposito", "2026-09-10", "Low"),
    (9, "Arda Güler", "2026-09-28", "High"),
    (9, "Michael Olise", "2026-11-03", "High"),
    (10, "Xavi Espart", "2026-10-30", "Medium"),
]


def sql(value):
    """Render a Python value as a SQL literal."""
    if value is None:
        return "NULL"
    if isinstance(value, int):
        return str(value)
    return "'" + str(value).replace("'", "''") + "'"


def split_name(full_name):
    """'Bukayo Saka' -> ('Bukayo', 'Saka'); single names like 'Pedri' -> (None, 'Pedri')."""
    parts = full_name.strip().split(" ", 1)
    return (None, parts[0]) if len(parts) == 1 else (parts[0], parts[1])


def load_players(csv_path):
    with open(csv_path, encoding="utf-8") as f:
        rows = [r for r in csv.DictReader(f)
                if r["Squad"] in CLUBS and r["Born"].strip() and r["Nation"].strip()]

    # A player who moved between two selected clubs appears twice; keep the row with most minutes.
    best = {}
    for r in rows:
        key = (r["Player"], r["Born"], r["Nation"])
        if key not in best or float(r["Min"] or 0) > float(best[key]["Min"] or 0):
            best[key] = r
    rows = list(best.values())

    clubs, players = [], []
    for club_id, club in enumerate(CLUBS, start=1):
        squad = [r for r in rows if r["Squad"] == club]
        if not squad:
            sys.exit(f"Club not found in CSV: {club}")
        country = COUNTRY_BY_COMP_PREFIX[squad[0]["Comp"].split(" ", 1)[0]]
        clubs.append((club_id, club, country))
        squad.sort(key=lambda r: -float(r["Min"] or 0))
        for r in squad[:TOP_N]:
            first, last = split_name(r["Player"])
            players.append({
                "name": r["Player"],
                "first_name": first,
                "last_name": last,
                "birth_year": int(r["Born"]),
                "position": POSITION_MAP[r["Pos"].split(",")[0]],
                "nationality": r["Nation"].split()[-1],
                "club_id": club_id,
                "stats": [None if r[csv_col].strip() == "" else int(float(r[csv_col]))
                          for _, csv_col in STAT_COLUMNS],
            })
    for player_id, p in enumerate(players, start=1):
        p["player_id"] = player_id
    return clubs, players


def main():
    if len(sys.argv) != 2:
        sys.exit("usage: python3 scripts/build_seed.py <players csv>")
    clubs, players = load_players(sys.argv[1])
    id_by_name = {p["name"]: p["player_id"] for p in players}

    def player_id(name):
        if name not in id_by_name:
            sys.exit(f"Player not in the selected subset: {name}")
        return id_by_name[name]

    out = [
        "-- GENERATED by scripts/build_seed.py. Do not edit by hand; edit the script and rerun it.",
        "-- Clubs, players and season stats: real 2026-2027 data (FBref, via Kaggle), top players by minutes.",
        "-- Scouts, scouting reports and watchlist entries are fictional sample data.",
        "USE football_db;",
        "",
        "INSERT INTO club (club_id, name, country) VALUES",
        ",\n".join(f"  ({c[0]}, {sql(c[1])}, {sql(c[2])})" for c in clubs) + ";",
        "",
        "INSERT INTO player (player_id, first_name, last_name, birth_year, position, nationality, club_id) VALUES",
        ",\n".join(
            f"  ({p['player_id']}, {sql(p['first_name'])}, {sql(p['last_name'])}, {p['birth_year']}, "
            f"{sql(p['position'])}, {sql(p['nationality'])}, {p['club_id']})"
            for p in players) + ";",
        "",
        f"INSERT INTO player_season_stats (player_id, season, {', '.join(c for c, _ in STAT_COLUMNS)}) VALUES",
        ",\n".join(
            f"  ({p['player_id']}, {sql(SEASON)}, {', '.join(sql(v) for v in p['stats'])})"
            for p in players) + ";",
        "",
        "INSERT INTO scout (scout_id, first_name, last_name, email, phone_number, hire_date) VALUES",
        ",\n".join(
            f"  ({i}, {', '.join(sql(v) for v in s)})" for i, s in enumerate(SCOUTS, start=1)) + ";",
        "",
        "INSERT INTO scouting_report (report_id, player_id, scout_id, match_date, rating, status, positive_notes, negative_notes) VALUES",
        ",\n".join(
            f"  ({i}, {player_id(r[0])}, {r[1]}, {sql(r[2])}, {r[3]}, {sql(r[4])}, {sql(r[5])}, {sql(r[6])})"
            for i, r in enumerate(REPORTS, start=1)) + ";",
        "",
        "INSERT INTO watchlist (scout_id, player_id, date_added, priority) VALUES",
        ",\n".join(
            f"  ({w[0]}, {player_id(w[1])}, {sql(w[2])}, {sql(w[3])})" for w in WATCHLIST) + ";",
        "",
    ]
    sys.stdout.write("\n".join(out))


if __name__ == "__main__":
    main()
