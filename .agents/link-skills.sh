#!/bin/sh
# Recreates .claude/skills/* as symlinks into .agents/skills/*.
# .agents/skills is the source of truth; .claude/skills exists only so Claude Code finds the
# same skills. .claude/skills/ is gitignored: run this once after cloning, and again after a
# new skill is added.
set -eu

cd "$(dirname "$0")/.."
mkdir -p .claude/skills

for dir in .agents/skills/*/; do
    name=$(basename "$dir")
    link=".claude/skills/$name"
    if [ -L "$link" ]; then
        continue
    fi
    if [ -e "$link" ]; then
        echo "skipping $link: exists and is not a symlink" >&2
        continue
    fi
    ln -s "../../.agents/skills/$name" "$link"
    echo "linked $link -> .agents/skills/$name"
done
