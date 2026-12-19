# source-mongodb-v2 without allowDiskUse on find

This branch holds Airbyte's `source-mongodb-v2` connector with one change: the full-refresh `find` does not set `allowDiskUse`.

> **Modified software.** This is a modified copy of the Airbyte connector.
> It is not an official Airbyte image, and Airbyte does not support it.
> See [NOTICE.md](../src/dist/nodiskuse/NOTICE.md).

## Why

Amazon DocumentDB rejects `allowDiskUse` on the `find` command:

```text
Command failed with error 303: 'Field 'allowDiskUse' is currently not supported'
```

The official connector sets the option on every full-refresh read, so a sync from DocumentDB fails before it reads a document.
Issue 51031 of airbytehq/airbyte reports the same failure.
The [DocumentDB documentation](https://docs.aws.amazon.com/documentdb/latest/developerguide/functional-differences.html) says that `find` does not support the option.

The read sorts by `_id` only, and the `_id` index serves that sort.
The connector's aggregation queries still set `allowDiskUse`, because DocumentDB accepts it there.

## Image

```text
ghcr.io/suzuki-yoshiyasu/source-mongodb-v2-nodiskuse:2.0.7-nodiskuse.1
```

The image is built from upstream version 2.0.7 for `linux/amd64` and `linux/arm64`.
A tag has the form `<upstream version>-nodiskuse.<build number>`.

## Use the image in Airbyte

1. In Airbyte, go to **Settings** > **Sources** > **New connector** > **Add a new Docker connector**.
2. Enter a name, the repository `ghcr.io/suzuki-yoshiyasu/source-mongodb-v2-nodiskuse`, and the tag.
3. Create a source that uses the new connector.
4. In the connection, select a **Full refresh** sync mode for every stream.

## Status

| Sync mode | Status |
|---|---|
| Full refresh | The `find` no longer carries `allowDiskUse`. Tested against MongoDB 7. Not yet confirmed against DocumentDB. |
| Incremental (CDC) | Unchanged from upstream. Against DocumentDB, upstream 2.0.7 failed while it parsed the resume token (`Expected canonical type equal to 130, but found 1`). |

## What this branch changes

The branch starts at upstream commit `d0910bdedf9c`, the commit that upstream built version 2.0.7 from. It adds two commits.

| Commit | Content |
|---|---|
| `fix(source-mongodb-v2): do not set allowDiskUse on the full-refresh find` | Removes the two `.allowDiskUse(true)` calls in `MongoDbInitialLoadRecordIterator`, and the test stubs for them. |
| `chore(source-mongodb-v2): build and publish the nodiskuse image from this branch` | Adds this directory, the notice that goes into the image, and one workflow. Removes upstream's workflows from this branch. |

## How the image is built

The [workflow](../../../../.github/workflows/source-mongodb-v2-nodiskuse.yml) builds the connector with upstream's Gradle build.

1. `./gradlew :airbyte-integrations:connectors:source-mongodb-v2:test` runs the connector's unit tests.
2. `./gradlew :airbyte-integrations:connectors:source-mongodb-v2:installDist` builds the connector into a directory under `build/install`.
3. [build-image.sh](build-image.sh) copies that directory onto the base image that `metadata.yaml` names. It uses the [Dockerfile](Dockerfile) of this directory.

Upstream's `docker-images/Dockerfile.java-connector` is not used. With this base image it fails, because the base image runs as a user that cannot remove the tar that the Dockerfile copies in.

Gradle copies `src/dist/nodiskuse/` into the application, so the image holds it as `/airbyte/nodiskuse/`. That directory holds the notice of modification and the license.

## Test

```sh
./gradlew :airbyte-integrations:connectors:source-mongodb-v2:installDist
airbyte-integrations/connectors/source-mongodb-v2/nodiskuse/build-image.sh --load --tag nodiskuse:test
airbyte-integrations/connectors/source-mongodb-v2/nodiskuse/wire-test.sh nodiskuse:test
```

[wire-test.sh](wire-test.sh) starts MongoDB 7 with the profiler on, so the server records every command it receives.
It runs a full-refresh sync with the upstream image and with the image of this branch, then reads the profiler.

```text
upstream: 250 records, 2 finds, 2 with allowDiskUse
patched, schema enforced: 250 records, 2 finds, 0 with allowDiskUse
patched, schemaless: 250 records, 2 finds, 0 with allowDiskUse
PASS
```

The upstream run shows that the test can see the option. The patched runs show that the option is gone and that every document is still read.
The test also checks that the files of the image have the same names, modes and owners as in the upstream image.

## Publish

Push a tag of the form `<upstream version>-nodiskuse.<build number>`, such as `2.0.7-nodiskuse.2`.
The workflow tests the build, pushes the image to GHCR, and tests the pushed image.

## Move to another upstream version

1. Find the upstream commit that built the new version. The `io.airbyte.git-revision` label of the official image names it.
2. Create a branch at that commit. Its name must start with `suzuki-yoshiyasu/source-mongodb-v2-nodiskuse`.
3. Cherry-pick the `fix` commit of this branch.
4. Bring over the rest of this branch, and commit:

   ```sh
   git rm -r -q .github/workflows
   git checkout suzuki-yoshiyasu/source-mongodb-v2-nodiskuse -- \
     .github/workflows/source-mongodb-v2-nodiskuse.yml \
     airbyte-integrations/connectors/source-mongodb-v2/nodiskuse \
     airbyte-integrations/connectors/source-mongodb-v2/src/dist/nodiskuse
   ```

5. Push the branch, wait for the workflow, then push the tag.

## License

Elastic License 2.0, the license of the upstream connector. See the `LICENSE` file at the root of the repository.
