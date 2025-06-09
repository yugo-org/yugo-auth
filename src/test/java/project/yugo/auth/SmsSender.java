package project.yugo.auth;

@FunctionalInterface
public interface SmsSender {
    void send(String to, String msg);
}