# Recuper — sauvegarde AndroidIDE vers GitHub

Recuper comprend deux parties:
- **Recuper APK**: détecte les projets du stockage partagé, les archive et les envoie dans `adelinmadec/Recuper`.
- **Recuper Bridge**: script lancé depuis le Terminal intégré d'AndroidIDE. Il copie les projets auxquels ce terminal a accès vers `/storage/emulated/0/AndroidIDE-Recuper`, que l'APK peut lire.

## Configuration
1. Ouvre Recuper, colle un token GitHub fine-grained limité au dépôt `adelinmadec/Recuper` avec **Contents: Read and write**, puis autorise l'accès au stockage.
2. Ouvre AndroidIDE puis son Terminal.
3. Colle cette commande dans le Terminal AndroidIDE:

```sh
curl -fsSL https://raw.githubusercontent.com/adelinmadec/Recuper/main/androidide/recuper-androidide-sync.sh | bash
```

4. Attends le message de fin et vérifie les projets copiés.
5. Ouvre Recuper et appuie sur **DÉTECTER ET SAUVEGARDER**. Les archives sont envoyées dans `projects/` sur GitHub.

## Pour les prochaines sauvegardes
Après avoir modifié les projets, relance la commande dans le Terminal AndroidIDE, puis lance la sauvegarde dans Recuper. La passerelle fonctionne à la demande et ne tourne pas en arrière-plan.

## Limites Android
Android interdit à une application ordinaire de lire directement les données privées d'une autre application. La passerelle doit donc être lancée depuis le Terminal AndroidIDE et ne peut copier que les dossiers auxquels ce terminal a réellement accès. Selon la version/configuration d'AndroidIDE, ce terminal peut ne pas avoir accès à tous les chemins privés. Si aucun projet n'est détecté, ouvre un projet dans AndroidIDE et vérifie `pwd` dans son Terminal.

La passerelle copie les fichiers et ne supprime, ne déplace ni ne modifie jamais les originaux. Les archives de l'APK excluent les caches habituels (`.git`, `.gradle`, `build`, `node_modules`, `.idea`, `.cxx`).

## Compilation
Le workflow GitHub Actions **Build Android APK** compile l'APK debug à chaque push.
