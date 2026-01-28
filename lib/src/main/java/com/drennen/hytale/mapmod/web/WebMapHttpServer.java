package com.drennen.hytale.mapmod.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class WebMapHttpServer {

	private final Path chunkRootDir;
	private HttpServer server;

	public WebMapHttpServer(Path chunkRootDir) {
		this.chunkRootDir = chunkRootDir;
	}

	public void start(int port) throws IOException {
		if (server != null) {
			return;
		}

		Files.createDirectories(chunkRootDir);

		server = HttpServer.create(new InetSocketAddress(port), 0);

		server.createContext("/", new IndexHandler());
		server.createContext("/chunks", new ChunksHandler(chunkRootDir));

		server.setExecutor(null);
		server.start();
	}

	public void stop() {
		if (server != null) {
			server.stop(0);
			server = null;
		}
	}

	private static final class IndexHandler implements HttpHandler {
		@Override
		public void handle(HttpExchange exchange) throws IOException {
			String html = "<!doctype html>" +
					"<html><head><meta charset=\"utf-8\"><title>Hytale Web Map</title></head>" +
					"<body>" +
					"<h1>Hytale Web Map</h1>" +
					"<p>Map data endpoint: <a href=\"/chunks\">/chunks</a></p>" +
					"</body></html>";

			byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
			exchange.sendResponseHeaders(200, bytes.length);
			try (OutputStream os = exchange.getResponseBody()) {
				os.write(bytes);
			}
		}
	}

	private static final class ChunksHandler implements HttpHandler {

		private final Path rootDir;

		ChunksHandler(Path rootDir) {
			this.rootDir = rootDir;
		}

		@Override
		public void handle(HttpExchange exchange) throws IOException {
			if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
				exchange.sendResponseHeaders(405, -1);
				exchange.close();
				return;
			}

			List<String> items = new ArrayList<>();

			if (Files.isDirectory(rootDir)) {
				try (Stream<Path> stream = Files.walk(rootDir)) {
					items = stream
							.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".json"))
							.map(this::readFileSafe)
							.filter(s -> s != null && !s.isEmpty())
							.collect(Collectors.toList());
				}
			}

			StringBuilder sb = new StringBuilder(256 + items.size() * 64);
			sb.append('[');
			for (int i = 0; i < items.size(); i++) {
				if (i > 0) {
					sb.append(',');
				}
				sb.append(items.get(i));
			}
			sb.append(']');

			byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
			exchange.sendResponseHeaders(200, bytes.length);
			try (OutputStream os = exchange.getResponseBody()) {
				os.write(bytes);
			}
		}

		private String readFileSafe(Path file) {
			try {
				byte[] data = Files.readAllBytes(file);
				return new String(data, StandardCharsets.UTF_8);
			} catch (IOException e) {
				return null;
			}
		}
	}
}
