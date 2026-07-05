package com.example.repository;

import com.example.model.Image;

import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class ImageRepository {
    private static final String STORAGE_FILE = "data/images.dat";
    private Map<Integer, Image> images;
    private AtomicInteger idCounter;

    public ImageRepository() {
        this.images = new HashMap<>();
        this.idCounter = new AtomicInteger(1);
        loadFromFile();
    }

    public Image save(Image image) {
        if (image.getId() == 0) {
            int newId = idCounter.getAndIncrement();
            image.setId(newId);
            images.put(newId, image);
        } else {
            images.put(image.getId(), image);
        }
        saveToFile();
        return image;
    }

    public List<Image> saveAll(List<Image> imageList) {
        List<Image> savedImages = new ArrayList<>();
        for (Image image : imageList) {
            savedImages.add(save(image));
        }
        return savedImages;
    }

    public List<Image> findByAdId(int adId) {
        return images.values().stream()
                .filter(img -> img.getAdId() == adId)
                .collect(Collectors.toList());
    }

    public Optional<Image> findById(int id) {
        return Optional.ofNullable(images.get(id));
    }

    public void deleteByAdId(int adId) {
        List<Integer> toRemove = images.values().stream()
                .filter(img -> img.getAdId() == adId)
                .map(Image::getId)
                .collect(Collectors.toList());
        toRemove.forEach(images::remove);
        saveToFile();
    }

    public void delete(int id) {
        images.remove(id);
        saveToFile();
    }

    private void saveToFile() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new FileOutputStream(STORAGE_FILE))) {
            oos.writeObject(images);
            oos.writeInt(idCounter.get());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    private void loadFromFile() {
        File file = new File(STORAGE_FILE);
        if (!file.exists()) {
            images = new HashMap<>();
            idCounter = new AtomicInteger(1);
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(
                new FileInputStream(STORAGE_FILE))) {
            images = (Map<Integer, Image>) ois.readObject();
            idCounter = new AtomicInteger(ois.readInt());
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            images = new HashMap<>();
            idCounter = new AtomicInteger(1);
        }
    }
}
