package org.macrofocus.kts.legacy

/**
 * Maps to [kotlin.jvm.Synchronized] so annotated methods are really `synchronized` on the JVM.
 */
public actual typealias Synchronized = kotlin.jvm.Synchronized
