package com.ospringerp.procurement.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.procurement.api.PurchaseOrder;
import com.ospringerp.procurement.api.Vendor;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** All Procurement console output, shared by the Spring menu and the Gogo commands. */
public final class ProcurementView {

    private ProcurementView() {
    }

    public static String list(List<PurchaseOrder> items, List<Vendor> vendors) {
        Map<String, String> names = vendors.stream()
                .collect(Collectors.toMap(Vendor::id, Vendor::name, (a, b) -> a));
        ConsoleTable table = new ConsoleTable("ID", "Vendor", "Date", "Status", "Total");
        for (PurchaseOrder e : items) {
            String vendor = e.vendorId() + " " + names.getOrDefault(e.vendorId(), "(unknown)");
            table.addRow(e.id(), vendor, e.orderDate(), e.status(), e.total());
        }
        return "Purchase orders [PLACEHOLDER - owner replaces]\n" + table.render();
    }
}
