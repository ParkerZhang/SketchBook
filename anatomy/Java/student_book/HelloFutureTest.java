import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class HelloFutureTest {

	@Test
	public void returnsFinishedMessage() throws InterruptedException, ExecutionException {
		assertEquals("finished", HelloFuture.getFinishedMessage());
	}
}
