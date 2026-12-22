package cn.garrison.terminal;

/** Future adapter boundary. Implement only after screen samples and game rules are verified. */
public interface AutomationEngine {
    boolean isReady();
    void start(String immutablePlanJson, Listener listener);
    void pause();
    void stop();
    interface Listener { void onState(String state); void onError(String message); }
    final class NotConfigured implements AutomationEngine {
        public boolean isReady() { return false; }
        public void start(String plan, Listener listener) { listener.onError("识别尚未接入，请先补充游戏录屏"); }
        public void pause() {}
        public void stop() {}
    }
}
