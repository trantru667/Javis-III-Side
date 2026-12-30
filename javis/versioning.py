"""Single source of truth for APK metadata and successful main builds."""
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
FILE = ROOT / "version.properties"
SEMVER = r"(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)"


def read_version(text=None):
    text = FILE.read_text() if text is None else text
    names = re.findall(r"(?m)^versionName=(.*)$", text)
    codes = re.findall(r"(?m)^versionCode=(.*)$", text)
    if len(names) != 1 or not re.fullmatch(SEMVER+r"(?:-D)?", names[0]):
        raise ValueError("Expected a single versionName=MAJOR.MINOR.PATCH")
    if (len(codes) != 1 or not re.fullmatch(r"[1-9][0-9]{0,9}", codes[0])
            or int(codes[0]) > 2100000000):
        raise ValueError("Android versionCode must be between 1 and 2100000000")
    return names[0], int(codes[0])


def git(*args):
    return subprocess.check_output(["git", *args], text=True, cwd=ROOT).strip()


def numbers(name):
    return tuple(map(int, name.split(".")))


def plan():
    name, code = read_version()
    if name.endswith("-D"):
        raise ValueError("D build uses explicit version metadata, not main releases")
    tags = [t for t in git("tag", "--list", "v*").splitlines()
            if re.fullmatch("v" + SEMVER, t)]
    if not tags:
        return name, code, False
    tag = max(tags, key=lambda t: numbers(t[1:]))
    old, last_code = read_version(git("show", tag + ":version.properties"))
    if tag != "v" + old:
        raise ValueError("Tag and version.properties disagree: " + tag)
    if git("rev-parse", tag + "^{commit}") == git("rev-parse", "HEAD"):
        return old, last_code, True
    if tag not in git("tag", "--merged", "HEAD").splitlines():
        raise ValueError("Latest release is outside this history. Update from main.")
    if numbers(name) < numbers(old) or code < last_code:
        raise ValueError("Refusing version rollback. Revert code without reverting version.properties.")
    if name == old:
        major, minor, patch = numbers(old)
        name = f"{major}.{minor}.{patch + 1}"
    code = max(code, last_code + 1)
    read_version(f"versionName={name}\nversionCode={code}\n")
    return name, code, False


def apply(name, code):
    data = re.sub(r"(?m)^versionName=.*$", f"versionName={name}", FILE.read_text())
    data = re.sub(r"(?m)^versionCode=.*$", f"versionCode={code}", data)
    if read_version(data) != (name, code):
        raise ValueError("Invalid version metadata")
    FILE.write_text(data)


def publish(expected_name, expected_code):
    if git("status", "--porcelain", "--untracked-files=no"):
        raise ValueError("Publish requires a clean checkout")
    head = git("rev-parse", "HEAD")
    if git("ls-remote", "--exit-code", "origin", "refs/heads/main").split()[0] != head:
        print("Skipping obsolete build. The main branch has advanced.")
        return
    name, code, tagged = plan()
    if (name, str(code)) != (expected_name, expected_code):
        raise ValueError("Release plan changed since the verified build")
    if tagged:
        print("Already tagged v" + name)
        return
    apply(name, code)
    if git("diff", "--name-only", "--", FILE.name):
        git("commit", "-m", f"Release v{name} [skip ci]", "--", FILE.name)
    tag = "v" + name
    git("tag", "-a", tag, "-m", f"Javis III Side {name} (versionCode {code})")
    git("push", "--atomic", "origin", "HEAD:refs/heads/main", "refs/tags/" + tag)
    print("Published " + tag)


if __name__ == "__main__":
    import sys
    args = sys.argv[1:]
    if args == ["plan"]:
        name, code, tagged = plan()
        apply(name, code)
        print(f"name={name}\ncode={code}")
    elif args == ["name"]:
        print(read_version()[0])
    elif len(args) == 3 and args[0] == "publish":
        publish(args[1], args[2])
    else:
        sys.exit("Expected name, plan or publish NAME CODE")
