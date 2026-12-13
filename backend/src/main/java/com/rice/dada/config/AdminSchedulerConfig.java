package com.rice.dada.config;

import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.schedulers.Schedulers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 自定义 Admin Scheduler
 * @author ricejson
 */
@Configuration
public class AdminSchedulerConfig {

    /**
     * 核心线程数
     */
    private static final int POOL_SIZE = 10;

    @Bean
    public Scheduler adminScheduler() {
        final AtomicInteger threadNumber = new AtomicInteger(0);
        // 自定义线程工厂
        ThreadFactory threadFactory = new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread thread = new Thread(r, "AdminThreadPool-" + threadNumber.getAndIncrement());
                thread.setDaemon(false);
                return thread;
            }
        };
        ScheduledExecutorService scheduledExecutorService = Executors.newScheduledThreadPool(POOL_SIZE, threadFactory);
        return Schedulers.from(scheduledExecutorService);
    }
}
