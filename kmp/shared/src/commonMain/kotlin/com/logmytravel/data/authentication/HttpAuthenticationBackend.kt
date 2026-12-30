
package com.logmytravel.data.authentication

import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.AuthenticationError
import com.logmytravel.core.identity.UserSession
import com.logmytravel.core.identity.UserSessionValidationResult
import com.logmytravel.core.identity.UserSessionValidator
import com.logmytravel.data.authentication.dto.AuthenticationErrorResponseDto
import com.logmytravel.data.authentication.dto.AuthenticationRequestDto
import com.logmytravel.data.authentication.dto.AuthenticationResponseDto
import com.logmytravel.data.authentication.dto.TenantSelectionRequestDto
import com.logmytravel.domain.service.AuthenticationBackend
import com.logmytravel.domain.service.BackendAuthenticationResult
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException

/**
 * Implementação HTTP do contrato AuthenticationBackend.
 *
 * O backend é responsável por validar o Firebase ID Token
 * e determinar a sessão autorizada do usuário.
 */
class HttpAuthenticationBackend(
    private val httpClient: HttpClient,
    baseUrl: String,
) : AuthenticationBackend {
    private val baseUrl = baseUrl.trimEnd('/')

    init {
        require(this.baseUrl.isNotBlank()) {
            "Backend base URL cannot be blank."
        }
    }

    override suspend fun authenticate(idToken: String): BackendAuthenticationResult =
        executeRequest {
            httpClient.post("$baseUrl/v1/auth/session") {
                contentType(ContentType.Application.Json)
                setBody(AuthenticationRequestDto(idToken))
            }
        }

    override suspend fun selectTenant(
        idToken: String,
        tenantId: String,
    ): BackendAuthenticationResult =
        executeRequest {
            httpClient.post("$baseUrl/v1/auth/tenant") {
                contentType(ContentType.Application.Json)
                setBody(
                    TenantSelectionRequestDto(
                        idToken = idToken,
                        tenantId = tenantId,
                    ),
                )
            }
        }

    private suspend fun executeRequest(request: suspend () -> io.ktor.client.statement.HttpResponse): BackendAuthenticationResult {
        // 1. Executa a requisição HTTP.
        // Falhas nesta etapa são classificadas como problemas de comunicação.
        val response =
            try {
                request()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                return BackendAuthenticationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                )
            }

        // 2. Trata respostas HTTP de erro.
        if (response.status.value !in 200..299) {
            return BackendAuthenticationResult.Failure(
                readBackendError(response),
            )
        }

        // 3. Interpreta a resposta de sucesso.
        // Qualquer falha de conversão indica resposta inválida.
        val dto =
            try {
                response.body<AuthenticationResponseDto>()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                return BackendAuthenticationResult.Failure(
                    AuthenticationError.INVALID_SESSION,
                )
            }

        // 4. Valida o tipo de conta.
        val accountType =
            try {
                AccountType.valueOf(dto.accountType)
            } catch (exception: IllegalArgumentException) {
                return BackendAuthenticationResult.Failure(
                    AuthenticationError.INVALID_SESSION,
                )
            }

        // 5. Constrói e valida a sessão.
        val session =
            UserSession(
                userId = dto.userId,
                tenantId = dto.tenantId,
                accountType = accountType,
            )

        return if (
            UserSessionValidator.validate(session) is
                UserSessionValidationResult.Valid
        ) {
            BackendAuthenticationResult.Success(session)
        } else {
            BackendAuthenticationResult.Failure(
                AuthenticationError.INVALID_SESSION,
            )
        }
    }

    private suspend fun readBackendError(response: io.ktor.client.statement.HttpResponse): AuthenticationError {
        val error =
            try {
                response.body<AuthenticationErrorResponseDto>()
            } catch (_: Exception) {
                return mapStatusCode(response.status)
            }

        return when (error.code) {
            "INVALID_CREDENTIALS" -> {
                AuthenticationError.INVALID_CREDENTIALS
            }

            "USER_NOT_FOUND" -> {
                AuthenticationError.USER_NOT_FOUND
            }

            "ACCOUNT_DISABLED" -> {
                AuthenticationError.ACCOUNT_DISABLED
            }

            "EMAIL_NOT_VERIFIED" -> {
                AuthenticationError.EMAIL_NOT_VERIFIED
            }

            "SESSION_EXPIRED" -> {
                AuthenticationError.SESSION_EXPIRED
            }

            "TENANT_ACCESS_DENIED" -> {
                AuthenticationError.TENANT_ACCESS_DENIED
            }

            "INVALID_SESSION" -> {
                AuthenticationError.INVALID_SESSION
            }

            "TOO_MANY_REQUESTS" -> {
                AuthenticationError.TOO_MANY_REQUESTS
            }

            "NETWORK_ERROR" -> {
                AuthenticationError.NETWORK_ERROR
            }

            else -> {
                mapStatusCode(response.status)
            }
        }
    }

    private fun mapStatusCode(status: HttpStatusCode): AuthenticationError =
        when (status.value) {
            401 -> AuthenticationError.SESSION_EXPIRED
            403 -> AuthenticationError.TENANT_ACCESS_DENIED
            404 -> AuthenticationError.USER_NOT_FOUND
            429 -> AuthenticationError.TOO_MANY_REQUESTS
            502, 503, 504 -> AuthenticationError.NETWORK_ERROR
            else -> AuthenticationError.UNKNOWN_ERROR
        }

}
