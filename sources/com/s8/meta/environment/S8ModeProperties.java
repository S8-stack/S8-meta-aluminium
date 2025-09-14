package com.s8.meta.environment;

import java.nio.file.Path;
import java.util.Properties;

/**
 * 
 */
public class S8ModeProperties {
	
	public final static String ROOT_PATH_KEY = ".rootPath";
	
	
	public static S8ModeProperties parse(Properties properties, S8Mode mode) {
		
		String pathname;
		
		pathname = properties.getProperty(mode.key + ROOT_PATH_KEY);
		Path codeRoot = pathname != null ? Path.of(pathname) : null;
		
		return new S8ModeProperties(mode, codeRoot);
	}
	

	public S8Mode mode;
	
	public final Path codeRoot;
	
	/**
	 * 
	 * @param mode
	 * @param codeRoot
	 * @param dbRoot
	 */
	public S8ModeProperties(S8Mode mode, Path codeRoot) {
		super();
		this.mode = mode;
		this.codeRoot = codeRoot;
	}
	
	
	public void print() {
		System.out.println("mode KEY = " + mode.key);
		System.out.println("code root path: " + codeRoot);
	}
	
}
