package org.magasbook.order.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration(proxyBeanMethods = false)
class SchedulingConfig {
    @Bean
    ThreadPoolTaskScheduler kafkaScheduler() {
        return scheduler("order-kafka-");
    }

    @Bean
    ThreadPoolTaskScheduler orderScheduler() {
        return scheduler("order-maintenance-");
    }

    private ThreadPoolTaskScheduler scheduler(String prefix) {
        var scheduler = new ThreadPoolTaskScheduler();
        scheduler.setThreadNamePrefix(prefix);
        return scheduler;
    }
}
