/* Copyright (c) 2026 Airbyte, Inc., all rights reserved. */
package io.airbyte.integrations.source.mongodb.read.cdc

import com.mongodb.MongoCommandException
import com.mongodb.client.MongoClient
import io.airbyte.cdk.ConfigErrorException
import io.airbyte.cdk.StreamIdentifier
import io.github.oshai.kotlinlogging.KotlinLogging
import org.bson.Document

private val log = KotlinLogging.logger {}

/**
 * Amazon DocumentDB records the changes of a collection only once its change stream is enabled. A
 * change stream on the database opens all the same and stays silent about the others, so a sync
 * would succeed while missing their changes.
 */
object MongoDbEnabledChangeStreams {
    /** Unrecognized pipeline stage: MongoDB, where every collection has a change stream. */
    private const val UNRECOGNIZED_STAGE = 40324

    /** Fails when the server lists its enabled change streams and one of [streams] has none. */
    fun require(client: MongoClient, streams: Collection<StreamIdentifier>) {
        if (streams.isEmpty()) return
        val enabled: List<Document> =
            try {
                client
                    .getDatabase("admin")
                    .aggregate(listOf(Document("\$listChangeStreams", 1)))
                    .toList()
            } catch (e: MongoCommandException) {
                if (e.errorCode != UNRECOGNIZED_STAGE) {
                    log.warn {
                        "Could not list the enabled change streams (${e.message}). If one of the " +
                            "selected collections has none, its changes are missed silently."
                    }
                }
                return
            }
        val missing: List<StreamIdentifier> = missing(enabled, streams)
        if (missing.isNotEmpty()) {
            throw ConfigErrorException(
                "Change streams are not enabled for " +
                    "${missing.joinToString(", ") { "${it.namespace}.${it.name}" }}, so their " +
                    "changes would be missed. Enable them with the modifyChangeStreams command, " +
                    "then clear the connection and sync again.",
            )
        }
        log.info { "Change streams are enabled for all ${streams.size} selected collection(s)." }
    }

    /** The [streams] no entry of [enabled] covers; an empty name in an entry stands for all. */
    fun missing(
        enabled: Collection<Document>,
        streams: Collection<StreamIdentifier>,
    ): List<StreamIdentifier> =
        streams.filterNot { stream ->
            enabled.any {
                it.getString("database") in setOf("", stream.namespace) &&
                    it.getString("collection") in setOf("", stream.name)
            }
        }
}
