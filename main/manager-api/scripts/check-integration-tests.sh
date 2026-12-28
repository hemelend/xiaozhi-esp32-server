#!/usr/bin/env bash
# Check those out. MySQL and Redis Is the integration test really gone?.
# If the guards slip, they jump.,CI It must be red.,You can't run half the way..
set -uo pipefail

REPORT_DIR="${1:-target/surefire-reports}"

WATCHED=(
  "xiaozhi.modules.agent.service.impl.AgentChatTimestampIntegrationTest"
  "xiaozhi.modules.device.DeviceTest"
  "xiaozhi.modules.model.service.impl.ModelConfigPersistenceTest"
  "xiaozhi.modules.sys.loginControllerTest"
)

if [ ! -d "$REPORT_DIR" ]; then
  echo "No test report directory found:$REPORT_DIR"
  exit 1
fi

missing=()
for class in "${WATCHED[@]}"; do
  count=0
  for report in "$REPORT_DIR"/TEST-*.xml; do
    [ -e "$report" ] || continue
    name=$(sed -n 's/.*<testsuite[^>]*name="\([^"]*\)".*/\1/p' "$report" | head -1)
    if [ "$name" = "$class" ]; then
      count=$(sed -n 's/.*<testsuite[^>]*tests="\([0-9]*\)".*/\1/p' "$report" | head -1)
      count=${count:-0}
      break
    fi
  done
  if [ "$count" -eq 0 ]; then
    missing+=("$class")
  else
    echo "OK  $class Run away. $count Article"
  fi
done

if [ ${#missing[@]} -ne 0 ]; then
  echo "None of these integration tests went away.:${missing[*]}"
  echo "Guards empty the doors.,Build must fail"
  exit 1
fi

echo "All the integration tests went through."
