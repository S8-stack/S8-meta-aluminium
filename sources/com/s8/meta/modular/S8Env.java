package com.s8.meta.modular;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;

public class S8Env {

	public final static String CONF_PATHNAME = "/etc/s8-conf.properties";
	
	public final static String JAVA_HOME_KEY = "JAVA_HOME";
	
	public final static String MODE_KEY = "mode";

	public final static String ROOT_PATHS_KEY = "rootPaths";
	

	public final static S8Env LOCAL = new S8Env();


	private boolean isInitialized = false;
	
	
	private String javaHome;

	private S8Mode mode;

	private Path[] rootPaths = new Path[S8Mode.values().length];



	private S8Env() {
	}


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

			this.javaHome = properties.getProperty(JAVA_HOME_KEY);
			
			this.mode = parseMode(properties.getProperty(MODE_KEY));
			
			
			setPathEntry(S8Mode.DEV, Path.of(properties.getProperty(ROOT_PATHS_KEY+".dev")));
			setPathEntry(S8Mode.PROD, Path.of(properties.getProperty(ROOT_PATHS_KEY+".prod")));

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

	public String getJavaHome() {
		initialize();
		return javaHome;
	}
	
	public S8Mode getMode() {
		initialize();
		return mode;
	}


	public Path getRootPath() {
		initialize();
		return getPathEntry(mode);
	}
	
	
	public Path getDevRootPath() {
		initialize();
		return getPathEntry(S8Mode.DEV);
	}
	
	public Path getProdRootPath() {
		initialize();
		return getPathEntry(S8Mode.PROD);
	}


	public void print() {
		initialize();
		System.out.println("JAVA_HOME: " + javaHome);
		System.out.println("mode: " + mode);
		System.out.println("rootPaths[dev]: " + getPathEntry(S8Mode.DEV));
		System.out.println("rootPaths[prod]: " + getPathEntry(S8Mode.PROD));
	}
	
	
	/*
	 * internal map
	 */
	
	private void setPathEntry(S8Mode mode, Path path) {
		rootPaths[mode.ordinal()] = path;
	}
	
	private Path getPathEntry(S8Mode mode) {
		return rootPaths[mode.ordinal()];
	}
}
