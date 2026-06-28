// =============================================================================
// Main.java
// =============================================================================
// PURPOSE : Entry point — the only class with a main() method.
//
// Java always starts here. Keeping Main.java tiny is a best practice:
// all the real logic lives in App and other classes, so it's easier to test.
// =============================================================================

public class Main {
    public static void main(String[] args) {
        App app = new App();
        app.run();
    }
}
