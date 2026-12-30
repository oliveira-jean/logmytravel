package com.logmytravel.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.PersistedAuthenticationSession
import com.logmytravel.core.identity.UserSession
import com.logmytravel.database.LogMyTravelDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import java.sql.SQLException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SqlDelightAuthenticationSessionStoreTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: LogMyTravelDatabase
    private lateinit var store: SqlDelightAuthenticationSessionStore

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)

        LogMyTravelDatabase.Schema.create(driver).value

        database = LogMyTravelDatabase(driver)

        store =
            SqlDelightAuthenticationSessionStore(
                database = database,
                queryDispatcher = Dispatchers.Unconfined,
            )
    }

    @AfterTest
    fun teardown() {
        driver.close()
    }

    private fun createSession(accountType: AccountType = AccountType.INDIVIDUAL) =
        PersistedAuthenticationSession(
            session =
                UserSession(
                    userId = "11111111-1111-1111-1111-111111111111",
                    tenantId = "22222222-2222-2222-2222-222222222222",
                    accountType = accountType,
                ),
            lastValidatedAt = 1_735_689_600_000L,
        )

    @Test
    fun shouldReturnNullWhenNoSessionExists() =
        runTest {
            assertNull(store.observeSession().first())
        }

    @Test
    fun shouldSaveAndRestoreIndividualSession() =
        runTest {
            val session = createSession(AccountType.INDIVIDUAL)

            store.saveSession(session)

            assertEquals(session, store.observeSession().first())
        }

    @Test
    fun shouldSaveAndRestoreCorporateSession() =
        runTest {
            val session = createSession(AccountType.CORPORATE)

            store.saveSession(session)

            assertEquals(session, store.observeSession().first())
        }

    @Test
    fun shouldReplacePreviouslySavedSession() =
        runTest {
            val firstSession = createSession(AccountType.INDIVIDUAL)

            val secondSession =
                firstSession.copy(
                    session =
                        firstSession.session.copy(
                            tenantId = "33333333-3333-3333-3333-333333333333",
                            accountType = AccountType.CORPORATE,
                        ),
                    lastValidatedAt = 1_735_689_700_000L,
                )

            store.saveSession(firstSession)
            store.saveSession(secondSession)

            assertEquals(secondSession, store.observeSession().first())
        }

    @Test
    fun shouldClearPersistedSession() =
        runTest {
            store.saveSession(createSession())

            store.clearSession()

            assertNull(store.observeSession().first())
        }

    @Test
    fun shouldObserveSessionChanges() =
        runTest {
            val emissions = mutableListOf<PersistedAuthenticationSession?>()

            val job =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) {
                    store
                        .observeSession()
                        .take(3)
                        .toList(emissions)
                }

            runCurrent()

            assertEquals(1, emissions.size)
            assertNull(emissions[0])

            val session = createSession()

            store.saveSession(session)
            runCurrent()

            assertEquals(2, emissions.size)
            assertEquals(session, emissions[1])

            store.clearSession()
            runCurrent()

            assertEquals(3, emissions.size)
            assertNull(emissions[2])

            job.join()
        }

    @Test
    fun shouldRejectInvalidTimestamp() {
        val invalidSession =
            createSession().copy(
                lastValidatedAt = 0L,
            )

        assertFailsWith<IllegalArgumentException> {
            kotlinx.coroutines.runBlocking {
                store.saveSession(invalidSession)
            }
        }
    }

    @Test
    fun shouldRejectBlankUserId() {
        val invalidSession =
            createSession().copy(
                session = createSession().session.copy(userId = " "),
            )

        assertFailsWith<IllegalArgumentException> {
            kotlinx.coroutines.runBlocking {
                store.saveSession(invalidSession)
            }
        }
    }

    @Test
    fun shouldRejectBlankTenantId() {
        val invalidSession =
            createSession().copy(
                session = createSession().session.copy(tenantId = " "),
            )

        assertFailsWith<IllegalArgumentException> {
            kotlinx.coroutines.runBlocking {
                store.saveSession(invalidSession)
            }
        }
    }

    @Test
    fun shouldRejectInvalidAccountTypeAtDatabaseLevel() {
        assertFailsWith<SQLException> {
            driver.execute(
                identifier = null,
                sql = """
                    INSERT INTO authentication_session (
                        id,
                        user_id,
                        tenant_id,
                        account_type,
                        last_validated_at
                    )
                    VALUES (
                        1,
                        '11111111-1111-1111-1111-111111111111',
                        '22222222-2222-2222-2222-222222222222',
                        'INVALID',
                        1735689600000
                    )
                """.trimIndent(),
                parameters = 0,
                binders = null,
            )
        }
    }
}
