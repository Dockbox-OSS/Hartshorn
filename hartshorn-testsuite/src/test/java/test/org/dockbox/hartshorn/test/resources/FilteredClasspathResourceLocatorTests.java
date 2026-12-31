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

package test.org.dockbox.hartshorn.test.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;
import static org.dockbox.hartshorn.test.HartshornAssertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.util.Set;
import org.dockbox.hartshorn.launchpad.environment.ClasspathResourceLocator;
import org.dockbox.hartshorn.test.FilteredClasspathResourceLocator;
import org.dockbox.hartshorn.util.option.Option;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FilteredClasspathResourceLocatorTests {

    private final RecordingLocator delegate = new RecordingLocator();

    private static final Set<String> PATTERNS = Set.of("exact.txt", "resource-a.*", "resource-dir/*");

    @ParameterizedTest
    @ValueSource(strings = {"exact.txt", "resource-a.txt2", "resource-dir/nested/file.txt"})
    void exposedNamesReachBothLookups(String name) throws IOException {
        var locator = new FilteredClasspathResourceLocator(PATTERNS, this.delegate);
        assertThat(locator.resource(name)).contains(URI.create(name));
        assertThat(locator.resources(name)).containsExactly(URI.create(name));
    }

    @Test
    void standaloneWildcardExposesEveryName() throws IOException {
        var locator = new FilteredClasspathResourceLocator(Set.of("*"), this.delegate);
        String name = "any/file.txt";
        assertThat(locator.resource(name)).contains(URI.create(name));
        assertThat(locator.resources(name)).containsExactly(URI.create(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"exact.txt2", "resource-abc.txt", "resource-directory/file.txt", "other/file.txt"})
    void hiddenNamesNeverReachTheDelegate(String name) throws IOException {
        var locator = new FilteredClasspathResourceLocator(PATTERNS, this.delegate);
        assertThat(locator.resource(name)).absent();
        assertThat(locator.resources(name)).isEmpty();
        assertThat(this.delegate.calls).isZero();
    }

    @Test
    void missingExposedResourceStaysAbsent() throws IOException {
        var locator = new FilteredClasspathResourceLocator(Set.of("missing"), this.delegate);
        assertThat(locator.resource("missing")).absent();
        assertThat(locator.resources("missing")).isEmpty();
        assertThat(this.delegate.calls).isEqualTo(2);
    }

    @Test
    void exposedLookupPropagatesDelegateFailure() {
        var locator = new FilteredClasspathResourceLocator(Set.of("broken"), this.delegate);
        assertThatIOException().isThrownBy(() -> locator.resource("broken"));
        assertThatIOException().isThrownBy(() -> locator.resources("broken"));
    }

    @Test
    void classpathRootIsDelegated() {
        var locator = new FilteredClasspathResourceLocator(Set.of(), this.delegate);
        assertThat(locator.classpathUri()).isEqualTo(this.delegate.classpathUri());
    }

    private static class RecordingLocator implements ClasspathResourceLocator {
        private int calls;

        @Override
        public Option<URI> resource(String name) throws IOException {
            this.calls++;
            if ("broken".equals(name)) {
                throw new IOException(name);
            }
            return "missing".equals(name) ? Option.empty() : Option.of(URI.create(name));
        }

        @Override
        public Set<URI> resources(String name) throws IOException {
            return this.resource(name).stream().collect(java.util.stream.Collectors.toSet());
        }

        @Override
        public URI classpathUri() {
            return URI.create("file:/test/");
        }
    }
}
