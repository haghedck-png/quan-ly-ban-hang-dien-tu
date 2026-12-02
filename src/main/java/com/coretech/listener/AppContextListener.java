package com.coretech.listener;

import com.coretech.util.JPAUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

// Lắng nghe vòng đời ứng dụng trên Tomcat 10.1 để đóng EntityManagerFactory khi dừng/redeploy
@WebListener
public class AppContextListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // EntityManagerFactory được khởi tạo lazy trong JPAUtil khi có yêu cầu đầu tiên
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        JPAUtil.shutdown();
    }
}
