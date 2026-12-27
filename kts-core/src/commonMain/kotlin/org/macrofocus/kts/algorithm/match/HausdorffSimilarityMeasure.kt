/*
 * Copyright (c) 2016 Vivid Solutions.
 * Copyright (c) 2022 Macrofocus GmbH.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * and Eclipse Distribution License v. 1.0 which accompanies this distribution.
 * The Eclipse Public License is available at http://www.eclipse.org/legal/epl-v20.html
 * and the Eclipse Distribution License is available at http://www.eclipse.org/org/documents/edl-v10.php.
 */
package org.macrofocus.kts.algorithm.match

import org.macrofocus.kts.algorithm.distance.DiscreteHausdorffDistance
import org.macrofocus.kts.geom.Envelope
import org.macrofocus.kts.geom.Geometry
import org.macrofocus.kts.legacy.Math.sqrt
import kotlin.jvm.JvmStatic

/**
 * Measures the degree of similarity between two [Geometry]s
 * using the Hausdorff distance metric.
 * The measure is normalized to lie in the range [0, 1].
 * Higher measures indicate a great degree of similarity.
 *
 * The measure is computed by computing the Hausdorff distance
 * between the input geometries, and then normalizing
 * this by dividing it by the diagonal distance across
 * the envelope of the combined geometries.
 *
 * @author mbdavis
 * @author Luc Girardin (Kotlin port)
 */
class HausdorffSimilarityMeasure : SimilarityMeasure {
    override fun measure(g1: Geometry, g2: Geometry): Double {
        val distance: Double = DiscreteHausdorffDistance.distance(
            g1,
            g2,
            DENSIFY_FRACTION
        )
        if (distance == 0.0) return 1.0
        val env = Envelope(g1.envelopeInternal)
        env.expandToInclude(g2.envelopeInternal)
        val envSize =
            diagonalSize(env)

        // normalize so that more similarity produces a measure closer to 1

        //System.out.println("Hausdorff distance = " + distance + ", measure = " + measure);
        return 1 - distance / envSize
    }

    companion object {
        /*
	 * Densify a small amount to increase accuracy of Hausdorff distance
	 */
        private const val DENSIFY_FRACTION = 0.25
        @JvmStatic
        fun diagonalSize(env: Envelope): Double {
            if (env.isNull) return 0.0
            val width = env.width
            val hgt = env.height
            return sqrt(width * width + hgt * hgt)
        }
    }
}