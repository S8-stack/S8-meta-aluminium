package com.s8.meta.aluminium.modular;

import java.io.IOException;
import java.nio.file.Path;

import com.s8.api.meta.S8WebSources;
import com.s8.tools.env.Mode;

/**
 * 
 */
public class AlWebSources implements S8WebSources {
	
	public final static String LOCAL_PATHNAME_DEV = "web-sources";
	

	public final static String LOCAL_PATHNAME_PROD = "web-classes";

	
	private final AlModule module;

	private boolean isWebSourcesLoadingDisplayed;
	
	
	
	
	public AlWebSources(AlModule module, boolean isVerbose) {
		
		this.module = module;
	
		
		this.isWebSourcesLoadingDisplayed = isVerbose;
		
		/* </web-sources> */
	}
	
	
	
	/**
	 * 
	 * @return
	 * @throws IOException 
	 */
	public Path getLocalPath() throws IOException {
		Mode mode = module.getMode();
		switch(mode) {
		
		case CODEBASE : return module.getStackPath().resolve(LOCAL_PATHNAME_DEV);
		
		case STACK : return module.getStackPath().resolve(LOCAL_PATHNAME_PROD);
		
		default : throw new IOException("Cannot process mode : "+mode);
		} 
	}


	
	public boolean isLoadingVerbose() {
		return isWebSourcesLoadingDisplayed;
	}


	
}
