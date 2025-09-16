/**
 * 
 */
import com.s8.meta.modular.S8Module;

@S8Module(target = "S8-meta")
open module com.s8.meta {
	

	exports com.s8.meta.build;
	exports com.s8.meta.build.io;
	exports com.s8.meta.build.js;
	
	exports com.s8.meta.environment;
	
	exports com.s8.meta.modular;

}