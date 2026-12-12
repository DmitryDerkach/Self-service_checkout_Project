"""2026: records the sessions the page shows into site/captures.js.

  python3 site/capture.py      (from the repository root; needs JDK 11+ and git with the full history)

Every session runs the real program through site/Capture.java, which prints each input line as "> line" when the
program reads it. Normal sessions run on the code of this commit. The bug sessions run twice with the same input:
on the code of 2021 (commit c87cb4b of 2023 with the same files, compiled here from git) and on this commit's code.
"""
import json
import os
import re
import shutil
import subprocess
import sys
import tarfile
import io
import tempfile
from datetime import datetime, timezone

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
COMMIT_2023 = "c87cb4b"
SRC_2023 = "SelfServiceCheckcout/src"   # the folder name of 2023 (with the typo)

SESSIONS = [
    {"key": "list", "title": "The list of products", "input": "1|N", "args": [],
     "note": "Nine products; the stock items are marked. The id of a product is its number in this list."},
    {"key": "receipt", "title": "A receipt with a stock discount and a bonus card", "input": "2|1-2_3-6|Y|222|N|N", "args": [],
     "note": "2 x PORK and 6 x SHRIMP. SHRIMP is a stock item bought more than 5 times: 60$ - 10% = 54$. "
             "Card 222 takes 20% off the whole receipt: 104$ - 20 = 84$ (whole dollars, the cents are dropped)."},
    {"key": "args", "title": "A receipt from the command line", "input": "3|N|N", "args": ["1-2_3-6", "333"],
     "note": "./run.sh args 1-2_3-6 333: the purchase and the card are program arguments, menu item 3 uses them."},
    {"key": "card", "title": "A card that does not exist", "input": "2|1-1|Y|999|Y|111|N|N", "args": [],
     "note": "The program asks for the card again until it is one of 111, 222, 333."},
]

BUGS = [
    {"key": "milk", "title": "10% off for any product", "input": "2|0-6|N|N", "args": [],
     "note": "MILK is not a stock item, but 6 x 2$ became 11$: the discount ignored the \"Stock item!\" mark."},
    {"key": "null", "title": "\"null\" instead of the total", "input": "2|1-1|X|N|N", "args": [],
     "note": "An answer other than Y/N to \"Do you have bonus card?\" printed \"try again\", but did not ask again."},
    {"key": "save", "title": "The save question was not repeated", "input": "2|1-1|N|X|Y|N", "args": [],
     "note": "After a wrong answer the receipt was neither saved nor asked about again: the next answer went to the menu."},
    {"key": "zero", "title": "A quantity of 0", "input": "2|1-0|N|N", "args": [],
     "note": "Accepted: a receipt with no lines and a total of 0$."},
    {"key": "overflow", "title": "999999999 x GREEN", "input": "2|8-999999999|N|N", "args": [],
     "note": "7 x 999999999 does not fit into an int: the total became negative."},
    {"key": "long", "title": "A quantity longer than int", "input": "2|1-99999999999|N|N", "args": [],
     "note": "The regular expression accepted any number of digits, Integer.valueOf did not."},
    {"key": "recursion", "title": "A wrong argument broke menu item 2", "input": "3|Y|2|1-1|N|N", "args": ["abc"],
     "note": "The program called its own main(null): a second copy started (the greeting again), and every later use "
             "of the arguments threw a NullPointerException that the first copy reported as a message."},
    {"key": "three", "title": "Three arguments: the card was ignored", "input": "3|N|N", "args": ["1-2", "111", "extra"],
     "note": "Only exactly two arguments counted as \"purchase + card\"."},
    {"key": "eof", "title": "The end of the input", "input": "1", "args": [],
     "note": "When the input ends (Ctrl+D, or piped input is over) Scanner.nextLine threw an exception."},
]


def bash():
    for candidate in (r"C:\Program Files\Git\bin\bash.exe", r"C:\Programming\Git\bin\bash.exe"):
        if os.name == "nt" and os.path.exists(candidate):
            return candidate
    return "bash"


def run(args, cwd=ROOT, check=True):
    r = subprocess.run(args, cwd=cwd, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if check and r.returncode != 0:
        sys.stderr.write(r.stdout + r.stderr)
        raise SystemExit(f"failed: {' '.join(args)} (exit {r.returncode})")
    return r


def compile_2023(tmp):
    """the sources of commit c87cb4b -> tmp/classes"""
    data = subprocess.run(["git", "archive", COMMIT_2023, SRC_2023], cwd=ROOT, capture_output=True, check=True).stdout
    tarfile.open(fileobj=io.BytesIO(data)).extractall(tmp, filter="tar")
    sources = [os.path.join(dp, f) for dp, _, fs in os.walk(os.path.join(tmp, SRC_2023)) for f in fs if f.endswith(".java")]
    classes = os.path.join(tmp, "classes")
    run(["javac", "-encoding", "UTF-8", "--release", "11", "-nowarn", "-d", classes] + sources)
    return classes


def session(classes, s, workdir):
    r = run(["java", "-Dstdout.encoding=UTF-8", "-cp", classes, os.path.join(ROOT, "site", "Capture.java"), s["input"]]
            + s["args"], cwd=workdir, check=False)
    out = (r.stdout + r.stderr).replace("\r\n", "\n")
    # stack traces: keep the exception line and the first frames of the program, not of the JDK
    lines, kept = out.split("\n"), []
    for line in lines:
        if line.startswith("\tat ") and not re.match(r"\tat (runner|receipt|validator|database|bonuscards)\.", line):
            continue
        kept.append(line)
    return {"exit": r.returncode, "out": "\n".join(kept).rstrip("\n")}


def main():
    print("build: ./run.sh build", flush=True)
    run([bash(), "./run.sh", "build"])
    classes_2026 = os.path.join(ROOT, "SelfServiceCheckout", "target", "classes")
    tmp = tempfile.mkdtemp()
    work = os.path.join(tmp, "work")
    os.makedirs(work)
    try:
        classes_2023 = compile_2023(tmp)
        sessions = []
        for s in SESSIONS:
            print("session", s["key"], flush=True)
            sessions.append(dict(s, run=session(classes_2026, s, work)))
        bugs = []
        for s in BUGS:
            print("bug", s["key"], flush=True)
            bugs.append(dict(s, before=session(classes_2023, s, work), after=session(classes_2026, s, work)))
    finally:
        shutil.rmtree(tmp, ignore_errors=True)
    data = {
        "generated": datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC"),
        "commit": run(["git", "rev-parse", "--short", "HEAD"]).stdout.strip(),
        "commit2023": COMMIT_2023,
        "sessions": sessions,
        "bugs": bugs,
    }
    target = os.path.join(ROOT, "site", "captures.js")
    with open(target, "w", encoding="utf-8", newline="\n") as f:
        f.write("// generated by site/capture.py - do not edit by hand\n")
        f.write("window.CAPTURES = " + json.dumps(data, ensure_ascii=False, indent=1) + ";\n")
    print(f"wrote {target}: {len(sessions)} sessions, {len(bugs)} bugs", flush=True)


if __name__ == "__main__":
    main()
