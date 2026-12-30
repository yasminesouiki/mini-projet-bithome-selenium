package com.bithome.pages;

import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Page de liste de produits d'une categorie (tri, pagination). */
public class CategoryPage extends BasePage {

    private final By pageTitle = By.cssSelector("h1");
    private final By productItems = By.cssSelector("ul.products li.product");
    private final By nextPageLink = By.cssSelector("a.next.page-numbers");

    public CategoryPage(WebDriver driver) {
        super(driver);
    }

    public void openCategory(String relativePath) {
        open(relativePath);
        wait.until(ExpectedConditions.presenceOfElementLocated(productItems));
    }

    public void openCategorySorted(String relativePath, String orderby) {
        open(relativePath + "?orderby=" + orderby);
        wait.until(ExpectedConditions.presenceOfElementLocated(productItems));
    }

    public String getCategoryTitle() {
        // le theme contient deux h1 (un masque) : on lit celui qui est affiche
        return firstDisplayed(pageTitle).getText().trim();
    }

    public int getProductCount() {
        return all(productItems).size();
    }

    /**
     * Lit le prix affiche de chaque produit de la liste. Si le produit est en
     * promotion, on prend le prix barre remplace (balise ins).
     */
    @SuppressWarnings("unchecked")
    public List<Double> getDisplayedPrices() {
        List<Object> raw = (List<Object>) ((JavascriptExecutor) driver).executeScript(
                "var out=[];"
              + "document.querySelectorAll('ul.products li.product').forEach(function(li){"
              + "  var p=li.querySelector('.price ins .amount') || li.querySelector('.price .amount');"
              + "  if(p){out.push(p.textContent);} });"
              + "return out;");
        List<Double> prices = new ArrayList<>();
        for (Object o : raw) {
            String txt = o.toString().replaceAll("[^0-9,\\.]", "")
                    .replace(".", "").replace(",", ".");
            if (!txt.isEmpty()) {
                prices.add(Double.parseDouble(txt));
            }
        }
        return prices;
    }

    public void goToNextPage() {
        safeClick(nextPageLink);
        wait.until(ExpectedConditions.urlContains("/page/2"));
        wait.until(ExpectedConditions.presenceOfElementLocated(productItems));
    }
}
