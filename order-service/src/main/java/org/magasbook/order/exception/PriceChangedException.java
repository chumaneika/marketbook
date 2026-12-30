package org.magasbook.order.exception;

public class PriceChangedException extends RuntimeException {
    public PriceChangedException() {
        super("Prices changed. Review the updated cart before checking out again.");
    }
}
