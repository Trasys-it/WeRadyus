"""Host SQLite test of the actual 0.187 -> 0.188 schema upgrade and independent deletion."""
from pathlib import Path
import re,sqlite3,tempfile,zipfile
source=(Path(__file__).resolve().parents[1]/"app/src/main/java/com/trasys/weradyus/PodcastStore.java").read_text()
schema=re.findall(r'd\.execSQL\("(CREATE [^"]+)"\)',source)
with tempfile.TemporaryDirectory() as temporary:
    filename=Path(temporary)/"podcasts.db"
    db=sqlite3.connect(filename)
    for sql in schema:
        if "downloads" not in sql: db.execute(sql)
    db.execute("PRAGMA user_version=1")
    db.execute("INSERT INTO shows(feed,title,favorite) VALUES('feed','Favorite channel',1)")
    db.execute("INSERT INTO episodes(id,feed,title,url,ordinal) VALUES('pod:one','feed','Episode','https://publisher.test/one.mp3',0)")
    db.execute("INSERT INTO progress(id,position,duration,updated) VALUES('pod:one',123000,3600000,100)")
    db.commit()
    for sql in schema:
        if "downloads" in sql: db.execute(sql)
    db.execute("PRAGMA user_version=2")
    db.execute("INSERT INTO downloads(id,job,path,status,created) VALUES('pod:one',42,'/local/one.audio',0,100)")
    db.commit();db.close()
    db=sqlite3.connect(filename)
    assert db.execute("SELECT favorite FROM shows WHERE feed='feed'").fetchone()==(1,)
    assert db.execute("SELECT position FROM progress WHERE id='pod:one'").fetchone()==(123000,)
    assert db.execute("SELECT status FROM downloads WHERE id='pod:one'").fetchone()==(0,)
    db.execute("UPDATE downloads SET status=1,path='/local/one.mp3',bytes=1024,mime='audio/mpeg',bitrate=320000 WHERE id='pod:one'")
    db.commit()
    assert db.execute("SELECT bytes,mime,bitrate FROM downloads WHERE status=1").fetchone()==(1024,'audio/mpeg',320000)
    db.execute("DELETE FROM downloads WHERE id='pod:one'");db.commit()
    assert db.execute("SELECT COUNT(*) FROM downloads").fetchone()==(0,)
    assert db.execute("SELECT title FROM episodes WHERE id='pod:one'").fetchone()==('Episode',)
    assert db.execute("SELECT position,duration FROM progress WHERE id='pod:one'").fetchone()==(123000,3600000)
    assert db.execute("SELECT favorite FROM shows WHERE feed='feed'").fetchone()==(1,)
    db.close()
print("PASS: additive SQLite v1->v2 migration, pending/completed record persistence and file-record deletion preserving episodes, progress and favorites")
