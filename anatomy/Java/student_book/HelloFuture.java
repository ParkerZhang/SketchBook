import java.time.LocalDateTime;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class HelloFuture {

	public static String getFinishedMessage() throws InterruptedException, ExecutionException {
		ExecutorService executor = Executors.newFixedThreadPool(2);

		try {
			Future<String> future = executor.submit(() -> "finished");

			// The call below waits only if the task has not finished yet.
			return future.get();
		} finally {
			executor.shutdown();
		}
	}

	public static void main(String[] args) {
		ExecutorService executor = Executors.newFixedThreadPool(2);

		try {
			System.out.println("Submitting task at " + LocalDateTime.now());
			Future<String> future = executor.submit(() -> {
				Thread.sleep(3000);
				return "Task finished at " + LocalDateTime.now();
			});

			System.out.println("Check without waiting: done = " + future.isDone());
			System.out.println("Doing other work at " + LocalDateTime.now());
			Thread.sleep(1000);
			System.out.println("Still checking without waiting: done = " + future.isDone());

			System.out.println("Calling get() at " + LocalDateTime.now() + "; it waits if needed.");
			String result = future.get();
			System.out.println(result);
			System.out.println("get() returned at " + LocalDateTime.now());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			System.err.println("Interrupted while waiting for the task.");
		} catch (ExecutionException e) {
			System.err.println("Task failed: " + e.getMessage());
		} finally {
			executor.shutdown();
		}
	}
}
