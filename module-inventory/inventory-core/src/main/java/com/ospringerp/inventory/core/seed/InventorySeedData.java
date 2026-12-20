package com.ospringerp.inventory.core.seed;

import com.ospringerp.inventory.api.Category;
import com.ospringerp.inventory.api.Product;
import com.ospringerp.inventory.api.UnitOfMeasurement;
import com.ospringerp.inventory.core.repository.ProductRepository;
import com.ospringerp.inventory.core.repository.Repository;

import java.util.List;

/** Demo data for a small furniture manufacturer, loaded at start-up by both runtimes. */
public final class InventorySeedData {

    private InventorySeedData() {
    }

    public static List<Product> products() {
        return List.of(
                //          id       sku            name                    category         uom    onHand rsv min max
                new Product("P-001", "RM-OAK-2M",   "Oak Plank 2m",         "Raw Material",  "pcs",  120, 10, 40, 200),
                new Product("P-002", "RM-BRK-STL",  "Steel Bracket",        "Raw Material",  "pcs",   30,  0, 50, 300),
                new Product("P-003", "RM-SCR-100",  "Wood Screw (box 100)", "Consumable",    "box",   45,  5, 20,  80),
                new Product("P-004", "FG-CHR-OFF",  "Office Chair",         "Finished Good", "pcs",   25,  4, 10,  60),
                new Product("P-005", "FG-TBL-DIN",  "Dining Table 6-Seat",  "Finished Good", "pcs",    5,  2,  4,  20));
    }

    public static List<Category> categories() {
        return List.of(
                new Category("CAT-001", "Raw Material"),
                new Category("CAT-002", "Consumable"),
                new Category("CAT-003", "Finished Good")
        );
    }

    public static List<UnitOfMeasurement> measurements() {
        return List.of(
                new UnitOfMeasurement("MEA-001", "pcs"),
                new UnitOfMeasurement("MEA-002", "box")
        );
    }

    /** Saves every seed product, category and unit into the given repository. */
    public static void load(Repository<Product> productRepository, Repository<Category> categoryRepository, Repository<UnitOfMeasurement> measurementRepository) {
        products().forEach(productRepository::save);
        categories().forEach(categoryRepository::save);
        measurements().forEach(measurementRepository::save);
    }
}
