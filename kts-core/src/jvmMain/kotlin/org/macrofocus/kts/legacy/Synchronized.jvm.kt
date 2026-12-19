/*
 * Copyright (c) 2024 Macrofocus GmbH and Luc Girardin.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.legacy

/**
 * Maps to [kotlin.jvm.Synchronized] so annotated methods are really `synchronized` on the JVM.
 */
public actual typealias Synchronized = kotlin.jvm.Synchronized
