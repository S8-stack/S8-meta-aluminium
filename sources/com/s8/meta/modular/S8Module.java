package com.s8.meta.modular;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.BiConsumer;

import com.s8.meta.environment.S8Env;
import com.s8.meta.environment.S8Mode;


/**
 * 
 */
public class S8Module {


	public final static String DECLARED_MODULE_FIELD = "MODULE";

	public static class Params {

		String version = "1.0";

		boolean hasWebSources;

		String webSourcesLocalPathname = "web-sources";
		
		boolean isWebSourcesLoadingDisplayed = false;

		boolean hasStaticAssets = false;

		String staticAssetsLocalPathname = "static-assets";
		
		S8Codebase codebase = new S8Codebase();

		public void setVersion(String version) {
			this.version = version;
		}
		
		public void declareWebSources() {
			this.hasWebSources = true;
		}

		/*
		public void declareWebSources(String localPathname) {
			this.hasWebSources = true;
			this.webSourcesLocalPathname = localPathname;
		}
		*/
		
		public void showWebSourcesLoading() {
			this.isWebSourcesLoadingDisplayed = true;
		}


		public void setStaticAssets() {
			this.hasStaticAssets = true;
		}

		public void setStaticAssets(String localPathname) {
			this.hasStaticAssets = true;
			this.staticAssetsLocalPathname = localPathname;
		}
		
		public void addRowClass(Class<?> objectClass) {
			codebase.addRowClass(objectClass);
		}
		
		public void addRowClasses(Class<?>... objectClasses) {
			codebase.addRowClasses(objectClasses);
		}
		
		public void addSpaceClass(Class<?> objectClass) {
			codebase.addSpaceClass(objectClass);
		}
		
		public void addSpaceClasses(Class<?>... objectClasses) {
			codebase.addSpaceClasses(objectClasses);
		}
		
		public void addRepoClass(Class<?> objectClass) {
			codebase.addRepoClass(objectClass);
		}
		
		public void addRepoClasses(Class<?>... objectClasses) {
			codebase.addRepoClasses(objectClasses);
		}

	}


	@FunctionalInterface
	public interface ParamsSetter { 

		/**
		 * 
		 * @param params
		 */
		public void set(Params params); 
	}


	private final Module module;

	private final String javaName;

	private final String target;

	private final String version;


	private final boolean hasStaticAssets;

	private final String staticAssetsLocalPathname;
	
	private final S8WebSources webSources;

	private final S8Codebase codebase;
	
	private final S8Manifest manifest;
	
	private final S8Dependencies dependencies;

	/**
	 * 
	 * @param module
	 * @throws IOException
	 */
	public S8Module(String target, ParamsSetter setter) {
		super();

		this.target = target;

		Params params = new Params();
		setter.set(params);

		this.version = params.version;

		

		/* <static-assets> */
		this.hasStaticAssets = params.hasStaticAssets;
		this.staticAssetsLocalPathname = params.staticAssetsLocalPathname;
		/* </static-assets> */


		this.module = getClass().getModule();
		this.javaName = module.getName();
		
		
		webSources = params.hasWebSources ? new S8WebSources(this, params) : null;	
		
		codebase = params.codebase;
		
		manifest = new S8Manifest(module);
		
		dependencies = new S8Dependencies(module);

	}

	
	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	public S8WebSources getWebSources() throws IOException {
		if(webSources == null) { throw new IOException("This module has no web sources : "+javaName); }
		return webSources;
	}
	
	
	/**
	 * 
	 * @return
	 * @throws IOException 
	 */
	public Path getRootPath() throws IOException {
		return S8Env.LOCAL.getRootPath(getMode()).resolve(getTarget());
	}

	
	
	/**
	 * 
	 * @return
	 * @throws IOException 
	 */
	public Path getStaticAssetsLocalPath() throws IOException {
		if(!hasStaticAssets) { 
			throw new IOException("The " + javaName + " module has no static assets."); 
			}
		return S8Env.LOCAL.getRootPath(getMode()).resolve(target).resolve(staticAssetsLocalPathname);
	}	


	/**
	 * 
	 * @return
	 */
	public S8Mode getMode() {
		return manifest.getMode();
	}


	/**
	 * 
	 * @return module name according to java convention
	 */
	public String getJavaName() {
		return javaName;
	}


	/**
	 * 
	 * @return the applicable name for pathname, jar naming, etc.
	 */
	public String getTarget() {
		return target;
	}


	/**
	 * 
	 * @return the module version
	 */
	public String getVersion() {
		return version;
	}


	/**
	 * 
	 * @return true if this module has web sources, false otherwise
	 */
	public boolean hasWebSources() {
		return webSources != null;
	}



	public boolean hasStaticAssets() {
		return hasStaticAssets;
	}


	/**
	 * key : dependency module java name
	 * value : the unique S8Module
	 * @param consumer
	 */
	public void forEachDependency(BiConsumer<String, S8Module> consumer) {		
		dependencies.traverse(consumer);
	}
	
	
	public S8Codebase getCodebase() {
		return codebase;
	}

}
