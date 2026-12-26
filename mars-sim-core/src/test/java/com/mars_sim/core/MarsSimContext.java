package com.mars_sim.core;

import com.mars_sim.core.building.Building;
import com.mars_sim.core.building.BuildingCategory;
import com.mars_sim.core.building.BuildingManager;
import com.mars_sim.core.building.function.FunctionType;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.person.Person;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.core.time.ClockPulse;
import com.mars_sim.core.time.MarsTime;
import com.mars_sim.core.unit.UnitHolder;
import com.mars_sim.core.vehicle.Rover;

/**
 * Context that allows creating simulation entities for unit tests
 */
public interface MarsSimContext {

    Person buildPerson(String name, Settlement s);

    Building buildResearch(BuildingManager buildingManager, LocalPosition position, double facing);

    Building buildEVA(BuildingManager buildingManager, LocalPosition position, double facing);

    SimulationConfig getConfig();
    
    Simulation getSim();

    ClockPulse createPulse(MarsTime marsTime, boolean newSol, boolean newHalfSol, boolean isNewOneThirdSol);

    Building buildFunction(BuildingManager buildingManager, String string, BuildingCategory medical,
            FunctionType medicalCare, LocalPosition defaultPosition, double d, boolean b);

    UnitHolder getSurface();

    Rover buildRover(Settlement settlement, String name, LocalPosition defaultPosition, String roverType);

    ClockPulse createPulse(double elapsedMSol);

}
