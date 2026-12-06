# Recuper — sauvegarde automatique AndroidIDE

Recuper détecte les projets AndroidIDE dans le stockage partagé du téléphone et les envoie dans le dépôt GitHub `adelinmadec/Recuper`.

## Utilisation
1. Ouvrir Recuper et accorder une seule fois l'autorisation spéciale Android « Accès à tous les fichiers ».
2. Entrer un token GitHub fine-grained limité au dépôt `Recuper`, avec la permission **Contents: Read and write**. Il est conservé localement dans les données privées de l'application.
3. Appuyer sur **Détecter + envoyer tous les projets**. L'application recherche automatiquement les projets dans `/storage/emulated/0/AndroidIDEProjects` et les emplacements secondaires usuels, sans demander de choisir les dossiers ni les projets.
4. Chaque projet est compressé en ZIP et envoyé dans `projects/` sur GitHub. Les sources originales ne sont ni déplacées ni supprimées.

## Limite imposée par Android
Android interdit à une application de lire directement le répertoire privé d'une autre application, notamment `/data/data/com.itsaky.androidide`. L'autorisation « Accès à tous les fichiers » couvre le stockage partagé, pas les données privées internes. Les projets AndroidIDE créés dans son emplacement partagé habituel `AndroidIDEProjects` sont accessibles. Les projets placés exclusivement dans l'espace privé AndroidIDE nécessitent une exportation depuis AndroidIDE ou une passerelle exécutée par AndroidIDE lui-même.

Les dossiers de compilation et caches (`.git`, `.gradle`, `build`, `node_modules`, `.idea`, `.cxx`) sont exclus des archives.

## Compilation
Le workflow GitHub Actions **Build Android APK** compile l'APK debug à chaque push.