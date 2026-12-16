/*
 * Mars Simulation Project
 * ResourceProcessPanel.java
 * @date 2026-09-27
 * @author Barry Evans
 */
package com.mars_sim.ui.swing.entitywindow.structure;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import javax.swing.DefaultCellEditor;
import javax.swing.Icon;
import javax.swing.JCheckBox;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;

import com.mars_sim.core.Entity;
import com.mars_sim.core.building.Building;
import com.mars_sim.core.logging.SimLogger;
import com.mars_sim.core.resource.ResourceUtil;
import com.mars_sim.core.resourceprocess.ResourceProcess;
import com.mars_sim.core.resourceprocess.ResourceProcess.ProcessState;
import com.mars_sim.core.structure.Settlement;
import com.mars_sim.ui.swing.ImageLoader;
import com.mars_sim.ui.swing.StyleManager;
import com.mars_sim.ui.swing.UIContext;
import com.mars_sim.ui.swing.components.ToolTipTableModel;
import com.mars_sim.ui.swing.utils.EntityLauncher;
import com.mars_sim.ui.swing.utils.EntityModel;
import com.mars_sim.ui.swing.utils.JProcessButton;

/**
 * Creates a JPanel that will render a list of ResourceProcesses in a JTable.
 * This includes creating a dynamic tooltip.
 */
@SuppressWarnings("serial")
public class ResourceProcessPanel extends JPanel {
	
	/** default logger. */
	private static SimLogger logger = SimLogger.getLogger(ResourceProcessPanel.class.getName());

    public static final Icon IDLE_DOT = ImageLoader.getIconByName("dot/yellow");

    private static final String KG_SOL = " kg/sol";
	private static final String BR = "<br>";
 	private static final String NON_BREAKING_SPACE = "&nbsp;";
	private static final String EN_SPACE = "&ensp;";
 	private static final String EM_SPACE = "&emsp;"; // typically twice as wide as EN_SPACE or four times as wide as NON_BREAKING_SPACE
 	private static final String TWO_EM_SPACE = EM_SPACE + EM_SPACE;
 	private static final String TWO_EN_SPACE = EN_SPACE + EN_SPACE;
	private static final String TABS = TWO_EN_SPACE + TWO_EM_SPACE + TWO_EM_SPACE + TWO_EN_SPACE; 
	
	private static final String PROCESS = TWO_EM_SPACE + NON_BREAKING_SPACE + "Process:" + EM_SPACE;
//	private static final String BUILDING_HEADER = TWO_EM_SPACE + NON_BREAKING_SPACE + "Building:" + EM_SPACE;
	private static final String WEIGHT = EM_SPACE + "Weight:" + EM_SPACE;
	private static final String MAX_NUM_MODULES = "Max Modules:" + EM_SPACE;
	private static final String POWER_REQ   = EM_SPACE + "Power Req:" + EM_SPACE;
	private static final String INPUTS = EM_SPACE + TWO_EM_SPACE + NON_BREAKING_SPACE + NON_BREAKING_SPACE + "Inputs:" + EM_SPACE;
	private static final String OUTPUTS = TWO_EM_SPACE + NON_BREAKING_SPACE + "Outputs:" + EM_SPACE;
	
	private static final String NOTE1 = EM_SPACE + "<i>Note:  * denotes an ambient resource</i>";
	private static final String NOTE2 = EM_SPACE + "<i>Note:  ^ denotes a waste resource</i>";
	
    private ResourceProcessTableModel resourceProcessTableModel;

	private JSpinner moduleSpinner;
	
	private JSpinner weightSpinner;
	
	protected JTable pTable;

    /**
     * Constructor 1 : Creates a resource panel for a single Build.
     */
    public ResourceProcessPanel(Building building, List<ResourceProcess> source) {
        
    	resourceProcessTableModel = new ResourceProcessTableModel(building, source);
     
        buildUI();
    }

    /**
     * Constructor 2 : Creates a resource panel that encompasses multiple Buildings each with dedicated Resource Processes.
     * 
     * @param processes A map of Buildings and their associated Resource Processes.
     * @param context The UI context.
     */
    public ResourceProcessPanel(Map<Building, List<ResourceProcess>> processes, UIContext context) {
       
    	resourceProcessTableModel = new ResourceProcessTableModel(processes);
    	 
    	buildUI();
        // In the multi-building mode add a mouse listener to open Details window
        EntityLauncher.attach(pTable, context);
    }

    /**
     * Constructor 3 : Creates a resource panel that encompasses multiple Buildings each with dedicated Resource Processes.
     * 
     * @param settlement
     * @param context The UI context.
     */
    public ResourceProcessPanel(Settlement settlement, List<ResourceProcess> processes, UIContext context) {
       
    	resourceProcessTableModel = new ResourceProcessTableModel(settlement, processes);
    	 
    	buildUI();
    }
    
    private JTable buildUI() {
        // Create scroll panel for storage table
		JScrollPane scrollPanel = new JScrollPane();
	    scrollPanel.getViewport().setOpaque(false);
	    scrollPanel.setOpaque(false);

		pTable = new JTable(resourceProcessTableModel) {
            // Implement table cell tool tips. 
            @Override          
            public String getToolTipText(MouseEvent e) {
                return ToolTipTableModel.extractToolTip(e, this);
            }
        };
        
        pTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);   
		pTable.setCellSelectionEnabled(false);
		pTable.setAutoCreateRowSorter(true);
		
		scrollPanel.setViewportView(pTable);
		
        TableColumnModel columnModel = pTable.getColumnModel();
        columnModel.getColumn(ResourceProcessTableModel.RUNNING_STATE).setCellRenderer(new RunningCellRenderer());
        columnModel.getColumn(ResourceProcessTableModel.RUNNING_STATE).setCellEditor(new RunningCellEditor());
        columnModel.getColumn(ResourceProcessTableModel.RUNNING_STATE).setPreferredWidth(15);

        
        // Initialize the weight spinner with min 0.1, max 1.0, step 0.1
        SpinnerNumberModel weightSpinnerModel = new SpinnerNumberModel(0.5, 0.1, 1.0, 0.1);
        
        weightSpinner = new JSpinner(weightSpinnerModel);	
		
     // In the renderer's constructor or setup:
        pTable.addPropertyChangeListener("tableCellEditor", e -> {
        	weightSpinner.setEnabled(!pTable.isEditing());
        });
        
        weightSpinner.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));

		int weightSpinnerHeight = weightSpinner.getPreferredSize().height + 2;  // +2 for cell border/margin
        pTable.setRowHeight(weightSpinnerHeight);
        
		// 1. Get the editor component of your spinner:
		Component weightSpinnerEditor = weightSpinner.getEditor();
		// 2. Get the text field of your spinner's editor:
		JFormattedTextField jftf0 = ((JSpinner.DefaultEditor) weightSpinnerEditor).getTextField();
		// 3. Set a default size to the text field:
//		jftf.setColumns(1);
		// 4. Set the horizontal alignment
		jftf0.setHorizontalAlignment(SwingConstants.CENTER);
		jftf0.setAlignmentY(TOP_ALIGNMENT);
		
        
        // Initialize the module spinner with min 1, max 200, step 1
        SpinnerNumberModel moduleSpinnerModel = new SpinnerNumberModel(1, 1, 200, 1);
        
        moduleSpinner = new JSpinner(moduleSpinnerModel);	
		
     // In the renderer's constructor or setup:
        pTable.addPropertyChangeListener("tableCellEditor", e -> {
        	moduleSpinner.setEnabled(!pTable.isEditing());
        });
        
        moduleSpinner.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));

		int spinnerHeight = moduleSpinner.getPreferredSize().height + 2;  // +2 for cell border/margin
        pTable.setRowHeight(spinnerHeight);
        
		// 1. Get the editor component of your spinner:
		Component spinnerEditor = moduleSpinner.getEditor();
		// 2. Get the text field of your spinner's editor:
		JFormattedTextField jftf1 = ((JSpinner.DefaultEditor) spinnerEditor).getTextField();
		// 3. Set a default size to the text field:
//		jftf.setColumns(1);
		// 4. Set the horizontal alignment
		jftf1.setHorizontalAlignment(SwingConstants.CENTER);
		jftf1.setAlignmentY(TOP_ALIGNMENT);
        
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {

                setHorizontalAlignment(SwingConstants.CENTER);
                setVerticalAlignment(SwingConstants.CENTER);
                
                // Call super to set the text/value
                return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            }
        };
        
		columnModel.getColumn(ResourceProcessTableModel.WEIGHT).setCellRenderer(new SpinnerRenderer(weightSpinner));
        columnModel.getColumn(ResourceProcessTableModel.WEIGHT).setCellEditor(new SpinnerEditor());
        
        // Center the weight in this column
        pTable.getColumnModel().getColumn(ResourceProcessTableModel.WEIGHT).setCellRenderer(centerRenderer);
        columnModel.getColumn(ResourceProcessTableModel.WEIGHT).setPreferredWidth(25); 
		
		columnModel.getColumn(ResourceProcessTableModel.NUM_MODULE).setCellRenderer(new SpinnerRenderer(moduleSpinner));
        columnModel.getColumn(ResourceProcessTableModel.NUM_MODULE).setCellEditor(new SpinnerEditor());

        // Center the number of modules in this column
        pTable.getColumnModel().getColumn(ResourceProcessTableModel.NUM_MODULE).setCellRenderer(centerRenderer);
        columnModel.getColumn(ResourceProcessTableModel.NUM_MODULE).setPreferredWidth(25);

        // Center the max num of modules in this column
        pTable.getColumnModel().getColumn(ResourceProcessTableModel.MAX_MODULE).setCellRenderer(centerRenderer);
        columnModel.getColumn(ResourceProcessTableModel.MAX_MODULE).setPreferredWidth(25); 
        
        columnModel.getColumn(ResourceProcessTableModel.PROCESS_NAME).setPreferredWidth(150);
        columnModel.getColumn(ResourceProcessTableModel.DUTY_PERCENT).setPreferredWidth(30);
        columnModel.getColumn(ResourceProcessTableModel.INPUT_SCORE).setPreferredWidth(30);
        columnModel.getColumn(ResourceProcessTableModel.OUTPUT_SCORE).setPreferredWidth(30);
        columnModel.getColumn(ResourceProcessTableModel.SCORE).setPreferredWidth(30);
        
        setLayout(new BorderLayout());
        add(scrollPanel, BorderLayout.CENTER);

        return pTable;
    }

    /**
     * Sets the percentage of Effort.
     * 
     * @param level
     */
    public void setPercentEffort(double percent) {
    	for (ResourceProcess p: resourceProcessTableModel.getProcesses()) {
    		p.setPercentEffort(percent);
    	}
    }
    
    /**
     * Updates the status of any resource processes.
     */
    public void update() {
    	int numRow = resourceProcessTableModel.getRowCount();
    	for (int i=0; i< numRow; i++) {	
    		resourceProcessTableModel.fireTableCellUpdated(i, ResourceProcessTableModel.RUNNING_STATE);
    		resourceProcessTableModel.fireTableCellUpdated(i, ResourceProcessTableModel.WEIGHT);
    		resourceProcessTableModel.fireTableCellUpdated(i, ResourceProcessTableModel.NUM_MODULE);

    		resourceProcessTableModel.fireTableCellUpdated(i, ResourceProcessTableModel.DUTY_PERCENT);
    		resourceProcessTableModel.fireTableCellUpdated(i, ResourceProcessTableModel.INPUT_SCORE);
    		resourceProcessTableModel.fireTableCellUpdated(i, ResourceProcessTableModel.OUTPUT_SCORE);
    		resourceProcessTableModel.fireTableCellUpdated(i, ResourceProcessTableModel.SCORE);
    	}
    }
	
    /**
     * Private table model to manage the Resource Processes. 
     * - Single building mode
     * - Multiple building mode
     */
	class ResourceProcessTableModel extends AbstractTableModel
                implements EntityModel, ToolTipTableModel {
		public static final int RUNNING_STATE = 0;
//        private static final int BUILDING_NAME = 1;		
		public static final int WEIGHT = RUNNING_STATE + 1;
        private static final int NUM_MODULE = WEIGHT + 1;
        private static final int MAX_MODULE = NUM_MODULE + 1;
        public static final int PROCESS_NAME = MAX_MODULE + 1;
        private static final int DUTY_PERCENT = PROCESS_NAME + 1;
        private static final int INPUT_SCORE = DUTY_PERCENT + 1;
        private static final int OUTPUT_SCORE = INPUT_SCORE + 1;
        private static final int SCORE = OUTPUT_SCORE + 1;

//        private static final String BUILDING = Msg.getString("building.singular");
//        private static final String BUILDING_TOOLTIP = Msg.getString("entity.doubleClick");
         
        private Building mainBuilding;
    
        private List<ResourceProcess> processes = new ArrayList<>();

        private List<Building> buildings;
        
        private Settlement settlement;
        
        /**
         * Constructor 1 : for one single building.
         * 
         * @param building
         * @param source
         */
		public ResourceProcessTableModel(Settlement settlement, List<ResourceProcess> source) {
			processes = new ArrayList<>(source);
			this.settlement = settlement;
		}
		
        /**
         * Constructor 2 : for one single building.
         * 
         * @param building
         * @param source
         */
		public ResourceProcessTableModel(Building building, List<ResourceProcess> source) {
			processes = new ArrayList<>(source);
            mainBuilding = building;
		}

		/**
		 * Constructor 3 : for the whole settlement.
		 * 
		 * @param buildingProcs
		 */
        public ResourceProcessTableModel(Map<Building, List<ResourceProcess>> buildingProcs) {
            // Unpack map into a single list
            buildings = new ArrayList<>();
            for (Entry<Building, List<ResourceProcess>> entry : buildingProcs.entrySet()) {
                for (ResourceProcess p : entry.getValue()) {
                    processes.add(p);
                    Building building = entry.getKey();
                    if (building != null)
                    	buildings.add(building);
                }
            }
        }
        
        @Override
		public int getRowCount() {
			return processes.size();
		}

        @Override
		public int getColumnCount() {
        	return SCORE + 1; 
		}

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return (columnIndex == RUNNING_STATE || columnIndex == WEIGHT || columnIndex == NUM_MODULE);
        }

        @Override
		public Class<?> getColumnClass(int columnIndex) {
            switch(columnIndex) {
                case RUNNING_STATE: return ResourceProcess.ProcessState.class;
//                case BUILDING_NAME: return Building.class;
                case WEIGHT: 		return Double.class;
                case NUM_MODULE: 	return JSpinner.class;
                case MAX_MODULE: 	return Integer.class;
                case PROCESS_NAME: 	return ResourceProcess.class;
                case DUTY_PERCENT: 	return Double.class; 
                case INPUT_SCORE: 	return Double.class;
                case OUTPUT_SCORE: 	return Double.class;
                case SCORE: 		return Double.class;
                default:
                    throw new IllegalArgumentException("Column unknown " + columnIndex);
            }
		}

        @Override
		public String getColumnName(int columnIndex) {
            switch(columnIndex) {
                case RUNNING_STATE: return "S";
//                case BUILDING_NAME: return BUILDING;
                case WEIGHT: 		return "Weight";
                case NUM_MODULE: 	return "# Mods";
                case MAX_MODULE: 	return "Max Mods";
                case PROCESS_NAME: 	return "Process";
                case DUTY_PERCENT: 	return "% Duty";
                case INPUT_SCORE: 	return "In";
                case OUTPUT_SCORE: 	return "Out";
                case SCORE: 		return "Score";
                default:
                    throw new IllegalArgumentException("Column unknown " + columnIndex);
            }
		}

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            ResourceProcess p = processes.get(rowIndex);
            
            if (columnIndex == RUNNING_STATE) {
	            ProcessState s = (ProcessState) aValue;
	            p.setProcessState(s);
            }
            else if (columnIndex == WEIGHT) {
            	double newWeight = (Double) aValue;
            	p.setWeight(newWeight); 
            }
            
            else if (columnIndex == NUM_MODULE) {
            	int newModules = (Integer) aValue;
            	p.setModules(newModules); 
            }
        }

        @Override
		public Object getValueAt(int row, int column) {
            ResourceProcess p = processes.get(row);

            switch(column) {
                case RUNNING_STATE: return p.getState();
//                case BUILDING_NAME: return getBuilding(row);
                case WEIGHT: 		return p.getWeight();
                case NUM_MODULE: 	return p.getNumModules();
                case MAX_MODULE: 	return p.getMaxModules();
                case PROCESS_NAME: 	return p;
                case DUTY_PERCENT: 	return getFormattedScore(p.getPercentDuty());
                case INPUT_SCORE: 	return getFormattedScore(p.getInputScore());
                case OUTPUT_SCORE: 	return getFormattedScore(p.getOutputScore());
                case SCORE: 		return getFormattedScore(p.getOverallScore());
                default:
                    throw new IllegalArgumentException("Column unknown " + column);
            }
		}

        /**
         * Returns the score in a formatted manner for easy reading.
         * 
         * @param score
         * @return
         */
        public double getFormattedScore(double score) {
        	if (score > 1) {
        		return Math.round(score * 10.0)/10.0;
        	}
        	return Math.round(score * 100.0)/100.0;
        }
        
        /**
         * Gets the associated process object.
         */
        public ResourceProcess getProcess(int rowIndex) {
            return processes.get(rowIndex);
        }
        
        /**
         * Gets a list of processes.
         * 
         * @return
         */
        List<ResourceProcess> getProcesses() {
        	return processes;
        }

        /**
         * Gets the building hosting a process.
         * 
         * @param rowIndex
         * @return
         */
        Building getBuilding(int rowIndex) {
            if (buildings == null) 
                return mainBuilding;
            
            return buildings.get(rowIndex);
        }

        @Override
        public Entity getAssociatedEntity(int row) {
            return getBuilding(row);
        }

        @Override
        public String getToolTipAt(int row, int col) {
            if (col == RUNNING_STATE) {
                return switch(getProcess(row).getState()) {
                    case RUNNING -> "Running";
                    case LOCK_ON -> "Lock-On (Always) Running";
                    case IDLE -> "Idle";
                    case INPUTS_UNAVAILABLE -> "Input Resource Unavailable";
                };
            }
            else if (col == WEIGHT) {
                return "The weight for this resource process in this building";
            }
            else if (col == NUM_MODULE) {
                return "The number of running modules currently activated";
            }
            else if (col == MAX_MODULE) {
                return "The maximumn number of modules possible for this resource process in this building";
            }
            else if (col == PROCESS_NAME) {
                return generateProcessTooltip(getProcess(row), null);//getBuilding(row));
            }
            else if (col == DUTY_PERCENT) {
                return "The duty cycle in percentage - how often it is executed";
            }
            else if (col == INPUT_SCORE) {
                return "The input score - how much the input resources are worth";
            }
            else if (col == OUTPUT_SCORE) {
                return "The output score - how much the output resources are worth";
            }
            else if (col == SCORE) {
                return "The final score - how much this resource process are worth running";
            }
//            else if (col == BUILDING_NAME && buildings != null) {
//                return BUILDING_TOOLTIP;
//            }

            return null;
        }

        /**
         * Generates the tooltip.
         * 
         * @param process
         * @param building
         * @return
         */
        private String generateProcessTooltip(ResourceProcess process, Building building) {

            // NOTE: internationalize the resource processes' dynamic tooltip.
            StringBuilder result = new StringBuilder("<html>");
            // Future: Use another tool tip manager to align text to improve tooltip readability			
            result.append(PROCESS).append(process.getProcessName()).append(BR);
//            result.append(BUILDING_HEADER).append(building.getName()).append(BR);
            result.append(WEIGHT).append(process.getWeight()).append(BR);
            result.append(MAX_NUM_MODULES).append(process.getMaxModules()).append(BR);
            result.append(POWER_REQ).append(StyleManager.DECIMAL2_KW.format
            		(process.getkWRequired())).append(BR);
            result.append(INPUTS);
            
            boolean firstItem = true;
            boolean hasAmbient = false;
            for (Integer resource: process.getInputResources()) {
                if (!firstItem) 
                    result.append(TABS);
                double inputRate = process.getBaseSingleInputRate(resource) * 1000D;
                String rateString = StyleManager.DECIMAL_PLACES2.format(inputRate);

                result.append(ResourceUtil.findAmountResource(resource).getName());
                if (process.isAmbientInputResource(resource)) {
                    result.append("*");
                    hasAmbient = true;
                }
                result.append(" - ").append(rateString).append(KG_SOL).append(BR);
                firstItem = false;    
            }

            result.append(OUTPUTS);
            firstItem = true;
            boolean hasWaste = false;
            for (Integer resource : process.getOutputResources()) {
                if (!firstItem)
                    result.append(TABS);
                double outputRate = process.getBaseSingleOutputRate(resource) * 1000D;
                String rateString = StyleManager.DECIMAL_PLACES2.format(outputRate);
                result.append(ResourceUtil.findAmountResource(resource).getName())
                    .append(" - ").append(rateString).append(KG_SOL).append(BR);
                if (process.isWasteOutputResource(resource)) {
                    result.append("^");
                    hasWaste = true;
                }
                firstItem = false;    
            }
            // Add a note to denote an ambient input resource
            if (hasAmbient)
                result.append(NOTE1);
            if (hasWaste)
            	result.append(NOTE2);
            result.append("</html>");   
            
            return result.toString();
        }
	}

	private class SpinnerRenderer extends JPanel implements TableCellRenderer {
		
	    private JSpinner spinner;
	    private int currentRow = -1;
	    private int currentCol = -1;

	    public SpinnerRenderer(JSpinner spinner) {
	    	this.spinner = spinner;
	        add(spinner);
	        
	        JSpinner.DefaultEditor editor = (JSpinner.DefaultEditor) spinner.getEditor();
	        editor.getTextField().setHorizontalAlignment(JTextField.CENTER);
	        
	        // This is what makes the arrows interactive
	        spinner.addChangeListener(e -> {
	            if (currentRow >= 0 && !pTable.isEditing()) {
//	                JTable table = (JTable) SwingUtilities.getAncestorOfClass(JTable.class, this);
	                // Update the model directly
	                if (pTable != null) {
	                	pTable.setValueAt(spinner.getValue(), currentRow, currentCol);
	                }
	            }
	        });
	    }
	    
	    @Override
	    public Component getTableCellRendererComponent(JTable table, Object value,
	            boolean isSelected, boolean hasFocus, int row, int column) {
	
	    	currentRow = row;
	        currentCol = column;
	        spinner.setValue(value);
	        spinner.setEnabled(table.isCellEditable(row, column));
	        setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
	        
	        return this;
	    }
	}
	
	private class SpinnerEditor extends DefaultCellEditor {
		
		private JSpinner spinner;
		private SpinnerNumberModel spinnerModel;
		
        public SpinnerEditor() { //SpinnerNumberModel model) {
            super(new JTextField()); // Required by DefaultCellEditor
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                boolean isSelected, int row, int column) {
        	
        	ResourceProcess rp = getProcess(row);
        	
        	if (column == 2) {
        	
	        	int maxModules = rp.getMaxModules();
	        	int modules = (Integer) value;
	        	
	        	logger.info("Selecting '" + rp + "'. Activating " + modules + " modules (max: " + maxModules + ")");
	        	
	            spinnerModel = new SpinnerNumberModel(modules, 1, maxModules, 1);
	            
	            spinner = new JSpinner(spinnerModel);
	        	
	            spinner.setValue(modules);
        	}
        	else if (column == 1) {
            	
	        	double weight = Math.round((Double) value * 100.0)/100.0;
	        	
	        	logger.info("Selecting '" + rp + "'. Activating " + weight + " weight");
	        	
	            spinnerModel = new SpinnerNumberModel(weight, 0.1, 1.0, 0.1);
	            
	            spinner = new JSpinner(spinnerModel);
	        	
	            spinner.setValue(weight); 
        	}
            
            return spinner;
        }

        @Override
        public Object getCellEditorValue() {
            return spinner.getValue(); // Return the selected value
        }
        
        /**
         * Gets the associated process object.
         */
        public ResourceProcess getProcess(int rowIndex) {
        	// Convert to model index — Note: this is a CRITICAL step
        	int modelIndex = pTable.convertRowIndexToModel(rowIndex);

        	// Now safely access the underlying data
        	return (ResourceProcess)pTable.getModel().getValueAt(modelIndex, ResourceProcessTableModel.PROCESS_NAME);  
        }
    }
	
    /**
     * Renders a boolean value displaying Green/Red dots.
     */
	private class RunningCellRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setHorizontalAlignment(SwingConstants.CENTER);

            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            setText(null);
            
            if (value instanceof ResourceProcess.ProcessState state) {
                var icon = switch(state) {
                    case RUNNING 			-> JProcessButton.RUNNING_DOT;
                    case IDLE 				-> IDLE_DOT;
                    case INPUTS_UNAVAILABLE -> JProcessButton.STOPPED_DOT;
                    case LOCK_ON 			-> JProcessButton.LOCK_ON_DOT;
                };
                setIcon(icon);
            }
            return this;
        }        
    }

    /**
     * Allows a cell to be edited.
     */
	private class RunningCellEditor extends DefaultCellEditor {

        public RunningCellEditor() {
            super(new JCheckBox());
        }

        private JProcessButton button;
        
        private ProcessState selected;
        
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                boolean isSelected,
                                int row, int column) {
        	
        	selected = (ResourceProcess.ProcessState) value;

            button = new JProcessButton();
            
            button.setIcon(selected);
            
            button.addActionListener(e -> {
            	
            	if (selected == ProcessState.RUNNING) {
            		selected = ProcessState.LOCK_ON;
            	}
            	else if (selected == ProcessState.LOCK_ON) {
            		selected = ProcessState.IDLE;
            	}
//            	else if (selected == ProcessState.INPUTS_UNAVAILABLE) {
//            		selected = ProcessState.INPUTS_UNAVAILABLE;
//            	}
            	else if (selected == ProcessState.IDLE) {
            		selected = ProcessState.RUNNING;
            	}
                
                // Stop after one click
                stopCellEditing();
            });

            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return selected;
        }
    }
}
