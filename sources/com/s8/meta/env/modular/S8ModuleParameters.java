package com.s8.meta.env.modular;

/**
 * 
 * @author Pierre Convert
 */
public class S8ModuleParameters {

	String version = "1.0";

	boolean hasWebSources;
	
	boolean isWebSourcesLoadingDisplayed = false;

	
	String webAssetsRootPathname = null;

	boolean isWebAssetsLoadingDisplayed = false;
	
	
	boolean hasSvcAssets = false;

	String svcAssetsLocalPathname = "static-assets";
	
	S8Codebase codebase = new S8Codebase();

	public void setVersion(String version) {
		this.version = version;
	}
	
	public void declareWebSources() {
		this.hasWebSources = true;
	}
	
	public void showWebSourcesLoading() {
		this.isWebSourcesLoadingDisplayed = true;
	}
	
	
	public void setWebAssets(String rootPathname) {
		this.webAssetsRootPathname = rootPathname;
	}
	
	public void showWebAssetsLoading() {
		this.isWebAssetsLoadingDisplayed = true;
	}
	


	public void setSvcAssets() {
		this.hasSvcAssets = true;
	}

	public void setSvcAssets(String localPathname) {
		this.hasSvcAssets = true;
		this.svcAssetsLocalPathname = localPathname;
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
