/* Copyright (c) 2026 Airbyte, Inc., all rights reserved. */
package io.airbyte.integrations.source.mongodb.discover

import com.mongodb.MongoCommandException
import com.mongodb.ServerAddress
import com.mongodb.client.MongoClient
import com.mongodb.client.MongoDatabase
import io.mockk.every
import io.mockk.mockk
import org.bson.BsonDocument
import org.bson.Document
import org.bson.conversions.Bson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/** A server that refuses the `listCollections` filter on `type`, as Amazon DocumentDB does. */
class MongoDbSourceMetadataQuerierUnsupportedFilterTest {
    @Test
    fun testUnsupportedTypeFilterKeepsEveryName() {
        val querier =
            querierRefusingTheTypeFilter(
                code = 303,
                message = "Field 'type' is currently not supported",
            )
        assertEquals(setOf("customers", "participants"), querier.authorizedCollections(DATABASE))
    }

    @Test
    fun testOtherErrorOfTheTypeFilterIsThrown() {
        val querier = querierRefusingTheTypeFilter(code = 303, message = "split horizon change")
        assertThrows(MongoCommandException::class.java) { querier.authorizedCollections(DATABASE) }
    }

    /** The unfiltered `listCollections` answers; the one with a filter fails as given. */
    private fun querierRefusingTheTypeFilter(
        code: Int,
        message: String,
    ): MongoDbSourceMetadataQuerier {
        val refusal =
            MongoCommandException(
                BsonDocument.parse("""{"ok": 0.0, "code": $code, "errmsg": "$message"}"""),
                ServerAddress(),
            )
        val database: MongoDatabase = mockk()
        every { database.runCommand(any<Bson>()) } answers
            {
                if (firstArg<Document>().containsKey("filter")) throw refusal
                Document.parse(COLLECTIONS)
            }
        val client: MongoClient = mockk()
        every { client.getDatabase(DATABASE) } returns database
        return MongoDbSourceMetadataQuerier(mockk(relaxed = true), client)
    }

    private companion object {
        const val DATABASE = "db"
        const val COLLECTIONS =
            """{"cursor": {"firstBatch": [{"name": "customers", "type": "collection"},
               {"name": "participants", "type": "collection"},
               {"name": "system.profile", "type": "collection"}]}, "ok": 1.0}"""
    }
}
