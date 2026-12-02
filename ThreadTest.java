public class ThreadTest extends Thread {

    private int counter = 0;

    @Override
    public void run() {
        while (true) {
            System.out.println(getName() + ": " + counter++);
            try {
                sleep(100); // 100 ms
            } catch (InterruptedException e) {
                return; // stop the thread if it is interrupted
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        ThreadTest t1 = new ThreadTest();
        ThreadTest t2 = new ThreadTest();
        ThreadTest t3 = new ThreadTest();

        // State before start()
        System.out.println("t1 state before start(): " + t1.getState());

        t1.start();
        t2.start();
        t3.start();

        // State right after start()
        System.out.println("t1 state after start(): " + t1.getState());

        // Let the threads run for 500 ms
        Thread.sleep(500);

        // Interrupt t1 and wait for its termination
        t1.interrupt();
        t1.join();
        System.out.println("t1 state after interrupt() and join(): " + t1.getState());

        // Stop the remaining threads so the program exits cleanly
        t2.interrupt();
        t3.interrupt();
    }
}