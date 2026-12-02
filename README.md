# Step 1 - Limits of the single-threaded server
When running the server with two clients simultaneously, the first client ("salut") gets an immediate echo while the second one ("coucou") hangs until the first disconnects.  
The server blocks inside the inner reading loop (`readLine()`) of the first client, preventing the main thread from looping back to `accept()` (a).  
Meanwhile, the second client's connection is accepted by the OS kernel and placed in the `ServerSocket` backlog queue while waiting for the Java application to retrieve it, which is confirmed by `ss -tn` showing both connections in the `ESTAB` state on ports 37338 and 46396 (b).  
Finally, the waiting server consumes 0% CPU—which can be verified via `top` or `htop`—because blocking I/O calls like `accept()` and `readLine()` put the thread to sleep until network data arrives (c).

<img width="519" height="209" alt="image1" src="https://github.com/user-attachments/assets/330e43b7-9df3-4916-aa29-c0022fdbab36" />

# Step 2a - Thread execution order
When launching three instances of `ThreadTest` concurrently using `start()`, the order in which the thread messages appear is unpredictable and changes from one run to another (e.g., `Thread-0, Thread-2, Thread-1` on the first run versus `Thread-2, Thread-0, Thread-1` on the second).  
This happens because the OS and JVM thread scheduler dynamically allocates CPU time without any guaranteed execution order.  
Even though each thread increments its own separate counter in synchronized 100 ms waves due to `sleep(100)`, the exact order inside each wave shifts continuously.

<img width="242" height="127" alt="image" src="https://github.com/user-attachments/assets/c63a7baa-9ce0-4f59-9e5d-94e558bf9423" />

# Step 2b - Calling run() instead of start()
When calling `run()` directly instead of `start()`, no new threads are created and there is no concurrent execution.  
Only the first thread (`Thread-0`) runs indefinitely in the console while `Thread-1` and `Thread-2` never start.  
This happens because `run()` simply executes the method synchronously inside the current `main` thread like a regular method call, blocking it inside the infinite `while (true)` loop, whereas `start()` is required to ask the JVM to spawn a separate execution thread.

<img width="228" height="107" alt="image" src="https://github.com/user-attachments/assets/e9b4594a-544b-45e9-b2bd-1808c1656d85" />

# Step 2c - Thread lifecycle states
Checking `getState()` at key points in the thread's lifecycle reveals three distinct states.  
Before calling `start()`, the state is `NEW` because the thread object is instantiated in memory but has not yet begun execution.  
Immediately after `start()`, the state switches to `RUNNABLE` as the JVM schedules the thread to run.  
Finally, after calling `interrupt()` to trigger the `InterruptedException` exit and `join()` to wait for the thread to finish, the state becomes `TERMINATED`.

<img width="353" height="261" alt="image" src="https://github.com/user-attachments/assets/7490d862-dddc-4eb7-8f13-66267dad9fcb" />


# Step 3 - Implementing Runnable instead of extending Thread
In `RunnableTest`, the class implements the `Runnable` interface and is passed to a `Thread` constructor via `new Thread(new RunnableTest()).start()`.  
Because Java only supports single class inheritance, extending `Thread` prevents a class from inheriting from any other parent class.  
Implementing `Runnable` overcomes this limitation while also cleanly separating the task logic from the thread management mechanism, which is essential for later using thread pools.

