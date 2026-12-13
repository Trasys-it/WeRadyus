"""Host SQLite persistence regression; this is not an Android device/UI test.

Uses PodcastStore's actual schema, toggle and favorite query. Exercises a
catalogue-only channel, an existing RSS channel, refresh and reopen while
retaining episode/progress data. Run: python3 tests/PodcastFavoritesSqlTest.py
"""
from pathlib import Path
import re
import sqlite3
import tempfile

source = (Path(__file__).resolve().parents[1] / "app/src/main/java/com/trasys/weradyus/PodcastStore.java").read_text()
schema = re.findall(r'd\.execSQL\("(CREATE [^"]+)"\)', source)
toggle = re.search(r'd\.execSQL\("(UPDATE shows SET favorite=1-favorite WHERE feed=\?)"', source).group(1)
select = re.search(r'rawQuery\("(SELECT favorite FROM shows WHERE feed=\?)"', source).group(1)

def selected(db, feed):
    row = db.execute(select, (feed,)).fetchone()
    return row is not None and row[0] == 1

with tempfile.TemporaryDirectory() as temporary:
    filename = Path(temporary) / "podcasts.db"
    db = sqlite3.connect(filename)
    for statement in schema:
        db.execute(statement)
    # Existing favorite and listening progress from the previous release.
    db.execute("INSERT INTO shows(feed,title,author,image,favorite,checked) VALUES(?,?,?,?,?,?)",
               ("https://example.test/existing.xml", "Publisher title", "Publisher", "https://example.test/art.jpg", 1, 123))
    db.execute("INSERT INTO episodes(id,feed,title,url,ordinal) VALUES(?,?,?,?,?)",
               ("pod:old", "https://example.test/existing.xml", "Episode", "https://example.test/audio.mp3", 0))
    db.execute("INSERT INTO progress(id,position,duration,updated) VALUES(?,?,?,?)", ("pod:old", 65000, 600000, 123))
    db.commit()
    # Save directly from search, before retrieving any episodes.
    feed = "https://example.test/new.xml?title=l%27autore"
    with db:
        db.execute("INSERT OR IGNORE INTO shows(feed,title,author,checked) VALUES(?,?,?,?)", (feed, "L'autore", "New author", 0))
        db.execute(toggle, (feed,))
    assert selected(db, feed)
    assert db.execute("SELECT COUNT(*) FROM episodes WHERE feed=?", (feed,)).fetchone()[0] == 0
    # Publisher refresh must preserve the favorite flag.
    with db:
        db.execute("UPDATE shows SET title=?,author=?,checked=? WHERE feed=?", ("Official title", "Publisher", 456, feed))
    assert selected(db, feed)
    # A subsequent catalogue click must not overwrite richer RSS metadata.
    with db:
        db.execute("INSERT OR IGNORE INTO shows(feed,title,author,checked) VALUES(?,?,?,?)", (feed, "Search title", "", 0))
        db.execute(toggle, (feed,))
    assert not selected(db, feed)
    assert db.execute("SELECT title,author,checked FROM shows WHERE feed=?", (feed,)).fetchone() == ("Official title", "Publisher", 456)
    with db:
        db.execute(toggle, (feed,))
    db.close()
    db = sqlite3.connect(filename)
    assert selected(db, feed) and selected(db, "https://example.test/existing.xml")
    assert db.execute("SELECT position,duration FROM progress WHERE id='pod:old'").fetchone() == (65000, 600000)
    assert db.execute("SELECT title FROM episodes WHERE id='pod:old'").fetchone() == ("Episode",)
    assert db.execute("SELECT title,image,checked FROM shows WHERE feed='https://example.test/existing.xml'").fetchone() == ("Publisher title", "https://example.test/art.jpg", 123)
    db.close()
print("PASS: catalogue-only channel favorites, unstar/restar, RSS refresh, reopen, existing favorites and episode/progress preservation (host SQLite contract)")
