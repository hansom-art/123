package com.example.scholarship.scheduler;

import com.example.scholarship.service.NoticeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 公示到期自动结束：每天 01:00 扫描一次。
 * 查询公示列表时还有一次惰性补偿（NoticeController.list），两次都幂等。
 */
@Component
public class NoticeScheduler {

    private static final Logger log = LoggerFactory.getLogger(NoticeScheduler.class);

    private final NoticeService noticeService;

    public NoticeScheduler(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @Scheduled(cron = "0 0 1 * * ?")
    public void autoCloseExpiredNotices() {
        try {
            int closed = noticeService.autoCloseExpired();
            if (closed > 0) {
                log.info("自动结束到期公示 {} 个批次", closed);
            }
        } catch (Exception e) {
            log.error("自动结束公示失败: {}", e.getMessage(), e);
        }
    }
}
