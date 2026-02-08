package com.s8.meta.env.modular;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.BiConsumer;

import com.s8.meta.env.environment.S8Env;
import com.s8.meta.env.environment.S8Mode;


/**
 * 
 */
public class S8Module {


	public final static String DECLARED_MODULE_FIELD = "MODULE";

	

	private final Module module;

	private final String javaName;

	private final String target;

	private final String version;


	private final boolean hasStaticAssets;

	private final String staticAssetsLocalPathname;
	
	private final S8WebSources webSources;

	private final S8WebAssets webAssets;

	private final S8Codebase codebase;
	
	private final S8Manifest manifest;
	
	private final S8Dependencies dependencies;

	/**
	 * 
	 * @param module
	 * @throws IOException
	 */
	public S8Module(String target, S8ModuleParamsSetter setter) {
		super();

		this.target = target;

		S8ModuleParameters params = new S8ModuleParameters();
		setter.set(params);

		this.version = params.version;

		

		/* <static-assets> */
		this.hasStaticAssets = params.hasSvcAssets;
		this.staticAssetsLocalPathname = params.svcAssetsLocalPathname;
		/* </static-assets> */


		this.module = getClass().getModule();
		this.javaName = module.getName();
		
		
		webSources = params.hasWebSources ? new S8WebSources(this, params.isWebSourcesLoadingDisplayed) : null;	
		
		webAssets = params.webAssetsRootPathname != null ? new S8WebAssets(Path.of(params.webAssetsRootPathname), params.isWebSourcesLoadingDisplayed) : null;	
		
		codebase = params.codebase;
		
		manifest = new S8Manifest(module);
		
		dependencies = new S8Dependencies(module);

	}

	/**
	 * 
	 * @return
	 * @throws IOException 
	 */
	public Path getStackPath() throws IOException {
		return S8Env.LOCAL.getStackPath(getMode()).resolve(getTarget());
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
		return S8Env.LOCAL.getStackPath(getMode()).resolve(target).resolve(staticAssetsLocalPathname);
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
	 * @return true if this module has web sources, false otherwise
	 */
	public boolean hasWebAssets() {
		return webAssets != null;
	}
	

	
	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	public S8WebAssets getWebAssets() throws IOException {
		if(webAssets == null) { throw new IOException("This module has no web assets : "+javaName); }
		return webAssets;
	}
	
	



	/**
	 * 
	 * @return
	 */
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
