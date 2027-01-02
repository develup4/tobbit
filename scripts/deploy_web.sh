#!/usr/bin/env bash
# web/ 을 gh-pages 브랜치 최상위에 그대로 올린다 (README 와 tools 는 빼고).
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
site=$(mktemp -d)
trap 'cd "$root"; git -C "$root" worktree remove --force "$site/repo" 2>/dev/null || true; rm -rf "$site"' EXIT
cd "$root"
node --test "tests/*.test.mjs" > /dev/null
git fetch -q origin gh-pages
git worktree add -q --detach "$site/repo" FETCH_HEAD
cd "$site/repo"
git rm -rq .
cp -r "$root"/web/{index.html,game.js,web.js,words.js,manifest.webmanifest,assets,icons} .
touch .nojekyll
git add -A
if git diff --cached --quiet; then echo "바뀐 내용이 없습니다."; exit 0; fi
git commit -qm "Deploy $(git -C "$root" rev-parse --short HEAD)"
git push origin HEAD:gh-pages
