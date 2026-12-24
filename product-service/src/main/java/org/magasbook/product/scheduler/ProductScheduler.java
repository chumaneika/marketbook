package org.magasbook.product.scheduler;


import lombok.RequiredArgsConstructor;
import org.magasbook.product.service.ProductService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class ProductScheduler {

    private final ProductService productService;

    @Scheduled(fixedDelay = 30, timeUnit = TimeUnit.MINUTES)
    public void checkStock() {
        productService.checkStock();
    }

}
