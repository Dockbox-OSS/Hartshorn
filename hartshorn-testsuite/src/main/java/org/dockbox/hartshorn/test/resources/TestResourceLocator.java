package org.dockbox.hartshorn.test;

import java.lang.reflect.AnnotatedElement;
import java.util.Set;

public interface TestResourceLocator {

    Set<String> locateTestResources(AnnotatedElement element);
}
