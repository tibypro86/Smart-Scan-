package in.insightforge;

public class Main {
    public static void main(String[] args) {
        try {
            ApiServer.start();
        } catch (Exception e) {
            System.err.println("InsightForge startup failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}