package com.xuanchung007.agentbridge;

import android.util.Log;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import rikka.shizuku.Shizuku;
import rikka.shizuku.api.RemoteCallback;
import rikka.shizuku.api.ShizukuRemoteProcess;
import org.json.JSONObject;
import org.json.JSONTokener;

public class HttpServer {
    private static final String TAG = "HttpServer";
    private static final int PORT = 18790;
    private ServerSocket serverSocket;
    private volatile boolean running = false;
    private final String bearerToken;

    public HttpServer(String bearerToken) {
        this.bearerToken = bearerToken;
    }

    public void start() {
        try {
            serverSocket = new ServerSocket();
            serverSocket.bind(new InetSocketAddress("127.0.0.1", PORT));
            running = true;
            new Thread(this::handleConnections).start();
            Log.i(TAG, "HTTP server started on 127.0.0.1:" + PORT);
        } catch (Exception e) {
            Log.e(TAG, "Failed to start HTTP server", e);
        }
    }

    public void stopServer() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (Exception ignored) {}
    }

    private void handleConnections() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                new Thread(() -> handleClient(socket)).start();
            } catch (Exception e) {
                if (running) Log.e(TAG, "Error accepting connection", e);
            }
        }
    }

    private void handleClient(Socket socket) {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String requestLine = reader.readLine();
            if (requestLine == null) { socket.close(); return; }
            String[] parts = requestLine.split(" ");
            if (parts.length != 3) { socket.close(); return; }
            String method = parts[0];
            String path = parts[1];

            String authHeader = null;
            int contentLength = 0;
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                if (line.toLowerCase().startsWith("authorization:")) authHeader = line.substring(14).trim();
                if (line.toLowerCase().startsWith("content-length:")) contentLength = Integer.parseInt(line.substring(14).trim());
            }

            String body = "";
            if (contentLength > 0) {
                char[] buf = new char[contentLength];
                int read = 0;
                while (read
