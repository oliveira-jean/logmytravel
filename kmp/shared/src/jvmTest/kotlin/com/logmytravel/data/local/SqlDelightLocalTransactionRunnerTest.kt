
package com.logmytravel.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.logmytravel.database.LogMyTravelDatabase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SqlDelightLocalTransactionRunnerTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: LogMyTravelDatabase
    private lateinit var transactionRunner: SqlDelightLocalTransactionRunner

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)

        LogMyTravelDatabase.Schema.create(driver).value

        database = LogMyTravelDatabase(driver)
        transactionRunner = SqlDelightLocalTransactionRunner(database)
    }

    @AfterTest
    fun teardown() {
        driver.close()
    }

    @Test
    fun shouldCommitTransactionWhenBlockSucceeds() {
        val result = transactionRunner.transaction {
            database.vehicleQueries.insertVehicle(
                id = "11111111-1111-1111-1111-111111111111",
                tenant_id = "22222222-2222-2222-2222-222222222222",
                model = "Toyota Corolla",
                plate = "ABC1D23",
                created_at = 1000L,
                updated_at = 1000L
            )

            "COMMITTED"
        }

        assertEquals("COMMITTED", result)

        val vehicle = database.vehicleQueries.selectById(
            id = "11111111-1111-1111-1111-111111111111",
            tenant_id = "22222222-2222-2222-2222-222222222222"
        ).executeAsOneOrNull()

        assertEquals("Toyota Corolla", vehicle?.model)
    }

    @Test
    fun shouldRollbackTransactionWhenBlockThrowsException() {
        assertFailsWith<IllegalStateException> {
            transactionRunner.transaction {
                database.vehicleQueries.insertVehicle(
                    id = "11111111-1111-1111-1111-111111111111",
                    tenant_id = "22222222-2222-2222-2222-222222222222",
                    model = "Toyota Corolla",
                    plate = "ABC1D23",
                    created_at = 1000L,
                    updated_at = 1000L
                )

                throw IllegalStateException("Simulated failure")
            }
        }

        val vehicle = database.vehicleQueries.selectById(
            id = "11111111-1111-1111-1111-111111111111",
            tenant_id = "22222222-2222-2222-2222-222222222222"
        ).executeAsOneOrNull()

        assertEquals(null, vehicle)
    }
}
