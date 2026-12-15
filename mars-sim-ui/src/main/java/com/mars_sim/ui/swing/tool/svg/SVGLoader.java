/*
 * Mars Simulation Project
 * SVGLoader.java
 * @date 2025-08-25
 * @author Scott Davis
 */
package com.mars_sim.ui.swing.tool.svg;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.batik.anim.dom.SAXSVGDocumentFactory;
import org.apache.batik.bridge.BridgeContext;
import org.apache.batik.bridge.DocumentLoader;
import org.apache.batik.bridge.GVTBuilder;
import org.apache.batik.bridge.UserAgent;
import org.apache.batik.bridge.UserAgentAdapter;
import org.apache.batik.gvt.GraphicsNode;
import org.apache.batik.util.XMLResourceDescriptor;


/**
 * This is a static utility class that acts as a helper to load SVG images for use in the UI.
 */
public class SVGLoader {

	// Static members
	private static final Logger logger = Logger.getLogger(SVGLoader.class.getName());
	 
	public static final String SVG_DIR = "/svg/";
	public static final String SLASH = "/";
	public static final String DOT = ".";
	
	private static Map<String, GraphicsNode> svgCache;
	private static SAXSVGDocumentFactory svgFactory;
	
	/**
	 * Private constructor for utility class.
	 */
	private SVGLoader() {}

	/**
	 * Loads the SVG image with the specified name. This operation may either
	 * create a new graphics node of returned a previously created one.
	 * 
	 * @param name Name of the SVG file to load.
	 * @return GraphicsNode containing SVG image or null if none found.
	 */
	public static GraphicsNode getSVGImage(String prefix, String name) {
		if (svgCache == null) 
			svgCache = new HashMap<>();

		String fileName = SVG_DIR + prefix.replace(DOT, SLASH) + SLASH + name;
		if (svgCache.containsKey(fileName)) {
			return svgCache.get(fileName);
		}

		// Go ahead and find an image
		GraphicsNode found = null;
		URL resource = SVGLoader.class.getResource(fileName);
		if (resource != null) {
			try {
				var f = getSVGFactory();

				var doc = f.createDocument(resource.toString(), resource.openStream());
				
				UserAgent userAgent = new UserAgentAdapter();
				DocumentLoader loader = new DocumentLoader(userAgent);
				var bridgeContext = new BridgeContext(userAgent, loader);
				bridgeContext.setDynamic(true);

				found = new GVTBuilder().build(bridgeContext, doc);
			}
			catch (Exception e) {
				logger.log(Level.SEVERE, "getSVGImage error: " + e.getMessage() + ", fileName: '" + fileName + "', resource: '"
								+ resource + "'");
			}
		}

		// All push the result even if null to avoid repeatedly searchign for non-existent images.
		svgCache.put(fileName, found);

		return found;
	}

	private static SAXSVGDocumentFactory getSVGFactory() {
		if (svgFactory == null) {
			String parser = XMLResourceDescriptor.getXMLParserClassName();
			svgFactory = new SAXSVGDocumentFactory(parser);
		}
		return svgFactory;
	}
}
