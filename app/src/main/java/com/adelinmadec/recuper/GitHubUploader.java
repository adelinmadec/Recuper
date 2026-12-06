package com.adelinmadec.recuper;

import android.util.Base64;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class GitHubUploader {
    private GitHubUploader() {}

    public static void upload(String projectName, File archive, String token) throws Exception {
        byte[] bytes = readFile(archive);
        String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        String safeName = projectName.replaceAll("[^A-Za-z0-9._-]", "_");
        String path = "projects/" + safeName + "-" + timestamp + ".zip";
        URL url = new URL("https://api.github.com/repos/adelinmadec/Recuper/contents/" + path);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("PUT");
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(90000);
        connection.setDoOutput(true);
        connection.setRequestProperty("Authorization", "Bearer " + token);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try {
            JSONObject body = new JSONObject();
            body.put("message", "Recuper backup: " + projectName);
            body.put("content", Base64.encodeToString(bytes, Base64.NO_WRAP));
            body.put("branch", "main");
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.toString().getBytes("UTF-8"));
            }
            int code = connection.getResponseCode();
            InputStream response = code >= 200 && code < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String responseText = "";
            if (response != null) {
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int count;
                while ((count = response.read(chunk)) != -1) buffer.write(chunk, 0, count);
                responseText = buffer.toString("UTF-8");
                response.close();
            }
            if (code != 201 && code != 200) {
                String reason = responseText;
                try { reason = new JSONObject(responseText).optString("message", responseText); }
                catch (Exception ignored) {}
                throw new Exception("GitHub a répondu HTTP " + code + " : " + reason);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static byte[] readFile(File file) throws Exception {
        try (InputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toByteArray();
        }
    }
}