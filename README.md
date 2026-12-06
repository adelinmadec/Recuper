# Recuper — Android Project Collector

Application Android qui détecte les projets dans un dossier choisi sur le téléphone et les sauvegarde dans le dépôt GitHub `adelinmadec/Recuper`.

## Fonctionnement
1. Choisir avec le sélecteur Android le dossier parent contenant les projets de l'IDE.
2. L'application repère les sous-dossiers contenant des fichiers de projet.
3. Sélectionner les projets à sauvegarder.
4. Ajouter un token GitHub à accès limité au dépôt `Recuper` (Contents: Read and write), puis lancer l'envoi.

Chaque projet est envoyé comme archive ZIP dans `projects/`. Les dossiers générés et caches (`.git`, `.gradle`, `build`, `node_modules`) sont exclus. Les fichiers originaux ne sont jamais déplacés ni supprimés.

## Compilation APK
Le workflow GitHub Actions **Build Android APK** compile l'APK debug à chaque push. L'APK est disponible dans les artefacts du workflow.

## Confidentialité
Le token est conservé uniquement dans les préférences privées de l'application. Il n'est jamais inclus dans le dépôt ni dans les journaux. Utiliser un fine-grained token limité à ce seul dépôt et à la permission Contents en lecture/écriture.