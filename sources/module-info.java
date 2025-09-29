/**
 * 
 */
import com.s8.meta.S8Meta;
import com.s8.meta.modular.S8ModuleDescriptor;

@S8ModuleDescriptor(def = S8Meta.class)
open module com.s8.meta {
	

	exports com.s8.meta.build;
	exports com.s8.meta.build.cmd;
	exports com.s8.meta.build.io;
	exports com.s8.meta.build.js;
	exports com.s8.meta.build.props;
	
	exports com.s8.meta.environment;
	
	exports com.s8.meta.modular;
	
	
	

}