package commonLibs;

import java.io.File;
import java.time.Duration;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

/**
 * Demarre et ferme le navigateur (meme principe que le TP Tunisianet).
 * Le driver est cherche dans le dossier drivers/ du projet ; s'il est absent,
 * Selenium Manager telecharge automatiquement la bonne version.
 */
public class CommonDriver {

    private WebDriver driver;
    private int pageloadTimeout;
    private int elementDetectionTimeout;
    private String currentWorkingDirectory = System.getProperty("user.dir");

    public CommonDriver(String browserType) throws Exception {
        this(browserType, false);
    }

    public CommonDriver(String browserType, boolean headless) throws Exception {
        browserType = browserType.trim();

        switch (browserType.toLowerCase()) {
            case "edge": {
                setDriverPathIfPresent("webdriver.edge.driver", "msedgedriver.exe");
                EdgeOptions options = new EdgeOptions();
                options.addArguments("--disable-notifications", "--lang=fr-FR");
                if (headless) {
                    options.addArguments("--headless=new", "--window-size=1920,1080");
                }
                driver = new EdgeDriver(options);
                break;
            }
            case "chrome": {
                setDriverPathIfPresent("webdriver.chrome.driver", "chromedriver.exe");
                ChromeOptions options = new ChromeOptions();
                options.addArguments("--disable-notifications", "--lang=fr-FR");
                if (headless) {
                    options.addArguments("--headless=new", "--window-size=1920,1080");
                }
                driver = new ChromeDriver(options);
                break;
            }
            default:
                throw new Exception("Invalid browser type: " + browserType);
        }

        driver.manage().window().maximize();
    }

    private void setDriverPathIfPresent(String property, String fileName) {
        File exe = new File(currentWorkingDirectory + "/drivers/" + fileName);
        if (exe.exists()) {
            System.setProperty(property, exe.getAbsolutePath());
        }
    }

    public void navigateToFirstUrl(String url) {
        driver.get(url);
    }

    public WebDriver getDriver() {
        return driver;
    }

    public void setPageloadTimeout(long pageloadTimeoutInSeconds) {
        this.pageloadTimeout = (int) pageloadTimeoutInSeconds;
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(pageloadTimeout));
    }

    public void setElementDetectionTimeout(long elementDetectionTimeoutInSeconds) {
        this.elementDetectionTimeout = (int) elementDetectionTimeoutInSeconds;
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(elementDetectionTimeout));
    }

    public void closeAllBrowsers() {
        if (driver != null) {
            driver.quit();
        }
    }
}
