package com.ospringerp.osgi.runtime;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.BundleException;
import org.osgi.framework.Constants;
import org.osgi.framework.launch.Framework;
import org.osgi.framework.launch.FrameworkFactory;

/**
 * Runtime 2: starts an embedded Apache Felix framework, installs every jar in {@code bundle/}
 * (next to this launcher jar), starts them, and starts the Gogo shell last so the
 * {@code g!} prompt appears after all module messages.
 * <p>
 * Run: {@code java -jar erp-osgi-runtime/target/erp-osgi-runtime.jar}. Type {@code stop 0} to quit.
 */
public final class FelixLauncher {

    private static final String GOGO_SHELL = "org.apache.felix.gogo.shell";

    private FelixLauncher() {
    }

    public static void main(String[] args) throws Exception {
        Path home = launcherDirectory();
        File bundleDir = home.resolve("bundle").toFile();
        File[] jars = bundleDir.listFiles((dir, name) -> name.endsWith(".jar"));
        if (jars == null || jars.length == 0) {
            System.err.println("No bundles found in " + bundleDir + ". Run 'mvnw clean install' first.");
            System.exit(1);
        }
        Arrays.sort(jars, Comparator.comparing(File::getName));

        Map<String, String> config = new HashMap<>();
        config.put(Constants.FRAMEWORK_STORAGE, home.resolve("felix-cache").toString());
        config.put(Constants.FRAMEWORK_STORAGE_CLEAN, Constants.FRAMEWORK_STORAGE_CLEAN_ONFIRSTINIT);
        config.put("felix.log.level", "1"); // errors only

        FrameworkFactory factory = ServiceLoader.load(FrameworkFactory.class).iterator().next();
        Framework framework = factory.newFramework(config);
        framework.init();
        BundleContext context = framework.getBundleContext();

        // 1) install everything first, so the resolver sees all bundles
        List<Bundle> bundles = new ArrayList<>();
        for (File jar : jars) {
            bundles.add(context.installBundle(jar.toURI().toString()));
        }
        framework.start();

        // 2) start module bundles, Gogo shell last
        Bundle shell = null;
        for (Bundle bundle : bundles) {
            if (GOGO_SHELL.equals(bundle.getSymbolicName())) {
                shell = bundle;
            } else {
                start(bundle);
            }
        }
        if (shell != null) {
            start(shell);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                framework.stop();
                framework.waitForStop(5000);
            } catch (Exception ignored) {
                // shutting down anyway
            }
        }));
        framework.waitForStop(0);
        System.exit(0);
    }

    private static void start(Bundle bundle) {
        if (bundle.getHeaders().get(Constants.FRAGMENT_HOST) != null) {
            return; // fragments cannot be started
        }
        try {
            bundle.start();
        } catch (BundleException e) {
            System.err.println("Could not start " + bundle.getSymbolicName() + ": " + e.getMessage());
        }
    }

    private static Path launcherDirectory() throws URISyntaxException {
        return Path.of(FelixLauncher.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
    }
}
