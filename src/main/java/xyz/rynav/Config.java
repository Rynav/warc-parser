package xyz.rynav;

public class Config {
    private static Config instance;
    private String filePath;

    private Config(){}

    public static Config getInstance(){
        if(instance == null) instance = new Config();
        return instance;
    }

    public String getFilePath() {
        return filePath;
    }
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }
}
