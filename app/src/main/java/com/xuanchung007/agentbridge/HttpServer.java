package com.xuanchung007.agentbridge;

import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public class HttpServer implements Runnable {
    private static final String TAG = "HttpServer";
    private static final int PORT = 18790;
    private static final String HOST = "127.0.0.1";
    
    private ServerSocket serverSocket;
    private volatile boolean running = false;
    private final String bearerToken;

    public HttpServer(String bearerToken) {
        this.bearerToken = bearerToken;
    }

    public void start() {
        try {
            serverSocket = new ServerSocket();
            serverSocket.bind(new InetSocketAddress(HOST, PORT));
            running = true;
            new Thread(this).start();
            Log.i(TAG, "HTTP server started on " + HOST + ":" + PORT);
        } catch (Exception e) {
            Log.e(TAG, "Failed to start HTTP server", e);
        }
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error closing server socket", e);
        }
    }

    @Override
    public void run() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                new Thread(() -> handleClient(socket)).start();
            } catch (Exception e) {
                if (running) {
                    Log.e(TAG, "Error accepting connection", e);
                }
            }
        }
    }

    private void handleClient(Socket socket) {
        try (socket) {
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)
            );
            OutputStream output = socket.getOutputStream();

            String requestLine = reader.readLine();
            if (requestLine == null) return;

            String[] parts = requestLine.split(" ");
            if (parts.length != 3) {
                sendResponse(output, 400, "Bad Request");
                return;
            }

            String method = parts[0];
            String path = parts[1];

            String authHeader = null;
            int contentLength = 0;
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                String lowerLine = line.toLowerCase();
                if (lowerLine.startsWith("authorization:")) {
                    authHeader = line.substring("authorization:".length()).trim();
                }
                if (lowerLine.startsWith("content-length:")) {
                    try {
                        contentLength = Integer.parseInt(line.substring("content-length:".length()).trim());
                    } catch (NumberFormatException ignored) {}
                }
            }

            StringBuilder bodyBuilder = new StringBuilder();
            if (contentLength > 0) {
                char[] buffer = new char[Math.min(contentLength, 8192)];
                int read = reader.read(buffer, 0, buffer.length);
                if (read > 0) {
                    bodyBuilder.append(buffer, 0, read);
                }
            }
            String body = bodyBuilder.toString();

            if ("GET".equals(method) && "/health".equals(path)) {
                handleHealth(output);
            } else if ("POST".equals(method) && "/v1/exec".equals(path)) {
                handleExec(output, authHeader, body);
            } else {
                sendResponse(output, 404, "Not Found");
            }

        } catch (Exception e) {
            Log.e(TAG, "Error handling client", e);
        }
    }

    private void handleHealth(OutputStream output) {
        try {
            JSONObject response = new JSONObject();
            response.put("status", "ok");
            response.put("service", "AgentBridge");
            response.put("port", PORT);
            sendJsonResponse(output, 200, response.toString());
        } catch (Exception e) {
            Log.e(TAG, "Error building health response", e);
            try {
                sendResponse(output, 500, "Internal Server Error");
            } catch (IOException ioException) {
                Log.e(TAG, "Error sending error response", ioException);
            }
        }
    }

    private void handleExec(OutputStream output, String authHeader, String body) {
        if (authHeader == null || !authHeader.equals("Bearer " + bearerToken)) {
            try {
                JSONObject error = new JSONObject();
                error.put("error", "Unauthorized");
                sendJsonResponse(output, 401, error.toString());
            } catch (Exception e) {
                Log.e(TAG, "Error building unauth response", e);
            }
            return;
        }

        try {
            JSONObject request = new JSONObject(body);
            String command = request.optString("command", "");

            if (command.isEmpty()) {
                try {
                    JSONObject error = new JSONObject();
                    error.put("error", "Missing command");
                    sendJsonResponse(output, 400, error.toString());
                } catch (Exception e) {
                    Log.e(TAG, "Error building missing command response", e);
                }
                return;
            }

            String result = executeCommand(command);

            try {
                JSONObject response = new JSONObject();
                response.put("success", true);
                response.put("result", result);
                sendJsonResponse(output, 200, response.toString());
            } catch (Exception e) {
                Log.e(TAG, "Error building exec response", e);
            }

        } catch (Exception e) {
            try {
                JSONObject error = new JSONObject();
                error.put("error", "Invalid JSON: " + e.getMessage());
                sendJsonResponse(output, 400, error.toString());
            } catch (Exception jsonException) {
                Log.e(TAG, "Error building JSON error response", jsonException);
            }
        }
    }

    private String executeCommand(String command) {
        try {
            Process process = Runtime.getRuntime().exec(new String[]{"sh", "-c", command});
            StringBuilder output = new StringBuilder();
            
            java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(process.getInputStream())
            );
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\\n");
            }

            java.io.BufferedReader errReader = new java.io.BufferedReader(
                new java.io.InputStreamReader(process.getErrorStream())
            );
            while ((line = errReader.readLine()) != null) {
                output.append(line).append("\\n");
            }

            process.waitFor();
            return output.toString();
        } catch (Exception e) {
            Log.e(TAG, "Command execution failed", e);
            return "Error: " + e.getMessage();
        }
    }

    private void sendResponse(OutputStream output, int statusCode, String message) throws IOException {
        String httpResponse = "HTTP/1.1 " + statusCode + " OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: " + (message.length() + 20) + "\r\n" +
                "\r\n" + "{\"error\":\"" + message + "\"}";
        output.write(httpResponse.getBytes(StandardCharsets.UTF_8));
        output.flush();
    }

    private void sendJsonResponse(OutputStream output, int statusCode, String json) throws IOException {
        String httpResponse = "HTTP/1.1 " + statusCode + " OK\r\n" +
                "Content-Type: application/json; charset=utf-8\r\n" +
                "Content-Length: " + json.getBytes(StandardCharsets.UTF_8).length + "\r\n" +
                "\r\n" + json;
        output.write(httpResponse.getBytes(StandardCharsets.UTF_8));
        output.flush();
    }
}
