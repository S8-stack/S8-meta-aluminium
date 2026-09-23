/**
 * 
 */
import com.s8.api.meta.S8ModuleDescriptor;
import com.s8.meta.aluminium.S8MetaEnv;

@S8ModuleDescriptor(def = S8MetaEnv.class)
open module com.s8.meta.aluminium {
	
	
	provides com.s8.api.meta.S8ModuleFactory with com.s8.meta.aluminium.modular.AlModuleFactory;


	exports com.s8.meta.aluminium.environment;
	exports com.s8.meta.aluminium.js;
	
	exports com.s8.meta.aluminium.modular;
	
	
	requires transitive com.s8.api;
	requires transitive com.s8.tools;

}