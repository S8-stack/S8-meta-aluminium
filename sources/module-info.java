/**
 * 
 */
import com.s8.api.meta.S8ModuleDescriptor;
import com.s8.meta.aluminium.S8MetaEnv;

@S8ModuleDescriptor(def = S8MetaEnv.class)
open module com.s8.meta.aluminium {
	
	
	provides com.s8.api.meta.S8ModuleFactory with com.s8.meta.aluminium.modular.AlModuleFactory;

	provides com.s8.api.log.S8Log with com.s8.meta.aluminium.log.v2.S8JsonLog;


	exports com.s8.meta.aluminium;
	exports com.s8.meta.aluminium.js;
	exports com.s8.meta.aluminium.modular;
	exports com.s8.meta.aluminium.log.v2;
	
	
	requires transitive com.s8.api;
	requires transitive com.s8.tools;

	requires com.s8.base.io.json;

}