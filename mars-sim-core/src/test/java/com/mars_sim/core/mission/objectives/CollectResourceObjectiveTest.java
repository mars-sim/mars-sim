package com.mars_sim.core.mission.objectives;


import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CollectResourceObjectiveTest {
    @Test
    void testGetCollected() {
        var obj = new CollectResourceObjective(100D);

        assertEquals(100D, obj.getResourceNeeded("1"), 0D, "Initial Resource needed at site 1");
        assertEquals(100D, obj.getResourceNeeded("2"), 0D, "Initial Resource needed at site 2");
        assertEquals(100D, obj.getResourceNeeded("3"), 0D, "Initial Resource needed at site 3");

        obj.recordResourceCollected("1", 1, 10.0);
        obj.recordResourceCollected("1", 2, 10.0);
        obj.recordResourceCollected("2", 1, 10.0);
        obj.recordResourceCollected("2", 3, 20.0);

        var sites = obj.getCollectedAtSites();

        var stats1 = sites.get("1");
        var stats2 = sites.get("2");
        assertEquals(20D, stats1.collected(), 0D);
        assertEquals(30D, stats2.collected(), 0D);
        assertEquals(1, stats1.visits());
        assertEquals(1, stats2.visits());

        var resources = obj.getResourcesCollected();
        assertEquals(3, resources.size());
        assertEquals(20D, resources.get(1), 0D);
        assertEquals(10D, resources.get(2), 0D);
        assertEquals(20D, resources.get(3), 0D);

        assertEquals(80D, obj.getResourceNeeded("1"), 0D, "Resource needed at site 1 after collection");
        assertEquals(70D, obj.getResourceNeeded("2"), 0D, "Resource needed at site 2 after collection");
        assertEquals(100D, obj.getResourceNeeded("3"), 0D, "Resource needed at site 3 after no collection");

    }
}
