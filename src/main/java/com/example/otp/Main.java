package com.example.otp;

import com.example.otp.api.AdminHandler;
import com.example.otp.api.AuthHandler;
import com.example.otp.api.UserOtpHandler;
import com.example.otp.dao.OtpCodeDao;
import com.example.otp.dao.OtpConfigDao;
import com.example.otp.dao.UserDao;
import com.example.otp.scheduler.OtpExpirationScheduler;
import com.example.otp.security.AuthFilter;
import com.example.otp.service.AdminService;
import com.example.otp.service.AuthService;
import com.example.otp.service.EmailNotificationService;
import com.example.otp.service.FileNotificationService;
import com.example.otp.service.JwtService;
import com.example.otp.service.OtpService;
import com.example.otp.service.PasswordService;
import com.example.otp.service.SmsNotificationService;
import com.example.otp.service.TelegramNotificationService;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Main {
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);
    private static final int PORT = 8080;
    private static final int HTTP_THREAD_POOL_SIZE = 10;

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        UserDao userDao = new UserDao();
        OtpConfigDao otpConfigDao = new OtpConfigDao();
        OtpCodeDao otpCodeDao = new OtpCodeDao();

        PasswordService passwordService = new PasswordService();
        JwtService jwtService = new JwtService();
        AuthFilter authFilter = new AuthFilter(jwtService);

        AuthService authService = new AuthService(userDao, passwordService, jwtService);
        AdminService adminService = new AdminService(userDao, otpConfigDao);
        OtpService otpService = new OtpService(
                userDao,
                otpConfigDao,
                otpCodeDao,
                passwordService,
                new EmailNotificationService(),
                new SmsNotificationService(),
                new TelegramNotificationService(),
                new FileNotificationService()
        );

        AuthHandler authHandler = new AuthHandler(authService);
        AdminHandler adminHandler = new AdminHandler(adminService, authFilter);
        UserOtpHandler userOtpHandler = new UserOtpHandler(otpService, authFilter);

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        ExecutorService httpExecutor = Executors.newFixedThreadPool(HTTP_THREAD_POOL_SIZE);
        OtpExpirationScheduler expirationScheduler = new OtpExpirationScheduler(otpCodeDao);

        server.createContext(AuthHandler.BASE_PATH, authHandler);
        server.createContext(AdminHandler.BASE_PATH, adminHandler.secured());
        server.createContext(UserOtpHandler.BASE_PATH, userOtpHandler.secured());
        server.setExecutor(httpExecutor);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOGGER.info("Stopping OTP service");
            server.stop(0);
            expirationScheduler.close();
            httpExecutor.shutdown();
        }, "otp-service-shutdown"));

        server.start();
        expirationScheduler.start();
        LOGGER.info("OTP service started on port {}", PORT);
    }
}
