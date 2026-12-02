# Step 1 - Limits of the single-threaded server
When running the server with two clients simultaneously, the first client ("salut") gets an immediate echo while the second one ("coucou") hangs until the first disconnects.  
The server blocks inside the inner reading loop (`readLine()`) of the first client, preventing the main thread from looping back to `accept()` (a).  
Meanwhile, the second client's connection is accepted by the OS kernel and placed in the `ServerSocket` backlog queue while waiting for the Java application to retrieve it, which is confirmed by `ss -tn` showing both connections in the `ESTAB` state on ports 37338 and 46396 (b).  
Finally, the waiting server consumes 0% CPU—which can be verified via `top` or `htop`—because blocking I/O calls like `accept()` and `readLine()` put the thread to sleep until network data arrives (c).
<img width="519" height="209" alt="image1" src="https://github.com/user-attachments/assets/330e43b7-9df3-4916-aa29-c0022fdbab36" />
