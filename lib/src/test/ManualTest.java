public class ManualTest {
	public static void main(String[] args) throws Exception {
		MapModPlugin plugin = new MapModPlugin(null);

		plugin.setup();
		plugin.start();

		// simulate chunk discoveries
		long now = System.currentTimeMillis();
		plugin.enqueueChunk("world", 0, 0, now);
		plugin.enqueueChunk("world", 1, 0, now);
		plugin.enqueueChunk("world", 0, 1, now);
		plugin.enqueueChunk("world", 1, 1, now);

		// wait for writer to flush a couple batches
		Thread.sleep(6000);

		System.out.println("Open: http://localhost:8123/chunks");

		// keep alive to view server
		Thread.sleep(600_000);
	}
}
