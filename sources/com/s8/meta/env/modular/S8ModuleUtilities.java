package com.s8.meta.env.modular;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import com.s8.meta.env.build.S8BuildException;


/**
 * 
 */
public class S8ModuleUtilities {



	/**
	 * 
	 * @param module
	 * @return
	 * @throws S8BuildException
	 * @throws IllegalArgumentException
	 * @throws IllegalAccessException
	 * @throws NoSuchFieldException
	 * @throws SecurityException
	 */
	public static S8Module retrieveS8Counterpart(Module module, boolean isVerbose) throws 
	S8BuildException, 
	IllegalArgumentException,
	IllegalAccessException, 
	NoSuchFieldException, 
	SecurityException {


		S8ModuleDescriptor s8ModuleDescriptor = module.getAnnotation(S8ModuleDescriptor.class);
		if(s8ModuleDescriptor != null) {

			Class<?> baseClass = s8ModuleDescriptor.def();
			if(baseClass == null) {
				throw new S8BuildException("[S8META] no valid class in S8 Module descriptor for : "+module);
			}

			Field field = baseClass.getDeclaredField(S8Module.DECLARED_MODULE_FIELD);
			if(field == null) {
				throw new S8BuildException("[S8META] Missing a module object called <"+S8Module.DECLARED_MODULE_FIELD 
						+ "> for module : " +module + ", in baseClass : " + baseClass);
			}
			int fieldModifiers = field.getModifiers();
			if(!Modifier.isStatic(fieldModifiers)) {
				throw new S8BuildException("[S8META] Module <"+S8Module.DECLARED_MODULE_FIELD 
						+ "> must be static, for module : " +module + ", in baseClass : " + baseClass);
			}

			if(!Modifier.isFinal(fieldModifiers)) {
				throw new S8BuildException("[S8META] Module <"+S8Module.DECLARED_MODULE_FIELD 
						+ "> must be final, for module : " +module + ", in baseClass : " + baseClass);
			}

			S8Module s8Module = (S8Module) field.get(null);

			return s8Module;
		}
		else {
			if(isVerbose) {
				System.out.println("[S8META] Module "+module+" has no S8ModuleDescriptor annotation");	
			}
			return null;
		}
	}
}
