package com.ospringerp.procurement.osgi;

import com.ospringerp.procurement.api.ProcurementService;
import com.ospringerp.procurement.core.view.ProcurementView;

/**
 * Gogo commands for Procurement. So far only {@code procurement:list}: the use cases run in the Spring menu.
 * TODO (OSGi stage): add one command per use case, printing the same ProcurementView output as the Spring menu.
 */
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
