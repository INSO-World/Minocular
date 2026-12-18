#!/usr/bin/env python3
"""Doc checks for Binocular (standard library only). Run from anywhere inside the repository.

usage: check_docs.py [--changed] [--all] [--skip-mermaid] [--strict]

Errors (exit 1):
  BROKEN LINK / BROKEN ANCHOR  a relative link or a heading anchor that does not resolve
  MISSING                      a module folder (a folder with a pom.xml) without README.md,
                               AGENTS.md, CONTEXT.md or CLAUDE.md
  NO IMPORT                    a module AGENTS.md whose second line is not `@README.md`, or a
                               CLAUDE.md that holds anything but `@AGENTS.md`
  GLOSSARY                     a file with the name GLOSSARY.md; the glossary file is CONTEXT.md
  NOT IN DIAGRAM               a module without submodules that no node of the diagram in
                               docs/architecture/modules.md names. The label of the node starts with
                               the path of the module, with or without its first folder, and a colon
  MERMAID FAIL                 a Mermaid block that mmdc cannot parse
Warnings (exit 0):
  LONG                         in a human-facing file, a sentence of more than 25 words, or of
                               more than 20 words in a step (an item of a numbered list)
  PARAGRAPH                    a paragraph of more than 6 sentences in a human-facing file
  VAGUE                        a word that rule 4 or STE rule 4 bans, such as "usually" or "etc."
  POINTER                      a pointer that rule 1 bans: "same", "the latter", "as above",
                               "the old one" or "the other"
  ROW                          a table row that starts with "Same", "As before" or "Ditto" (rule 2)
  CARDINALITY                  in a Mermaid block, crow's-foot symbols or a cardinality in words
                               (rule 10)
  UNSIGNED                     a new marker "Proposal" or "Decision" before a colon or a parenthesis
                               that names no short name of the section "Short names" of
                               docs/project/engineering-practices.md (rule 11). A marker is new when
                               its date is 2026-12-18 or later, or when it has no date and the file
                               holds more copies of it than at the merge base with origin/develop
  NOT CHECKED                  Mermaid blocks that could not be checked because mmdc cannot start;
                               an error with --strict, which CI uses

The script skips the files that git ignores.

VAGUE, POINTER, UNSIGNED, ROW and CARDINALITY cover docs/ (without research/ and review/), every
README.md and every CONTEXT.md. VAGUE, POINTER and UNSIGNED report only a sentence that differs from
the merge base with origin/develop; --all reports every sentence. VAGUE, POINTER and UNSIGNED skip
code and text in double quotes. They match words, not meaning, so a reader decides each hit. The script does not check
"this", "it", "that" and "those" (rule 1), or the writing rules that need judgement.

--changed limits the Mermaid check to the Markdown files that differ from origin/develop or HEAD.
mmdc needs a Chrome. Set CHROME_PATH or PUPPETEER_CONFIG when mmdc finds none by itself.
"""
from __future__ import annotations

import argparse
import json
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
from collections import Counter

MODULE_FILES = ("README.md", "AGENTS.md", "CONTEXT.md", "CLAUDE.md")
MODULES_DOC = "docs/architecture/modules.md"
SYNTAX_ERROR = re.compile(r"Parse error|Lexical error|UnknownDiagramError|No diagram type detected")
SKIP_DIRS = {".git", ".idea", "target", "help", "node_modules", ".claude", ".run", ".mvn"}
MAX_WORDS = 25
MAX_STEP_WORDS = 20
MAX_SENTENCES = 6
WORD_RULES = [
    ("VAGUE", re.compile(r"\b(?:normally|usually|mostly|small|large|fast|recent|soon)\b|\betc\.", re.I)),
    ("POINTER", re.compile(r"\b(?:same|the latter|as above|the old one|the other)\b", re.I)),
]
SHORT_NAMES_DOC = "docs/project/engineering-practices.md"
# A marker with a parenthesis, such as "Proposal (BF, 2026-12-18):", or without one, such as "Decision:".
MARKER = re.compile(r"\b(?:Proposal|Decision)(?:\s*\(([^)]*)\)|:)")
MARKER_DATE = re.compile(r"\b\d{4}-\d{2}(?:-\d{2})?\b")
# Rule 11 binds the markers from this date on; an older marker keeps its form.
SIGNED_FROM = "2026-12-18"
WORD_CARDINALITY = re.compile(r"\bexactly 1\b|\b[01] or more\b", re.I)
CROWS_FOOT = re.compile(r"(?:\|\||\|o|\}o|\}\|)(?:--|\.\.)|(?:--|\.\.)(?:\|\||o\||o\{|\|\{)")
HUMAN_FILES = ["README.md", "docs/README.md", "docs/architecture/how-indexing-works.md",
               "docs/architecture/where-does-my-change-go.md"]
CHROME_CANDIDATES = ["/Applications/Google Chrome.app/Contents/MacOS/Google Chrome", "google-chrome",
                     "google-chrome-stable", "chromium", "chromium-browser"]


def git(*args: str, cwd: str | pathlib.Path) -> subprocess.CompletedProcess[str]:
    return subprocess.run(["git", *args], cwd=cwd, capture_output=True, text=True,
                          encoding="utf-8", errors="replace")


def find_root() -> pathlib.Path:
    out = git("rev-parse", "--show-toplevel", cwd=os.getcwd())
    return pathlib.Path(out.stdout.strip() if out.returncode == 0 else os.getcwd())


def repo_files(root: pathlib.Path) -> list[pathlib.Path]:
    """Every file of the repository that git does not ignore, outside SKIP_DIRS."""
    out = git("ls-files", "-z", "--cached", "--others", "--exclude-standard", cwd=root)
    if out.returncode != 0:
        sys.exit(f"git ls-files failed: {out.stderr.strip()}")
    paths = (root / name for name in set(out.stdout.split("\0")) if name)
    return sorted(p for p in paths if p.is_file() and not set(p.relative_to(root).parts) & SKIP_DIRS)


def strip_fences(text: str) -> str:
    return re.sub(r"```.*?```", "", text, flags=re.S)


def slugs(path: pathlib.Path) -> set[str]:
    found = set()
    for line in strip_fences(path.read_text(encoding="utf-8")).splitlines():
        m = re.match(r"#{1,6}\s+(.*)", line)
        if m:
            s = re.sub(r"[^\w\- ]", "", m.group(1).strip().lower().replace("`", ""))
            found.add(s.replace(" ", "-"))
    return found


def check_links(root: pathlib.Path, md_files: list[pathlib.Path]) -> int:
    errors = 0
    for f in md_files:
        for target in re.findall(r"\]\(([^)\s]+)\)", strip_fences(f.read_text(encoding="utf-8"))):
            if re.match(r"(https?:|mailto:)", target):
                continue
            path, _, anchor = target.partition("#")
            dest = f if path == "" else (f.parent / path).resolve()
            if not dest.exists():
                print(f"BROKEN LINK   {f.relative_to(root)}: {target}")
                errors += 1
            elif anchor and dest.is_file() and dest.suffix == ".md" and anchor not in slugs(dest):
                print(f"BROKEN ANCHOR {f.relative_to(root)}: {target}")
                errors += 1
    return errors


def module_dirs(root: pathlib.Path, files: list[pathlib.Path]) -> list[pathlib.Path]:
    return [p.parent for p in files if p.name == "pom.xml" and p.parent != root]


def check_modules(root: pathlib.Path, modules: list[pathlib.Path]) -> int:
    errors = 0
    for m in modules:
        rel = m.relative_to(root).as_posix()
        for name in MODULE_FILES:
            if not (m / name).exists():
                print(f"MISSING        {rel}/{name}")
                errors += 1
        agents = m / "AGENTS.md"
        lines = agents.read_text(encoding="utf-8").splitlines() if agents.exists() else []
        if agents.exists() and (len(lines) < 2 or lines[1].strip() != "@README.md"):
            print(f"NO IMPORT      {rel}/AGENTS.md: line 2 must be @README.md")
            errors += 1
    return errors


def check_names(root: pathlib.Path, files: list[pathlib.Path]) -> int:
    errors = 0
    for f in files:
        rel = f.relative_to(root).as_posix()
        if f.name == "CLAUDE.md" and f.read_text(encoding="utf-8").strip() != "@AGENTS.md":
            print(f"NO IMPORT      {rel}: the only content must be @AGENTS.md")
            errors += 1
        if f.name.lower() == "glossary.md":
            print(f"GLOSSARY       {rel}: the glossary file is CONTEXT.md")
            errors += 1
    return errors


def check_module_diagram(root: pathlib.Path, modules: list[pathlib.Path]) -> int:
    doc = root / MODULES_DOC
    blocks = re.findall(r"```mermaid\n(.*?)```", doc.read_text(encoding="utf-8"), flags=re.S) if doc.exists() else []
    labels = {label for block in blocks for label in re.findall(r'\w\["([^":]+):', block)}
    errors = 0
    for m in modules:
        rel = m.relative_to(root).as_posix()
        if "<modules>" in (m / "pom.xml").read_text(encoding="utf-8"):
            continue
        if not {rel, rel.partition("/")[2]} & labels:
            print(f"NOT IN DIAGRAM {rel}: no node of the diagram in {MODULES_DOC} names the module")
            errors += 1
    return errors


def text_units(text: str) -> list[tuple[str, str]]:
    """Split Markdown into (kind, text) units; join hard-wrapped lines.

    The kinds are "paragraph", "step" (numbered list item), "bullet", "cell" and "row start"
    (the first cell of a table row).
    """
    units: list[tuple[str, str]] = []
    kind, lines = "paragraph", []

    def flush() -> None:
        nonlocal kind
        if lines:
            units.append((kind, " ".join(lines)))
            lines.clear()
        kind = "paragraph"

    # A code block ends the paragraph before it, so replace each block with a blank line.
    text = re.sub(r"```.*?```", "\n\n", text, flags=re.S)
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)
    for line in text.splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            flush()
        elif line.startswith("|"):
            flush()
            if not re.match(r"\|[-| :]+\|$", line):
                cells = [cell.strip() for cell in line.strip("|").split("|")]
                units.extend(("row start" if i == 0 else "cell", c) for i, c in enumerate(cells) if c)
        else:
            item = re.match(r"([-*+]|\d+\.)\s+", line)
            if item:
                flush()
                kind = "step" if item.group(1)[0].isdigit() else "bullet"
                line = line[item.end():]
            lines.append(line)
    flush()
    return units


def split_sentences(unit: str) -> list[str]:
    # The period in "e.g." and "i.e." does not end a sentence.
    unit = unit.replace("e.g.", "e.g․").replace("i.e.", "i.e․")
    return [part for part in re.split(r"(?<=[.!?])\s+", unit) if part]


def warn(label: str, root: pathlib.Path, path: pathlib.Path, text: str) -> None:
    print(f"{label} {path.relative_to(root).as_posix()}: {text[:90]}...")


def check_sentences(root: pathlib.Path, human: list[pathlib.Path]) -> int:
    warnings = 0
    for f in human:
        for kind, unit in text_units(f.read_text(encoding="utf-8")):
            sentences = split_sentences(unit)
            limit = MAX_STEP_WORDS if kind == "step" else MAX_WORDS
            for sentence in sentences:
                words = len(sentence.split())
                if words > limit:
                    warn(f"LONG ({words:>2} words, limit {limit})", root, f, sentence)
                    warnings += 1
            if kind == "paragraph" and len(sentences) > MAX_SENTENCES:
                warn(f"PARAGRAPH ({len(sentences)} sentences)", root, f, unit)
                warnings += 1
    return warnings


def in_rule_scope(root: pathlib.Path, path: pathlib.Path) -> bool:
    parts = path.relative_to(root).parts
    if parts[0] == ".agents" or parts[:2] in (("docs", "research"), ("docs", "review")):
        return False
    if path.name in ("AGENTS.md", "CLAUDE.md"):
        return False
    return parts[0] == "docs" or "docs" in parts[:-1] or path.name in ("README.md", "CONTEXT.md")


def old_text(root: pathlib.Path, path: pathlib.Path, base: str) -> str:
    """The file at the commit `base`; empty when `base` is empty or the file did not exist there."""
    if not base:
        return ""
    out = git("show", f"{base}:{path.relative_to(root).as_posix()}", cwd=root)
    return out.stdout if out.returncode == 0 else ""


def without_code(sentence: str) -> str:
    # Code and quoted text name a word; they do not use the word.
    return re.sub(r'`[^`]*`|"[^"]*"', "…", sentence)


def marker_counts(text: str) -> Counter[str]:
    """How often each marker "Proposal" or "Decision" occurs in the text, outside code and quotes."""
    return Counter(m.group(0) for _, unit in text_units(text) for s in split_sentences(unit)
                   for m in MARKER.finditer(without_code(s)))


def is_new_marker(marker: re.Match[str], old: Counter[str], new: Counter[str]) -> bool:
    date = MARKER_DATE.search(marker.group(1) or "")
    if date:
        return date.group(0) >= SIGNED_FROM
    return new[marker.group(0)] > old[marker.group(0)]


def short_names(root: pathlib.Path) -> set[str]:
    """The short names in the first column of the table of the section "Short names" of SHORT_NAMES_DOC."""
    doc = root / SHORT_NAMES_DOC
    text = doc.read_text(encoding="utf-8") if doc.exists() else ""
    section = re.search(r"^## Short names\n(.*?)(?=^## |\Z)", text, flags=re.S | re.M)
    return set(re.findall(r"^\|\s*([A-Z]{2,4})\s*\|", section.group(1), flags=re.M)) if section else set()


def check_words(root: pathlib.Path, md_files: list[pathlib.Path], check_all: bool) -> int:
    warnings = 0
    names = short_names(root)
    # Without origin/develop, `merge_base` is empty and every sentence and every marker counts as new.
    merge_base = git("merge-base", "origin/develop", "HEAD", cwd=root).stdout.strip()
    for f in (p for p in md_files if in_rule_scope(root, p)):
        content = f.read_text(encoding="utf-8")
        before = old_text(root, f, merge_base)
        # --all treats every sentence as new; the age of a marker still comes from the merge base.
        old = set() if check_all else {s for _, unit in text_units(before) for s in split_sentences(unit)}
        old_markers, new_markers = marker_counts(before), marker_counts(content)
        for kind, unit in text_units(content):
            if unit.startswith("_Avoid_"):
                continue
            if kind == "row start" and re.match(r"(?:same|as before|ditto)\b", unit, re.I):
                warn("ROW", root, f, unit)
                warnings += 1
            for sentence in split_sentences(unit):
                if sentence in old:
                    continue
                bare = without_code(sentence)
                for label, pattern in WORD_RULES:
                    for match in pattern.finditer(bare):
                        context = bare[max(0, match.start() - 40):match.end() + 40]
                        warn(f'{label} "{match.group(0)}"', root, f, context)
                        warnings += 1
                for match in MARKER.finditer(bare):
                    signed = set(re.findall(r"\b[A-Z]{2,4}\b", match.group(1) or "")) & names
                    if not signed and is_new_marker(match, old_markers, new_markers):
                        warn(f'UNSIGNED "{match.group(0)}"', root, f, bare[match.start():match.end() + 60])
                        warnings += 1
        for block in re.findall(r"```mermaid\n(.*?)```", content, flags=re.S):
            for line in block.splitlines():
                if CROWS_FOOT.search(line) or WORD_CARDINALITY.search(line):
                    warn("CARDINALITY", root, f, line.strip())
                    warnings += 1
    return warnings


def changed_md(root: pathlib.Path) -> list[pathlib.Path]:
    names = set()
    for args in (["diff", "--name-only", "origin/develop...HEAD"], ["diff", "--name-only", "HEAD"],
                 ["ls-files", "--others", "--exclude-standard"]):
        names |= set(git(*args, cwd=root).stdout.split())
    return [root / n for n in sorted(names) if n.endswith(".md") and (root / n).exists()]


def chrome_config(tmp: str) -> pathlib.Path | None:
    path = os.environ.get("CHROME_PATH") or next(
        (c for c in CHROME_CANDIDATES if os.path.exists(c) or shutil.which(c)), None)
    if not path:
        return None
    conf = pathlib.Path(tmp) / "puppeteer.json"
    conf.write_text(json.dumps({"executablePath": shutil.which(path) or path, "args": ["--no-sandbox"]}))
    return conf


def check_mermaid(root: pathlib.Path, md_files: list[pathlib.Path]) -> tuple[int, int]:
    errors, unchecked, conf = 0, 0, os.environ.get("PUPPETEER_CONFIG")
    # which() also finds mmdc.cmd, the npm launcher on Windows; subprocess alone does not.
    mmdc = shutil.which("mmdc")
    with tempfile.TemporaryDirectory() as tmp:
        for f in md_files:
            blocks = re.findall(r"```mermaid\n(.*?)```", f.read_text(encoding="utf-8"), flags=re.S)
            for i, block in enumerate(blocks, 1):
                if not mmdc:
                    print("NOT CHECKED   mmdc is not installed; Mermaid blocks are not parsed")
                    return errors, 1
                src, out = pathlib.Path(tmp) / "d.mmd", pathlib.Path(tmp) / "d.svg"
                src.write_text(block, encoding="utf-8")
                for attempt in (0, 1):
                    cmd = [mmdc, "-q"] + (["-p", str(conf)] if conf else []) + ["-i", str(src), "-o", str(out)]
                    r = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8",
                                       errors="replace", timeout=120)
                    if r.returncode == 0 or SYNTAX_ERROR.search(r.stderr):
                        break
                    if attempt == 0 and not conf:  # mmdc found no Chrome: retry with an installed Chrome
                        conf = chrome_config(tmp)
                        if conf:
                            continue
                    break
                if r.returncode == 0:
                    continue
                if SYNTAX_ERROR.search(r.stderr):
                    reason = next(line for line in r.stderr.splitlines() if SYNTAX_ERROR.search(line))
                    print(f"MERMAID FAIL  {f.relative_to(root)} block {i}: {reason.strip()}")
                    errors += 1
                else:
                    print(f"NOT CHECKED   {f.relative_to(root)} block {i}: mmdc cannot start (set CHROME_PATH)")
                    unchecked += 1
    return errors, unchecked


def main() -> None:
    # Without this, piped output on Windows uses cp1252 and cannot print characters such as ∅.
    sys.stdout.reconfigure(encoding="utf-8")
    ap = argparse.ArgumentParser()
    ap.add_argument("--changed", action="store_true")
    ap.add_argument("--all", action="store_true")
    ap.add_argument("--skip-mermaid", action="store_true")
    ap.add_argument("--strict", action="store_true", help="NOT CHECKED is an error")
    args = ap.parse_args()
    root = find_root()
    files = repo_files(root)
    md_files = [p for p in files if p.suffix == ".md"]
    modules = module_dirs(root, files)
    human = [root / h for h in HUMAN_FILES if (root / h).exists()]
    for m in modules:
        human += [p for p in (m / "README.md", *sorted((m / "docs").glob("*.md"))) if p.exists()]
    errors = (check_links(root, md_files) + check_modules(root, modules) + check_names(root, md_files)
              + check_module_diagram(root, modules))
    warnings = check_sentences(root, human) + check_words(root, md_files, args.all)
    if not args.skip_mermaid:
        e, unchecked = check_mermaid(root, changed_md(root) if args.changed else md_files)
        errors += e + (unchecked if args.strict else 0)
        warnings += 0 if args.strict else unchecked
    print(f"\n{errors} error(s), {warnings} warning(s)")
    sys.exit(1 if errors else 0)


if __name__ == "__main__":
    main()
