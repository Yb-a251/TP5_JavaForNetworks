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



## Step 4 – ConnectionThread

We created a ConnectionThread class extending Thread to handle each client connection separately. Each thread has its own socket, client ID and communication streams. The server sends a welcome message and echoes the messages received from the client.

The cleanup() method is called in a finally block to ensure that the streams and the socket are closed even if an exception occurs. This prevents resource leaks and ensures that client connections are properly released.

## Step 5 – Multithreaded TCP Server

We created a MultithreadedTCPServer class based on the previous TCPServer implementation.

The main thread only accepts new connections and assigns a unique ID to each client. For every connection, a ConnectionThread is created and started using the start() method.

Unlike the previous server, the main thread does not wait for a client to disconnect before accepting another connection. This allows multiple clients to communicate with the server concurrently.

![Step 5 - Multithreaded server](./step5.PNG)

## Step 6 – Test with one client

The TCPClient class was adapted to read the welcome message and send the quit command before disconnecting.

We tested the multithreaded server with one client on localhost using port 8080.

The client received its ID in the welcome message, and the server correctly echoed the messages. When the client entered quit, the connection was closed properly.

The server displayed the connection and disconnection timestamps.

![Step 6 - Single client test](./step6.PNG)

## Step 7. Test with three clients

We started the server and three clients at the same time.

- The clients got the IDs 1, 2 and 3.
- No client blocked the others.
- Each client received only the echoes of its own messages.
- The server console shows the messages of all clients mixed.
- When a client leaves, the server logs its disconnection
  and the other clients keep working.

![Three clients](./step7.PNG)

When a client disconnects, `readLine()` returns `null`.
The loop ends and `cleanup()` closes the socket.
The other clients are not affected.

![Disconnection](./step7_disconnection.PNG)

## Step 8 – Shared counters

We added two shared static integer variables to the server:

- `activeClients`: number of active clients.
- `totalMessages`: total number of received lines.

Each client thread increments the counters when necessary and decrements `activeClients` when the connection is closed.

We tested the server with two clients. After both clients disconnected, the server displayed 0 active clients and 4 received messages, including the two quit commands.

These shared counters are not thread-safe, which may cause race conditions when several threads modify them simultaneously.

![Step 8 - Shared counters](./step8.PNG)


## Step 9. Load test

`LoadTestClient` starts 50 clients at the same time.
Each client sends 1000 lines to the server and reads the answers.
It does not send `quit`.

So we expect:
- activeClients = 0
- totalMessages = 50 x 1000 = 50000

We restarted the server before each run.

| Run | activeClients | totalMessages | Expected | Lost |
|-----|---------------|---------------|----------|------|
| 1   | 0             | 49997         | 50000    | 3    |
| 2   | 0             | 49172         | 50000    | 828  |
| 3   | 0             | 49362         | 50000    | 638  |

The result is wrong and it is different each time.
Some messages are lost.

In run 1, the log was written on the Windows disk. It was slow
(75 seconds). In runs 2 and 3, the log was in `/tmp`. It was faster, more messages were lost.
Run1: 
![Run 1](./step9_run1.PNG)

Run2 : 
![Run 2](./step9_run2.PNG)

Run3 : 
![Run 3](./step9_run3.PNG)

### What happens with totalMessages++ ?
`totalMessages++` looks like one instruction, but it is 3 steps:
1. read the value
2. add 1
3. write the value

Two threads can do this at the same time.
Both read 100. Both write 101.
We counted 2 messages, but the value only went up by 1.
So one message is lost.

`activeClients` has the same problem.
It was correct in my tests, but I think it was luck.
It changes only 100 times, so it is rare to have a problem.
`totalMessages` changes 50 000 times, very frequently

## Step 10. AtomicInteger

We replaced the two `int` counters by `AtomicInteger`.
we use `incrementAndGet()` and `decrementAndGet()`.
"Read, add 1, write" is now done in one step,
so two threads cannot mix anymore.

We ran the same test (50 clients x 1000 lines) two times.

| Run | activeClients | totalMessages | Expected |
|-----|---------------|---------------|----------|
| 1   | 0             | 50000         | 50000    |
| 2   | 0             | 50000         | 50000    |

The result is correct each time.

![Step 10](./step10.PNG)

### Another way to fix it
We can use `synchronized` around `totalMessages++`.
Only one thread can enter the block at a time.
The others wait.

## Step 11

### a. Why is `int` safe for `nextClientId`?
Only the main thread changes it, in the `accept()` loop.
One thread only, so no race condition.

In the constructor of `ConnectionThread`, it is still safe:
the main thread calls the constructor.

In `run()`, it is not safe: many threads run it at the same time.
Two clients could get the same ID.

### b. Why is `Thread.activeCount()` an estimate?
Threads start and stop all the time, so the number change
