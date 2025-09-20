package com.s8.meta.modular;

import java.io.IOException;
import java.nio.file.Path;

/**
 * 
 */
public class S8WebSources {

	
	private final S8Module module;

	private boolean isWebSourcesLoadingDisplayed;
	
	private String localPathname;
	
	
	
	public S8WebSources(S8Module module, S8Module.Params params) {
		
		this.module = module;
		
		/* <web-sources> */
		this.localPathname = params.webSourcesLocalPathname;
		if(localPathname == null) { localPathname = module.getTarget(); }
		
		
		isWebSourcesLoadingDisplayed = params.isWebSourcesLoadingDisplayed;
		
		/* </web-sources> */
	}
	
	
	
	/**
	 * 
	 * @return
	 * @throws IOException 
	 */
	public Path getLocalPath() throws IOException {
		return module.getRootPath().resolve(localPathname);
	}


	
	public boolean isVerbose() {
		return isWebSourcesLoadingDisplayed;
	}


	
}
