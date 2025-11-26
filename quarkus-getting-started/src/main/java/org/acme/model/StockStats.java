package org.acme.model;

public class StockStats {
    public Integer totalStock;
    public Integer lowStock;
    public Integer outOfStock;

    public StockStats(Integer totalStock, Integer lowStock, Integer outOfStock) {
        this.totalStock = totalStock;
        this.lowStock = lowStock;
        this.outOfStock = outOfStock;
    }
}
