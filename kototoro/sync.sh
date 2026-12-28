#!/usr/bin/env bash
# Run only in a clean, disposable checkout. Only parser sources are imported.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
ref=${1:-master}
[[ "$ref" == master || "$ref" =~ ^[a-f0-9]{40}$ ]]
git fetch --quiet --no-tags --depth=1 https://github.com/Kotatsu-Redo/kotatsu-parsers-redo.git "$ref"
rev=$(git rev-parse FETCH_HEAD)
[[ "$ref" == master || "$rev" == "$ref" ]]
git diff --quiet HEAD -- src/main
git ls-tree -r "$rev" src/main | awk '$1!="100644" {exit 1}'
git restore --source="$rev" --staged --worktree -- src/main
file=src/main/kotlin/org/koitharu/kotatsu/parsers/site/ru/grouple/GroupleParser.kt
if git apply --check kototoro/Grouple.patch 2>/dev/null; then
    git apply --index kototoro/Grouple.patch
elif ! grep -Fq 'chapter.source.name != source.name' "$file"; then
    echo 'Grouple has changed. Review its redirect code before releasing.' >&2
    exit 1
fi
tree=$(git write-tree)
sources=$(git rev-parse "$tree:src/main")
echo "Upstream $rev, patched source tree $sources"
changed=false
if [[ "$sources" != "$(cat kototoro/sources.tree)" ]]; then changed=true; fi
printf 'revision=%s\nchanged=%s\nsources=%s\n' "$rev" "$changed" "$sources" >> "${GITHUB_OUTPUT:-/dev/stdout}"
