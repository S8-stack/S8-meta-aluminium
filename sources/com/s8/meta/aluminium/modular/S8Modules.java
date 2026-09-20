package com.s8.meta.aluminium.modular;

/**
 * S8 module
 */
public class S8Modules {
	
	
	public final static S8Modules CENTER = new S8Modules();
	

	/**
	 * 
	 */
	//private final Map<String, S8Module> map = new HashMap<>(256);

	//private final Object lock = new Object();
	
	private S8Modules() {
		super();
	}


	/**
	 * 
	 * @param type
	 * @return
	 * @throws IOException
	 */
	/*
	public S8Module getProps(Class<?> type) throws IOException {
		return getProps(type.getModule());
	}
	*/
	
	/**
	 * 
	 * @param type
	 * @return
	 * @throws IOException
	 */
	/*
	public S8Module getProps(Module module) throws IOException {
		
		if(module != null) {
			String key = module.getName();
			if(key != null) {
				synchronized (lock) {
					S8Module props = map.get(key);
					if(props == null) {
						map.put(key, props = new S8Module(module));
					}
					return props;
				}
			}
			else {
				throw new IOException("This type belongs to an unnamed module");
			}	
		}
		else {
			throw new IOException("no module");
		}
	}
	*/
	
	
}
