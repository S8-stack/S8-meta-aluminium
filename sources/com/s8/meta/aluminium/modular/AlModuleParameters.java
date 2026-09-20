package com.s8.meta.aluminium.modular;

import com.s8.api.meta.S8ModuleParameters;

/**
 * 
 * @author Pierre Convert
 */
public class AlModuleParameters implements S8ModuleParameters {


	boolean hasWebSources;
	
	boolean isWebSourcesLoadingDisplayed = false;

	
	String webAssetsRootPathname = null;

	boolean isWebAssetsLoadingDisplayed = false;
	
	
	boolean hasSvcAssets = false;

	String svcAssetsLocalPathname = "static-assets";
	
	AlCodebase codebase = new AlCodebase();

	
	@Override
	public void declareWebSources() {
		this.hasWebSources = true;
	}

	
	@Override
	public void showWebSourcesLoading() {
		this.isWebSourcesLoadingDisplayed = true;
	}
	
	@Override
	public void setWebAssets(String rootPathname) {
		this.webAssetsRootPathname = rootPathname;
	}

	@Override
	public void showWebAssetsLoading() {
		this.isWebAssetsLoadingDisplayed = true;
	}
	
	@Override
	public void setSvcAssets() {
		this.hasSvcAssets = true;
	}

	@Override
	public void setSvcAssets(String localPathname) {
		this.hasSvcAssets = true;
		this.svcAssetsLocalPathname = localPathname;
	}
	
	@Override
	public void addRowClass(Class<?> objectClass) {
		codebase.addRowClass(objectClass);
	}
	
	@Override
	public void addRowClasses(Class<?>... objectClasses) {
		codebase.addRowClasses(objectClasses);
	}

	@Override
	public void addSpaceClass(Class<?> objectClass) {
		codebase.addSpaceClass(objectClass);
	}
	
	@Override
	public void addSpaceClasses(Class<?>... objectClasses) {
		codebase.addSpaceClasses(objectClasses);
	}
	
	@Override
	public void addRepoClass(Class<?> objectClass) {
		codebase.addRepoClass(objectClass);
	}
	
	
	@Override
	public void addRepoClasses(Class<?>... objectClasses) {
		codebase.addRepoClasses(objectClasses);
	}
}
