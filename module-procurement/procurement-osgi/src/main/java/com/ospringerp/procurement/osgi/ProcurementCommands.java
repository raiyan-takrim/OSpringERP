package com.ospringerp.procurement.osgi;

import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.core.view.ProcurementView;

/** Gogo command {@code procurement:list} (PLACEHOLDER - owner replaces). */
public class ProcurementCommands {

    private final ProcurementService service;

    public ProcurementCommands(ProcurementService service) {
        this.service = service;
    }

    /** {@code procurement:list} */
    public void list() {
        System.out.print(ProcurementView.list(service.listPurchaseOrders(), service.listVendors()));
    }
}
