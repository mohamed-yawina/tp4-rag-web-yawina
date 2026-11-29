# Utilisation de l'IA — TP4 Web

Dans ce TP, j'ai utilisé l'IA pour obtenir des explications techniques et résoudre certains problèmes rencontrés pendant le développement et le déploiement de l'application.

## 1. Déploiement sur Payara

- **Problème rencontré :** erreur de déploiement depuis IntelliJ (`Command list-components not found`).
- **Raison de l'utilisation de l'IA :** trouver une autre méthode de déploiement.
- **Prompt utilisé (résumé) :** transmission du message d'erreur IntelliJ.
- **Réponse de l'IA (extrait technique) :** `asadmin deploy --force=true --contextroot tp4-rag-web-yawina .\target\tp4-rag-web-yawina.war`.
- **Ce que j'ai appris :** le fichier WAR peut être déployé directement avec la commande asadmin, sans passer par le plugin IntelliJ.

## 2. Mémoire Java

- **Problème rencontré :** erreur HTTP 500 et `OutOfMemoryError: Java heap space` pendant l'initialisation du modèle d'embeddings.
- **Raison de l'utilisation de l'IA :** comprendre les logs et vérifier la mémoire utilisée par Payara.
- **Prompt utilisé (résumé) :** transmission des messages d'erreur et des résultats des commandes PowerShell.
- **Réponse de l'IA (résumé) :** identifier le processus Payara qui utilise les ports 8080 et 4848, vérifier ses paramètres JVM et redémarrer correctement le serveur.
- **Ce que j'ai appris :** la mémoire configurée dans Payara ne correspond pas forcément à celle utilisée par un processus déjà lancé.

## 3. Conflit des bibliothèques natives

- **Problème rencontré :** erreur `UnsatisfiedLinkError` indiquant que la bibliothèque `libwinpthread-1.dll` était déjà chargée dans un autre classloader.
- **Raison de l'utilisation de l'IA :** comprendre la cause de cette erreur après un redéploiement.
- **Prompt utilisé (résumé) :** transmission de l'erreur HTTP 500 et de la trace Java.
- **Réponse de l'IA (résumé) :** redémarrer la JVM de Payara afin de libérer les bibliothèques natives avant de réutiliser l'application.
- **Ce que j'ai appris :** un redéploiement peut créer un nouveau classloader sans libérer certaines bibliothèques natives. Le redémarrage du serveur permet de contourner ce problème.

## 4. Erreur HTTP 404

- **Problème rencontré :** application inaccessible après le redémarrage de Payara malgré un déploiement réussi.
- **Raison de l'utilisation de l'IA :** vérifier la configuration du serveur et les fichiers déployés.
- **Prompt utilisé (extrait exact) :** « HTTP Status 404 - Not Found ».
- **Réponse de l'IA (résumé) :** vérifier les applications déployées, le context-root, les logs et la présence du fichier index.xhtml dans le WAR. Retirer ensuite le déploiement, redémarrer Payara et déployer de nouveau l'application.
- **Ce que j'ai appris :** une application enregistrée dans Payara n'est pas forcément accessible. Un nouveau déploiement propre a permis de reprendre les tests, même si la cause exacte de l'erreur n'a pas été identifiée.