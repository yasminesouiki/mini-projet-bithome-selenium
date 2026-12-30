package com.bithome.pages;

import java.util.List;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Page panier (bloc panier WooCommerce). */
public class CartPage extends BasePage {

    private final By cartRows = By.cssSelector(
            ".wc-block-cart-items__row, tr.woocommerce-cart-form__cart-item");
    private final By productNames = By.cssSelector(
            ".wc-block-cart-items__row .wc-block-components-product-name, "
          + "tr.woocommerce-cart-form__cart-item td.product-name a");
    private final By removeButton = By.cssSelector(
            ".wc-block-cart-item__remove-link, a.remove");
    private final By emptyCart = By.cssSelector(
            ".wp-block-woocommerce-empty-cart-block, .cart-empty");

    public CartPage(WebDriver driver) {
        super(driver);
    }

    public void openCart() {
        open("cart/");
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(cartRows),
                ExpectedConditions.visibilityOfElementLocated(emptyCart)));
    }

    public boolean isCartEmpty() {
        List<WebElement> empty = all(emptyCart);
        return (!empty.isEmpty() && empty.get(0).isDisplayed()) || all(cartRows).isEmpty()
                && pageSourceContains("cart is currently empty");
    }

    public boolean isProductInCart(String productName) {
        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(productNames));
        } catch (TimeoutException e) {
            return false;
        }
        for (WebElement n : all(productNames)) {
            if (n.getText().toLowerCase().contains(productName.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    public int getItemCount() {
        return all(cartRows).size();
    }

    public void removeAllProducts() {
        while (!all(removeButton).isEmpty()) {
            int before = all(cartRows).size();
            safeClick(all(removeButton).get(0));
            wait.until(d -> all(cartRows).size() < before || isCartEmpty());
        }
        wait.until(ExpectedConditions.visibilityOfElementLocated(emptyCart));
    }
}
