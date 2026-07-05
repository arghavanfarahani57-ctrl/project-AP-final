package main.java.com.repository;
import main.java.com.client.*;
import main.java.com.model;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class AdRepository {
    private static final String STORAGE_FILE = "data/ads.dat";
    private Map<Integer, Ad> ads;
    private AtomicInteger idCounter;

    public AdRepository() {
        this.ads = new HashMap<>();
        this.idCounter = new AtomicInteger(1);
        loadFromFile();
    }

    public Ad save(Ad ad) {
        if (ad.getId() == 0) {
            // آگهی جدید
            int newId = idCounter.getAndIncrement();
            ad.setId(newId);
            ads.put(newId, ad);
        } else {
            // ویرایش آگهی موجود
            ads.put(ad.getId(), ad);
        }
        saveToFile();
        return ad;
    }

    public Optional<Ad> findById(int id) {
        return Optional.ofNullable(ads.get(id));
    }

    public List<Ad> findAll() {
        return new ArrayList<>(ads.values());
    }

    public List<Ad> findByStatus(AdStatus status) {
        return ads.values().stream()
                .filter(ad -> ad.getStatus() == status)
                .collect(Collectors.toList());
    }

    public List<Ad> findBySeller(int sellerId) {
        return ads.values().stream()
                .filter(ad -> ad.getSeller().getId() == sellerId)
                .collect(Collectors.toList());
    }

    public List<Ad> findActiveAds() {
        return ads.values().stream()
                .filter(ad -> ad.getStatus() == AdStatus.ACTIVE)
                .collect(Collectors.toList());
    }

    public List<Ad> findPendingAds() {
        return findByStatus(AdStatus.PENDING);
    }

    public void delete(int id) {
        ads.remove(id);
        saveToFile();
    }

    public void updateStatus(int adId, AdStatus newStatus) {
        findById(adId).ifPresent(ad -> {
            ad.setStatus(newStatus);
            ad.setUpdatedAt(LocalDateTime.now());
            saveToFile();
        });
    }

    public void updateStatus(int adId, AdStatus newStatus, String reason) {
        findById(adId).ifPresent(ad -> {
            ad.setStatus(newStatus);
            ad.setRejectionReason(reason);
            ad.setUpdatedAt(LocalDateTime.now());
            saveToFile();
        });
    }

    // ذخیره در فایل
    private void saveToFile() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(STORAGE_FILE))) {
            // ذخیره داده‌ها
            oos.writeObject(ads);
            oos.writeInt(idCounter.get());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // بارگذاری از فایل
    @SuppressWarnings("unchecked")
    private void loadFromFile() {
        File file = new File(STORAGE_FILE);
        if (!file.exists()) {
            // فایل وجود ندارد، دیتاهای پیش‌فرض ایجاد کن
            createDefaultData();
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(STORAGE_FILE))) {
            ads = (Map<Integer, Ad>) ois.readObject();
            idCounter = new AtomicInteger(ois.readInt());
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            createDefaultData();
        }
    }

    // داده‌های نمونه برای تست
    private void createDefaultData() {
        // کاربران نمونه (فرض می‌کنیم دوستتون این رو قبلا ایجاد کرده)
        // فقط برای تست، اگر کاربر وجود نداشت خطا نده
        
        // دسته‌بندی‌های نمونه
        // شهرهای نمونه
    }

    public int getNextId() {
        return idCounter.get();
    }
}
