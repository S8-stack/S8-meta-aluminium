package com.s8.meta.modular;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.jar.Manifest;

import com.s8.meta.environment.S8Mode;

class S8Manifest {


	private final Module module;
	
	private boolean isLoaded = false;

	private S8Mode mode;
	
	
	public S8Manifest(Module module) {
		super();
		this.module = module;
	}
	
	

	/**
	 * 
	 * @return
	 */
	public S8Mode getMode() {
		discover();
		return mode;
	}
	
	/**
	 * 
	 */
	private synchronized void discover() {
		if(!isLoaded) {
			if(module.isNamed()) {

				ClassLoader loader = module.getClassLoader();

				URL manifestUrl = loader.getResource("META-INF/MANIFEST.MF");

				if (manifestUrl != null) {
					try (InputStream is = manifestUrl.openStream()) {

						Manifest manifest = new Manifest(is);

						String modeTag = manifest.getMainAttributes().getValue("Build-Mode");

						mode = modeTag != null ? S8Mode.parse(modeTag) : S8Mode.DEV;

					} catch (IOException e) {
						e.printStackTrace();
						mode = S8Mode.UNDEFINED;
					}
				}
				else {

					/* by default, assume dev mode */
					mode = S8Mode.DEV;
				}
			}
			else {
				mode = S8Mode.UNDEFINED;
			}


			isLoaded = true;
		}
	}
	
	
}
