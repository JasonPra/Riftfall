package org.Azkerash.riftfall.ai;

/** Temporary movement state; never persisted across an entity reload. */
public interface SpiderDescentAccess {
    void riftfall$setDescending(boolean descending);

    boolean riftfall$isDescending();
}
