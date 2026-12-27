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
package org.macrofocus.kts.index.chain

import org.macrofocus.kts.geom.LineSegment

/**
 * The action for the internal iterator for performing
 * envelope select queries on a MonotoneChain
 *
 * @version 1.7
 * @author Luc Girardin (Kotlin port)
 */
open class MonotoneChainSelectAction {
    // these envelopes are used during the MonotoneChain search process
    //Envelope tempEnv1 = new Envelope();
    var selectedSegment = LineSegment()

    /**
     * This method is overridden
     * to process a segment
     * in the context of the parent chain.
     *
     * @param mc the parent chain
     * @param startIndex the index of the start vertex of the segment being processed
     */
    open fun select(mc: MonotoneChain, startIndex: Int) {
        mc.getLineSegment(startIndex, selectedSegment)
        // call this routine in case select(segmenet) was overridden
        select(selectedSegment)
    }

    /**
     * This is a convenience method which can be overridden to obtain the actual
     * line segment which is selected.
     *
     * @param seg
     */
    open fun select(seg: LineSegment?) {}
}