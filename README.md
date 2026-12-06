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

## Synchronisation depuis AndroidIDE

Android isole les données privées des applications : Recuper ne peut pas ouvrir directement `AppInternalStorage/project`. Le script `androidide/recuper-androidide-sync.sh` sert de passerelle depuis le terminal intégré d'AndroidIDE. Il copie les projets reconnus vers `/storage/emulated/0/AndroidIDE-Recuper` sans modifier ni supprimer les originaux.

1. Télécharge `androidide/recuper-androidide-sync.sh` depuis ce dépôt et place-le dans un dossier accessible au terminal AndroidIDE.
2. Dans AndroidIDE > Terminal, exécute `bash recuper-androidide-sync.sh`.
3. Garde la session ouverte : la copie est actualisée toutes les 20 secondes.
4. Dans Recuper, sélectionne une seule fois le dossier partagé `AndroidIDE-Recuper`. La liste est relue à chaque ouverture.

Le terminal AndroidIDE doit avoir l'autorisation d'accéder au stockage partagé. Si le chemin privé AndroidIDE n'est pas trouvé, le script affiche un diagnostic au lieu de toucher aux fichiers source.
