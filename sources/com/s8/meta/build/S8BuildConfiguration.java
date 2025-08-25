package com.s8.meta.build;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;

/**
 * 
 */
public class S8BuildConfiguration {
	
	
	public final static String PATHNAME = "build.properties";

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
	 * target name
	 */
	private String targetName;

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





	public static S8BuildConfiguration load(Path path) throws IOException {
		return load(path.toString());
	}
	
	
	public static S8BuildConfiguration load(String pathname) throws IOException {

		S8BuildConfiguration config = new S8BuildConfiguration();
		Properties properties = new Properties();
		FileInputStream fileInputStream = null;

		try {

			fileInputStream = new FileInputStream(pathname);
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

		String moduleJavaName = properties.getProperty("module.java");
		if(moduleJavaName != null) {
			moduleJavaName = moduleJavaName.trim();
		}
		else {
			throw new IOException("Build file is missing the module property");
		}
		config.moduleJavaName = moduleJavaName;
		
		
		String targetName = properties.getProperty("target");
		if(targetName != null) {
			targetName = targetName.trim();
		}
		else {
			throw new IOException("Build file is missing the target property");
		}
		config.targetName = targetName;
		

		String[] dependencies = new String[0];
		String dependenciesProperty = properties.getProperty("dependencies");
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
		
		
		String moduleWebName = properties.getProperty("module.web");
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
