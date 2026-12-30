package com.bithome.pages;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Classe mere de tous les Page Objects : driver, attente explicite
 * et petites methodes utilitaires partagees.
 */
public abstract class BasePage {

    public static final String BASE_URL = "https://bithome.tn/";

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    /** Ouvre une adresse relative au site (ex. "cart/"). */
    protected void open(String relativePath) {
        driver.get(BASE_URL + relativePath);
    }

    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /** Fait defiler la page jusqu'a l'element (utile pour les animations Elementor). */
    protected WebElement scrollTo(By locator) {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", el);
        return el;
    }

    /** Premier element visible parmi ceux qui correspondent au selecteur. */
    protected WebElement firstDisplayed(By locator) {
        return wait.until(d -> {
            for (WebElement e : d.findElements(locator)) {
                if (e.isDisplayed() && !e.getText().isBlank()) {
                    return e;
                }
            }
            return null;
        });
    }

    protected boolean isVisible(By locator) {
        try {
            return visible(locator).isDisplayed();
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Clic robuste : fait defiler jusqu'a l'element, puis clic natif ou JavaScript si masque. */
    protected void safeClick(By locator) {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        safeClick(el);
    }

    protected void safeClick(WebElement el) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center'});", el);
        try {
            wait.until(ExpectedConditions.elementToBeClickable(el)).click();
        } catch (ElementClickInterceptedException | TimeoutException e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
    }

    protected List<WebElement> all(By locator) {
        return driver.findElements(locator);
    }

    public String getTitle() {
        return driver.getTitle();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    public boolean pageSourceContains(String text) {
        return driver.getPageSource().toLowerCase().contains(text.toLowerCase());
    }
}
