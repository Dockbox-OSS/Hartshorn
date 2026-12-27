package org.dockbox.hartshorn.test.resources;

import org.dockbox.hartshorn.launchpad.properties.EnvironmentProfilesPropertyRegistryFactory;
import org.dockbox.hartshorn.test.annotations.TestProfiles;

import java.lang.reflect.AnnotatedElement;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Locates test resources based on the {@link TestProfiles} annotation. Each profile specified
 * will be registered in the format <code>
 * {@value EnvironmentProfilesPropertyRegistryFactory#DEFAULT_CONFIGURATION_NAME}-&lt;profile&gt;.*
 * </code>.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
public class TestProfilesTestResourceLocator implements TestResourceLocator {

    @Override
    public Set<String> locateTestResources(AnnotatedElement element) {
        if (element.isAnnotationPresent(TestProfiles.class)) {
            TestProfiles testProfiles = element.getAnnotation(TestProfiles.class);
            return Arrays.stream(testProfiles.value())
                    .map(profile -> EnvironmentProfilesPropertyRegistryFactory.DEFAULT_CONFIGURATION_NAME + "-" + profile + ".*")
                    .collect(Collectors.toSet());
        }
        return Set.of();
    }
}
