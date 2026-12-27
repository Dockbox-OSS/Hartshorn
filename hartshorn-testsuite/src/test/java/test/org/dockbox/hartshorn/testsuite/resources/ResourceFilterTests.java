/*
 * Copyright 2019-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package test.org.dockbox.hartshorn.testsuite.resources;

import static org.dockbox.hartshorn.test.HartshornAssertions.assertThat;

import java.io.IOException;
import java.net.URI;
import org.dockbox.hartshorn.inject.annotations.Inject;
import org.dockbox.hartshorn.launchpad.environment.ClasspathResourceLocator;
import org.dockbox.hartshorn.test.annotations.TestResources;
import org.dockbox.hartshorn.test.junit.HartshornIntegrationTest;
import org.dockbox.hartshorn.util.option.Option;
import org.junit.jupiter.api.Test;

@HartshornIntegrationTest(includeBasePackages = false)
public class ResourceFilterTests {

    @Test
    void testResourcesNotAccessibleWhenNotDefined(@Inject ClasspathResourceLocator resourceLocator) throws IOException {
        Option<URI> resourceA = resourceLocator.resource("resource-a.txt");
        assertThat(resourceA).absent();
        Option<URI> resourceB = resourceLocator.resource("resource-b.txt");
        assertThat(resourceB).absent();
        Option<URI> resourceC = resourceLocator.resource("resource-dir/resource-c.txt");
        assertThat(resourceC).absent();
    }

    @Test
    @TestResources("resource-a.txt")
    void testExplicitResourcesAccessibleWhenDefined(@Inject ClasspathResourceLocator resourceLocator)
            throws IOException {
        Option<URI> resourceA = resourceLocator.resource("resource-a.txt");
        assertThat(resourceA).present();

        Option<URI> resourceB = resourceLocator.resource("resource-b.txt");
        assertThat(resourceB).absent();
        Option<URI> resourceC = resourceLocator.resource("resource-dir/resource-c.txt");
        assertThat(resourceC).absent();
    }

    @Test
    @TestResources("resource-dir/resource-c.txt")
    void testExplicitDirectoryResourcesAccessibleWhenDefined(@Inject ClasspathResourceLocator resourceLocator)
            throws IOException {
        Option<URI> resourceC = resourceLocator.resource("resource-dir/resource-c.txt");
        assertThat(resourceC).present();

        Option<URI> resourceA = resourceLocator.resource("resource-a.txt");
        assertThat(resourceA).absent();
        Option<URI> resourceB = resourceLocator.resource("resource-b.txt");
        assertThat(resourceB).absent();
    }

    @Test
    @TestResources("resource-a.*")
    void testExplicitWildcardResourcesAccessibleWhenDefined(@Inject ClasspathResourceLocator resourceLocator)
            throws IOException {
        Option<URI> resourceA = resourceLocator.resource("resource-a.txt");
        assertThat(resourceA).present();
        Option<URI> resourceA2 = resourceLocator.resource("resource-a.txt2");
        assertThat(resourceA2).present();

        Option<URI> resourceB = resourceLocator.resource("resource-b.txt");
        assertThat(resourceB).absent();
        Option<URI> resourceC = resourceLocator.resource("resource-dir/resource-c.txt");
        assertThat(resourceC).absent();
    }

    @Test
    @TestResources("resource-dir/*")
    void testExplicitDirectoryWildcardResourcesAccessibleWhenDefined(@Inject ClasspathResourceLocator resourceLocator)
            throws IOException {
        Option<URI> resourceA = resourceLocator.resource("resource-a.txt");
        assertThat(resourceA).absent();
        Option<URI> resourceB = resourceLocator.resource("resource-b.txt");
        assertThat(resourceB).absent();

        Option<URI> resourceC = resourceLocator.resource("resource-dir/resource-c.txt");
        assertThat(resourceC).present();
    }
}
