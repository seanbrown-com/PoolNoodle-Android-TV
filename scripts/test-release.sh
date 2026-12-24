#!/usr/bin/env bash
# Exercise the release helper without touching any real branches, tags or credentials.
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/app"
cp get-version.sh create-release.sh "$tmp/"
cd "$tmp"
printf 'versionName "1.0.0"\nversionCode 160\n' > app/build.gradle
git init -q -b test
git config user.name Test
git config user.email test@example.invalid
git config commit.gpgsign false
git config tag.gpgsign false
git add .
git commit -qm initial

reject() {
  if ./create-release.sh "$1" >/dev/null 2>&1; then
    echo "Unexpectedly accepted $1" >&2
    exit 1
  fi
}

reject v1.0
reject 0.9.9
reject 1.00.0
./create-release.sh 1.0.0
[[ $(git rev-parse 'poolnoodle-tv-1.0.0^{}') == "$(git rev-parse HEAD)" ]]
reject 1.0.0
touch untracked
reject 1.0.1
rm untracked
./create-release.sh 1.0.1
[[ $(./get-version.sh) == 1.0.1 ]]
grep -qx 'versionCode 161' app/build.gradle
[[ $(git rev-parse 'poolnoodle-tv-1.0.1^{}') == "$(git rev-parse HEAD)" ]]
[[ -z $(git status --porcelain) ]]
