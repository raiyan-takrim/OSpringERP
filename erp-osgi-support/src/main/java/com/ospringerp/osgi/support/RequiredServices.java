package com.ospringerp.osgi.support;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.util.tracker.ServiceTracker;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * Waits until ALL required OSGi services are available, then starts a {@link Lifecycle};
 * stops it as soon as ANY of them disappears, and starts it again when they are all back.
 * <p>
 * One correct pattern for every module that needs more than one other module, e.g.:
 * <pre>{@code
 * required = new RequiredServices(context, "sales", new SalesLifecycle(),
 *         InventoryService.class, InvoicingService.class);
 * required.open();          // in BundleActivator.start
 * ...
 * required.close();         // in BundleActivator.stop
 * }</pre>
 * Internally it uses one {@link ServiceTracker} per required interface. If several services
 * implement the same interface, the best one (highest ranking, then oldest) is used; if the used
 * one goes away while another is still there, the lifecycle is restarted with the other one.
 * <p>
 * Note: start/stop are called while holding this object's lock, so keep them short
 * (create objects, register/unregister services) and never wait for other threads in them.
 */
public final class RequiredServices {

    /** What to do when all required services are present / when one goes away. */
    public interface Lifecycle {

        /** All required services are available: create your objects and register your services. */
        void start(Services services);

        /** A required service went away: unregister everything registered in {@link #start}. */
        void stop();
    }

    /** The currently bound service objects, looked up by interface. */
    public static final class Services {

        private final Map<Class<?>, Object> services;

        Services(Map<Class<?>, Object> services) {
            this.services = Collections.unmodifiableMap(new HashMap<>(services));
        }

        public <T> T get(Class<T> type) {
            Object service = services.get(type);
            if (service == null) {
                throw new IllegalArgumentException(type.getName() + " is not one of the required services");
            }
            return type.cast(service);
        }
    }

    private final BundleContext context;
    private final String name;
    private final Lifecycle lifecycle;
    private final List<Class<?>> required;
    private final List<ServiceTracker<?, ?>> trackers = new ArrayList<>();

    // guarded by "this"
    private final Map<Class<?>, List<ServiceReference<?>>> available = new LinkedHashMap<>();
    private final Map<ServiceReference<?>, Object> serviceObjects = new HashMap<>();
    private Map<Class<?>, ServiceReference<?>> bound; // null = lifecycle not started

    /**
     * @param context   the bundle's context (from {@code BundleActivator.start})
     * @param name      short module name used in console messages, e.g. "sales"
     * @param lifecycle what to start/stop
     * @param required  the service interfaces that must ALL be available (at least one)
     */
    public RequiredServices(BundleContext context, String name, Lifecycle lifecycle, Class<?>... required) {
        if (required.length == 0) {
            throw new IllegalArgumentException("at least one required service");
        }
        this.context = Objects.requireNonNull(context, "context");
        this.name = Objects.requireNonNull(name, "name");
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle");
        this.required = List.of(required);
        for (Class<?> type : required) {
            available.put(type, new ArrayList<>());
        }
    }

    /** Starts tracking. Call from {@code BundleActivator.start}. */
    public void open() {
        System.out.println("[" + name + "] waiting for " + missingNames());
        for (Class<?> type : required) {
            ServiceTracker<?, ?> tracker = newTracker(type);
            trackers.add(tracker);
            tracker.open();
        }
    }

    /** Stops tracking and stops the lifecycle if it was started. Call from {@code BundleActivator.stop}. */
    public void close() {
        for (ServiceTracker<?, ?> tracker : trackers) {
            tracker.close(); // calls removedService for every tracked service -> lifecycle.stop()
        }
        trackers.clear();
    }

    /** True while all required services are bound and the lifecycle is started. */
    public synchronized boolean isStarted() {
        return bound != null;
    }

    private <S> ServiceTracker<S, S> newTracker(Class<S> type) {
        return new ServiceTracker<>(context, type, new ServiceTrackerCustomizer<S, S>() {
            @Override
            public S addingService(ServiceReference<S> reference) {
                S service = context.getService(reference);
                if (service != null) {
                    added(type, reference, service);
                }
                return service;
            }

            @Override
            public void modifiedService(ServiceReference<S> reference, S service) {
                update(); // ranking may have changed
            }

            @Override
            public void removedService(ServiceReference<S> reference, S service) {
                removed(type, reference);
                context.ungetService(reference);
            }
        });
    }

    private synchronized void added(Class<?> type, ServiceReference<?> reference, Object service) {
        available.get(type).add(reference);
        serviceObjects.put(reference, service);
        update();
    }

    private synchronized void removed(Class<?> type, ServiceReference<?> reference) {
        available.get(type).remove(reference);
        update(); // stop BEFORE the service object is released
        serviceObjects.remove(reference);
    }

    private synchronized void update() {
        Map<Class<?>, ServiceReference<?>> best = new LinkedHashMap<>();
        for (Class<?> type : required) {
            // ServiceReference.compareTo: higher ranking (then lower service id) is "greater"
            available.get(type).stream().max(ServiceReference::compareTo)
                    .ifPresent(reference -> best.put(type, reference));
        }
        boolean complete = best.size() == required.size();

        if (bound != null && !best.equals(bound)) {
            bound = null;
            System.out.println("[" + name + "] " + (complete ? "required service replaced" : "missing " + missingNames())
                    + " -> stopping");
            try {
                lifecycle.stop();
            } catch (RuntimeException e) {
                System.err.println("[" + name + "] error while stopping: " + e);
            }
        }
        if (bound == null && complete) {
            Map<Class<?>, Object> services = new HashMap<>();
            best.forEach((type, reference) -> services.put(type, serviceObjects.get(reference)));
            System.out.println("[" + name + "] all required services available -> starting");
            try {
                lifecycle.start(new Services(services));
                bound = best;
            } catch (RuntimeException e) {
                System.err.println("[" + name + "] could not start: " + e);
            }
        }
    }

    private String missingNames() {
        return required.stream()
                .filter(type -> available.get(type).isEmpty())
                .map(Class::getSimpleName)
                .collect(Collectors.joining(", "));
    }
}
