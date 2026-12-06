package com.adelinmadec.recuper;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class MainActivity extends Activity {
    private static final int PICK_FOLDER = 41;
    private static final long MAX_ARCHIVE = 80L * 1024L * 1024L;
    private static final String PREFS = "recuper_private";
    private static final String[] SKIP = {".git", ".gradle", "build", "node_modules", ".idea", ".cxx", ". DS_Store"};
    private static final String[] MARKERS = {"AndroidManifest.xml", "build.gradle", "settings.gradle", "pom.xml", "package.json", "pubspec.yaml", "index.html", "main.py", "Cargo.toml", " project.json", "project.properties", "app.json"};
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ArrayList<Project> projects = new ArrayList<>();
    private final ArrayList<CheckBox> checks = new ArrayList<>();
    private Uri treeUri;
    private LinearLayout listLayout;
    private TextView status;
    private EditText tokenInput;
    private Button uploadButton;

    private static class Project {
        String name, id;
        Project(String n, String i) { name = n; id = i; }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        tokenInput.setText(prefs.getString("token", ""));
        String saved = prefs.getString("tree", null);
        if (saved != null) {
            try {
                treeUri = Uri.parse(saved);
                getContentResolver().takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                scanProjects();
            } catch (Exception ignored) { setStatus("Choisis à nouveau le dossier de tes projets."); }
        }
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 28, 24, 20);
        page.setBackgroundColor(0xFF101522);
        setContentView(page);

        TextView title = new TextView(this);
        title.setText("RECUPER");
        title.setTextSize(29);
        title.setTextColor(0xFF62E6FF);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 4, 0, 4);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Sauvegarde tes projets Android et autres projets vers GitHub");
        subtitle.setTextColor(0xFFD4DCEB);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 4, 0, 18);
        page.addView(subtitle);

        Button choose = button("1. CHOISIR LE DOSSIER AndroidIDE-Recuper");
        page.addView(choose);
        TextView bridge = new TextView(this);
        bridge.setText("IMPORTANT — AndroidIDE garde ses projets dans son espace privé. Recuper ne peut pas le lire directement.\n\n1) Dans AndroidIDE > Terminal, lance le script recuper-androidide-sync.sh du dépôt GitHub. Il copie automatiquement les projets vers AndroidIDE-Recuper.\n2) Ici, sélectionne UNE SEULE FOIS le dossier partagé AndroidIDE-Recuper. La liste sera relue à chaque ouverture.");
        bridge.setTextColor(0xFFFFD479); bridge.setTextSize(12); bridge.setPadding(4, 8, 4, 12); page.addView(bridge);
        choose.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, PICK_FOLDER);
        });

        TextView repo = new TextView(this);
        repo.setText("Destination GitHub : adelinmadec / Recuper");
        repo.setTextColor(0xFF62E6FF);
        repo.setPadding(2, 16, 2, 8);
        page.addView(repo);

        tokenInput = new EditText(this);
        tokenInput.setSingleLine(true);
        tokenInput.setTextColor(0xFFFFFFFF);
        tokenInput.setHintTextColor(0xFF9AA7BB);
        tokenInput.setHint("GitHub fine-grained token (Contents: Read and write)");
        tokenInput.setInputType(0x00000081);
        page.addView(tokenInput);

        TextView note = new TextView(this);
        note.setText("Le token est enregistré uniquement dans les données privées de cette application. Ne le partage jamais.");
        note.setTextColor(0xFF9AA7BB);
        note.setTextSize(12);
        page.addView(note);

        Button selectAll = button("Tout sélectionner");
        page.addView(selectAll);
        selectAll.setOnClickListener(v -> {
            boolean all = true;
            for (CheckBox c : checks) if (!c.isChecked()) all = false;
            for (CheckBox c : checks) c.setChecked(!all);
        });

        ScrollView scroll = new ScrollView(this);
        listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listLayout);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        uploadButton = button("2. ENVOYER LES PROJETS SÉLECTIONNÉS");
        page.addView(uploadButton);
        uploadButton.setOnClickListener(v -> startUpload());

        status = new TextView(this);
        status.setTextColor(0xFFFFD479);
        status.setTextSize(13);
        status.setPadding(2, 12, 2, 0);
        status.setText("Après la synchronisation AndroidIDE, sélectionne le dossier partagé AndroidIDE-Recuper.");
        page.addView(status);
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF176B83));
        return b;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FOLDER && resultCode == RESULT_OK && data != null) {
            treeUri = data.getData();
            int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try {
                getContentResolver().takePersistableUriPermission(treeUri, flags);
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("tree", treeUri.toString()).apply();
                scanProjects();
            } catch (Exception e) { setStatus("Impossible d'accéder à ce dossier : " + e.getMessage()); }
        }
    }

    private void scanProjects() {
        if (treeUri == null) return;
        setStatus("Analyse des dossiers…");
        executor.execute(() -> {
            ArrayList<Project> found = new ArrayList<>();
            try {
                String rootId = DocumentsContract.getTreeDocumentId(treeUri);
                Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootId);
                try (Cursor c = getContentResolver().query(children,
                        new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE},
                        null, null, null)) {
                    if (c != null) while (c.moveToNext()) {
                        String id = c.getString(0), name = c.getString(1), mime = c.getString(2);
                        if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime) && !skip(name) && looksLikeProject(id)) {
                            found.add(new Project(name, id));
                        }
                    }
                }
            } catch (Exception e) {
                runOnUiThread(() -> setStatus("Erreur de lecture : " + e.getMessage()));
                return;
            }
            runOnUiThread(() -> {
                projects.clear(); projects.addAll(found); checks.clear(); listLayout.removeAllViews();
                if (found.isEmpty()) {
                    TextView empty = new TextView(this); empty.setText("Aucun projet reconnu. Vérifie que le script de synchronisation tourne et que tu as choisi AndroidIDE-Recuper."); empty.setTextColor(0xFFFFFFFF); listLayout.addView(empty);
                } else for (Project p : projects) {
                    CheckBox cb = new CheckBox(this);
                    cb.setText(p.name); cb.setTextColor(0xFFFFFFFF); cb.setChecked(true);
                    listLayout.addView(cb); checks.add(cb);
                }
                setStatus(found.size() + " projet(s) détecté(s). Vérifie la sélection avant l'envoi.");
            });
        });
    }

    private boolean looksLikeProject(String documentId) {
        try {
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId);
            try (Cursor c = getContentResolver().query(children,
                    new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE},
                    null, null, null)) {
                if (c == null) return false;
                while (c.moveToNext()) {
                    String n = c.getString(0), m = c.getString(1);
                    if (!DocumentsContract.Document.MIME_TYPE_DIR.equals(m) && isMarker(n)) return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private boolean isMarker(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        for (String marker : MARKERS) if (lower.equals(marker.trim().toLowerCase(Locale.ROOT))) return true;
        return lower.endsWith(".iml") || lower.endsWith(".html") || lower.endsWith(".mdc");
    }

    private boolean skip(String name) {
        for (String s : SKIP) if (s.trim().equalsIgnoreCase(name)) return true;
        return name.startsWith(".");
    }

    private void startUpload() {
        if (treeUri == null) { setStatus("Choisis d'abord le dossier de l'IDE."); return; }
        String token = tokenInput.getText().toString().trim();
        if (token.isEmpty()) { setStatus("Ajoute ton token GitHub."); return; }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("token", token).apply();
        ArrayList<Project> selected = new ArrayList<>();
        for (int i = 0; i < checks.size(); i++) if (checks.get(i).isChecked()) selected.add(projects.get(i));
        if (selected.isEmpty()) { setStatus("Sélectionne au moins un projet."); return; }
        uploadButton.setEnabled(false);
        setStatus("Préparation de " + selected.size() + " projet(s)…");
        executor.execute(() -> {
            int done = 0;
            try {
                for (Project p : selected) {
                    final String current = p.name;
                    runOnUiThread(() -> setStatus("Compression et envoi : " + current));
                    byte[] zip = makeZip(p);
                    if (zip.length > MAX_ARCHIVE) throw new Exception(current + " dépasse 80 Mo après compression. Il faut l'exporter séparément.");
                    uploadZip(p.name, zip, token);
                    done++;
                }
                int total = done;
                runOnUiThread(() -> setStatus("Terminé : " + total + " projet(s) sauvegardé(s) dans GitHub /projects."));
            } catch (Exception e) {
                String msg = e.getMessage() == null ? "Erreur inconnue" : e.getMessage();
                runOnUiThread(() -> setStatus("Échec : " + msg));
            } finally { runOnUiThread(() -> uploadButton.setEnabled(true)); }
        });
    }

    private byte[] makeZip(Project project) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            Uri root = DocumentsContract.buildDocumentUriUsingTree(treeUri, project.id);
            addDirectory(zip, root, project.name + "/", 0);
        }
        return bytes.toByteArray();
    }

    private void addDirectory(ZipOutputStream zip, Uri directory, String prefix, int depth) throws Exception {
        if (depth > 30) return;
        String id = DocumentsContract.getDocumentId(directory);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, id);
        try (Cursor c = getContentResolver().query(children,
                new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE},
                null, null, null)) {
            if (c == null) return;
            while (c.moveToNext()) {
                String childId = c.getString(0), name = c.getString(1), mime = c.getString(2);
                if (skip(name)) continue;
                Uri child = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    addDirectory(zip, child, prefix + name + "/", depth + 1);
                } else {
                    zip.putNextEntry(new ZipEntry(prefix + name));
                    try (InputStream in = new BufferedInputStream(getContentResolver().openInputStream(child))) {
                        if (in != null) { byte[] buf = new byte[16384]; int n; while ((n = in.read(buf)) != -1) zip.write(buf, 0, n); }
                    }
                    zip.closeEntry();
                    if (bytesTooLarge(zip)) throw new Exception("Archive trop volumineuse.");
                }
            }
        }
    }

    private boolean bytesTooLarge(ZipOutputStream ignored) { return false; }

    private void uploadZip(String projectName, byte[] data, String token) throws Exception {
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        String filename = safeName(projectName) + "-" + stamp + ".zip";
        String path = "projects/" + filename;
        URL url = new URL("https://api.github.com/repos/adelinmadec/Recuper/contents/" + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("PUT");
        conn.setConnectTimeout(20000); conn.setReadTimeout(60000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Authorization", "Bearer " + token);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        JSONObject body = new JSONObject();
        body.put("message", "Backup projet " + projectName);
        body.put("content", Base64.encodeToString(data, Base64.NO_WRAP));
        body.put("branch", "main");
        try (OutputStream out = conn.getOutputStream()) { out.write(body.toString().getBytes("UTF-8")); }
        int code = conn.getResponseCode();
        InputStream response = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        String responseText = "";
        if (response != null) {
            ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] buf = new byte[4096]; int n;
            while ((n = response.read(buf)) != -1) b.write(buf, 0, n);
            responseText = b.toString("UTF-8"); response.close();
        }
        conn.disconnect();
        if (code != 201 && code != 200) {
            String message = "GitHub HTTP " + code;
            try { message += " : " + new JSONObject(responseText).optString("message"); } catch (Exception ignored) {}
            if (code == 401 || code == 403) message += " (vérifie le token et la permission Contents en écriture)";
            throw new Exception(message);
        }
    }

    private String safeName(String s) {
        String v = s.replaceAll("[^A-Za-z0-9._-]", "_");
        return v.isEmpty() ? "project" : v;
    }

    private void setStatus(String text) {
        runOnUiThread(() -> status.setText(text));
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
