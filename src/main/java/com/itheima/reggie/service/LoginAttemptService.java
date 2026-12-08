package com.itheima.reggie.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录失败计数与账号锁定
 *
 * 规则：同一账号（员工按登录账号、顾客按手机号）在 5 分钟内累计失败 5 次，锁定 5 分钟。
 * 锁定期间即使密码正确也拒绝登录。登录成功会清空该账号的失败记录。
 *
 * 计数保存在内存中，重启应用后清空。如果要多机部署，把这里的 Map 换成 Redis 即可。
 */
@Slf4j
@Service
public class LoginAttemptService {

    /** 时间窗口：5 分钟 */
    public static final long WINDOW_MILLIS = 5 * 60 * 1000L;
    /** 窗口内允许的最大失败次数 */
    public static final int MAX_FAIL = 5;
    /** 锁定时长：5 分钟 */
    public static final long LOCK_MILLIS = 5 * 60 * 1000L;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    private static class Attempt {
        /** 最近窗口内的失败时间点 */
        private final Deque<Long> failTimes = new ArrayDeque<>();
        /** 锁定截止时间戳，0 表示未锁定 */
        private long lockUntil = 0L;
    }

    /**
     * 剩余锁定秒数，0 表示未锁定
     */
    public long getLockRemainSeconds(String accountKey) {
        Attempt attempt = attempts.get(accountKey);
        if (attempt == null) {
            return 0L;
        }
        synchronized (attempt) {
            long remain = attempt.lockUntil - System.currentTimeMillis();
            if (remain <= 0) {
                return 0L;
            }
            // 向上取整到秒
            return (remain + 999) / 1000;
        }
    }

    /**
     * 记录一次登录失败，达到阈值时锁定
     */
    public void onLoginFail(String accountKey) {
        Attempt attempt = attempts.computeIfAbsent(accountKey, k -> new Attempt());
        synchronized (attempt) {
            long now = System.currentTimeMillis();
            // 丢弃窗口之外的失败记录
            while (!attempt.failTimes.isEmpty() && now - attempt.failTimes.peekFirst() > WINDOW_MILLIS) {
                attempt.failTimes.pollFirst();
            }
            attempt.failTimes.addLast(now);

            if (attempt.failTimes.size() >= MAX_FAIL) {
                attempt.lockUntil = now + LOCK_MILLIS;
                attempt.failTimes.clear();
                log.warn("账号 {} 在 5 分钟内连续失败 {} 次，已锁定 5 分钟", accountKey, MAX_FAIL);
            }
        }
    }

    /**
     * 登录成功后清除失败记录
     */
    public void onLoginSuccess(String accountKey) {
        attempts.remove(accountKey);
    }

    /**
     * 5 分钟窗口内的失败次数
     */
    public int getFailCount(String accountKey) {
        Attempt attempt = attempts.get(accountKey);
        if (attempt == null) {
            return 0;
        }
        synchronized (attempt) {
            long now = System.currentTimeMillis();
            int count = 0;
            for (Long time : attempt.failTimes) {
                if (now - time <= WINDOW_MILLIS) {
                    count++;
                }
            }
            return count;
        }
    }

    /**
     * 生成统一的登录失败提示：带剩余次数或锁定倒计时
     */
    public String buildFailMessage(String accountKey, String baseMessage) {
        long lockRemain = getLockRemainSeconds(accountKey);
        if (lockRemain > 0) {
            long minutes = (lockRemain + 59) / 60;
            return baseMessage + "，5 分钟内已失败 " + MAX_FAIL + " 次，账号锁定，请 " + minutes + " 分钟后重试";
        }
        int left = MAX_FAIL - getFailCount(accountKey);
        if (left <= 0) {
            return baseMessage;
        }
        return baseMessage + "，还可尝试 " + left + " 次";
    }

    /**
     * 每分钟清理一次过期数据，避免内存无限增长
     */
    @Scheduled(fixedDelay = 60_000L)
    public void cleanExpired() {
        long now = System.currentTimeMillis();
        attempts.entrySet().removeIf(entry -> {
            Attempt attempt = entry.getValue();
            synchronized (attempt) {
                // 锁定已到期，解除锁定
                if (attempt.lockUntil > 0 && attempt.lockUntil <= now) {
                    attempt.lockUntil = 0;
                }
                // 丢弃时间窗口之外的失败记录
                while (!attempt.failTimes.isEmpty() && now - attempt.failTimes.peekFirst() > WINDOW_MILLIS) {
                    attempt.failTimes.pollFirst();
                }
                // 既没锁定也没有窗口内失败记录，整条删除
                return attempt.lockUntil == 0 && attempt.failTimes.isEmpty();
            }
        });
    }

    /**
     * 供测试或运维使用：手动解除锁定
     */
    public void unlock(String accountKey) {
        attempts.remove(accountKey);
    }

    /** 当前被记录的账号数量，便于排查 */
    public int size() {
        return attempts.size();
    }
}
