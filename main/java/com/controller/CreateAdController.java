package main.java.com.controller;

import com.client.AdClient;
import com.model.Ad;
import com.model.Category;
import com.model.City;
import com.model.User;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class CreateAdController {
    @FXML private TextField titleField;
    @FXML private TextArea descriptionArea;
    @FXML private TextField priceField;
    @FXML private ComboBox<Category> categoryCombo;
    @FXML private ComboBox<City> cityCombo;
    @FXML private ListView<String> imageListView;
    @FXML private Label messageLabel;

    private AdClient adClient;
    private User currentUser;
    private List<File> selectedImages;

    public CreateAdController() {
        this.adClient = new AdClient();
        this.selectedImages = new ArrayList<>();
    }

    @FXML
    public void initialize() {
        // دریافت کاربر جاری از دوستتون
        // اینجا فرض می‌کنیم کاربر لاگین شده را از جایی دریافت می‌کنید
        // currentUser = UserSession.getInstance().getCurrentUser();

        // بارگذاری دسته‌بندی‌ها و شهرها
        loadCategories();
        loadCities();

        // تنظیم لیسنر برای قیمت (فقط عدد)
        priceField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*")) {
                priceField.setText(newVal.replaceAll("[^\\d]", ""));
            }
        });

        // محدودیت طول عنوان
        titleField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.length() > 100) {
                titleField.setText(oldVal);
            }
        });
    }

    private void loadCategories() {
        try {
            List<Category> categories = adClient.getCategories();
            categoryCombo.getItems().addAll(categories);
            if (!categories.isEmpty()) {
                categoryCombo.getSelectionModel().selectFirst();
            }
        } catch (Exception e) {
            showError("خطا در دریافت دسته‌بندی‌ها: " + e.getMessage());
        }
    }

    private void loadCities() {
        try {
            List<City> cities = adClient.getCities();
            cityCombo.getItems().addAll(cities);
            if (!cities.isEmpty()) {
                cityCombo.getSelectionModel().selectFirst();
            }
        } catch (Exception e) {
            showError("خطا در دریافت شهرها: " + e.getMessage());
        }
    }

    @FXML
    private void handleChooseImages() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("انتخاب تصاویر آگهی");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("تصاویر", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp")
        );

        List<File> files = fileChooser.showOpenMultipleDialog(null);
        if (files != null) {
            // بررسی تعداد
            if (selectedImages.size() + files.size() > 10) {
                showError("حداکثر 10 تصویر می‌توانید انتخاب کنید");
                return;
            }

            // بررسی حجم
            for (File file : files) {
                if (file.length() > 5 * 1024 * 1024) {
                    showError("حجم تصویر " + file.getName() + " بیش از 5 مگابایت است");
                    return;
                }
            }

            selectedImages.addAll(files);
            imageListView.getItems().addAll(
                files.stream().map(File::getName).collect(java.util.stream.Collectors.toList())
            );
            clearMessage();
        }
    }

    @FXML
    private void handleSubmitAd() {
        try {
            // اعتبارسنجی در سمت کلاینت
            validateForm();

            // ساخت آگهی
            Ad ad = new Ad();
            ad.setTitle(titleField.getText().trim());
            ad.setDescription(descriptionArea.getText().trim());
            ad.setPrice(Double.parseDouble(priceField.getText().trim()));
            ad.setCategory(categoryCombo.getValue());
            ad.setCity(cityCombo.getValue());

            // تنظیم کاربر فعلی
            // ad.setSeller(currentUser);
            // فعلاً یک کاربر نمونه
            User user = new User();
            user.setId(1);
            user.setUsername("test_user");
            ad.setSeller(user);

            // ارسال به سرور
            showMessage("در حال ثبت آگهی...", "blue");
            Ad createdAd = adClient.createAd(ad, selectedImages);

            showSuccess("آگهی با موفقیت ثبت شد و در انتظار بررسی مدیر است!");
            clearForm();

        } catch (Exception e) {
            showError("خطا در ثبت آگهی: " + e.getMessage());
        }
    }

    private void validateForm() throws Exception {
        if (titleField.getText().trim().isEmpty()) {
            throw new Exception("عنوان آگهی را وارد کنید");
        }
        if (titleField.getText().trim().length() < 3) {
            throw new Exception("عنوان باید حداقل 3 کاراکتر باشد");
        }
        if (descriptionArea.getText().trim().isEmpty()) {
            throw new Exception("توضیحات آگهی را وارد کنید");
        }
        if (descriptionArea.getText().trim().length() < 10) {
            throw new Exception("توضیحات باید حداقل 10 کاراکتر باشد");
        }
        if (priceField.getText().trim().isEmpty()) {
            throw new Exception("قیمت را وارد کنید");
        }
        try {
            double price = Double.parseDouble(priceField.getText().trim());
            if (price <= 0) {
                throw new Exception("قیمت باید بزرگتر از صفر باشد");
            }
        } catch (NumberFormatException e) {
            throw new Exception("قیمت وارد شده معتبر نیست");
        }
        if (categoryCombo.getValue() == null) {
            throw new Exception("دسته‌بندی را انتخاب کنید");
        }
        if (cityCombo.getValue() == null) {
            throw new Exception("شهر را انتخاب کنید");
        }
        if (selectedImages.isEmpty()) {
            throw new Exception("حداقل یک تصویر برای آگهی انتخاب کنید");
        }
    }

    @FXML
    private void handleCancel() {
        // بستن صفحه یا رفتن به صفحه قبل
        Stage stage = (Stage) titleField.getScene().getWindow();
        stage.close();
    }

    private void showMessage(String message, String color) {
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: " + color + ";");
    }

    private void showError(String message) {
        messageLabel.setText("❌ " + message);
        messageLabel.setStyle("-fx-text-fill: red;");
    }

    private void showSuccess(String message) {
        messageLabel.setText("✅ " + message);
        messageLabel.setStyle("-fx-text-fill: green;");
    }

    private void clearMessage() {
        messageLabel.setText("");
    }

    private void clearForm() {
        titleField.clear();
        descriptionArea.clear();
        priceField.clear();
        imageListView.getItems().clear();
        selectedImages.clear();
        categoryCombo.getSelectionModel().selectFirst();
        cityCombo.getSelectionModel().selectFirst();
    }
}
