package com.pravinraj.kannadatranslator.translation

/**
 * Language identifiers supported by the conversation translator.
 *
 * Provider implementations may be online or on-device. The UI and conversation
 * flow depend only on [TranslationProvider], not on a specific vendor SDK.
 */
enum class TranslationLanguage(val bcp47Tag: String) {
    TAMIL("ta"),
    KANNADA("kn")
}

data class TranslationRequest(
    val text: String,
    val source: TranslationLanguage,
    val target: TranslationLanguage
)

data class TranslationResponse(
    val translatedText: String,
    val providerName: String,
    val isOffline: Boolean
)

/**
 * Contract for interchangeable translation engines.
 *
 * Implementations should report network, model-download, quota, and provider
 * failures with meaningful exceptions for the ViewModel to map to UI states.
 */
interface TranslationProvider {
    suspend fun translate(request: TranslationRequest): TranslationResponse
}
