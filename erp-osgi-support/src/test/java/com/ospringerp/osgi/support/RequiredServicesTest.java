package com.ospringerp.osgi.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceRegistration;
import org.osgi.framework.launch.Framework;
import org.osgi.framework.launch.FrameworkFactory;

/** Runs RequiredServices against a real embedded Felix framework. */
class RequiredServicesTest {

    /** Stand-ins for e.g. InventoryService and InvoicingService. */
    public interface ServiceA { }

    public interface ServiceB { }

    @TempDir
    Path storage;

    private Framework framework;
    private BundleContext context;
    private final List<String> events = new ArrayList<>();
    private RequiredServices.Services lastStarted;

    private final RequiredServices.Lifecycle lifecycle = new RequiredServices.Lifecycle() {
        @Override
        public void start(RequiredServices.Services services) {
            lastStarted = services;
            events.add("start");
        }

        @Override
        public void stop() {
            events.add("stop");
        }
    };

    @BeforeEach
    void startFramework() throws Exception {
        FrameworkFactory factory = ServiceLoader.load(FrameworkFactory.class).iterator().next();
        framework = factory.newFramework(Map.of(
                Constants.FRAMEWORK_STORAGE, storage.toString(),
                Constants.FRAMEWORK_STORAGE_CLEAN, Constants.FRAMEWORK_STORAGE_CLEAN_ONFIRSTINIT));
        framework.start();
        context = framework.getBundleContext();
    }

    @AfterEach
    void stopFramework() throws Exception {
        framework.stop();
        framework.waitForStop(5000);
    }

    private <T> ServiceRegistration<T> register(Class<T> type, T service, int ranking) {
        Hashtable<String, Object> props = new Hashtable<>();
        props.put(Constants.SERVICE_RANKING, ranking);
        return context.registerService(type, service, props);
    }

    @Test
    void startsOnlyWhenAllRequiredServicesArePresent() {
        RequiredServices required = new RequiredServices(context, "test", lifecycle, ServiceA.class, ServiceB.class);
        required.open();
        register(ServiceA.class, new ServiceA() { }, 0);
        assertTrue(events.isEmpty(), "B still missing");

        ServiceB b = new ServiceB() { };
        register(ServiceB.class, b, 0);
        assertEquals(List.of("start"), events);
        assertSame(b, lastStarted.get(ServiceB.class));
        required.close();
    }

    @Test
    void stopsWhenOneGoesAwayAndRestartsWhenItReturns() {
        RequiredServices required = new RequiredServices(context, "test", lifecycle, ServiceA.class, ServiceB.class);
        register(ServiceA.class, new ServiceA() { }, 0);
        ServiceRegistration<ServiceB> b = register(ServiceB.class, new ServiceB() { }, 0);
        required.open();
        assertTrue(required.isStarted());

        b.unregister();
        assertFalse(required.isStarted());
        register(ServiceB.class, new ServiceB() { }, 0);
        assertTrue(required.isStarted());

        required.close();
        assertEquals(List.of("start", "stop", "start", "stop"), events);
    }

    @Test
    void switchesToTheRemainingServiceWhenTheBoundOneIsRemoved() {
        RequiredServices required = new RequiredServices(context, "test", lifecycle, ServiceA.class);
        ServiceA preferred = new ServiceA() { };
        ServiceA backup = new ServiceA() { };
        ServiceRegistration<ServiceA> preferredReg = register(ServiceA.class, preferred, 10);
        required.open();
        register(ServiceA.class, backup, 0); // lower ranking: keeps using "preferred", no restart
        assertSame(preferred, lastStarted.get(ServiceA.class));

        preferredReg.unregister();
        assertSame(backup, lastStarted.get(ServiceA.class));
        assertEquals(List.of("start", "stop", "start"), events);
        required.close();
    }
}
