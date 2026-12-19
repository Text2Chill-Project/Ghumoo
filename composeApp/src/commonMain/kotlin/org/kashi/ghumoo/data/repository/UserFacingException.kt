package org.kashi.ghumoo.data.repository

import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/**
 * An error whose [title] and [message] are safe to show to the user as-is.
 * Everything that can fail in the data layer is converted to this type, so the UI
 * never has to display raw exception text.
 */
class UserFacingException(
    val title: String,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

internal object UserErrors {
    fun noInternet(cause: Throwable? = null) = UserFacingException(
        title = "You're offline",
        message = "We couldn't reach the server. Check your internet connection and try again.",
        cause = cause
    )

    fun timeout(cause: Throwable? = null) = UserFacingException(
        title = "Taking too long",
        message = "The server is taking longer than usual to respond. Please try again in a moment.",
        cause = cause
    )

    fun aiBusy(serverMessage: String? = null) = UserFacingException(
        title = "Our travel guide is busy",
        message = serverMessage?.takeIf { it.isNotBlank() }
            ?: "Too many people are exploring right now. Please try again in a minute."
    )

    fun server(cause: Throwable? = null) = UserFacingException(
        title = "Something went wrong",
        message = "We couldn't find places right now because of a problem on our side. Please try again.",
        cause = cause
    )

    fun badLocation() = UserFacingException(
        title = "Can't search this place",
        message = "We couldn't use this location. Try picking a different place from the suggestions."
    )

    fun tooManySearches() = UserFacingException(
        title = "Slow down a little",
        message = "Too many searches in a short time. Wait a few seconds and try again."
    )

    fun locationUnavailable() = UserFacingException(
        title = "Can't find you",
        message = "We couldn't detect your location. Make sure location (GPS) is turned on, then try again."
    )
}

/** Maps any throwable to a message a traveller can understand. Never swallows cancellation. */
internal fun Throwable.toUserFacing(): UserFacingException = when (this) {
    is CancellationException -> throw this
    is UserFacingException -> this
    is HttpRequestTimeoutException -> UserErrors.timeout(this)
    // Connect/socket timeouts and DNS/no-network failures are all IOExceptions on every engine.
    is IOException -> if (this::class.simpleName?.contains("Timeout") == true) {
        UserErrors.timeout(this)
    } else {
        UserErrors.noInternet(this)
    }
    else -> UserErrors.server(this)
}
