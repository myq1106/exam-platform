package com.exam;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 启动上下文测试。
 *
 * <p>此测试会加载完整 Spring 上下文，验证各 Bean 可正常装配；
 * 数据源为懒加载，无需真实数据库连接即可通过。</p>
 *
 * @author exam
 */
@SpringBootTest
class ExamPlatformApplicationTests {

    @Test
    void contextLoads() {
    }
}
