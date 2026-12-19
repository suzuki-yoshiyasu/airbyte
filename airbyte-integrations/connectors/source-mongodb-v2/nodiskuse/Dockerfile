# The connector image: the base image that metadata.yaml names, plus the
# application that `./gradlew ...:installDist` wrote. build-image.sh passes
# that application directory as the build context.
#
# Upstream's docker-images/Dockerfile.java-connector fails with this base
# image: the base image runs as a user that cannot remove the tar that the
# Dockerfile copies in. This file sets the same user, entrypoint and
# APPLICATION variable, and needs no RUN step.
ARG BASE_IMAGE
FROM ${BASE_IMAGE}

ENV APPLICATION=source-mongodb-v2
COPY --chown=airbyte:airbyte . /airbyte/

USER airbyte
ENTRYPOINT ["/airbyte/base.sh"]
