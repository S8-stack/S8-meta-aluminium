package com.s8.meta.env.modular;

import java.io.IOException;
import java.nio.file.Path;

import com.s8.meta.env.environment.S8Mode;

/**
 * 
 */
public class S8WebSources {
	
	public final static String LOCAL_PATHNAME_DEV = "web-sources";
	

	public final static String LOCAL_PATHNAME_PROD = "web-classes";

	
	private final S8Module module;

	private boolean isWebSourcesLoadingDisplayed;
	
	
	
	
	public S8WebSources(S8Module module, boolean isVerbose) {
		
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
		S8Mode mode = module.getMode();
		switch(mode) {
		
		case DEV : return module.getStackPath().resolve(LOCAL_PATHNAME_DEV);
		
		case PROD : return module.getStackPath().resolve(LOCAL_PATHNAME_PROD);
		
		default : throw new IOException("Cannot process mode : "+mode);
		} 
	}


	
	public boolean isLoadingVerbose() {
		return isWebSourcesLoadingDisplayed;
	}


	
}
