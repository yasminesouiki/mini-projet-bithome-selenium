package com.bithome.test;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * Gestion des erreurs : pour chaque test echoue, enregistre une capture
 * d'ecran (PNG) et la trace de l'exception (TXT) dans le dossier erreurs/.
 * Ecrit aussi un journal d'execution (erreurs/execution_log.txt).
 */
public class TestListener implements ITestListener {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private final Path screenshotsDir = Path.of("erreurs", "screenshots");
    private final Path tracesDir = Path.of("erreurs", "traces");
    private final Path logFile = Path.of("erreurs", "execution_log.txt");

    @Override
    public void onStart(ITestContext context) {
        try {
            Files.createDirectories(screenshotsDir);
            Files.createDirectories(tracesDir);
            log("===== Debut de la suite : " + context.getName() + " (" + LocalDateTime.now() + ")");
        } catch (Exception ignored) { }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        log("PASSED  " + name(result) + " (" + duration(result) + " ms)");
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        log("SKIPPED " + name(result));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        String stamp = LocalDateTime.now().format(TS);
        String base = result.getMethod().getMethodName() + "_" + stamp;
        log("FAILED  " + name(result) + " -> " + String.valueOf(result.getThrowable()).split("\n")[0]);

        Object instance = result.getInstance();
        if (instance instanceof BithomeTest) {
            WebDriver driver = ((BithomeTest) instance).getDriver();
            if (driver != null) {
                try {
                    File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
                    Path dest = screenshotsDir.resolve(base + ".png");
                    Files.copy(src.toPath(), dest);
                    System.out.println("Capture d'ecran : " + dest.toAbsolutePath());
                } catch (Exception e) {
                    System.out.println("Capture impossible : " + e.getMessage());
                }
            }
        }

        try {
            StringWriter sw = new StringWriter();
            sw.append("Test       : ").append(name(result)).append('\n');
            sw.append("Date       : ").append(LocalDateTime.now().toString()).append('\n');
            if (instance instanceof BithomeTest && ((BithomeTest) instance).getDriver() != null) {
                sw.append("URL        : ").append(((BithomeTest) instance).getDriver().getCurrentUrl()).append('\n');
            }
            sw.append("Exception  :\n");
            if (result.getThrowable() != null) {
                result.getThrowable().printStackTrace(new PrintWriter(sw));
            }
            Files.writeString(tracesDir.resolve(base + ".txt"), sw.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) { }
    }

    @Override
    public void onFinish(ITestContext context) {
        log(String.format("===== Fin : %d passed, %d failed, %d skipped",
                context.getPassedTests().size(), context.getFailedTests().size(),
                context.getSkippedTests().size()));
    }

    private String name(ITestResult r) {
        return r.getMethod().getMethodName()
                + (r.getMethod().getDescription() != null ? " [" + r.getMethod().getDescription() + "]" : "");
    }

    private long duration(ITestResult r) {
        return r.getEndMillis() - r.getStartMillis();
    }

    private synchronized void log(String line) {
        try {
            Files.createDirectories(logFile.getParent());
            Files.writeString(logFile, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) { }
    }
}
