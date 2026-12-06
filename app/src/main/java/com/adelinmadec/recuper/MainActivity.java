package com.adelinmadec.recuper;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String PREFS = "recuper_settings";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText tokenInput;
    private TextView statusText, projectText, permissionText;
    private ProgressBar progress;
    private Button backupButton;
    private boolean running;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(12, 18, 31));
        getWindow().setNavigationBarColor(Color.rgb(12, 18, 31));
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildScreen();
        tokenInput.setText(getSharedPreferences(PREFS, MODE_PRIVATE).getString("github_token", ""));
        refreshPermission();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(22), dp(22), dp(26));
        page.setBackgroundColor(Color.rgb(12, 18, 31));
        scroll.addView(page);
        setContentView(scroll);

        TextView brand = text("RECUPER", 29, 0xFF65DDF2, true);
        brand.setLetterSpacing(.13f);
        page.addView(brand);
        TextView subtitle = text("PROJECT BACKUP", 11, 0xFF8EA3BC, true);
        subtitle.setLetterSpacing(.18f);
        LinearLayout.LayoutParams sub = params();
        sub.topMargin = dp(3);
        page.addView(subtitle, sub);

        LinearLayout hero = card();
        LinearLayout.LayoutParams heroLp = params();
        heroLp.topMargin = dp(24);
        page.addView(hero, heroLp);
        TextView heroTitle = text("Tous tes projets.\nUn seul geste.", 25, Color.WHITE, true);
        hero.addView(heroTitle);
        TextView heroDesc = text("Recuper sauvegarde les projets visibles et ceux transmis par la passerelle AndroidIDE, puis les envoie dans ton dépôt GitHub.", 14, 0xFFB7C5D8, false);
        LinearLayout.LayoutParams descLp = params();
        descLp.topMargin = dp(10);
        hero.addView(heroDesc, descLp);

        LinearLayout access = card();
        LinearLayout.LayoutParams accessLp = params();
        accessLp.topMargin = dp(14);
        page.addView(access, accessLp);
        TextView accessTitle = text("ACCÈS AU STOCKAGE", 12, 0xFF65DDF2, true);
        accessTitle.setLetterSpacing(.08f);
        access.addView(accessTitle);
        permissionText = text("Vérification de l'autorisation…", 13, 0xFFB7C5D8, false);
        LinearLayout.LayoutParams permissionLp = params();
        permissionLp.topMargin = dp(8);
        access.addView(permissionText, permissionLp);
        Button grant = button("AUTORISER L'ACCÈS");
        LinearLayout.LayoutParams grantLp = params();
        grantLp.topMargin = dp(13);
        access.addView(grant, grantLp);
        grant.setOnClickListener(v -> requestStorageAccess());

        LinearLayout bridge = card();
        LinearLayout.LayoutParams bridgeLp = params();
        bridgeLp.topMargin = dp(14);
        page.addView(bridge, bridgeLp);
        TextView bridgeTitle = text("PASSERELLE ANDROIDIDE", 12, 0xFF65DDF2, true);
        bridgeTitle.setLetterSpacing(.08f);
        bridge.addView(bridgeTitle);
        TextView bridgeDesc = text("Pour récupérer aussi les projets stockés dans les dossiers privés d’AndroidIDE, ouvre son Terminal et exécute cette commande. Elle copie les projets vers AndroidIDE-Recuper sans toucher aux originaux.", 13, 0xFFB7C5D8, false);
        LinearLayout.LayoutParams bridgeDescLp = params();
        bridgeDescLp.topMargin = dp(9);
        bridge.addView(bridgeDesc, bridgeDescLp);
        String bridgeCommand = "curl -fsSL https://raw.githubusercontent.com/adelinmadec/Recuper/main/androidide/recuper-androidide-sync.sh | sh";
        Button copyBridge = button("COPIER LA COMMANDE");
        LinearLayout.LayoutParams copyBridgeLp = params();
        copyBridgeLp.topMargin = dp(12);
        bridge.addView(copyBridge, copyBridgeLp);
        copyBridge.setOnClickListener(v -> {
            android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Commande Recuper Bridge", bridgeCommand));
            statusText.setText("Commande copiée. Colle-la dans le Terminal AndroidIDE.");
            Toast.makeText(this, "Commande copiée", Toast.LENGTH_SHORT).show();
        });
        LinearLayout github = card();
        LinearLayout.LayoutParams githubLp = params();
        githubLp.topMargin = dp(14);
        page.addView(github, githubLp);
        TextView ghTitle = text("CONNEXION GITHUB", 12, 0xFF65DDF2, true);
        ghTitle.setLetterSpacing(.08f);
        github.addView(ghTitle);
        TextView repo = text("adelinmadec / Recuper", 15, Color.WHITE, true);
        LinearLayout.LayoutParams repoLp = params();
        repoLp.topMargin = dp(9);
        github.addView(repo, repoLp);
        tokenInput = new EditText(this);
        tokenInput.setSingleLine(true);
        tokenInput.setTextSize(14);
        tokenInput.setTextColor(Color.WHITE);
        tokenInput.setHintTextColor(0xFF71839B);
        tokenInput.setHint("GitHub token (Contents: read/write)");
        tokenInput.setInputType(0x00000081);
        tokenInput.setPadding(dp(13), dp(12), dp(13), dp(12));
        tokenInput.setBackground(round(0xFF111D30, 0xFF31445D, 1, 10));
        LinearLayout.LayoutParams tokenLp = params();
        tokenLp.topMargin = dp(12);
        github.addView(tokenInput, tokenLp);
        TextView privacy = text("Le token reste dans les données privées de cette application. Ne le partage jamais.", 11, 0xFF8EA3BC, false);
        LinearLayout.LayoutParams privacyLp = params();
        privacyLp.topMargin = dp(8);
        github.addView(privacy, privacyLp);

        LinearLayout results = card();
        LinearLayout.LayoutParams resultsLp = params();
        resultsLp.topMargin = dp(14);
        page.addView(results, resultsLp);
        TextView resultsTitle = text("PROJETS DÉTECTÉS", 12, 0xFF65DDF2, true);
        resultsTitle.setLetterSpacing(.08f);
        results.addView(resultsTitle);
        projectText = text("Aucun scan effectué pour le moment.", 13, 0xFFB7C5D8, false);
        LinearLayout.LayoutParams projectLp = params();
        projectLp.topMargin = dp(10);
        results.addView(projectText, projectLp);

        backupButton = button("DÉTECTER ET SAUVEGARDER");
        LinearLayout.LayoutParams backupLp = params();
        backupLp.topMargin = dp(18);
        page.addView(backupButton, backupLp);
        backupButton.setOnClickListener(v -> startBackup());

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams progressLp = params();
        progressLp.topMargin = dp(12);
        page.addView(progress, progressLp);

        statusText = text("Prêt à sauvegarder.", 12, 0xFF8EA3BC, false);
        statusText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = params();
        statusLp.topMargin = dp(12);
        page.addView(statusText, statusLp);

        TextView foot = text("Les fichiers originaux ne sont jamais déplacés ni supprimés.", 11, 0xFF71839B, false);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footLp = params();
        footLp.topMargin = dp(22);
        page.addView(foot, footLp);
    }

    private void startBackup() {
        if (running) return;
        if (!hasStorageAccess()) {
            requestStorageAccess();
            return;
        }
        String token = tokenInput.getText().toString().trim();
        if (token.isEmpty()) {
            statusText.setText("Ajoute ton token GitHub pour autoriser l'envoi.");
            tokenInput.requestFocus();
            return;
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("github_token", token).apply();
        running = true;
        backupButton.setEnabled(false);
        progress.setVisibility(View.VISIBLE);
        statusText.setText("Recherche automatique des projets…");
        executor.execute(() -> {
            int uploaded = 0;
            try {
                List<File> projects = ProjectScanner.findProjects(Environment.getExternalStorageDirectory());
                runOnUiThread(() -> projectText.setText(projects.isEmpty()
                        ? "Aucun projet reconnu dans le stockage partagé."
                        : ProjectScanner.formatNames(projects)));
                if (projects.isEmpty()) {
                    throw new Exception("Aucun projet trouvé. Ouvre AndroidIDE, exécute la commande de la passerelle dans son Terminal, puis relance la sauvegarde ici.");
                }
                for (File project : projects) {
                    String name = project.getName();
                    runOnUiThread(() -> statusText.setText("Archivage et envoi : " + name));
                    File archive = ProjectArchiver.create(this, project);
                    try {
                        GitHubUploader.upload(name, archive, token);
                    } finally {
                        // The temporary archive is removed after the upload attempt.
                        //noinspection ResultOfMethodCallIgnored
                        archive.delete();
                    }
                    uploaded++;
                }
                int total = uploaded;
                runOnUiThread(() -> statusText.setText("Terminé : " + total + " projet(s) sauvegardé(s) sur GitHub."));
            } catch (Exception e) {
                String message = e.getMessage() == null ? "Erreur inconnue." : e.getMessage();
                runOnUiThread(() -> statusText.setText("Sauvegarde interrompue : " + message));
            } finally {
                running = false;
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    backupButton.setEnabled(true);
                });
            }
        });
    }

    private boolean hasStorageAccess() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private void requestStorageAccess() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 41);
        }
    }

    private void refreshPermission() {
        if (permissionText == null) return;
        boolean allowed = hasStorageAccess();
        permissionText.setText(allowed
                ? "Autorisation accordée. La recherche automatique est disponible."
                : "Une autorisation Android est nécessaire pour scanner les dossiers partagés.");
    }

    @Override protected void onResume() { super.onResume(); refreshPermission(); }
    @Override protected void onDestroy() { super.onDestroy(); executor.shutdownNow(); }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(17), dp(17), dp(17), dp(17));
        box.setBackground(round(0xFF19263A, 0xFF263951, 1, 16));
        return box;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }
    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label); b.setTextSize(13); b.setAllCaps(false);
        b.setTextColor(0xFF081522); b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setPadding(dp(12), dp(7), dp(12), dp(7));
        b.setBackground(round(0xFF65DDF2, 0xFF65DDF2, 0, 12));
        return b;
    }
    private GradientDrawable round(int fill, int stroke, int width, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill); d.setCornerRadius(dp(radius));
        if (width > 0) d.setStroke(dp(width), stroke);
        return d;
    }
    private LinearLayout.LayoutParams params() {
        return new LinearLayout.LayoutParams(-1, -2);
    }
    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }
}