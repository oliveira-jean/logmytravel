
package com.logmytravel.presentation.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logmytravel.core.identity.AuthenticationError
import com.logmytravel.core.identity.AuthenticationOperationResult
import com.logmytravel.core.identity.AuthenticationResult
import com.logmytravel.core.identity.SessionRestorationResult
import com.logmytravel.domain.repository.AuthenticationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

/**
 * Coordena a autenticação e mantém o estado
 * de apresentação da sessão do usuário.
 */
class AuthenticationViewModel(
    private val authenticationRepository: AuthenticationRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthenticationUiState())

    val uiState: StateFlow<AuthenticationUiState> =
        _uiState.asStateFlow()

    private val operationMutex = Mutex()

    init {
        restoreSession()
    }

    /**
     * Restaura a sessão antes de disponibilizar
     * o estado inicial da autenticação.
     */
    private fun restoreSession() {
        viewModelScope.launch {
            if (!operationMutex.tryLock()) return@launch

            try {
                when (
                    val result = authenticationRepository.restoreSession()
                ) {
                    is SessionRestorationResult.Success -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = result.session,
                                isLoading = false,
                                isOffline = false,
                                error = null,
                            )
                    }

                    is SessionRestorationResult.Offline -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = result.session,
                                isLoading = false,
                                isOffline = true,
                                error = null,
                            )
                    }

                    SessionRestorationResult.NoSession -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = null,
                                isLoading = false,
                                isOffline = false,
                                error = null,
                            )
                    }

                    is SessionRestorationResult.Failure -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = null,
                                isLoading = false,
                                isOffline = false,
                                error = errorMessage(result.error),
                            )
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value =
                    _uiState.value.copy(
                        session = null,
                        isLoading = false,
                        isOffline = false,
                        error = "Não foi possível restaurar a sessão.",
                    )
            } finally {
                operationMutex.unlock()
            }
        }
    }

    /**
     * Realiza o login do usuário.
     */
    fun signIn(
        email: String,
        password: String,
    ) {
        viewModelScope.launch {
            if (!operationMutex.tryLock()) return@launch

            try {
                _uiState.value =
                    _uiState.value.copy(
                        isLoading = true,
                        error = null,
                    )

                when (
                    val result =
                        authenticationRepository.signIn(
                            email = email,
                            password = password,
                        )
                ) {
                    is AuthenticationResult.Success -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = result.session,
                                isLoading = false,
                                isOffline = false,
                                error = null,
                            )
                    }

                    is AuthenticationResult.Failure -> {
                        _uiState.value =
                            _uiState.value.copy(
                                isLoading = false,
                                error = errorMessage(result.error),
                            )
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value =
                    _uiState.value.copy(
                        isLoading = false,
                        error = "Não foi possível realizar o login.",
                    )
            } finally {
                operationMutex.unlock()
            }
        }
    }

    /**
     * Encerra a sessão local e solicita logout
     * ao provedor de identidade.
     */
    fun signOut() {
        viewModelScope.launch {
            if (!operationMutex.tryLock()) return@launch

            try {
                _uiState.value =
                    _uiState.value.copy(
                        isLoading = true,
                        error = null,
                    )

                when (
                    val result = authenticationRepository.signOut()
                ) {
                    is AuthenticationOperationResult.Success -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = null,
                                isLoading = false,
                                isOffline = false,
                                error = null,
                            )
                    }

                    is AuthenticationOperationResult.Failure -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = null,
                                isLoading = false,
                                isOffline = false,
                                error = errorMessage(result.error),
                            )
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value =
                    _uiState.value.copy(
                        session = null,
                        isLoading = false,
                        isOffline = false,
                        error = "Não foi possível encerrar a sessão.",
                    )
            } finally {
                operationMutex.unlock()
            }
        }
    }

    /**
     * Solicita ao backend a troca do tenant ativo.
     */
    fun selectTenant(tenantId: String) {
        viewModelScope.launch {
            if (!operationMutex.tryLock()) return@launch

            try {
                _uiState.value =
                    _uiState.value.copy(
                        isLoading = true,
                        error = null,
                    )

                when (
                    val result =
                        authenticationRepository.selectTenant(
                            tenantId = tenantId,
                        )
                ) {
                    is AuthenticationResult.Success -> {
                        _uiState.value =
                            _uiState.value.copy(
                                session = result.session,
                                isLoading = false,
                                isOffline = false,
                                error = null,
                            )
                    }

                    is AuthenticationResult.Failure -> {
                        _uiState.value =
                            _uiState.value.copy(
                                isLoading = false,
                                error = errorMessage(result.error),
                            )
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value =
                    _uiState.value.copy(
                        isLoading = false,
                        error = "Não foi possível trocar o ambiente.",
                    )
            } finally {
                operationMutex.unlock()
            }
        }
    }

    /**
     * Converte erros de autenticação em mensagens
     * compreensíveis para o usuário.
     */
    private fun errorMessage(error: AuthenticationError): String =
        when (error) {
            AuthenticationError.INVALID_CREDENTIALS -> {
                "E-mail ou senha inválidos."
            }

            AuthenticationError.USER_NOT_FOUND -> {
                "Usuário não encontrado."
            }

            AuthenticationError.ACCOUNT_DISABLED -> {
                "Esta conta está desativada."
            }

            AuthenticationError.EMAIL_NOT_VERIFIED -> {
                "O e-mail ainda não foi verificado."
            }

            AuthenticationError.NETWORK_ERROR -> {
                "Falha de conexão. Verifique sua internet."
            }

            AuthenticationError.SESSION_EXPIRED -> {
                "Sua sessão expirou. Entre novamente."
            }

            AuthenticationError.TENANT_ACCESS_DENIED -> {
                "Você não possui acesso a este ambiente."
            }

            AuthenticationError.TOO_MANY_REQUESTS -> {
                "Muitas tentativas. Aguarde e tente novamente."
            }

            AuthenticationError.INVALID_SESSION -> {
                "A sessão recebida é inválida. Entre novamente."
            }

            AuthenticationError.UNKNOWN_ERROR -> {
                "Ocorreu um erro inesperado."
            }
        }
}
