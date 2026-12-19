# The connector image: the base image that metadata.yaml names, plus the
# application that `./gradlew ...:installDist` wrote. build-image.sh passes
# that application directory as the build context.
#
# Upstream's docker-images/Dockerfile.java-connector fails with this base
# image: the base image runs as a user that cannot remove the tar that the
# Dockerfile copies in. This file gives the same result and needs no RUN step,
# so the arm64 image builds without emulation.
ARG BASE_IMAGE
FROM ${BASE_IMAGE} AS base

FROM ${BASE_IMAGE}

# The base image holds the two launch scripts without the execute bit.
# Copy them over themselves with the mode they have in the official image.
COPY --from=base --chown=airbyte:airbyte --chmod=711 /airbyte/base.sh /airbyte/javabase.sh /airbyte/

ENV APPLICATION=source-mongodb-v2
COPY --chown=airbyte:airbyte . /airbyte/

USER airbyte
ENTRYPOINT ["/airbyte/base.sh"]
