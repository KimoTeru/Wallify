package org.kimoteru.wallify.core.platform.managers.auth

/** [AuthBrowser] cannot listen on its redirect address, because another program holds it. */
class ReturnAddressBusyException(
    cause: Throwable
) : Exception("The sign-in return address is taken by another program", cause)