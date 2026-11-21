package com.example.passcard.util

internal data class CloudConnection(
    val endpoint: String = "",
    val region: String = "",
    val bucket: String = "",
    val accessKey: String = "",
    val secretKey: String = "",
    val sessionToken: String = "",
    val objectPrefix: String = "repasscard/"
) {
    val isComplete: Boolean
        get() = endpoint.isNotBlank() && bucket.isNotBlank() &&
            accessKey.isNotBlank() && secretKey.isNotBlank()

    fun normalized(): CloudConnection = copy(
        endpoint = endpoint.trim(),
        region = region.trim(),
        bucket = bucket.trim(),
        accessKey = accessKey.trim(),
        secretKey = secretKey.trim(),
        sessionToken = sessionToken.trim(),
        objectPrefix = objectPrefix.trim().trimStart('/').ifBlank { "repasscard/" }
            .let { if (it.endsWith('/')) it else "$it/" }
    )

    fun hasSameTarget(other: CloudConnection): Boolean =
        endpoint == other.endpoint && region == other.region && bucket == other.bucket &&
            objectPrefix == other.objectPrefix
}
