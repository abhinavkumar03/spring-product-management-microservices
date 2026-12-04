package com.tenarai.poc.product.exception;

public class StockReservationException extends RuntimeException {

    private final String code;
    private final int availableStock;
    private final int requestedQuantity;

    public StockReservationException(
            String code,
            String message,
            int availableStock,
            int requestedQuantity
    ) {
        super(message);
        this.code = code;
        this.availableStock = availableStock;
        this.requestedQuantity = requestedQuantity;
    }

    public String getCode() {
        return code;
    }

    public int getAvailableStock() {
        return availableStock;
    }

    public int getRequestedQuantity() {
        return requestedQuantity;
    }
}