package main.java.com.client;


import com.model.Ad;
import com.model.Category;
import com.model.City;
import com.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class AdClient {
    private static final String BASE_URL = "http://localhost:8080/api";
    private ObjectMapper objectMapper;
    private User currentUser;

    public AdClient() {
        this.objectMapper = new ObjectMapper();
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    // متد ثبت آگهی جدید
    public Ad createAd(Ad ad, List<File> imageFiles) throws Exception {
        // ارسال داده‌ها به سرور
        // اینجا از multipart/form-data استفاده می‌کنیم برای ارسال همزمان داده و تصاویر

        URL url = new URL(BASE_URL + "/ads");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=----WebKitFormBoundary");
        connection.setRequestProperty("Authorization", "Bearer " + currentUser.getToken());

        try (OutputStream os = connection.getOutputStream()) {
            // ارسال فیلدهای آگهی به صورت JSON
            String jsonAd = objectMapper.writeValueAsString(ad);
            writeField(os, "ad", jsonAd);

            // ارسال تصاویر
            if (imageFiles != null) {
                int index = 0;
                for (File file : imageFiles) {
                    writeFile(os, "images", file, index++);
                }
            }

            writeBoundary(os);
        }

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
            try (InputStream is = connection.getInputStream()) {
                return objectMapper.readValue(is, Ad.class);
            }
        } else {
            try (InputStream es = connection.getErrorStream()) {
                String error = new String(es.readAllBytes(), StandardCharsets.UTF_8);
                throw new Exception("خطا در ثبت آگهی: " + error);
            }
        }
    }

    // دریافت لیست دسته‌بندی‌ها
    public List<Category> getCategories() throws Exception {
        URL url = new URL(BASE_URL + "/categories");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            try (InputStream is = connection.getInputStream()) {
                return Arrays.asList(objectMapper.readValue(is, Category[].class));
            }
        } else {
            throw new Exception("خطا در دریافت دسته‌بندی‌ها");
        }
    }

    // دریافت لیست شهرها
    public List<City> getCities() throws Exception {
        URL url = new URL(BASE_URL + "/cities");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            try (InputStream is = connection.getInputStream()) {
                return Arrays.asList(objectMapper.readValue(is, City[].class));
            }
        } else {
            throw new Exception("خطا در دریافت شهرها");
        }
    }

    // متدهای کمکی برای multipart
    private void writeBoundary(OutputStream os) throws IOException {
        String boundary = "\r\n------WebKitFormBoundary--\r\n";
        os.write(boundary.getBytes(StandardCharsets.UTF_8));
    }

    private void writeField(OutputStream os, String name, String value) throws IOException {
        String boundary = "------WebKitFormBoundary\r\n";
        os.write(boundary.getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        os.write("Content-Type: application/json\r\n\r\n".getBytes(StandardCharsets.UTF_8));
        os.write(value.getBytes(StandardCharsets.UTF_8));
        os.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private void writeFile(OutputStream os, String name, File file, int index) throws IOException {
        String boundary = "------WebKitFormBoundary\r\n";
        os.write(boundary.getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Disposition: form-data; name=\"" + name + "\"; filename=\"" + file.getName() + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        os.write("Content-Type: image/jpeg\r\n\r\n".getBytes(StandardCharsets.UTF_8));

        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
        }
        os.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    // متد کمکی برای گرفتن کاربر جاری (از دوستتون)
    public User getCurrentUser() {
        return currentUser;
    }
}
