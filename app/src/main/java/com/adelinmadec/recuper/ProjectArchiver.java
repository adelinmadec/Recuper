package com.adelinmadec.recuper;

import android.content.Context;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ProjectArchiver {
    private static final Set<String> EXCLUDED = new HashSet<>(Arrays.asList(
            ".git", ".gradle", ".idea", ".kotlin", ".cxx", "build", "node_modules",
            ".DS_Store", "Thumbs.db"
    ));
    private static final long MAX_ARCHIVE_BYTES = 35L * 1024L * 1024L;
    private ProjectArchiver() {}

    public static File create(Context context, File project) throws Exception {
        File archive = File.createTempFile("recuper-", ".zip", context.getCacheDir());
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(archive)))) {
            add(zip, project, project.getName(), 0);
        } catch (Exception e) {
            //noinspection ResultOfMethodCallIgnored
            archive.delete();
            throw e;
        }
        if (archive.length() > MAX_ARCHIVE_BYTES) {
            archive.delete();
            throw new Exception(project.getName() + " dépasse la limite de 35 Mo par archive.");
        }
        return archive;
    }

    private static void add(ZipOutputStream zip, File file, String path, int depth) throws Exception {
        if (depth > 40) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children == null) return;
            Arrays.sort(children, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            for (File child : children) {
                if (!EXCLUDED.contains(child.getName())) add(zip, child, path + "/" + child.getName(), depth + 1);
            }
        } else if (file.isFile() && !EXCLUDED.contains(file.getName())) {
            zip.putNextEntry(new ZipEntry(path));
            try (InputStream input = new BufferedInputStream(new java.io.FileInputStream(file))) {
                byte[] buffer = new byte[32 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) zip.write(buffer, 0, count);
            }
            zip.closeEntry();
        }
    }
}