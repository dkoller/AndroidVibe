#!/usr/bin/env bash
# Waits for the GitHub Actions "Build" run of one commit ON ONE BRANCH and prints "<run id> <conclusion>".
# Exit code: 0 = success, 1 = failure/cancelled, 2 = timed out or bad usage.
#
#   dev/wait-run.sh <branch> <sha> [timeout-seconds, default 900]
#
# Why the branch matters: after fast-forwarding main to a loop branch, the same commit has TWO runs
# (the branch's and main's). Asking by commit alone returns the branch run that already passed,
# so a failing main run (the one that publishes the APK) would go unnoticed.
set -euo pipefail
branch=${1:?branch}; sha=${2:?sha}; timeout=${3:-900}
repo=${REPO:-dkoller/AndroidVibe}
deadline=$((SECONDS + timeout))
while (( SECONDS < deadline )); do
  line=$(gh api "repos/$repo/actions/runs?branch=$branch&head_sha=$sha&per_page=1" \
    --jq '.workflow_runs[0] // empty | "\(.id) \(.status) \(.conclusion)"') || { sleep 20; continue; } # API blip: retry
  if [[ -n "$line" ]]; then
    read -r id status conclusion <<<"$line"
    if [[ "$status" == completed ]]; then
      echo "$id $conclusion"
      [[ "$conclusion" == success ]] && exit 0 || exit 1
    fi
  fi
  sleep 20
done
echo "timeout: no completed run for $sha on $branch after ${timeout}s"
exit 2
