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
	public final String moduleName;

	/**
	 * target name
	 */
	public final String targetName;

	/**
	 * dependencies
	 */
	public final String[] dependencies;

	/**
	 * 
	 * @param moduleName
	 * @param targetName
	 * @param dependencies
	 */
	public S8BuildConfiguration(String moduleName, String targetName, String[] dependencies) {
		super();
		this.moduleName = moduleName;
		this.targetName = targetName;
		this.dependencies = dependencies;
	}

	public static S8BuildConfiguration load(Path path) throws IOException {
		return load(path.toString());
	}
	
	
	public static S8BuildConfiguration load(String pathname) throws IOException {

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

		String moduleName = properties.getProperty("module");
		if(moduleName != null) {
			moduleName = moduleName.trim();
		}
		else {
			throw new IOException("Build file is missing the module property");
		}

		String targetName = properties.getProperty("target");
		if(targetName != null) {
			targetName = targetName.trim();
		}
		else {
			throw new IOException("Build file is missing the target property");
		}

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
		/* else: just no dependencies */
		
		
		/* module name */
		return new S8BuildConfiguration(moduleName, targetName, dependencies);
	}
	

	@Override
	public String toString() {
		return "S8BuildConfiguration [\n" + "module name = " + moduleName + ",\n" + "target name = " + targetName
				+ ",\n" + "dependencies = " + Arrays.toString(dependencies) + ']';
	}

}
