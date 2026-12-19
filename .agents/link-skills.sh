#!/bin/sh
# Recreates .claude/skills/* as links into .agents/skills/*.
# .agents/skills is the source of truth; .claude/skills exists only so Claude Code finds the
# same skills. .claude/skills/ is gitignored: run this once after cloning, and again after a
# new skill is added.
set -eu

cd "$(dirname "$0")/.."
mkdir -p .claude/skills

case "$(uname -s)" in
    MINGW* | MSYS* | CYGWIN*) windows=true ;;
    *) windows=false ;;
esac

for dir in .agents/skills/*/; do
    name=$(basename "$dir")
    link=".claude/skills/$name"
    # Git Bash reports a junction as a symlink too, so this also skips junctions.
    if [ -L "$link" ]; then
        continue
    fi
    if [ -e "$link" ]; then
        echo "skipping $link: exists and is not a link" >&2
        continue
    fi
    if [ "$windows" = false ]; then
        ln -s "../../.agents/skills/$name" "$link"
        echo "linked $link -> .agents/skills/$name"
    elif MSYS="${MSYS:-} winsymlinks:nativestrict" CYGWIN="${CYGWIN:-} winsymlinks:nativestrict" \
        ln -s "../../.agents/skills/$name" "$link" 2>/dev/null; then
        echo "linked $link -> .agents/skills/$name"
    else
        # mklink resolves the relative target from the repo root and stores it as absolute.
        win_link=$(printf '%s' "$link" | tr '/' '\\')
        win_target=$(printf '%s' ".agents/skills/$name" | tr '/' '\\')
        MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL='*' cmd /c mklink /J "$win_link" "$win_target" >/dev/null
        echo "linked $link -> .agents/skills/$name (junction)"
    fi
done
