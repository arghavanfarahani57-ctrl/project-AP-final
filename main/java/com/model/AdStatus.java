public enum AdStatus {
    PENDING("در انتظار بررسی"),
    ACTIVE("فعال"),
    REJECTED("رد شده"),
    SOLD("فروخته شده");

    private String persianName;

    AdStatus(String persianName) {
        this.persianName = persianName;
    }

    public String getPersianName() {
        return persianName;
    }
}
