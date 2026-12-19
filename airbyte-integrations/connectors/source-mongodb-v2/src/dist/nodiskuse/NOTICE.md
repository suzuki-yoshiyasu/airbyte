# Notice of modification

This software is a modified copy of the Airbyte connector `source-mongodb-v2`.
It is not an official Airbyte image, and Airbyte does not support it.

- Original software: `docker.io/airbyte/source-mongodb-v2`, built from
  <https://github.com/airbytehq/airbyte>. Copyright (c) Airbyte, Inc.
- License: Elastic License 2.0. See `LICENSE` in this directory.
- Modification: in `MongoDbInitialLoadRecordIterator.buildNewQueryIterator`,
  the two `.allowDiskUse(true)` calls on the `find` query are removed.
- Source of the modification: branch `suzuki-yoshiyasu/source-mongodb-v2-nodiskuse`
  of <https://github.com/suzuki-yoshiyasu/airbyte>.
