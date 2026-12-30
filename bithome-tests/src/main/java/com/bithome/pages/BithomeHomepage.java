package com.bithome.pages;

import java.util.List;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Page d'accueil + en-tete commun (recherche, panier, compte). */
public class BithomeHomepage extends BasePage {

    private final By searchInput = By.cssSelector("form.search-form input[name='s']");
    private final By productTitles = By.cssSelector(".woocommerce-loop-product__title a");
    private final By productItems = By.cssSelector("ul.products li.product");
    private final By noResultMessage = By.cssSelector(
            ".woocommerce-no-products-found, .woocommerce-info");
    private final By headerCartLink = By.cssSelector(".site-header-cart a.cart-contents, a[href$='/cart/']");
    private final By headerAccountLink = By.cssSelector("a[href$='/my-account/']");

    public BithomeHomepage(WebDriver driver) {
        super(driver);
    }

    public void openHomepage() {
        open("");
    }

    /* ---------- En-tete ---------- */

    public boolean isSearchBarDisplayed() {
        return isVisible(searchInput);
    }

    public boolean isCartLinkPresent() {
        return !all(headerCartLink).isEmpty();
    }

    public boolean isAccountLinkPresent() {
        return !all(headerAccountLink).isEmpty();
    }

    /* ---------- Recherche ---------- */

    public void searchProduct(String product) {
        WebElement input = visible(searchInput);
        input.clear();
        input.sendKeys(product);
        input.sendKeys(Keys.ENTER);
        wait.until(ExpectedConditions.urlContains("s="));
        wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(productItems),
                ExpectedConditions.presenceOfElementLocated(noResultMessage)));
    }

    public int getResultCount() {
        return all(productItems).size();
    }

    /** true si au moins un titre de produit affiche contient le mot cherche. */
    public boolean isSearchResultDisplayed(String keyword) {
        List<WebElement> titles = all(productTitles);
        for (WebElement t : titles) {
            if (t.getText().toLowerCase().contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    public boolean isNoSearchResultDisplayed() {
        try {
            String text = visible(noResultMessage).getText().toLowerCase();
            return text.contains("no products") || text.contains("aucun produit");
        } catch (TimeoutException e) {
            return pageSourceContains("No products were found");
        }
    }

    public void selectFirstSearchResult() {
        safeClick(productTitles);
        wait.until(ExpectedConditions.urlContains("/shop/"));
    }

    /* ---------- Navigation directe ---------- */

    public void openPage(String relativePath) {
        open(relativePath);
    }
}
