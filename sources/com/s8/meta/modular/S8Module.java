package com.s8.meta.modular;

import java.nio.file.Path;

import com.s8.meta.environment.S8Env;


/**
 * S8 module
 */
public class S8Module {
	
	public final static String DEFAULT_WEB_SOURCES = "web-sources";
	
	public final static String DEFAULT_STATIC_ASSETS = "static-assets";



	
	public final class Params {
		
		/**
		 * The name of the module
		 */
		//public String javaModuleName;
		
		public String modulePathname;
		
		public String webPath;
		
		public String webSources = DEFAULT_WEB_SOURCES;
		
		public String staticAssets = DEFAULT_STATIC_ASSETS;
		
		//public S8Module[] dependencies = new S8Module[] { };
		
		
	}
	
	
	public @FunctionalInterface interface ParamsBuilder {
		
		public void build(Params params);
		
	}
	
	
	//public final String javaModuleName;
	
	public final String modulePathname;
	
	public final String webPath;
	
	public final String webSourcesPathname;
	
	public final String staticAssetsPathname;
	
	//public final S8Module[] dependencies;

	
	public S8Module(ParamsBuilder paramsBuilder) {
		super();
		Params params = new Params();
		
		paramsBuilder.build(params);
		
		/*
		if(params.javaModuleName == null) { System.err.println("[S8-META] ERROR : Module name is not set!"); }
		this.javaModuleName = params.javaModuleName;
		*/
		
		if(params.modulePathname == null) { System.err.println("[S8-META] ERROR : Module name is not set!"); }
		this.modulePathname = params.modulePathname;
		
		this.webPath = params.webPath;
		this.webSourcesPathname = params.webSources;
		this.staticAssetsPathname = params.staticAssets;
		
		//this.dependencies = params.dependencies;
	}
	
	
	/**
	 * 
	 * @return
	 */
	public String getModulePathname() {
		return modulePathname;
	}
	
	
	/**
	 * 
	 * @return
	 */
	public Path getWebSourcesLocalPath() {
		return S8Env.LOCAL.getRootPath().resolve(modulePathname).resolve(webSourcesPathname);
	}
	
	
	/**
	 * 
	 * @return
	 */
	public Path getStaticAssetsLocalPath() {
		return S8Env.LOCAL.getRootPath().resolve(modulePathname).resolve(staticAssetsPathname);
	}	
	

	
	
}
