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

package org.dockbox.hartshorn.util.configure;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Resolves relative positions of registrations without evaluating the registered values.
 *
 * @since 0.8.0
 *
 * @author Guus Lieben
 */
final class RegistrationOrder {

    private RegistrationOrder() {}

    /**
     * Represents a constraint on the order of registration.
     *
     * @param target the registration key that this constraint applies to
     * @param before whether the target should come before the current entry
     * @param optional whether the constraint is optional
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    record Constraint(RegistrationKey<?> target, boolean before, boolean optional) {}

    /**
     * Represents an edge in the directed graph of constraints.
     *
     * @param to the index of the target entry in the graph
     * @param after whether the edge represents an "after" constraint
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    record Edge(int to, boolean after) {}

    /**
     * Represents an entry in the graph of constraints.
     *
     * @param key the registration key of the entry
     * @param value the value associated with the registration key
     * @param source the source of the registration
     * @param constraints the list of constraints for this entry
     * @param <V> the type of the value associated with the registration key
     *
     * @since 0.8.0
     *
     * @author Guus Lieben
     */
    record Entry<V>(RegistrationKey<?> key, V value, Object source, List<Constraint> constraints) {

        Entry(V value) {
            this(null, value, value, List.of());
        }

        Entry {
            constraints = List.copyOf(constraints);
        }
    }

    /**
     * Resolves the order of registration for the given list of entries.
     *
     * @param entries the list of entries to resolve
     * @param <V> the type of the value associated with the registration key
     * @return the list of entries in the resolved order
     *
     * @throws IllegalStateException if the registration graph contains cycles or a required entry
     * is missing
     */
    static <V> List<Entry<V>> resolve(List<Entry<V>> entries) {
        if (entries.stream().allMatch(entry -> entry.constraints().isEmpty())) {
            return entries;
        }
        Map<RegistrationKey<?>, Integer> positions = new HashMap<>();
        List<List<Edge>> successors = new ArrayList<>();
        int[] incoming = new int[entries.size()];
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).key() != null) {
                positions.put(entries.get(i).key(), i);
            }
            successors.add(new ArrayList<>());
        }
        for (int i = 0; i < entries.size(); i++) {
            Entry<V> entry = entries.get(i);
            for (Constraint constraint : entry.constraints()) {
                Integer target = positions.get(constraint.target());
                if (target == null) {
                    if (constraint.optional()) {
                        continue;
                    }
                    throw new IllegalStateException(
                            entry.key() + " requires missing registration " + constraint.target());
                }
                int from = constraint.before() ? i : target;
                int to = constraint.before() ? target : i;
                successors.get(from).add(new Edge(to, !constraint.before()));
                incoming[to]++;
            }
        }

        // Prefer the most recently emitted explicit after-target, then original list position.
        // An entry's priority is final once all incoming edges are consumed and it is queued.
        int[] afterPosition = new int[entries.size()];
        PriorityQueue<Integer> ready =
                new PriorityQueue<>(Comparator.<Integer>comparingInt(index -> afterPosition[index])
                        .reversed()
                        .thenComparingInt(Integer::intValue));
        for (int i = 0; i < incoming.length; i++) {
            if (incoming[i] == 0) {
                ready.add(i);
            }
        }
        List<Entry<V>> ordered = new ArrayList<>(entries.size());
        while (!ready.isEmpty()) {
            int index = ready.remove();
            ordered.add(entries.get(index));
            for (Edge edge : successors.get(index)) {
                int next = edge.to();
                if (edge.after()) {
                    afterPosition[next] = ordered.size();
                }
                if (--incoming[next] == 0) {
                    ready.add(next);
                }
            }
        }
        if (ordered.size() != entries.size()) {
            throw new IllegalStateException("Registration cycle: " + cycle(entries, successors, incoming));
        }
        return ordered;
    }

    private static <V> List<RegistrationKey<?>> cycle(
            List<Entry<V>> entries, List<List<Edge>> successors, int[] incoming) {
        // Follow one unresolved predecessor per node to exclude downstream nodes from the diagnostic.
        int[] previous = new int[incoming.length];
        int current = 0;
        for (int i = 0; i < incoming.length; i++) {
            if (incoming[i] > 0) {
                current = i;
                for (Edge edge : successors.get(i)) {
                    previous[edge.to()] = i;
                }
            }
        }
        for (int i = 0; i < incoming.length; i++) {
            current = previous[current];
        }
        int start = current;
        List<RegistrationKey<?>> path = new ArrayList<>();
        do {
            path.add(entries.get(current).key());
            current = previous[current];
        } while (current != start);
        path.add(entries.get(start).key());
        java.util.Collections.reverse(path);
        return path;
    }
}
