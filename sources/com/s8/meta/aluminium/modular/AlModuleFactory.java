package com.s8.meta.aluminium.modular;

import com.s8.api.meta.S8Module;
import com.s8.api.meta.S8ModuleFactory;
import com.s8.api.meta.S8ModuleParamsSetter;

public class AlModuleFactory implements S8ModuleFactory {

	@Override
	public S8Module create(String target, Class<?> rootClass, S8ModuleParamsSetter setter) {
		return new AlModule(target, rootClass, setter);
	}
}
