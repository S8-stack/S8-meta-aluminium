package com.s8.meta.env.modular;

import java.io.IOException;
import java.nio.file.Path;

/**
 * 
 */
public class S8WebAssets {
	
	
	private final Path path;

	private boolean isWebSourcesLoadingDisplayed;
		
	
	public S8WebAssets(Path path, boolean isVerbose) {
		this.path = path;
		this.isWebSourcesLoadingDisplayed = isVerbose;
		
		/* </web-sources> */
	}
	
	
	
	/**
	 * 
	 * @return
	 * @throws IOException 
	 */
	public Path getLocalPath() throws IOException {
		return path;
	}


	
	public boolean isLoadingVerbose() {
		return isWebSourcesLoadingDisplayed;
	}


	
}
