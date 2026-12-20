/*
 * Mars Simulation Project
 * UserConfigurable.java
 * @date 2021-08-20
 * @author Barry Evans
 */
package com.mars_sim.core.configuration;

import com.mars_sim.core.Named;

/**
 * This represents a configuration site that can be configured by the user.
 */
public interface UserConfigurable extends Named {

	/**
	 * Gets the description.
	 * 
	 * @return
	 */
	String getDescription();

	/**
	 * Is this crew bundled with the code base ?
	 * 
	 * @return
	 */
	boolean isBundled();

}
