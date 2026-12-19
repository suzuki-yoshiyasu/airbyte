#!/usr/bin/env bash
# Builds the connector image from the base image that metadata.yaml names and
# the application directory that installDist wrote.
#
#   ./gradlew :airbyte-integrations:connectors:source-mongodb-v2:installDist
#   airbyte-integrations/connectors/source-mongodb-v2/nodiskuse/build-image.sh --load --tag nodiskuse:test
#
# Every argument goes to `docker buildx build`.
set -euo pipefail

NODISKUSE_DIR=$(cd "$(dirname "$0")" && pwd)
CONNECTOR_DIR=$(dirname "${NODISKUSE_DIR}")
# installDist writes the application to build/install/<distribution name>.
launchers=("${CONNECTOR_DIR}"/build/install/*/bin/source-mongodb-v2)
[ -x "${launchers[0]}" ] || {
  echo "build-image.sh: ${CONNECTOR_DIR}/build/install holds no application. Run the installDist task first." >&2
  exit 1
}
APP_DIR=$(dirname "$(dirname "${launchers[0]}")")

metadata() {
  local value
  value=$(sed -n "s/^ *$1: *//p" "${CONNECTOR_DIR}/metadata.yaml")
  [ -n "${value}" ] || {
    echo "build-image.sh: metadata.yaml has no $1" >&2
    exit 1
  }
  echo "${value}"
}

base_image=$(metadata baseImage)
version=$(metadata dockerImageTag)
revision=$(git -C "${CONNECTOR_DIR}" rev-parse --short=8 HEAD)

docker buildx build \
  --file "${NODISKUSE_DIR}/Dockerfile" \
  --build-arg "BASE_IMAGE=${base_image}" \
  --label "io.airbyte.app=source-mongodb-v2" \
  --label "io.airbyte.version=${version}" \
  --label "io.airbyte.git-revision=${revision}" \
  --label "org.opencontainers.image.source=https://github.com/suzuki-yoshiyasu/airbyte" \
  --label "org.opencontainers.image.description=Modified copy of Airbyte source-mongodb-v2: the full-refresh find does not set allowDiskUse. Not an official Airbyte image." \
  --label "org.opencontainers.image.licenses=Elastic-2.0" \
  "$@" \
  "${APP_DIR}"
