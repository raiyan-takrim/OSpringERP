package com.ospringerp.app;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Rule: every bean defined in {@code com.ospringerp.<module>.spring} must have a name starting with
 * {@code <module>} (e.g. {@code inventoryProductRepository}, not {@code productRepository}).
 * <p>
 * Why: all modules share ONE Spring context and Spring Boot refuses to start if two modules define
 * a bean with the same name (e.g. Sales and Invoicing both writing {@code customerRepository()}).
 * Prefixing with the module name makes such clashes impossible.
 */
@SpringBootTest(properties = "ospringerp.console.enabled=false")
class BeanNamingConventionTest {

    private static final Pattern MODULE_PACKAGE = Pattern.compile("^com\\.ospringerp\\.(\\w+)\\.spring\\.");

    @Autowired
    private ConfigurableListableBeanFactory beanFactory;

    @Test
    void moduleBeanNamesStartWithTheModuleName() {
        List<String> violations = new ArrayList<>();
        int checked = 0;
        for (String name : beanFactory.getBeanDefinitionNames()) {
            BeanDefinition definition = beanFactory.getBeanDefinition(name);
            String definingClass = definition.getFactoryBeanName() != null
                    ? beanFactory.getType(definition.getFactoryBeanName()).getName() // @Bean method in an XConfig
                    : definition.getBeanClassName();                                  // @Component class
            if (definingClass == null) {
                continue;
            }
            Matcher matcher = MODULE_PACKAGE.matcher(definingClass);
            if (matcher.find()) {
                checked++;
                String module = matcher.group(1);
                if (!name.startsWith(module)) {
                    violations.add(name + " (defined in " + module + ") should start with '" + module + "'");
                }
            }
        }
        assertTrue(checked >= 20, "expected beans from all 5 modules, found " + checked);
        assertTrue(violations.isEmpty(), "Bean naming rule broken:\n" + String.join("\n", violations));
    }
}
