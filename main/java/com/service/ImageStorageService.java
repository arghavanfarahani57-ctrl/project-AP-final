package main.java.com.service;


import com.Model.Image;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ImageStorageService {
    private static final String IMAGE_DIR = "images/";
    private static final String THUMBNAIL_SUFFIX = "_thumb";

    public ImageStorageService() {
        // ایجاد پوشه تصاویر اگر وجود نداشت
        try {
            Files.createDirectories(Paths.get(IMAGE_DIR));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public List<Image> saveImages(List<File> imageFiles, int adId) throws IOException {
        List<Image> savedImages = new ArrayList<>();
        int order = 0;

        for (File file : imageFiles) {
            Image image = saveImage(file, adId, order);
            savedImages.add(image);
            order++;
        }

        // اولین تصویر را به عنوان تصویر اصلی تنظیم کن
        if (!savedImages.isEmpty()) {
            savedImages.get(0).setMain(true);
        }

        return savedImages;
    }

    public Image saveImage(File file, int adId, int order) throws IOException {
        // ایجاد نام یکتا برای فایل
        String extension = getFileExtension(file.getName());
        String uniqueName = UUID.randomUUID().toString() + "." + extension;
        String filePath = IMAGE_DIR + uniqueName;

        // کپی فایل به پوشه تصاویر
        Path sourcePath = file.toPath();
        Path targetPath = Paths.get(filePath);
        Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);

        // ایجاد تصویر بند‌انگشتی (اختیاری - برای نمایش سریع‌تر)
        createThumbnail(filePath);

        Image image = new Image(adId, filePath, file.getName());
        return image;
    }

    public void deleteImage(String filePath) {
        try {
            Files.deleteIfExists(Paths.get(filePath));
            // حذف تصویر بند‌انگشتی
            String thumbnailPath = getThumbnailPath(filePath);
            Files.deleteIfExists(Paths.get(thumbnailPath));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void deleteImagesByAdId(int adId, List<Image> images) {
        for (Image image : images) {
            deleteImage(image.getFilePath());
        }
    }

    public File getImageFile(String filePath) {
        return new File(filePath);
    }

    public File getThumbnailFile(String filePath) {
        String thumbnailPath = getThumbnailPath(filePath);
        File thumbFile = new File(thumbnailPath);
        if (thumbFile.exists()) {
            return thumbFile;
        }
        // اگر بند‌انگشتی وجود نداشت، تصویر اصلی را برگردان
        return new File(filePath);
    }

    private void createThumbnail(String filePath) {
        // اینجا می‌توانید از کتابخانه‌های مثل ImageIO برای ایجاد بند‌انگشتی استفاده کنید
        // به عنوان نمونه ساده، فقط یک فایل خالی ایجاد می‌کنیم
        // (در عمل باید تصویر را resize کنید)
        String thumbnailPath = getThumbnailPath(filePath);
        try {
            Files.createFile(Paths.get(thumbnailPath));
        } catch (IOException e) {
            // اگر نتوانست ایجاد کند، خطا را نادیده بگیر
        }
    }

    private String getThumbnailPath(String filePath) {
        int dotIndex = filePath.lastIndexOf('.');
        if (dotIndex > 0) {
            return filePath.substring(0, dotIndex) + THUMBNAIL_SUFFIX + filePath.substring(dotIndex);
        }
        return filePath + THUMBNAIL_SUFFIX;
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            return fileName.substring(dotIndex + 1).toLowerCase();
        }
        return "jpg";
    }
}
