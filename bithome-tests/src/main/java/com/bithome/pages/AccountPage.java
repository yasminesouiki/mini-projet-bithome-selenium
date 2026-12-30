package com.bithome.pages;

import org.openqa.selenium.*;

/** Page "My account" : formulaires de connexion et d'inscription. */
public class AccountPage extends BasePage {

    private final By loginForm = By.cssSelector("form.woocommerce-form-login");
    private final By registerForm = By.cssSelector("form.woocommerce-form-register");
    private final By usernameInput = By.cssSelector("form.woocommerce-form-login #username");
    private final By passwordInput = By.cssSelector("form.woocommerce-form-login #password");
    private final By loginButton = By.cssSelector("form.woocommerce-form-login button[name='login']");
    private final By registerEmail = By.cssSelector("form.woocommerce-form-register #reg_email");
    private final By registerButton = By.cssSelector("form.woocommerce-form-register button[name='register']");
    private final By errorMessage = By.cssSelector(".woocommerce-error, .woocommerce-notices-wrapper .is-error, [role='alert']");

    public AccountPage(WebDriver driver) {
        super(driver);
    }

    public void openAccountPage() {
        open("my-account/");
        visible(loginForm);
    }

    public boolean isLoginFormDisplayed() {
        return isVisible(loginForm) && isVisible(usernameInput) && isVisible(passwordInput);
    }

    public boolean isRegisterFormDisplayed() {
        return isVisible(registerForm) && isVisible(registerEmail);
    }

    public void login(String username, String password) {
        WebElement user = visible(usernameInput);
        user.clear();
        user.sendKeys(username);
        WebElement pass = driver.findElement(passwordInput);
        pass.clear();
        pass.sendKeys(password);
        safeClick(loginButton);
    }

    public boolean isErrorDisplayed() {
        return isVisible(errorMessage);
    }

    public String getErrorText() {
        try {
            return visible(errorMessage).getText();
        } catch (TimeoutException e) {
            return "";
        }
    }

    public void typeRegisterEmail(String email) {
        WebElement mail = visible(registerEmail);
        mail.clear();
        mail.sendKeys(email);
    }

    public void clickRegister() {
        safeClick(registerButton);
    }

    /** Validation HTML5 du navigateur : false si l'e-mail est refuse. */
    public boolean isRegisterEmailValid() {
        return (Boolean) ((JavascriptExecutor) driver).executeScript(
                "return arguments[0].checkValidity();", driver.findElement(registerEmail));
    }

    public String getRegisterEmailValidationMessage() {
        return (String) ((JavascriptExecutor) driver).executeScript(
                "return arguments[0].validationMessage;", driver.findElement(registerEmail));
    }
}
