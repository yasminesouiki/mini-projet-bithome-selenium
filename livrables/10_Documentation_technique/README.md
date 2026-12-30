# Tests fonctionnels automatisés – Bit Home (https://bithome.tn/)

Mini-projet du module **Test et Validation (2026-2027)**, enseignant : Karim Ben Romdhane.
Étudiante : **Yasmine SOUIKI**.

Ce projet contient **20 tests fonctionnels** du site e-commerce [bithome.tn](https://bithome.tn/).
Ils sont écrits en Java avec **Selenium WebDriver 4.27** et **TestNG 7.10**, dans un projet **Maven**,
avec le patron **Page Object Model** (même méthode que le TP Tunisianet).

---

## 1. Prérequis

| Outil | Version | Vérification |
|-------|---------|--------------|
| JDK | 17 ou plus (testé avec le JDK 21) | `java -version` |
| JAVA_HOME | dossier du JDK | `echo $env:JAVA_HOME` |
| Maven | 3.9.x | `mvn -v` |
| Microsoft Edge | même version que le driver | Paramètres > À propos de Microsoft Edge |

> Si `JAVA_HOME` est vide, dans PowerShell : `$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"`
> (ou ajoutez-la dans *Paramètres Windows > Variables d'environnement*).

## 2. Installation

1. Copier le dossier `bithome-tests` (par exemple dans `C:\TP_Selenium\`).
2. Driver du navigateur : le fichier `drivers/msedgedriver.exe` (version 159.0.4402.78) est fourni.
   Si votre Edge a une autre version, téléchargez le driver correspondant :
   `https://msedgedriver.microsoft.com/<VOTRE_VERSION>/edgedriver_win64.zip`
   et remplacez `drivers/msedgedriver.exe`.
   Si le dossier `drivers/` est vide, **Selenium Manager** télécharge automatiquement le bon driver.
3. Vérifier que le projet compile :

```powershell
cd bithome-tests
mvn clean test-compile
```

Résultat attendu : `BUILD SUCCESS`.

## 3. Exécution

```powershell
mvn clean test                                  # Edge, fenêtre visible (par défaut)
mvn clean test -Dbrowser=chrome                 # Chrome
mvn clean test -Dheadless=true                  # sans fenêtre (intégration continue)
mvn clean test -Dtest=BithomeTest#tc03_searchExistingProduct   # un seul test
```

Résultat attendu :

```
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Durée : environ 3 minutes.

## 4. Résultats et rapports

| Emplacement | Contenu |
|-------------|---------|
| `target/surefire-reports/emailable-report.html` | Rapport HTML TestNG (Passed / Failed / Skipped) |
| `target/surefire-reports/index.html` | Rapport TestNG détaillé |
| `erreurs/execution_log.txt` | Journal de l'exécution (un statut par test) |
| `erreurs/screenshots/*.png` | Capture d'écran de chaque test échoué |
| `erreurs/traces/*.txt` | Trace de l'exception et URL de chaque test échoué |

Les captures et traces sont produites par `com.bithome.test.TestListener`, déclaré dans `testng.xml`.

## 5. Structure du projet

```
bithome-tests
├── drivers/msedgedriver.exe
├── pom.xml                       dépendances Selenium, TestNG, plugin Surefire
├── testng.xml                    suite TestNG + listener
├── README.md
└── src
    ├── main/java
    │   ├── commonLibs/CommonDriver.java       ouverture/fermeture du navigateur
    │   └── com/bithome/pages
    │       ├── BasePage.java                  attente explicite, clic robuste, défilement
    │       ├── BithomeHomepage.java           accueil, en-tête, recherche
    │       ├── CategoryPage.java              catégorie, tri, pagination
    │       ├── ProductPage.java               fiche produit, onglets, ajout au panier
    │       ├── CartPage.java                  panier
    │       ├── AccountPage.java               connexion / inscription
    │       └── ContactPage.java               formulaire de contact
    └── test
        ├── java/com/bithome/test
        │   ├── BithomeTest.java               les 20 tests
        │   ├── TestData.java                  lecture du jeu de données
        │   └── TestListener.java              captures + traces des échecs
        └── resources/testdata/jeu_de_donnees.csv
```

## 6. Les 20 cas de test

| ID | Module | Cas de test |
|----|--------|-------------|
| TC01 | Accueil | Ouvrir la page d'accueil (URL + titre) |
| TC02 | Accueil | Éléments de l'en-tête visibles (recherche, panier, compte) |
| TC03 | Recherche | Rechercher un produit existant (« Razer ») |
| TC04 | Recherche | Rechercher un produit inexistant |
| TC05 | Catalogue | Ouvrir la catégorie Mouse |
| TC06 | Catalogue | Trier par prix croissant |
| TC07 | Catalogue | Pagination : page 2 |
| TC08 | Fiche produit | Sélectionner un produit depuis la recherche |
| TC09 | Fiche produit | Nom, prix et bouton « Add to cart » |
| TC10 | Fiche produit | Onglet Reviews |
| TC11 | Panier | Ajouter un produit au panier |
| TC12 | Panier | Vérifier le contenu du panier (dépend de TC11) |
| TC13 | Panier | Supprimer le produit du panier (dépend de TC11) |
| TC14 | Compte | Ouvrir la page My account |
| TC15 | Compte | Connexion avec identifiants invalides |
| TC16 | Compte | Connexion avec champs vides |
| TC17 | Compte | Inscription avec e-mail invalide |
| TC18 | Contact | Afficher le formulaire de contact |
| TC19 | Contact | Envoyer le formulaire de contact vide |
| TC20 | Navigation | Page inexistante (404) |

Le détail (préconditions, étapes, données, résultat attendu) est dans `03_Cahier_de_tests.xlsx`.

## 7. Jeu de données

Toutes les données sont dans `src/test/resources/testdata/jeu_de_donnees.csv` (séparateur `;`).
Pour changer un mot-clé, un produit ou une catégorie, modifiez **seulement ce fichier** : le code ne change pas.
Si le produit de référence (*Razer Atlas Pro*) n'est plus en stock, remplacez `product.path` et `product.name`
par ceux d'un autre produit en stock.

Règles respectées : identifiants **fictifs** uniquement, aucun compte créé, aucun message réellement envoyé,
aucune commande passée ; le panier de test est vidé par TC13.

## 8. Dépannage

| Problème | Solution |
|----------|----------|
| `mvn` introuvable | Installer Maven et ajouter son dossier `bin` au `Path` |
| `JAVA_HOME environment variable is not defined correctly` | Définir `JAVA_HOME` sur le dossier du JDK (pas sur `...\Common Files\Oracle\Java`) |
| `session not created: This version of Microsoft Edge WebDriver only supports...` | Le driver ne correspond pas à Edge : remplacer `drivers/msedgedriver.exe` ou vider `drivers/` |
| `Tests run: 0` | Vérifier le nom de la classe dans `testng.xml` |
| `TimeoutException` sur un sélecteur | Le HTML du site a changé : vérifier le sélecteur avec F12 et le corriger dans la classe Page concernée |
