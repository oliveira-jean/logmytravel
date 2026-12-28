
package com.logmytravel.domain.validation

/**
 * Normalização e validação de placas brasileiras.
 *
 * Formatos aceitos:
 * Antigo:    ABC1234
 * Mercosul:  ABC1D23
 */
object VehiclePlateValidator {

    /**
     * Remove espaços e hífens e converte para maiúsculas.
     */
    fun normalize(plate: String): String {
        return plate
            .trim()
            .uppercase()
            .filterNot { it.isWhitespace() || it == '-' }
    }

    /**
     * Valida os padrões brasileiro antigo e Mercosul.
     */
    fun isValid(plate: String): Boolean {
        val normalized = normalize(plate)

        val oldFormat = Regex("^[A-Z]{3}[0-9]{4}$")
        val mercosulFormat = Regex("^[A-Z]{3}[0-9][A-Z][0-9]{2}$")

        return oldFormat.matches(normalized) ||
                mercosulFormat.matches(normalized)
    }
}
