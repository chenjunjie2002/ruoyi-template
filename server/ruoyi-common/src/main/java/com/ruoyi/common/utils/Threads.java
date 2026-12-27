package com.ruoyi.common.utils;


import lombok.extern.log4j.Log4j2;
import java.util.concurrent.*;

/**
 * 线程相关工具类.
 *
 * @author ruoyi
 */
@Log4j2
public class Threads {
    /**
     * 暂停当前线程，收到中断时提前返回。
     *
     * @param milliseconds 等待的毫秒数
     */
    public static void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            return;
        }
    }

    /**
     * 停止接收新任务，等待超时后尝试中断剩余任务。
     *
     * @param pool 待关闭的线程池
     */
    public static void shutdownAndAwaitTermination(ExecutorService pool) {
        if (pool != null && !pool.isShutdown()) {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(120, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                    if (!pool.awaitTermination(120, TimeUnit.SECONDS)) {
                        log.info("Pool did not terminate");
                    }
                }
            } catch (InterruptedException ie) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * 记录异步任务抛出的异常，必要时从已完成的 Future 提取原因。
     *
     * @param r 执行结束的任务
     * @param t 执行器捕获的异常，可为空
     */
    public static void printException(Runnable r, Throwable t) {
        if (t == null && r instanceof Future<?>) {
            try {
                Future<?> future = (Future<?>) r;
                if (future.isDone()) {
                    future.get();
                }
            } catch (CancellationException ce) {
                t = ce;
            } catch (ExecutionException ee) {
                t = ee.getCause();
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
        }
        if (t != null) {
            log.error(t.getMessage(), t);
        }
    }
}
