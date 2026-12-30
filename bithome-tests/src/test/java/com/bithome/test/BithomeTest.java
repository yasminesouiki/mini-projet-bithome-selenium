package com.bithome.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.*;

import com.bithome.pages.*;

import commonLibs.CommonDriver;

/**
 * 20 tests fonctionnels automatises du site https://bithome.tn/
 * Patron Page Object Model : cette classe ne contient que les scenarios
 * et les verifications (Assert).
 */
public class BithomeTest {

    CommonDriver cmnDriver;
    WebDriver driver;

    BithomeHomepage homepage;
    CategoryPage categoryPage;
    ProductPage productPage;
    CartPage cartPage;
    AccountPage accountPage;
    ContactPage contactPage;

    String url = TestData.get("base.url");

    @BeforeClass
    public void invokeBrowser() throws Exception {
        String browser = System.getProperty("browser", "edge");
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));

        cmnDriver = new CommonDriver(browser, headless);
        cmnDriver.setPageloadTimeout(60);
        cmnDriver.setElementDetectionTimeout(2);
        cmnDriver.navigateToFirstUrl(url);
        driver = cmnDriver.getDriver();

        homepage = new BithomeHomepage(driver);
        categoryPage = new CategoryPage(driver);
        productPage = new ProductPage(driver);
        cartPage = new CartPage(driver);
        accountPage = new AccountPage(driver);
        contactPage = new ContactPage(driver);
    }

    public WebDriver getDriver() {
        return driver;
    }

    /* =================== Accueil et navigation =================== */

    @Test(priority = 1, description = "TC01 - Ouvrir la page d'accueil")
    public void tc01_openHomepage() {
        homepage.openHomepage();
        Assert.assertTrue(driver.getCurrentUrl().startsWith(url),
                "L'URL de la page d'accueil est incorrecte : " + driver.getCurrentUrl());
        Assert.assertTrue(driver.getTitle().contains(TestData.get("home.title.keyword")),
                "Le titre de la page ne contient pas 'Bit Home' : " + driver.getTitle());
    }

    @Test(priority = 2, description = "TC02 - Elements de l'en-tete visibles")
    public void tc02_headerElements() {
        homepage.openHomepage();
        Assert.assertTrue(homepage.isSearchBarDisplayed(), "La barre de recherche n'est pas visible");
        Assert.assertTrue(homepage.isCartLinkPresent(), "Le lien vers le panier est absent");
        Assert.assertTrue(homepage.isAccountLinkPresent(), "Le lien vers le compte est absent");
    }

    /* =================== Recherche =================== */

    @Test(priority = 3, description = "TC03 - Rechercher un produit existant")
    public void tc03_searchExistingProduct() {
        String keyword = TestData.get("search.existing");
        homepage.openHomepage();
        homepage.searchProduct(keyword);
        Assert.assertTrue(homepage.getResultCount() > 0, "Aucun produit retourne pour " + keyword);
        Assert.assertTrue(homepage.isSearchResultDisplayed(keyword),
                "Aucun resultat ne contient le mot-cle " + keyword);
    }

    @Test(priority = 4, description = "TC04 - Rechercher un produit inexistant")
    public void tc04_searchUnknownProduct() {
        homepage.openHomepage();
        homepage.searchProduct(TestData.get("search.unknown"));
        Assert.assertEquals(homepage.getResultCount(), 0, "Des produits ne devraient pas etre affiches");
        Assert.assertTrue(homepage.isNoSearchResultDisplayed(),
                "Le site devrait signaler l'absence de resultats");
    }

    /* =================== Categories =================== */

    @Test(priority = 5, description = "TC05 - Ouvrir la categorie Mouse")
    public void tc05_openCategory() {
        categoryPage.openCategory(TestData.get("category.path"));
        Assert.assertTrue(categoryPage.getCategoryTitle().toUpperCase()
                        .contains(TestData.get("category.title")),
                "Titre de categorie inattendu : " + categoryPage.getCategoryTitle());
        Assert.assertTrue(categoryPage.getProductCount() > 0, "La categorie ne contient aucun produit");
    }

    @Test(priority = 6, description = "TC06 - Trier les produits par prix croissant")
    public void tc06_sortByPriceAscending() {
        categoryPage.openCategorySorted(TestData.get("category.path"), TestData.get("sort.orderby"));
        List<Double> prices = categoryPage.getDisplayedPrices();
        Assert.assertTrue(prices.size() > 1, "Pas assez de prix pour verifier le tri");
        List<Double> sorted = new ArrayList<>(prices);
        Collections.sort(sorted);
        Assert.assertEquals(prices, sorted, "Les prix ne sont pas tries par ordre croissant");
    }

    @Test(priority = 7, description = "TC07 - Pagination : aller a la page 2")
    public void tc07_paginationNextPage() {
        categoryPage.openCategory(TestData.get("category.path"));
        categoryPage.goToNextPage();
        Assert.assertTrue(driver.getCurrentUrl().contains("/page/2"),
                "L'URL de la page 2 est incorrecte : " + driver.getCurrentUrl());
        Assert.assertTrue(categoryPage.getProductCount() > 0, "La page 2 ne contient aucun produit");
    }

    /* =================== Fiche produit =================== */

    @Test(priority = 8, description = "TC08 - Selectionner un produit depuis la recherche")
    public void tc08_selectProduct() {
        homepage.openHomepage();
        homepage.searchProduct(TestData.get("search.existing"));
        homepage.selectFirstSearchResult();
        Assert.assertTrue(productPage.isProductTitleVisible(), "Le titre du produit n'est pas visible");
        Assert.assertTrue(driver.getCurrentUrl().contains("/shop/"),
                "La fiche produit n'est pas ouverte : " + driver.getCurrentUrl());
    }

    @Test(priority = 9, description = "TC09 - Fiche produit : nom, prix et bouton d'achat")
    public void tc09_productDetails() {
        productPage.openProduct(TestData.get("product.path"));
        Assert.assertEquals(productPage.getProductTitle(), TestData.get("product.name"),
                "Nom du produit inattendu");
        Assert.assertTrue(productPage.isPriceDisplayed(), "Le prix n'est pas affiche");
        Assert.assertTrue(productPage.isAddToCartButtonDisplayed(),
                "Le bouton 'Add to cart' n'est pas affiche");
    }

    @Test(priority = 10, description = "TC10 - Fiche produit : onglet Avis (Reviews)")
    public void tc10_productReviewsTab() {
        productPage.openProduct(TestData.get("product.path"));
        Assert.assertTrue(productPage.hasDescriptionTab(), "L'onglet Description est absent");
        productPage.openReviewsTab();
        Assert.assertTrue(productPage.isReviewsPanelDisplayed(),
                "Le contenu de l'onglet Reviews n'est pas affiche");
    }

    /* =================== Panier =================== */

    @Test(priority = 11, description = "TC11 - Ajouter un produit au panier")
    public void tc11_addProductToCart() {
        productPage.openProduct(TestData.get("product.path"));
        productPage.addToCart();
        cartPage.openCart();
        Assert.assertTrue(cartPage.isProductInCart(TestData.get("product.name")),
                "Le produit n'a pas ete ajoute au panier");
    }

    @Test(priority = 12, dependsOnMethods = "tc11_addProductToCart",
          description = "TC12 - Verifier le contenu du panier")
    public void tc12_verifyCart() {
        cartPage.openCart();
        Assert.assertFalse(cartPage.isCartEmpty(), "Le panier ne devrait pas etre vide");
        Assert.assertEquals(cartPage.getItemCount(), 1, "Le panier devrait contenir 1 ligne");
        Assert.assertTrue(cartPage.isProductInCart(TestData.get("product.name")),
                "Le produit ajoute n'est pas dans le panier");
    }

    @Test(priority = 13, dependsOnMethods = "tc11_addProductToCart",
          description = "TC13 - Supprimer le produit du panier")
    public void tc13_removeProductFromCart() {
        cartPage.openCart();
        cartPage.removeAllProducts();
        Assert.assertTrue(cartPage.isCartEmpty(), "Le panier devrait etre vide apres suppression");
    }

    /* =================== Compte client =================== */

    @Test(priority = 14, description = "TC14 - Ouvrir la page My account")
    public void tc14_openAccountPage() {
        accountPage.openAccountPage();
        Assert.assertTrue(accountPage.isLoginFormDisplayed(), "Le formulaire de connexion n'est pas affiche");
        Assert.assertTrue(accountPage.isRegisterFormDisplayed(), "Le formulaire d'inscription n'est pas affiche");
    }

    @Test(priority = 15, description = "TC15 - Connexion avec identifiants invalides")
    public void tc15_invalidLogin() {
        accountPage.openAccountPage();
        accountPage.login(TestData.get("login.invalid.username"), TestData.get("login.invalid.password"));
        Assert.assertTrue(accountPage.isErrorDisplayed(), "Un message d'erreur est attendu");
        Assert.assertTrue(accountPage.isLoginFormDisplayed(), "L'utilisateur ne doit pas etre connecte");
    }

    @Test(priority = 16, description = "TC16 - Connexion avec champs vides")
    public void tc16_emptyLogin() {
        accountPage.openAccountPage();
        accountPage.login("", "");
        Assert.assertTrue(accountPage.isErrorDisplayed(), "Un message d'erreur est attendu (champs vides)");
        Assert.assertTrue(accountPage.getErrorText().toLowerCase().contains("username"),
                "Le message devrait indiquer que l'identifiant est obligatoire : " + accountPage.getErrorText());
    }

    @Test(priority = 17, description = "TC17 - Inscription avec e-mail invalide")
    public void tc17_invalidRegisterEmail() {
        accountPage.openAccountPage();
        accountPage.typeRegisterEmail(TestData.get("register.invalid.email"));
        accountPage.clickRegister();
        Assert.assertFalse(accountPage.isRegisterEmailValid(),
                "Le formulaire ne devrait pas accepter un e-mail invalide");
        Assert.assertFalse(accountPage.getRegisterEmailValidationMessage().isBlank(),
                "Un message de validation est attendu");
        Assert.assertTrue(driver.getCurrentUrl().contains("my-account"),
                "L'utilisateur doit rester sur la page My account");
    }

    /* =================== Contact et erreurs =================== */

    @Test(priority = 18, description = "TC18 - Afficher le formulaire de contact")
    public void tc18_contactFormDisplayed() {
        contactPage.openContactPage();
        Assert.assertTrue(contactPage.isContactFormComplete(),
                "Le formulaire de contact est incomplet (nom, e-mail, telephone, message, bouton)");
    }

    @Test(priority = 19, description = "TC19 - Envoyer le formulaire de contact vide")
    public void tc19_contactFormEmptySubmit() {
        contactPage.openContactPage();
        contactPage.submitEmptyForm();
        Assert.assertTrue(contactPage.getValidationErrorCount() >= 2,
                "Les champs obligatoires devraient etre signales");
        Assert.assertFalse(contactPage.getResponseMessage().isBlank(),
                "Un message global d'erreur est attendu");
    }

    @Test(priority = 20, description = "TC20 - Page inexistante (erreur 404)")
    public void tc20_pageNotFound() {
        homepage.openPage(TestData.get("notfound.path"));
        Assert.assertTrue(driver.getTitle().toLowerCase().contains("not found"),
                "Le titre devrait indiquer 'Page Not Found' : " + driver.getTitle());
        Assert.assertTrue(homepage.isSearchBarDisplayed(),
                "La page 404 devrait garder l'en-tete et la recherche");
    }

    @AfterClass(alwaysRun = true)
    public void closeBrowser() {
        if (cmnDriver != null) {
            cmnDriver.closeAllBrowsers();
        }
    }
}
