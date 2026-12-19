#!/usr/bin/env bash
# Builds the connector image the way upstream's CI does: upstream's Dockerfile,
# the base image that metadata.yaml names, and the tar that distTar wrote.
#
#   ./gradlew :airbyte-integrations:connectors:source-mongodb-v2:distTar
#   airbyte-integrations/connectors/source-mongodb-v2/nodiskuse/build-image.sh --load --tag nodiskuse:test
#
# Every argument goes to `docker buildx build`.
set -euo pipefail

CONNECTOR_DIR=$(cd "$(dirname "$0")/.." && pwd)
ROOT=$(cd "${CONNECTOR_DIR}/../../.." && pwd)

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
revision=$(git -C "${ROOT}" rev-parse --short=8 HEAD)

docker buildx build \
  --file "${ROOT}/docker-images/Dockerfile.java-connector" \
  --build-arg "BASE_IMAGE=${base_image}" \
  --build-arg "CONNECTOR_NAME=source-mongodb-v2" \
  --label "io.airbyte.app=source-mongodb-v2" \
  --label "io.airbyte.version=${version}" \
  --label "io.airbyte.git-revision=${revision}" \
  --label "org.opencontainers.image.source=https://github.com/suzuki-yoshiyasu/airbyte" \
  --label "org.opencontainers.image.description=Modified copy of Airbyte source-mongodb-v2: the full-refresh find does not set allowDiskUse. Not an official Airbyte image." \
  --label "org.opencontainers.image.licenses=Elastic-2.0" \
  "$@" \
  "${CONNECTOR_DIR}"
