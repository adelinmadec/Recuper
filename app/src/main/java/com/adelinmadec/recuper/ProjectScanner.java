package com.adelinmadec.recuper;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ProjectScanner {
    private static final Set<String> EXCLUDED = new HashSet<>(Arrays.asList(
            ".git", ".gradle", ".idea", ".kotlin", ".cxx", "build", "node_modules",
            "vendor", "cache", "caches", "Android", "DCIM", "Pictures", "Movies",
            "Music", "Podcasts", "Alarms", "Ringtones", "Notifications"
    ));
    private static final String[] MARKERS = {
            "AndroidManifest.xml", "build.gradle", "build.gradle.kts",
            "settings.gradle", "settings.gradle.kts", "gradlew", "pom.xml",
            "package.json", "pubspec.yaml", "Cargo.toml", "project.properties",
            "app.json", "index.html", "main.py"
    };
    private ProjectScanner() {}

    public static List<File> findProjects(File storageRoot) {
        ArrayList<File> found = new ArrayList<>();
        HashSet<String> visited = new HashSet<>();
        File[] roots = {
                new File(storageRoot, "AndroidIDEProjects"),
                new File(storageRoot, "AndroidIDE-Recuper"),
                new File(storageRoot, "Documents"),
                new File(storageRoot, "Projects"),
                storageRoot
        };
        for (File root : roots) scan(root, 0, found, visited, root.equals(storageRoot));
        return found;
    }

    private static void scan(File dir, int depth, List<File> out, Set<String> visited, boolean broad) {
        if (dir == null || !dir.isDirectory() || depth > 6 || out.size() >= 250) return;
        String absolute = dir.getAbsolutePath();
        if (!visited.add(absolute)) return;
        String name = dir.getName();
        if (EXCLUDED.contains(name)) return;
        if (isProject(dir)) {
            out.add(dir);
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) return;
        Arrays.sort(children, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        for (File child : children) {
            if (!child.isDirectory()) continue;
            String childName = child.getName();
            if (EXCLUDED.contains(childName)) continue;
            // Hidden project folders are intentionally scanned; common VCS/build caches are excluded above.
            if (childName.startsWith(".") && !child.isHidden()) continue;
            scan(child, depth + 1, out, visited, false);
        }
    }

    private static boolean isProject(File dir) {
        for (String marker : MARKERS) if (new File(dir, marker).isFile()) return true;
        File[] files = dir.listFiles();
        if (files == null) return false;
        for (File f : files) {
            if (!f.isFile()) continue;
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (n.endsWith(".mdc") || n.equals("android.bp")) return true;
        }
        return false;
    }

    public static String formatNames(List<File> projects) {
        StringBuilder result = new StringBuilder();
        for (File project : projects) {
            if (result.length() > 0) result.append("\n");
            result.append("•  ").append(project.getName());
        }
        return result.toString();
    }
}