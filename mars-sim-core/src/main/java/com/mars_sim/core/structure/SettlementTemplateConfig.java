/*
 * Mars Simulation Project
 * SettlementTemplateConfig.java
 * @date 2025-09-30
 * @author Barry Evans
 */

package com.mars_sim.core.structure;

import com.mars_sim.core.SimulationConfig;
import com.mars_sim.core.authority.Authority;
import com.mars_sim.core.authority.AuthorityFactory;
import com.mars_sim.core.building.BuildingPackageConfig;
import com.mars_sim.core.building.BuildingTemplate;
import com.mars_sim.core.configuration.ConfigHelper;
import com.mars_sim.core.configuration.UserConfigurableConfig;
import com.mars_sim.core.interplanetary.transport.resupply.ResupplyConfig;
import com.mars_sim.core.interplanetary.transport.resupply.ResupplyManifest;
import com.mars_sim.core.interplanetary.transport.resupply.ResupplySchedule;
import com.mars_sim.core.map.location.BoundedObject;
import com.mars_sim.core.map.location.LocalPosition;
import com.mars_sim.core.person.ai.shift.ShiftPattern;
import com.mars_sim.core.resource.*;

import org.jdom2.Document;
import org.jdom2.Element;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Configuration loader that creates SettlementTemplates
 */
public class SettlementTemplateConfig extends UserConfigurableConfig<SettlementTemplate> {

    private static final String BUILDING_PACKAGE = "building-package";
    private static final String BUILDING = "building";
    private static final String CONNECTOR = "connector";
    private static final String STANDALONE = "standalone";

    private static final String SETTLEMENT_TEMPLATE_LIST = "settlement-template-list";
    private static final String TEMPLATE = "template";
    private static final String NAME = "name";
    private static final String DESCRIPTION = "description";
    private static final String DEFAULT_POPULATION = "default-population";
    private static final String OBJECTIVE = "objective";

    private static final String ID = "id";
    private static final String HATCH_FACE = "hatch-facing";
    private static final String ZONE = "zone";
    private static final String TYPE = "type";
    private static final String AMOUNT = "amount";
    private static final String CONNECTION_LIST = "connection-list";
    private static final String CONNECTION = "connection";
    private static final String NUMBER = "number";
    private static final String VEHICLE = "vehicle";
    private static final String EQUIPMENT = "equipment";
    private static final String BIN = "bin";
    private static final String SPONSOR = "sponsor";
    private static final String RESUPPLY = "resupply";
    private static final String RESUPPLY_MISSION = "resupply-mission";
    private static final String PART = "part";
    private static final String PART_PACKAGE = "part-package";
    private static final String RESOURCE = "resource";

    private static final String SHIFT_PATTERN = "shift-pattern";
    private static final String MANIFEST_NAME = "manifest-name";
    private static final String SCHEDULE = "schedule";
    private static final String ACTIVITY_SCHEDULE = "activity-schedule";

    private static final String INITIAL_SUPPLIES = "initial-supplies";

    private static final String EVA = "EVA";
    private static final String ROBOT = "robot";
    private static final String BUILDING_PLAN = "building-plan";
    private static final String BUILDING_TYPE = "building-type";
    private static final String DELAY_SOLS = "delay-sols";

	private static final String HALLWAY = "Hallway";
	private static final String H = "H";
	private static final String TUNNEL = "Tunnel";
	private static final String T = "T";
	private static final String WALKWAY = "Walkway";
	private static final String W = "W";
	private static final String BRICKWAY = "Brickway";
	private static final String B = "B";
	private static final String BRICKCORE3 = "Brickcore3x3";
	private static final String B3 = "B3.";
	private static final String BRICKCORE9 = "Brickcore3x9";
	private static final String B9 = "B9.";
	private static final String CORE3 = "Core3x3";
	private static final String C3 = "C3.";
	private static final String CORE_A = "Core A";
	private static final String CA = "CA.";
	private static final String CORE_B = "Core B";
	private static final String CB = "CB.";
	private static final String CORE_C = "Core C";
	private static final String CC = "CC.";
    
    private final PartPackageConfig partPackageConfig;
    private final BuildingPackageConfig buildingPackageConfig;
    private final ResupplyConfig resupplyConfig;
    private final AuthorityFactory authorityConfig;
    private final SettlementConfig settlementConfig;
   
    /**
     * Constructor.
     *
     * @param settlementDoc     DOM document with settlement configuration.
     * @param resupplyConfig 
     * @param buildingPackageConfig 
     * @param partPackageConfig
     * @param config          simulation configuration.
     */
    public SettlementTemplateConfig(Document settlementDoc, PartPackageConfig partPackageConfig,
                                            BuildingPackageConfig buildingPackageConfig,
                                            ResupplyConfig resupplyConfig, SimulationConfig config) {
        super("settlement");
        this.partPackageConfig = partPackageConfig;
        this.buildingPackageConfig = buildingPackageConfig;
        this.resupplyConfig = resupplyConfig;
        this.settlementConfig = config.getSettlementConfiguration();
        this.authorityConfig = config.getReportingAuthorityFactory();
        setXSDName("settlement.xsd", config);

        loadDefaults(loadSettlementTemplates(settlementDoc));

        loadUserDefined();
    }

    /**
     * Get the resupply configuration used in the Settlement templates.
     * 
     * @return the resupply configuration
     */
    public ResupplyConfig getResupplyConfig() {
        return resupplyConfig;
    }

    /**
     * Loads the settlement templates from the XML document.
     *
     * @param settlementDoc     DOM document with settlement configuration.
     * @throws Exception if error reading XML document.
     */
    private String[] loadSettlementTemplates(Document settlementDoc) {
        Element root = settlementDoc.getRootElement();
        Element templateList = root.getChild(SETTLEMENT_TEMPLATE_LIST);
        List<Element> templateNodes = templateList.getChildren(TEMPLATE);
        List<String> names = new ArrayList<>();

        for (Element templateElement : templateNodes) {
            names.add(templateElement.getAttributeValue(NAME));
        }
        return names.toArray(new String[0]);
    }

    /**
     * Parses the building or connector list.
     *
     * @param templateElement
     * @param settlementTemplate
     * @param settlementTemplateName
     * @param existingStreetIDs
     */
    private void parseBuildingORConnectorList(Element templateElement,
                                              List<BuildingTemplate> buildings,
                                              String elementName,
                                              String settlementTemplateName,
                                              Set<String> existingStreetIDs,
                                              Map<String, Integer> buildingTypeNumMap) {

        List<Element> buildingNodes = templateElement.getChildren(elementName);
        for (Element buildingElement : buildingNodes) {

            BoundedObject bounds = ConfigHelper.parseBoundedObject(buildingElement);

            // Track the id
            String id = "";

            if (buildingElement.getAttribute(ID) != null) {
                id = buildingElement.getAttributeValue(ID);
            }

            if (existingStreetIDs.contains(id)) {
                throw new IllegalStateException(
                        "Error in SettlementConfig: the id " + id + " in settlement template "
                                + settlementTemplateName + " is not unique.");
            } else if (!id.equalsIgnoreCase("")) {
                existingStreetIDs.add(id);
            }

            // Assume the zone as 0
            int zone = ConfigHelper.getOptionalAttributeInt(buildingElement, ZONE, 0);

            // Get the building type
            String buildingType = buildingElement.getAttributeValue(TYPE);

            int last = getNextBuildingTypeID(buildingType, buildingTypeNumMap);

            String uniqueName = null;
            
            if (buildingType.equals(HALLWAY))
            	uniqueName = H + last;
            else if (buildingType.equals(WALKWAY))
            	uniqueName = W + last;
            else if (buildingType.equals(BRICKWAY))
           		uniqueName = B + last;
    		else if (buildingType.equals(TUNNEL))
    			uniqueName = T + last;
    		else if (buildingType.equals(BRICKCORE3))
            	uniqueName = B3 + last;
            else if (buildingType.equals(BRICKCORE9))
            	uniqueName = B9 + last;
            else if (buildingType.equals(CORE3))
            	uniqueName = C3 + last;
            else if (buildingType.equals(CORE_A))
            	uniqueName = CA + last;
            else if (buildingType.equals(CORE_B))
            	uniqueName = CB + last;
            else if (buildingType.equals(CORE_C))
            	uniqueName = CC + last;
            else
    			uniqueName = buildingType + " " + last;
  
            BuildingTemplate buildingTemplate = new BuildingTemplate(id, zone,
                    buildingType, uniqueName, bounds);

            // Need to check for collision with previous building templates
            for (BuildingTemplate t: buildings) {
                BoundedObject o0 = buildingTemplate.getBounds();
                BoundedObject o1 = t.getBounds();
                if (BoundedObject.isCollided(o0, o1)) {
                    throw new IllegalStateException(uniqueName + " collided with " + t.getBuildingName()
                            + " in settlement template: " + settlementTemplateName + ".");
                }
            }

            buildings.add(buildingTemplate);

            // Create building connection templates.
            Element connectionListElement = buildingElement.getChild(CONNECTION_LIST);
            if (connectionListElement != null) {
                List<Element> connectionNodes = connectionListElement.getChildren(CONNECTION);
                for (Element connectionElement : connectionNodes) {
                    String connectionID = connectionElement.getAttributeValue(ID);

//                    if (buildingType.equalsIgnoreCase(EVA)) {
//                        buildingTemplate.addEVAAttachedBuildingID(connectionID);
//                    }

                    // Check that connection ID is not the same as the building ID.
                    if (connectionID.equalsIgnoreCase(id)) {
                        throw new IllegalStateException(
                                "Connection ID cannot be the same as id for this building/connector "
                                        + buildingType
                                        + " in settlement template: " + settlementTemplateName + ".");
                    }

                    String hatchFace = connectionElement.getAttributeValue(HATCH_FACE);

                    if (hatchFace == null) {
                        LocalPosition connectionLoc = ConfigHelper.parseLocalPosition(connectionElement);
                        buildingTemplate.addBuildingConnection(connectionID, connectionLoc);
                    }
                    else {
                        buildingTemplate.addBuildingConnection(connectionID, hatchFace);
                    }
                }
            }
        }
    }

    /**
     * Gets an available building type suffix ID for a new building.
     *
     * @param buildingType
     * @param buildingTypeNumMap
     * @return type ID (starting from 1, not zero)
     */
    private int getNextBuildingTypeID(String buildingType, Map<String, Integer> buildingTypeNumMap) {
        int last = 1;
        if (buildingTypeNumMap.containsKey(buildingType)) {
            last = buildingTypeNumMap.get(buildingType);
            buildingTypeNumMap.put(buildingType, ++last);
        } else {
        	buildingTypeNumMap.put(buildingType, last);
        }
        return last;
    }

    /**
     * Parses the item XML.
     * 
     * @param doc
     * @param predefined
     */
    @Override
    protected SettlementTemplate parseItemXML(Document doc, boolean predefined) {
        Element templateElement = doc.getRootElement();

        String settlementTemplateName = templateElement.getAttributeValue(NAME);
        String description = templateElement.getAttributeValue(DESCRIPTION);
        String sponsorName = templateElement.getAttributeValue(SPONSOR);
        Authority sponsor = authorityConfig.getItem(sponsorName);
        if (sponsor == null) {
            throw new IllegalArgumentException("Unknown sponsor:" + sponsorName
                                + " in Settlement " + settlementTemplateName);
        }


        // Obtains the default population
        int defaultPopulation = Integer.parseInt(templateElement.getAttributeValue(DEFAULT_POPULATION));

        // Look up the shift pattern
        ShiftPattern pattern = null;
        String shiftPattern = templateElement.getAttributeValue(SHIFT_PATTERN);
        if (shiftPattern == null) {
            pattern = settlementConfig.getShiftByPopulation(defaultPopulation);
        }
        else {
            pattern = settlementConfig.getShiftByName(shiftPattern);
        }

        GroupActivitySchedule activitySchedule = null;
        String scheduleName = templateElement.getAttributeValue(ACTIVITY_SCHEDULE);
        if (scheduleName != null) {
            activitySchedule = settlementConfig.getActivityByName(scheduleName);
        }
        else {
            activitySchedule = settlementConfig.getActivityByPopulation(defaultPopulation);
        }
 
        List<BuildingTemplate> buildingTemplates = new ArrayList<>();
        Set<String> existingBuildingIDs = new HashSet<>();
        Map<String, Integer> buildingTypeNumMap = new HashMap<>();
        
        // Process a list of buildings
        parseBuildingORConnectorList(templateElement, buildingTemplates,
                BUILDING,
                settlementTemplateName,
                existingBuildingIDs,
                buildingTypeNumMap);

        // Process a list of connectors
        Set<String> existingConnectorIDs = new HashSet<>();
        parseBuildingORConnectorList(templateElement, buildingTemplates,
                CONNECTOR,
                settlementTemplateName,
                existingConnectorIDs,
                buildingTypeNumMap);

        // Process a list of standalone buildings
        parseBuildingORConnectorList(templateElement, buildingTemplates,
                STANDALONE,
                settlementTemplateName,
                existingBuildingIDs,
                buildingTypeNumMap);

       // Load building packages
       List<Element> buildingPackageNodes = templateElement.getChildren(BUILDING_PACKAGE);
       parseBuildingPackages(buildingPackageNodes, buildingTypeNumMap, buildingTemplates);
      
        // Check that building connections point to valid building ID's.
        for (BuildingTemplate buildingTemplate : buildingTemplates) {

            List<BuildingTemplate.BuildingConnectionTemplate> connectionTemplates = buildingTemplate
                    .getBuildingConnectionTemplates();

            for (BuildingTemplate.BuildingConnectionTemplate connectionTemplate : connectionTemplates) {

                if (!existingBuildingIDs.contains(connectionTemplate.getID())
                        && !existingConnectorIDs.contains(connectionTemplate.getID())) {
                    throw new IllegalStateException("XML issues with settlement template: "
                            + settlementTemplateName
                            + " in " + buildingTemplate.getBuildingName()
                            + " at connection id " + connectionTemplate.getID()
                            + ". existingBuildingIDs: " + existingBuildingIDs
                            + ". existingConnectorIDs: " + existingConnectorIDs
                    );
                }
            }
        }

        // Get supplies
        var supplies = parseSupplies("Settlement template " + settlementTemplateName, templateElement.getChild(INITIAL_SUPPLIES),
                            buildingTemplates, partPackageConfig);

        // Add templateID
        SettlementTemplate settlementTemplate = new SettlementTemplate(
                settlementTemplateName,
                description,
                predefined,
                sponsor,
                pattern,
                activitySchedule,
                defaultPopulation,
                supplies);

        // Check the objective
        String objectiveText = templateElement.getAttributeValue(OBJECTIVE);
        if (objectiveText != null) {
            var oType = ConfigHelper.getEnum(ObjectiveType.class, objectiveText);
            settlementTemplate.setObjective(oType);
        }

        // Load building plans
        List<Element> buildingPlanNodes = templateElement.getChildren(BUILDING_PLAN);
        for (Element buildingPlanElement : buildingPlanNodes) {
            String buildingType = buildingPlanElement.getAttributeValue(BUILDING_TYPE);
            int delaySols = ConfigHelper.getAttributeInt(buildingPlanElement, DELAY_SOLS);
            settlementTemplate.addBuildingPlan(new BuildingPlan(buildingType, delaySols));
        }

        // Load resupplies
        Element resupplyList = templateElement.getChild(RESUPPLY);
        if (resupplyList != null) {
            List<Element> resupplyNodes = resupplyList.getChildren(RESUPPLY_MISSION);
            for (Element resupplyMissionElement : resupplyNodes) {
                String resupplyName = resupplyMissionElement.getAttributeValue(NAME);
                String manifestName = resupplyMissionElement.getAttributeValue(MANIFEST_NAME);
                ResupplyManifest manifest = resupplyConfig.getSupplyManifest(manifestName);

                var schedule = ConfigHelper.parseEventCalendar(resupplyMissionElement.getChild(SCHEDULE));
                ResupplySchedule resupplyMissionTemplate = new ResupplySchedule(resupplyName, schedule, manifest);
                settlementTemplate.addResupplyMissionTemplate(resupplyMissionTemplate);
            }
        }

        return settlementTemplate;
    }

    /**
     * Puts together a list of building templates.
     * 
     * @param buildingPackageNodes
     * @param buildingTypeNumMap
     * @param buildingTemplates
     */
    private void parseBuildingPackages(List<Element> buildingPackageNodes, Map<String, Integer> buildingTypeNumMap, List<BuildingTemplate> buildingTemplates) {
        for (Element buildingPackageElement : buildingPackageNodes) {
           String packageName = buildingPackageElement.getAttributeValue(NAME);

           List<BuildingTemplate> buildingPackages = buildingPackageConfig.getBuildingsInPackage(packageName);

           for (BuildingTemplate buildingTemplate: buildingPackages) {

               // Get the building type
               String buildingType = buildingTemplate.getBuildingType();

               int last = getNextBuildingTypeID(buildingType, buildingTypeNumMap);

               String uniqueName = buildingType + " " + last;

               // Overwrite with a new building nick name
               buildingTemplates.add(new BuildingTemplate(uniqueName, buildingTemplate));
           }
       }
    }

    /**
     * Parses an XML to create a Settlement Supply instance. The buildings are created externally.
     * 
     * @param context The context this is being parsed
     * @param supplyElement The XML element
     * @param newBuildings The list of building templates
     * @param partPackageConfig2 
     * @return
     */
    public static SettlementSupplies parseSupplies(String context, Element supplyElement,
                                            List<BuildingTemplate> newBuildings,
                                            PartPackageConfig packageConfig) {

        // Load equipment
        Map<String, Integer> newEquipment = ConfigHelper.parseIntList(context, supplyElement.getChildren(EQUIPMENT),
                            TYPE, String::toLowerCase, NUMBER);

        // Load bins
        Map<String, Integer> newBins = ConfigHelper.parseIntList(context, supplyElement.getChildren(BIN),
                            TYPE, s -> s, NUMBER);

        // Load resources
        Map<AmountResource, Double> newResources = ConfigHelper.parseDoubleList(context, supplyElement.getChildren(RESOURCE),
                                    TYPE, ResourceUtil::findAmountResource,
                                    AMOUNT);

        // Load vehicles
        Map<String, Integer> newVehicles = ConfigHelper.parseIntList(context, supplyElement.getChildren(VEHICLE),
                                                    TYPE, s -> s, NUMBER);
        
        // Load robots
        Map<String, Integer> newBots = ConfigHelper.parseIntList(context, supplyElement.getChildren(ROBOT),
                                                    TYPE, s -> s, NUMBER);

        // Load parts
        Map<Part, Integer> newParts = ConfigHelper.parseIntList(context, supplyElement.getChildren(PART),
                                            TYPE, s -> (Part) ItemResourceUtil.findItemResource(s),
                                            NUMBER);

        // Load part packages                      
        List<Element> partPackageNodes = supplyElement.getChildren(PART_PACKAGE);
        for (Element partPackageElement : partPackageNodes) {
            String packageName = partPackageElement.getAttributeValue(NAME);
            int packageNumber = ConfigHelper.getAttributeInt(partPackageElement, NUMBER);
            if (packageNumber > 0) {
                Map<Part, Integer> partPackage = packageConfig.getPartsInPackage(packageName);
                for (var pp : partPackage.entrySet()) {
                    int partNumber = pp.getValue();
                    newParts.merge(pp.getKey(), partNumber * packageNumber, (v1, v2) -> v1 + v2);
                }
            }
        }
        
        return new SettlementSuppliesImpl(newBuildings, newVehicles, newBots, newEquipment, newBins,
                                    newResources, newParts);
    }

    /**
     * It is not possible to create new SettlementTemplates via the application.
     */
    @Override
    protected Document createItemDoc(SettlementTemplate item) {
        throw new UnsupportedOperationException("Saving Settlement templates is not supported.");
    }
}
