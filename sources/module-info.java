/**
 * 
 */
import com.s8.meta.env.S8MetaEnv;
import com.s8.meta.env.modular.S8ModuleDescriptor;

@S8ModuleDescriptor(def = S8MetaEnv.class)
open module com.s8.meta.env {
	

	/* agent */
	exports com.s8.meta.env.agent;
	exports com.s8.meta.env.agent.requests;
	exports com.s8.meta.env.agent.responses;
	
	
	exports com.s8.meta.env.build;
	exports com.s8.meta.env.build.cmd;
	exports com.s8.meta.env.build.io;
	exports com.s8.meta.env.build.js;
	exports com.s8.meta.env.build.props;
	
	exports com.s8.meta.env.environment;
	
	exports com.s8.meta.env.modular;
	
	
	

}