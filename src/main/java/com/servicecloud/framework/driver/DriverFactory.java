package com.servicecloud.framework.driver;

import com.servicecloud.framework.config.ConfigReader;
import com.servicecloud.framework.reporting.Log;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.URL;
import java.time.Duration;

public final class DriverFactory {

    private static final ThreadLocal<WebDriver> threadLocalDriver = new ThreadLocal<>();

    private DriverFactory() {}

    public static void initDriver() {
        if (threadLocalDriver.get() == null) {
            String browser = ConfigReader.get("browser").toLowerCase();
            String mode = ConfigReader.get("execution.mode").toLowerCase();

            Log.info("Initializing " + browser.toUpperCase() + " browser in " + mode.toUpperCase() + " mode.");
            WebDriver driver;

            try {
                if (mode.equals("remote")) {
                    driver = createRemoteDriver(browser);
                } else {
                    driver = createLocalDriver(browser);
                }
            } catch (Exception e) {
                Log.error("Failed to initialize WebDriver", e);
                throw new RuntimeException("WebDriver initialization failed", e);
            }

            driver.manage().window().maximize();
            driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
            threadLocalDriver.set(driver);
            Log.info("Browser initialized successfully and attached to thread.");
        }
    }

    private static WebDriver createLocalDriver(String browser) {
        boolean isHeadless = ConfigReader.getBoolean("headless");
        Log.info("Headless mode is set to: " + isHeadless);

        return switch (browser) {
            case "chrome" -> {
                ChromeOptions options = new ChromeOptions();
                options.addArguments("--disable-notifications", "--remote-allow-origins=*");
                if (isHeadless) options.addArguments("--headless=new");
                yield new ChromeDriver(options);
            }
            case "firefox" -> {
                FirefoxOptions options = new FirefoxOptions();
                options.addPreference("dom.webnotifications.enabled", false);
                if (isHeadless) options.addArguments("--headless=new");
                yield new FirefoxDriver(options);
            }
            case "edge" -> {
                EdgeOptions options = new EdgeOptions();
                options.addArguments("--disable-notifications");
                if (isHeadless) options.addArguments("--headless=new");
                yield new EdgeDriver(options);
            }
            default -> throw new IllegalArgumentException("Unsupported browser: " + browser);
        };
    }

    private static WebDriver createRemoteDriver(String browser) {
        boolean isHeadless = ConfigReader.getBoolean("headless");
        try {
            String gridUrlStr = ConfigReader.get("grid.url");
            Log.info("Connecting to Selenium Grid at: " + gridUrlStr);
            URL gridUrl = new URL(gridUrlStr);


            return switch (browser) {
                case "chrome" -> {
                    ChromeOptions options = new ChromeOptions();
                    options.addArguments("--disable-notifications");
                    if (isHeadless) options.addArguments("--headless=new");
                    yield new RemoteWebDriver(gridUrl, options);
                }
                case "firefox" -> {
                    FirefoxOptions options = new FirefoxOptions();
                    options.addPreference("dom.webnotifications.enabled", false);
                    if (isHeadless) options.addArguments("--headless=new");
                    yield new RemoteWebDriver(gridUrl, options);
                }
                case "edge" -> {
                    EdgeOptions options = new EdgeOptions();
                    options.addArguments("--disable-notifications");
                    if (isHeadless) options.addArguments("--headless=new");
                    yield new RemoteWebDriver(gridUrl, options);
                }
                default -> throw new IllegalArgumentException("Unsupported remote browser: " + browser);
            };
        } catch (Exception e) {
            Log.error("Failed to connect to Selenium Grid nodes", e);
            throw new RuntimeException("Failed to connect to Selenium Grid: " + e.getMessage());
        }
    }

    public static WebDriver getDriver() {
        return threadLocalDriver.get();
    }

    public static void quitDriver() {
        if (threadLocalDriver.get() != null) {
            Log.info("Quitting browser and cleaning up ThreadLocal memory.");
            threadLocalDriver.get().quit();
            threadLocalDriver.remove();
        }
    }
}