package main.java.com.service;


import com.Model.*;
import com.repository.AdRepository;
import com.repository.ImageRepository;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class AdService {
    private AdRepository adRepository;
    private ImageRepository imageRepository;
    private ImageStorageService imageStorageService;

    public AdService() {
        this.adRepository = new AdRepository();
        this.imageRepository = new ImageRepository();
        this.imageStorageService = new ImageStorageService();
    }

    public Ad createAd(Ad ad, List<File> imageFiles) throws Exception {
        // 1. اعتبارسنجی آگهی
        validateAd(ad);

        // 2. اعتبارسنجی تصاویر
        validateImages(imageFiles);

        // 3. تنظیم وضعیت اولیه
        ad.setStatus(AdStatus.PENDING);
        ad.setCreatedAt(LocalDateTime.now());

        // 4. ذخیره آگهی
        Ad savedAd = adRepository.save(ad);

        // 5. ذخیره تصاویر
        if (imageFiles != null && !imageFiles.isEmpty()) {
            List<Image> savedImages = imageStorageService.saveImages(imageFiles, savedAd.getId());
            savedImages = imageRepository.saveAll(savedImages);
            savedAd.setImages(savedImages);
        }

        return savedAd;
    }

    public Ad updateAd(Ad ad, List<File> newImages) throws Exception {
        // بررسی وجود آگهی
        Ad existingAd = adRepository.findById(ad.getId())
                .orElseThrow(() -> new Exception("آگهی مورد نظر یافت نشد"));

        // فقط صاحب آگهی می‌تواند ویرایش کند
        if (existingAd.getSeller().getId() != ad.getSeller().getId()) {
            throw new Exception("شما اجازه ویرایش این آگهی را ندارید");
        }

        // آگهی‌های فعال یا در انتظار بررسی قابل ویرایش هستند
        if (existingAd.getStatus() == AdStatus.SOLD || existingAd.getStatus() == AdStatus.REJECTED) {
            throw new Exception("آگهی با وضعیت " + existingAd.getStatus().getPersianName() + " قابل ویرایش نیست");
        }

        // اعتبارسنجی
        validateAd(ad);

        // به‌روزرسانی
        ad.setStatus(existingAd.getStatus()); // وضعیت قبلی حفظ شود
        ad.setCreatedAt(existingAd.getCreatedAt());
        ad.setUpdatedAt(LocalDateTime.now());

        // ذخیره آگهی
        Ad updatedAd = adRepository.save(ad);

        // مدیریت تصاویر جدید
        if (newImages != null && !newImages.isEmpty()) {
            // حذف تصاویر قدیمی
            List<Image> oldImages = imageRepository.findByAdId(ad.getId());
            imageStorageService.deleteImagesByAdId(ad.getId(), oldImages);
            imageRepository.deleteByAdId(ad.getId());

            // ذخیره تصاویر جدید
            List<Image> savedImages = imageStorageService.saveImages(newImages, updatedAd.getId());
            savedImages = imageRepository.saveAll(savedImages);
            updatedAd.setImages(savedImages);
        }

        return updatedAd;
    }

    public void deleteAd(int adId, int userId) throws Exception {
        Ad ad = adRepository.findById(adId)
                .orElseThrow(() -> new Exception("آگهی مورد نظر یافت نشد"));

        // فقط صاحب آگهی یا مدیر می‌توانند حذف کنند
        if (ad.getSeller().getId() != userId) {
            throw new Exception("شما اجازه حذف این آگهی را ندارید");
        }

        // حذف تصاویر
        List<Image> images = imageRepository.findByAdId(adId);
        imageStorageService.deleteImagesByAdId(adId, images);
        imageRepository.deleteByAdId(adId);

        // حذف آگهی
        adRepository.delete(adId);
    }

    public void changeAdStatus(int adId, AdStatus newStatus, int adminId, String reason) throws Exception {
        Ad ad = adRepository.findById(adId)
                .orElseThrow(() -> new Exception("آگهی مورد نظر یافت نشد"));

        // فقط مدیر می‌تواند وضعیت را به ACTIVE یا REJECTED تغییر دهد
        // (تغییر به SOLD توسط خود کاربر انجام می‌شود)

        if (newStatus == AdStatus.ACTIVE || newStatus == AdStatus.REJECTED) {
            adRepository.updateStatus(adId, newStatus, reason);
        } else {
            throw new Exception("تغییر وضعیت به " + newStatus.getPersianName() + " مجاز نیست");
        }
    }

    public void markAsSold(int adId, int userId) throws Exception {
        Ad ad = adRepository.findById(adId)
                .orElseThrow(() -> new Exception("آگهی مورد نظر یافت نشد"));

        if (ad.getSeller().getId() != userId) {
            throw new Exception("فقط صاحب آگهی می‌تواند آن را به فروش‌رفته تغییر دهد");
        }

        if (ad.getStatus() != AdStatus.ACTIVE) {
            throw new Exception("فقط آگهی‌های فعال قابل تغییر به فروش‌رفته هستند");
        }

        adRepository.updateStatus(adId, AdStatus.SOLD);
    }

    public List<Ad> getActiveAds() {
        return adRepository.findActiveAds();
    }

    public List<Ad> getPendingAds() {
        return adRepository.findPendingAds();
    }

    public List<Ad> getAdsBySeller(int sellerId) {
        return adRepository.findBySeller(sellerId);
    }

    public Optional<Ad> getAdById(int adId) {
        return adRepository.findById(adId);
    }

    // اعتبارسنجی‌ها
    private void validateAd(Ad ad) throws Exception {
        if (ad.getTitle() == null || ad.getTitle().trim().isEmpty()) {
            throw new Exception("عنوان آگهی الزامی است");
        }
        if (ad.getTitle().length() < 3 || ad.getTitle().length() > 100) {
            throw new Exception("عنوان باید بین 3 تا 100 کاراکتر باشد");
        }
        if (ad.getDescription() == null || ad.getDescription().trim().isEmpty()) {
            throw new Exception("توضیحات آگهی الزامی است");
        }
        if (ad.getDescription().length() < 10) {
            throw new Exception("توضیحات باید حداقل 10 کاراکتر باشد");
        }
        if (ad.getPrice() <= 0) {
            throw new Exception("قیمت باید بزرگتر از صفر باشد");
        }
        if (ad.getPrice() > 99_999_999_999L) {
            throw new Exception("قیمت وارد شده بسیار بزرگ است");
        }
        if (ad.getSeller() == null) {
            throw new Exception("فروشنده مشخص نیست");
        }
        if (ad.getCategory() == null) {
            throw new Exception("دسته‌بندی آگهی الزامی است");
        }
        if (ad.getCity() == null) {
            throw new Exception("شهر آگهی الزامی است");
        }
    }

    private void validateImages(List<File> images) throws Exception {
        if (images == null || images.isEmpty()) {
            throw new Exception("حداقل یک تصویر برای آگهی انتخاب کنید");
        }
        if (images.size() > 10) {
            throw new Exception("حداکثر 10 تصویر می‌توانید انتخاب کنید");
        }

        for (File file : images) {
            if (!file.exists()) {
                throw new Exception("فایل تصویر وجود ندارد: " + file.getName());
            }
            // بررسی حجم فایل (حداکثر 5 مگابایت)
            if (file.length() > 5 * 1024 * 1024) {
                throw new Exception("حجم تصویر " + file.getName() + " بیش از 5 مگابایت است");
            }
            // بررسی پسوند فایل
            String name = file.getName().toLowerCase();
            if (!name.endsWith(".jpg") && !name.endsWith(".jpeg") &&
                !name.endsWith(".png") && !name.endsWith(".gif") &&
                !name.endsWith(".bmp")) {
                throw new Exception("فرمت فایل " + file.getName() + " پشتیبانی نمی‌شود");
            }
        }
    }

    public List<Category> getAllCategories() {
        // در یک پروژه واقعی، این داده‌ها از دیتابیس می‌آیند
        // برای نمونه، داده‌های ثابت برمی‌گردانیم
        List<Category> categories = new ArrayList<>();
        categories.add(new Category(1, "الکترونیک"));
        categories.add(new Category(2, "خودرو"));
        categories.add(new Category(3, "موبایل و تبلت"));
        categories.add(new Category(4, "کتاب و مجله"));
        categories.add(new Category(5, "خانه و آشپزخانه"));
        categories.add(new Category(6, "مد و پوشاک"));
        categories.add(new Category(7, "اسباب‌بازی و کودک"));
        categories.add(new Category(8, "ورزش و سفر"));
        return categories;
    }

    public List<City> getAllCities() {
        List<City> cities = new ArrayList<>();
        cities.add(new City(1, "تهران"));
        cities.add(new City(2, "مشهد"));
        cities.add(new City(3, "اصفهان"));
        cities.add(new City(4, "شیراز"));
        cities.add(new City(5, "تبریز"));
        cities.add(new City(6, "کرج"));
        cities.add(new City(7, "قم"));
        cities.add(new City(8, "اهواز"));
        cities.add(new City(9, "رشت"));
        cities.add(new City(10, "کرمانشاه"));
        return cities;
    }
}
