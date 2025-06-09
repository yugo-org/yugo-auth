package project.yugo.auth;

public interface S3Client {
    void upload(String bucket, String key, byte[] data);
    byte[] download(String bucket, String key);
}