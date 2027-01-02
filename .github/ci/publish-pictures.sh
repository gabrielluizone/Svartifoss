#!/bin/bash
# Puts the files of a folder on the screenshots branch: url, folder there, folder here, commit.
set -eu
url=$1; folder=$2; source=$3; sha=$4
[ -d "$source" ] || { echo "Nothing to publish"; exit 0; }
git config --global user.name "github-actions[bot]"
git config --global user.email "41898282+github-actions[bot]@users.noreply.github.com"
for attempt in $(seq 1 25); do
  rm -rf branch
  if git clone -q --depth 1 -b screenshots "$url" branch; then old=$(git -C branch rev-parse HEAD); else
    mkdir branch; git -C branch init -q -b screenshots; old=""; fi
  rm -rf "branch/$folder"; mkdir -p "branch/$folder"
  cp -r "$source"/. "branch/$folder/"
  echo "Taken from $sha" > "branch/$folder/SOURCE.txt"
  cd branch
  git checkout -q --orphan fresh
  git add -A
  git commit -q -m "Screenshots ($folder) of $sha"
  if [ -n "$old" ]; then lease="--force-with-lease=screenshots:$old"; else lease="--force"; fi
  if git push -q $lease "$url" fresh:screenshots; then exit 0; fi
  cd ..
  sleep $((RANDOM % 12 + 1))
done
exit 1
