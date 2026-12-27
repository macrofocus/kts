/*
 * Copyright (c) 2026 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.legacy

import kotlin.reflect.KClass

/**
 * `kotlin.jvm.Throws` on the JVM, nothing elsewhere: the `throws` clause of JTS on a property getter, which Java code
 * catching JTS's checked exceptions needs. Kotlin's own `Throws` cannot annotate a getter in common code, as
 * Kotlin/Native accepts it only on functions and constructors.
 *
 * @author Luc Girardin
 */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER, AnnotationTarget.CONSTRUCTOR)
internal expect annotation class JvmThrows(vararg val exceptionClasses: KClass<out Throwable>)
