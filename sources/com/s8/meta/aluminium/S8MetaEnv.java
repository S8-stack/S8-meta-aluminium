package com.s8.meta.aluminium;

import com.s8.api.S8;
import com.s8.api.meta.S8Module;

public class S8MetaEnv  {
	

	public final static S8Module MODULE = S8.MODULE_FACTORY.create("S8/S8-meta-aluminium", S8MetaEnv.class, s -> {
		s.declareWebSources();
	});

}
