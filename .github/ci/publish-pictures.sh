#!/bin/bash
# Puts the files of a folder on a branch of their own: url, branch, folder here, commit.
set -eu
url=$1; branch=$2; source=$3; sha=$4
[ -d "$source" ] || { echo "Nothing to publish"; exit 0; }
git config --global user.name "github-actions[bot]"
git config --global user.email "41898282+github-actions[bot]@users.noreply.github.com"
rm -rf /tmp/results; mkdir /tmp/results
cp -r "$source"/. /tmp/results/
cd /tmp/results
echo "Taken from $sha" > SOURCE.txt
git init -q -b results .
git add -A
git commit -q -m "Results of $sha"
for attempt in 1 2 3 4 5; do
  if git push -q --force "$url" "results:refs/heads/$branch"; then exit 0; fi
  sleep $((attempt * 5))
done
exit 1
