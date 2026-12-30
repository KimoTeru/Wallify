package org.kimoteru.wallify.core.common.base

/** Different navigation argument classes with equal fields have equal `hashCode()`; the class name keeps them apart. */
inline fun <reified T> getNameHash(): Int {
    val name = T::class.simpleName ?: "Unknown"
    return name.hashCode() * 31
}