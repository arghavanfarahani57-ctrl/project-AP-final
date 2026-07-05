package main.java.com.server;

import com.example.model.Ad;
import com.example.model.Category;
import com.example.model.City;
import com.example.model.User;
import com.example.service.AdService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class AdRequestHandler {
    private AdService adService;
    private ObjectMapper objectMapper;
    private HttpServer server;

    public AdRequestHandler() {
        this.adService = new AdService();
        this.objectMapper = new ObjectMapper();
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(8080), 0);

        // ثبت هندلرها
        server.createContext("/api/ads", new AdsHandler());
        server.createContext("/api/categories", new CategoriesHandler());
        server.createContext("/api/cities", new CitiesHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("سرور روی پورت 8080 راه‌اندازی شد");
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // هندلر آگهی‌ها
    private class AdsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String response = "";
            int statusCode = 200;

            try {
                if ("POST".equals(method)) {
                    // ثبت آگهی جدید
                    Map<String, Object> parsedData = parseMultipart(exchange);
                    String adJson = (String) parsedData.get("ad");
                    List<File> imageFiles = (List<File>) parsedData.get("images");

                    Ad ad = objectMapper.readValue(adJson, Ad.class);

                    // دریافت کاربر از توکن (ساده شده)
                    User user = getUserFromToken(exchange);
                    ad.setSeller(user);

                    Ad createdAd = adService.createAd(ad, imageFiles);
                    response = objectMapper.writeValueAsString(createdAd);
                    statusCode = 201;

                } else if ("GET".equals(method)) {
                    String path = exchange.getRequestURI().getPath();
                    if (path.endsWith("/active")) {
                        // دریافت آگهی‌های فعال
                        List<Ad> ads = adService.getActiveAds();
                        response = objectMapper.writeValueAsString(ads);
                    } else if (path.contains("/pending")) {
                        // دریافت آگهی‌های در انتظار (فقط مدیر)
                        List<Ad> ads = adService.getPendingAds();
                        response = objectMapper.writeValueAsString(ads);
                    } else {
                        // دریافت یک آگهی خاص
                        String[] parts = path.split("/");
                        int adId = Integer.parseInt(parts[parts.length - 1]);
                        Optional<Ad> ad = adService.getAdById(adId);
                        if (ad.isPresent()) {
                            response = objectMapper.writeValueAsString(ad.get());
                        } else {
                            statusCode = 404;
                            response = "{\"error\":\"آگهی یافت نشد\"}";
                        }
                    }
                } else if ("PUT".equals(method)) {
                    // ویرایش آگهی (پیاده‌سازی مشابه POST)
                    // ...
                } else if ("DELETE".equals(method)) {
                    // حذف آگهی
                    String[] parts = exchange.getRequestURI().getPath().split("/");
                    int adId = Integer.parseInt(parts[parts.length - 1]);
                    User user = getUserFromToken(exchange);
                    adService.deleteAd(adId, user.getId());
                    response = "{\"message\":\"آگهی با موفقیت حذف شد\"}";
                } else {
                    statusCode = 405;
                    response = "{\"error\":\"متد غیرمجاز\"}";
                }
            } catch (Exception e) {
                statusCode = 400;
                response = "{\"error\":\"" + e.getMessage() + "\"}";
                e.printStackTrace();
            }

            // ارسال پاسخ
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, response.getBytes(StandardCharsets.UTF_8).length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes(StandardCharsets.UTF_8));
            }
        }

        // Parse multipart/form-data (ساده شده)
        private Map<String, Object> parseMultipart(HttpExchange exchange) throws IOException {
            Map<String, Object> result = new HashMap<>();
            result.put("images", new ArrayList<File>());

            String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            if (contentType == null || !contentType.contains("multipart/form-data")) {
                // اگر multipart نبود، فرض می‌کنیم JSON ساده است
                try (InputStream is = exchange.getRequestBody()) {
                    String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    Ad ad = objectMapper.readValue(body, Ad.class);
                    result.put("ad", objectMapper.writeValueAsString(ad));
                }
                return result;
            }

            // برای سادگی، از کتابخانه Apache Commons FileUpload استفاده کنید
            // یا اینکه از روش ساده‌تری برای ارسال داده استفاده کنید (مثلاً JSON با Base64 تصاویر)

            // اینجا فقط یک نمونه ساده است
            // در عمل بهتر است از کتابخانه‌های استاندارد استفاده کنید

            return result;
        }

        private User getUserFromToken(HttpExchange exchange) {
            // دریافت کاربر از توکن Authorization
            // اینجا ساده شده - در عمل باید توکن را اعتبارسنجی کنید
            String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                // اعتبارسنجی توکن و برگرداندن کاربر
                // فعلاً یک کاربر نمونه برمی‌گردانیم
                User user = new User();
                user.setId(1);
                user.setUsername("test_user");
                return user;
            }
            return null;
        }
    }

    // هندلر دسته‌بندی‌ها
    private class CategoriesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String response = "";
            int statusCode = 200;

            try {
                if ("GET".equals(method)) {
                    List<Category> categories = adService.getAllCategories();
                    response = objectMapper.writeValueAsString(categories);
                } else {
                    statusCode = 405;
                    response = "{\"error\":\"متد غیرمجاز\"}";
                }
            } catch (Exception e) {
                statusCode = 400;
                response = "{\"error\":\"" + e.getMessage() + "\"}";
            }

            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, response.getBytes(StandardCharsets.UTF_8).length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    // هندلر شهرها
    private class CitiesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String response = "";
            int statusCode = 200;

            try {
                if ("GET".equals(method)) {
                    List<City> cities = adService.getAllCities();
                    response = objectMapper.writeValueAsString(cities);
                } else {
                    statusCode = 405;
                    response = "{\"error\":\"متد غیرمجاز\"}";
                }
            } catch (Exception e) {
                statusCode = 400;
                response = "{\"error\":\"" + e.getMessage() + "\"}";
            }

            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, response.getBytes(StandardCharsets.UTF_8).length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    // متد main برای اجرا
    public static void main(String[] args) throws IOException {
        AdRequestHandler handler = new AdRequestHandler();
        handler.start();
        System.out.println("سرور در حال اجراست...");
        System.out.println("برای توقف، Ctrl+C را بزنید");
    }
}
