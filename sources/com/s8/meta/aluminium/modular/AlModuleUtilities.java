package com.s8.meta.aluminium.modular;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import com.s8.api.exceptions.S8BuildException;
import com.s8.api.meta.S8ModuleDescriptor;



/**
 * 
 */
public class AlModuleUtilities {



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
	public static AlModule retrieveS8Counterpart(Module module, boolean isVerbose) throws 
	S8ModuleException, 
	IllegalArgumentException,
	IllegalAccessException, 
	NoSuchFieldException, 
	SecurityException {


		S8ModuleDescriptor s8ModuleDescriptor = module.getAnnotation(S8ModuleDescriptor.class);
		if(s8ModuleDescriptor != null) {

			Class<?> baseClass = s8ModuleDescriptor.def();
			if(baseClass == null) {
				throw new S8ModuleException(module, "[S8META] no valid class in S8 Module descriptor for : "+module);
			}

			Field field = baseClass.getDeclaredField(AlModule.DECLARED_MODULE_FIELD);
			if(field == null) {
				throw new S8ModuleException(module, "[S8META] Missing a module object called <"+AlModule.DECLARED_MODULE_FIELD 
						+ "> for module : " +module + ", in baseClass : " + baseClass);
			}
			int fieldModifiers = field.getModifiers();
			if(!Modifier.isStatic(fieldModifiers)) {
				throw new S8ModuleException(module, "[S8META] Module <"+AlModule.DECLARED_MODULE_FIELD 
						+ "> must be static, for module : " +module + ", in baseClass : " + baseClass);
			}

			if(!Modifier.isFinal(fieldModifiers)) {
				throw new S8ModuleException(module, "[S8META] Module <"+AlModule.DECLARED_MODULE_FIELD 
						+ "> must be final, for module : " +module + ", in baseClass : " + baseClass);
			}

			AlModule s8Module = (AlModule) field.get(null);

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
