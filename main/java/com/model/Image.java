
import java.io.Serializable;

public class Image implements Serializable {
    private int id;
    private int adId;
    private String filePath;     // مسیر ذخیره تصویر
    private String fileName;     // نام اصلی فایل
    private boolean isMain;      // تصویر اصلی

    public Image() {}

    public Image(int adId, String filePath, String fileName) {
        this.adId = adId;
        this.filePath = filePath;
        this.fileName = fileName;
        this.isMain = false;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getAdId() { return adId; }
    public void setAdId(int adId) { this.adId = adId; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public boolean isMain() { return isMain; }
    public void setMain(boolean main) { isMain = main; }
}
