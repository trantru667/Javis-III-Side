"""Run the shipping script against an isolated bare Git remote, never the real origin."""
from pathlib import Path
import os
import shutil
import subprocess
import sys
import tempfile

here = Path(__file__).resolve().parent
with tempfile.TemporaryDirectory() as tmp:
    remote = Path(tmp) / "origin.git"
    work = Path(tmp) / "checkout"
    work.mkdir()
    env = os.environ.copy()
    for key in list(env):
        if key.startswith("GIT_"):
            del env[key]
    env.update(GIT_CONFIG_GLOBAL=os.devnull, GIT_CONFIG_NOSYSTEM="1")

    def run(*args, fail=False):
        p = subprocess.run(args, cwd=work, capture_output=True, text=True, env=env)
        assert (p.returncode != 0) == fail, (args, p.stdout, p.stderr)
        return p.stdout.strip()

    def git(*args):
        return run("git", *args)

    git("init", "-b", "main", "--bare", str(remote))
    git("init", "-b", "main")
    git("config", "user.name", "Local test")
    git("config", "user.email", "test@example.invalid")
    git("remote", "add", "origin", str(remote))
    (work / "javis").mkdir()
    shutil.copy(here / "versioning.py", work / "javis")
    cfg = work / "version.properties"
    cli = (sys.executable, "javis/versioning.py")
    cfg.write_text("versionName=4.2.8\nversionCode=2026123009\n")

    def change(msg):
        (work / "update").write_text(msg)
        git("add", ".")
        git("commit", "-m", msg)
        git("push", "origin", "main")

    def check(name, code):
        metadata = run(*cli, "plan")
        assert metadata == f"name={name}\ncode={code}", metadata
        git("restore", "version.properties")
        return (*cli, "publish", name, str(code))

    change("base")
    first = check("4.2.8", 2026123009)
    assert not git("tag")
    run(*first)
    assert "Already tagged" in run(*first)
    change("patch")
    patch = check("4.2.9", 2026123010)
    run(*patch[:-1], "2026123011", fail=True)
    assert git("tag") == "v4.2.8"
    run(*patch)
    assert git("show", "v4.2.9:version.properties") == cfg.read_text().strip()
    assert git("rev-parse", "origin/main") == git("rev-parse", "v4.2.9^{commit}")
    change("next")
    stale = check("4.2.10", 2026123011)
    old = git("rev-parse", "HEAD")
    change("newer")
    git("checkout", "--detach", old)
    assert "obsolete" in run(*stale)
    git("checkout", "main")
    assert "v4.2.10" not in git("tag")
    run(*stale)
    cfg.write_text("versionName=4.3.0\nversionCode=2026123011\n")
    change("minor")
    run(*check("4.3.0", 2026123012))
    assert git("--git-dir=" + str(remote), "tag").splitlines() == sorted(
        ["v4.2.8", "v4.2.9", "v4.2.10", "v4.3.0"])
    for bad in ("versionName=4.1.9\nversionCode=2026123012",
                "versionName=4.3.0\nversionCode=2100000001",
                "versionName=4.3.1\nversionCode=2026123011",
                "versionName=4.3.1\nversionCode=2026123013\nversionCode=1",
                "versionName=4.3.1bad\nversionCode=2026123013"):
        cfg.write_text(bad + "\n")
        change("invalid")
        run(*cli, "plan", fail=True)
    cfg.write_text("versionName=5.0.0\nversionCode=2100000000\n")
    change("maximum")
    run(*check("5.0.0", 2100000000))
    change("overflow")
    run(*cli, "plan", fail=True)
    print("PASS: first tag, rerun, patch, minor, stale build, mismatch, rollback and Android bounds")
