/* Copyright (c) 2026 Airbyte, Inc., all rights reserved. */
package io.airbyte.integrations.source.mongodb.read.cdc

import io.airbyte.cdk.StreamIdentifier
import io.airbyte.protocol.models.v0.StreamDescriptor
import org.bson.Document
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class MongoDbEnabledChangeStreamsTest {

    @Test
    fun testOnlyCollectionsNoEntryCoversAreMissing() {
        val streams = listOf(stream("shop", "orders"), stream("shop", "people"))
        fun missing(vararg enabled: Pair<String, String>): List<String> =
            MongoDbEnabledChangeStreams.missing(
                    enabled.map { (db, coll) ->
                        Document("database", db).append("collection", coll)
                    },
                    streams,
                )
                .map { it.name }

        Assertions.assertEquals(listOf("orders", "people"), missing())
        Assertions.assertEquals(listOf("people"), missing("shop" to "orders"))
        Assertions.assertEquals(listOf("people"), missing("shop" to "orders", "other" to "people"))
        Assertions.assertEquals(listOf("orders", "people"), missing("other" to ""))
        Assertions.assertEquals(emptyList<String>(), missing("shop" to ""))
        Assertions.assertEquals(emptyList<String>(), missing("" to ""))
    }

    private fun stream(namespace: String, name: String): StreamIdentifier =
        StreamIdentifier.from(StreamDescriptor().withNamespace(namespace).withName(name))
}
