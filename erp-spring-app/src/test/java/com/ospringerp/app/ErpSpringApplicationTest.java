package com.ospringerp.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ospringerp.app.console.MainMenu;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.inventory.api.InventoryService;
import com.ospringerp.sales.api.SalesService;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/** Starts the real Spring context (without the interactive console) and checks the wiring. */
@SpringBootTest(properties = "ospringerp.console.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD) // fresh seed data per test
class ErpSpringApplicationTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private List<ModuleMenu> menus;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private SalesService salesService;

    @Test
    void consoleMenuIsDisabledInTests() {
        assertTrue(context.getBeansOfType(MainMenu.class).isEmpty());
    }

    @Test
    void allFiveModuleMenusAreCollectedAutomatically() {
        List<String> titles = menus.stream()
                .sorted(Comparator.comparingInt(ModuleMenu::order))
                .map(ModuleMenu::title).toList();
        assertEquals(List.of(
                "Sales Order Management",
                "Procurement Management",
                "Inventory & Warehouse Management",
                "Invoicing & Payments",
                "Accounting & Financial Reporting"), titles);
    }

    @Test
    void salesCallsTheRealInventoryBean() {
        assertFalse(salesService.canFulfil("P-005", 4).canFulfil(), "seed: only 3 available");
        assertTrue(salesService.canFulfil("P-001", 100).canFulfil());

        inventoryService.reserveStock("P-001", 100); // available 110 -> 10
        assertFalse(salesService.canFulfil("P-001", 100).canFulfil(), "Sales must see Inventory's new state");
        assertEquals(10, salesService.canFulfil("P-001", 100).available());
    }
}
