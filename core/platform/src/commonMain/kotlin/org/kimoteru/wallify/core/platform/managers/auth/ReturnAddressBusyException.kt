package org.kimoteru.wallify.core.platform.managers.auth

class ReturnAddressBusyException(
    cause: Throwable
) : Exception("The sign-in return address is taken by another program", cause)