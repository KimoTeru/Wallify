package org.kimoteru.wallify.core.common.extensions

/** A loose shape of an address: the backend does the real check. */
private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/** Whether the text looks like an email address, so a typo is told before the request. */
fun String.isValidEmail(): Boolean = EMAIL_REGEX.matches(this)