
package com.logmytravel.data.authentication

import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.AuthenticationError
import com.logmytravel.core.identity.UserSession
import com.logmytravel.domain.service.BackendAuthenticationResult
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class HttpAuthenticationBackendTest {
    private companion object {
        const val BASE_URL = "https://api.logmytravel.com"
        const val USER_ID = "11111111-1111-1111-1111-111111111111"
        const val TENANT_ID = "22222222-2222-2222-2222-222222222222"
        const val TOKEN = "test-id-token"

        val JSON_HEADERS =
            headersOf(
                HttpHeaders.ContentType,
                "application/json",
            )
    }

    private fun createBackend(
        handler: suspend io.ktor.client.engine.mock.MockRequestHandleScope.(
            io.ktor.client.request.HttpRequestData,
        ) -> io.ktor.client.request.HttpResponseData,
    ): HttpAuthenticationBackend {
        val engine = MockEngine(handler)
        val client = AuthenticationHttpClientFactory.create(engine)

        return HttpAuthenticationBackend(client, BASE_URL)
    }

    @Test
    fun authenticate_returnsValidSession() =
        runTest {
            val backend =
                createBackend { request ->
                    assertEquals(
                        "$BASE_URL/v1/auth/session",
                        request.url.toString(),
                    )

                    respond(
                        content =
                            """
                            {
                                "userId": "$USER_ID",
                                "tenantId": "$TENANT_ID",
                                "accountType": "INDIVIDUAL"
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.authenticate(TOKEN)

            assertEquals(
                BackendAuthenticationResult.Success(
                    UserSession(
                        USER_ID,
                        TENANT_ID,
                        AccountType.INDIVIDUAL,
                    ),
                ),
                result,
            )
        }

    @Test
    fun selectTenant_usesCorrectEndpoint() =
        runTest {
            val backend =
                createBackend { request ->
                    assertEquals(
                        "$BASE_URL/v1/auth/tenant",
                        request.url.toString(),
                    )

                    respond(
                        content =
                            """
                            {
                                "userId": "$USER_ID",
                                "tenantId": "$TENANT_ID",
                                "accountType": "CORPORATE"
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.selectTenant(TOKEN, TENANT_ID)

            assertEquals(
                BackendAuthenticationResult.Success(
                    UserSession(
                        USER_ID,
                        TENANT_ID,
                        AccountType.CORPORATE,
                    ),
                ),
                result,
            )
        }

    @Test
    fun authenticate_mapsUnauthorizedToSessionExpired() =
        runTest {
            val backend =
                createBackend {
                    respond(
                        content = """{"code":"SESSION_EXPIRED"}""",
                        status = HttpStatusCode.Unauthorized,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.authenticate(TOKEN)

            assertEquals(
                BackendAuthenticationResult.Failure(
                    AuthenticationError.SESSION_EXPIRED,
                ),
                result,
            )
        }

    @Test
    fun selectTenant_mapsForbiddenToAccessDenied() =
        runTest {
            val backend =
                createBackend {
                    respond(
                        content = """{"code":"TENANT_ACCESS_DENIED"}""",
                        status = HttpStatusCode.Forbidden,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.selectTenant(TOKEN, TENANT_ID)

            assertEquals(
                BackendAuthenticationResult.Failure(
                    AuthenticationError.TENANT_ACCESS_DENIED,
                ),
                result,
            )
        }

    @Test
    fun authenticate_mapsUnknownErrorUsingHttpStatus() =
        runTest {
            val backend =
                createBackend {
                    respond(
                        content = """{"code":"UNKNOWN_BACKEND_ERROR"}""",
                        status = HttpStatusCode.BadRequest,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.authenticate(TOKEN)

            assertEquals(
                BackendAuthenticationResult.Failure(
                    AuthenticationError.UNKNOWN_ERROR,
                ),
                result,
            )
        }

    @Test
    fun authenticate_rejectsInvalidSession() =
        runTest {
            val backend =
                createBackend {
                    respond(
                        content =
                            """
                            {
                                "userId": "",
                                "tenantId": "$TENANT_ID",
                                "accountType": "INDIVIDUAL"
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.authenticate(TOKEN)

            assertEquals(
                BackendAuthenticationResult.Failure(
                    AuthenticationError.INVALID_SESSION,
                ),
                result,
            )
        }

    @Test
    fun authenticate_rejectsUnknownAccountType() =
        runTest {
            val backend =
                createBackend {
                    respond(
                        content =
                            """
                            {
                                "userId": "$USER_ID",
                                "tenantId": "$TENANT_ID",
                                "accountType": "UNKNOWN"
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.authenticate(TOKEN)

            assertEquals(
                BackendAuthenticationResult.Failure(
                    AuthenticationError.INVALID_SESSION,
                ),
                result,
            )
        }

    @Test
    fun authenticate_mapsMalformedResponseToInvalidSession() =
        runTest {
            val backend =
                createBackend {
                    respond(
                        content = """{"userId":""",
                        status = HttpStatusCode.OK,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.authenticate(TOKEN)

            assertIs<BackendAuthenticationResult.Failure>(result)
            assertEquals(
                AuthenticationError.INVALID_SESSION,
                result.error,
            )
        }

    @Test
    fun authenticate_mapsServerErrorToNetworkError() =
        runTest {
            val backend =
                createBackend {
                    respond(
                        content = """{"code":"NETWORK_ERROR"}""",
                        status = HttpStatusCode.ServiceUnavailable,
                        headers = JSON_HEADERS,
                    )
                }

            val result = backend.authenticate(TOKEN)

            assertEquals(
                BackendAuthenticationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                ),
                result,
            )
        }
}
