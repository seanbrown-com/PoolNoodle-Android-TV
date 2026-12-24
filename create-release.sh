#!/usr/bin/env bash
# Prepare a local release. Publishing requires an explicit git push.
set -euo pipefail
cd "$(dirname "$0")"
version=${1:-}
if [[ $# != 1 || ! "$version" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]]; then
  echo "Usage: $0 MAJOR.MINOR.PATCH" >&2
  exit 2
fi
tag="poolnoodle-tv-$version"
branch=$(git symbolic-ref --quiet --short HEAD)
if [[ -n $(git status --porcelain) ]] || git rev-parse --verify --quiet "refs/tags/$tag" >/dev/null; then
  echo "Use a clean branch and a new release tag." >&2
  exit 1
fi
current=$(./get-version.sh)
if [[ "$current" != "$version" ]]; then
  python3 - "$current" "$version" <<'PY'
from pathlib import Path
import re
import sys

current, target = sys.argv[1:]
if tuple(map(int, current.split("."))) >= tuple(map(int, target.split("."))):
    raise SystemExit("The release version must increase.")
path = Path("app/build.gradle")
source = path.read_text()
updated, count = re.subn(r'\bversionCode (\d+)', lambda m: f"versionCode {int(m[1]) + 1}", source)
if count != 1 or source.count(f'versionName "{current}"') != 1:
    raise SystemExit("Check versionCode and versionName in app/build.gradle.")
path.write_text(updated.replace(f'versionName "{current}"', f'versionName "{target}"'))
PY
  git commit -m "Release PoolNoodle TV v$version" -- app/build.gradle
fi
git tag -a "$tag" -m "PoolNoodle TV v$version"
printf 'Prepared %s. To start GitHub Actions, run\n' "$tag"
printf 'git push --atomic origin HEAD:refs/heads/%q refs/tags/%q\n' "$branch" "$tag"
