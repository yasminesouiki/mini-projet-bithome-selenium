package com.bithome.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Fiche produit WooCommerce. */
public class ProductPage extends BasePage {

    private final By productTitle = By.cssSelector("h1.product_title");
    private final By productPrice = By.cssSelector(".summary .price .amount, .entry-summary .price .amount");
    private final By addToCartButton = By.cssSelector("button.single_add_to_cart_button");
    private final By reviewsTab = By.cssSelector("#tab-title-reviews a");
    private final By reviewsPanel = By.cssSelector("#tab-reviews");
    private final By descriptionTab = By.cssSelector("#tab-title-description a");
    private final By confirmation = By.cssSelector(
            ".woocommerce-message, .cart-side-content .woocommerce-mini-cart-item, "
          + ".widget_shopping_cart_content .mini_cart_item");

    public ProductPage(WebDriver driver) {
        super(driver);
    }

    public void openProduct(String relativePath) {
        open(relativePath);
        visible(productTitle);
    }

    public boolean isProductTitleVisible() {
        return isVisible(productTitle);
    }

    public String getProductTitle() {
        return visible(productTitle).getText().trim();
    }

    public boolean isPriceDisplayed() {
        try {
            return !visible(productPrice).getText().isBlank();
        } catch (TimeoutException e) {
            return false;
        }
    }

    public boolean isAddToCartButtonDisplayed() {
        return isVisible(addToCartButton);
    }

    public boolean hasDescriptionTab() {
        return !all(descriptionTab).isEmpty();
    }

    public void openReviewsTab() {
        safeClick(reviewsTab);
    }

    public boolean isReviewsPanelDisplayed() {
        return isVisible(reviewsPanel);
    }

    public void addToCart() {
        safeClick(addToCartButton);
        try {
            wait.until(ExpectedConditions.presenceOfElementLocated(confirmation));
            System.out.println("Confirmation d'ajout au panier detectee.");
        } catch (TimeoutException e) {
            System.out.println("Pas de confirmation d'ajout detectee.");
        }
    }
}
