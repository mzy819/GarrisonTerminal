import cn.garrison.terminal.Session;
public class SessionTest {
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        Session s=new Session();check(s.state()==Session.State.STOPPED);
        s.pause(10);check(s.elapsed(20)==0);
        s.start(100);s.start(150);check(s.elapsed(200)==100);
        s.pause(250);check(s.elapsed(500)==150);
        s.start(800);check(s.elapsed(850)==200);
        s.stop();check(s.elapsed(1000)==0&&s.state()==Session.State.STOPPED);
        s.start(1000);check(s.elapsed(1100)==100);
        System.out.println("Session lifecycle tests passed");
    }
}
