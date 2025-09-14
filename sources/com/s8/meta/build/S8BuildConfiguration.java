package com.s8.meta.build;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Properties;

import com.s8.meta.environment.S8Env;

/**
 * 
 */
public class S8BuildConfiguration {
	
	
	public final static String FILENAME = "build.properties";
	
	
	public final static String MODULE_JAVA_NAME_KEY = "module.java";
	
	//public final static String TARGET_KEY = "target";
	
	public final static String DEPENDENCIES_KEY = "dependencies";
	
	public final static String MODULE_WEB_NAME = "module.web";
	

	/**
	 * target name
	 */
	private String targetName;

	/**
	 * module name
	 */
	private String moduleJavaName;

	/**
	 * module name
	 */
	private String moduleWebName;
	
	
	/**
	 * assets name
	 */
	private String moduleAssetsName;


	/**
	 * dependencies
	 */
	private String[] dependencies;

	/**
	 * 
	 * @param moduleName
	 * @param targetName
	 * @param dependencies
	 */
	public S8BuildConfiguration() {
		super();
	}
	

	public String getJavaName() {
		return moduleJavaName;
	}


	public String getWebName() {
		return moduleWebName;
	}


	public String getModuleAssetsName() {
		return moduleAssetsName;
	}


	public String getTargetName() {
		return targetName;
	}
	

	public String[] getDependencies() {
		return dependencies;
	}


	public static S8BuildConfiguration load(String targetName) throws IOException {
		
		
		String pathname = S8Env.LOCAL.getDevRootPath().resolve(targetName).resolve(FILENAME).toString();
		
		S8BuildConfiguration config = new S8BuildConfiguration();
		
		config.targetName = targetName;
		
		
		Properties properties = new Properties();
		

		try (FileInputStream fileInputStream = new FileInputStream(pathname)){

			
			properties.load(fileInputStream);

		} catch (IOException ex) {
			System.out.println(ex.getMessage());
		}

		String moduleJavaName = properties.getProperty(MODULE_JAVA_NAME_KEY);
		if(moduleJavaName != null) {
			moduleJavaName = moduleJavaName.trim();
		}
		else {
			throw new IOException("Build file is missing the ${module.java} property");
		}
		config.moduleJavaName = moduleJavaName;
		

		String[] dependencies = new String[0];
		String dependenciesProperty = properties.getProperty(DEPENDENCIES_KEY);
		if(dependenciesProperty != null) {
			String[] array = dependenciesProperty.trim().split(" *, *");
			int nDependencies = array.length;
			dependencies = new String[nDependencies];
			for (int i = 0; i < nDependencies; i++) {
				dependencies[i] = array[i];
			}
		}
		config.dependencies = dependencies;
		/* else: just no dependencies */
		
		
		String moduleWebName = properties.getProperty(MODULE_WEB_NAME);
		if(moduleWebName != null) {
			moduleWebName = moduleWebName.trim();
		}
		else {
			moduleWebName = targetName;
		}
		config.moduleWebName = moduleWebName;
		
		
		/* module name */
		return config;
	}
	

	@Override
	public String toString() {
		return "S8BuildConfiguration [\n" + "module name = " + moduleJavaName + ",\n" + "target name = " + targetName
				+ ",\n" + "dependencies = " + Arrays.toString(dependencies) + ']';
	}

}
