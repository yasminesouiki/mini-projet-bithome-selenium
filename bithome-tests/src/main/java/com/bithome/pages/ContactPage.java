package com.bithome.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Page Contact (formulaire Contact Form 7). */
public class ContactPage extends BasePage {

    private final By contactForm = By.cssSelector("form.wpcf7-form");
    private final By nameInput = By.cssSelector("form.wpcf7-form input[name='your-name']");
    private final By emailInput = By.cssSelector("form.wpcf7-form input[name='your-email']");
    private final By phoneInput = By.cssSelector("form.wpcf7-form input[type='tel']");
    private final By messageInput = By.cssSelector("form.wpcf7-form textarea[name='your-message']");
    private final By submitButton = By.cssSelector("form.wpcf7-form .wpcf7-submit");
    private final By invalidTips = By.cssSelector("form.wpcf7-form .wpcf7-not-valid-tip");
    private final By responseOutput = By.cssSelector("form.wpcf7-form .wpcf7-response-output");

    public ContactPage(WebDriver driver) {
        super(driver);
    }

    public void openContactPage() {
        open("contact/");
        // le formulaire est sous la carte et n'apparait qu'au defilement (animation Elementor)
        scrollTo(contactForm);
        visible(contactForm);
    }

    public boolean isContactFormComplete() {
        return isVisible(nameInput) && isVisible(emailInput)
                && isVisible(phoneInput) && isVisible(messageInput) && isVisible(submitButton);
    }

    public void submitEmptyForm() {
        safeClick(submitButton);
        wait.until(ExpectedConditions.visibilityOfElementLocated(invalidTips));
    }

    public int getValidationErrorCount() {
        return all(invalidTips).size();
    }

    public String getResponseMessage() {
        try {
            return visible(responseOutput).getText();
        } catch (TimeoutException e) {
            return "";
        }
    }
}
