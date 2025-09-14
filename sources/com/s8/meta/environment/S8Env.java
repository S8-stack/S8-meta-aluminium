package com.s8.meta.environment;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;


/**
 * All fields effectively finals, so synchronized initialize method enable full sync
 */
public class S8Env {

	public final static String CONF_PATHNAME = "/etc/s8-conf.properties";
	
	//public final static String NODE_ID = "node.id";
	
	public final static String JAVA_HOME_KEY = "JAVA_HOME";
	
	public final static String MODE_KEY = "mode";
	

	public final static S8Env LOCAL = new S8Env();


	private boolean isInitialized = false;
	
	
	private String javaHome;

	private S8Mode selectedMode;

	private S8ModeProperties[] modes;



	private S8Env() {
	}


	
	/**
	 * 
	 */
	private synchronized void initialize() {
		if(!isInitialized) {
			

			Properties properties = new Properties();
			FileInputStream fileInputStream = null;
			try {

				fileInputStream = new FileInputStream(CONF_PATHNAME);
				properties.load(fileInputStream);

			} catch (IOException ex) {
				System.out.println(ex.getMessage());
			} finally {
				if (fileInputStream != null) {
					try {
						fileInputStream.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
				}
			}

			//this.nodeId = properties.getProperty(NODE_ID);
			
			this.javaHome = properties.getProperty(JAVA_HOME_KEY);
			
			this.selectedMode = parseMode(properties.getProperty(MODE_KEY));
			
			modes = new S8ModeProperties[S8Mode.values().length];

			for(S8Mode mode : S8Mode.values()) {
				modes[mode.ordinal()] = S8ModeProperties.parse(properties, mode);
			}

			isInitialized = true;
		}
	}



	private S8Mode parseMode(String prop) {
		switch(prop) {
		case "d" :
		case "dev" :
		case "Dev" :
		case "DEV" :
			return S8Mode.DEV;

		case "p" :
		case "prod" :
		case "Prod" :
		case "PROD" :
			return S8Mode.PROD;


		default :  return S8Mode.UNDEFINED;
		}

	}

	
	
	/**
	 * 
	 * @return the JAVA_HOME parameter
	 */
	public String getJavaHome() {
		initialize();
		return javaHome;
	}
	
	/**
	 * 
	 * @return the mode
	 */
	public S8Mode getMode() {
		initialize();
		return selectedMode;
	}


	public S8ModeProperties getModeProperties(S8Mode mode) {
		initialize();
		return modes[mode.ordinal()];
	}

	
	public Path getRootPath() {
		initialize();
		return getModeProperties(selectedMode).codeRoot;
	}
	
	
	public Path getDevRootPath() {
		initialize();
		return getModeProperties(S8Mode.DEV).codeRoot;
	}
	
	public Path getProdRootPath() {
		initialize();
		return getModeProperties(S8Mode.PROD).codeRoot;
	}
	


	public void print() {
		initialize();
		System.out.println("JAVA_HOME: " + javaHome);
		System.out.println("mode: " + selectedMode);
		getModeProperties(S8Mode.DEV).print();
		getModeProperties(S8Mode.PROD).print();
	}
	
}
