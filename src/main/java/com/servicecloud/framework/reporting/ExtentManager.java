package com.servicecloud.framework.reporting;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.JsonFormatter;
import com.servicecloud.framework.config.ConfigReader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ExtentManager {
    private static ExtentReports extent;
    private static final ThreadLocal<ExtentTest> extentTest = new ThreadLocal<>();
    private static final Path REPORT_PATH = Path.of(System.getProperty("user.dir"), "reports", "AutomationReport.html");
    private static final Path REPORT_JSON_PATH = Path.of(System.getProperty("user.dir"), "reports", "AutomationReport.json");
    private static final String LOGO_FILE = "worldpay-logo.png";

    private ExtentManager() {}

    public static synchronized ExtentReports getReporter() {
        if (extent == null) {
            try {
                Files.createDirectories(REPORT_PATH.getParent());
                Files.deleteIfExists(REPORT_PATH);
                Files.deleteIfExists(REPORT_JSON_PATH);
                copyLogoToReportDir();
            } catch (IOException ignored) {
                // Keep report generation resilient even if cleanup is not possible.
            }
            ExtentSparkReporter spark = new ExtentSparkReporter(REPORT_PATH.toFile());
            JsonFormatter json = new JsonFormatter(REPORT_JSON_PATH.toFile());
            spark.config().thumbnailForBase64(false);
            applyBranding(spark);
            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.attachReporter(json);
        }
        return extent;
    }

    public static void applyPostFlushBranding() {
        try {
            if (!Files.exists(REPORT_PATH)) {
                Log.warn("Report file not found at: " + REPORT_PATH);
                return;
            }

            String html = Files.readString(REPORT_PATH, StandardCharsets.UTF_8);
            html = injectAllCss(html);
            html = injectModalAndScript(html);

            Files.writeString(REPORT_PATH, html, StandardCharsets.UTF_8);
            Log.info("Post-flush branding + screenshot modal injected into report.");
        } catch (Exception e) {
            Log.warn("Could not apply post-flush Extent branding: " + e.getMessage());
        }
    }

    private static void applyBranding(ExtentSparkReporter spark) {
        String reportTitle = getConfigOrDefault("report.branding.title", "Automation Report");

        spark.config().setDocumentTitle(reportTitle);
        spark.config().setReportName(reportTitle);

        spark.config().setCss(
                ".sc-thumb{width:220px;border:1px solid #ddd;border-radius:6px;cursor:zoom-in;transition:opacity .2s;}"
                + ".sc-thumb:hover{opacity:.85;}"
                + ".navbar{background:#ffff !important;}"
                + ".navbar .brand-logo, .navbar .nav-item>a{color:#fff !important;}"
                + ".logo{background-image:url('" + LOGO_FILE + "') !important;"
                + "background-size:contain !important;background-repeat:no-repeat !important;background-position:center !important;}"
                + ".header .vheader .nav-logo{padding:0 !important;}"
        );
    }

    private static void copyLogoToReportDir() {
        try (InputStream logoStream = ExtentManager.class.getClassLoader().getResourceAsStream("assets/" + LOGO_FILE)) {
            if (logoStream == null) {
                Log.warn("Logo asset not found on classpath: assets/" + LOGO_FILE);
                return;
            }
            Path target = REPORT_PATH.getParent().resolve(LOGO_FILE);
            Files.copy(logoStream, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            Log.warn("Could not copy logo to report directory: " + e.getMessage());
        }
    }


    private static String injectAllCss(String html) {
        String css = "<style>"
                + ".sc-thumb{width:220px !important;height:auto !important;border:1px solid #ddd;border-radius:6px;cursor:zoom-in;}"
                + "#sc-overlay{display:none;position:fixed;z-index:99999;top:0;left:0;width:100%;height:100%;"
                + "background:rgba(0,0,0,.85);justify-content:center;align-items:center;padding:24px;"
                + "box-sizing:border-box;cursor:zoom-out;}"
                + "#sc-overlay img{max-width:96vw;max-height:92vh;border-radius:10px;"
                + "box-shadow:0 10px 40px rgba(0,0,0,.5);background:#fff;cursor:default;}"
                + "#sc-overlay-close{position:absolute;top:16px;right:24px;color:#fff;font-size:36px;"
                + "cursor:pointer;background:none;border:none;line-height:1;font-weight:bold;}"
                + "</style>";

        int headClose = html.indexOf("</head>");
        if (headClose >= 0) {
            return html.substring(0, headClose) + css + html.substring(headClose);
        }
        return html;
    }

    /**
     * Injects the modal overlay div + the JS click handler directly before </body>.
     */
    private static String injectModalAndScript(String html) {
        String block =
                // Hidden overlay container
                "<div id=\"sc-overlay\" onclick=\"(function(e){if(e.target.id==='sc-overlay'||e.target.id==='sc-overlay-close'){document.getElementById('sc-overlay').style.display='none';document.getElementById('sc-overlay-img').removeAttribute('src');}}).call(this,event)\">"
                + "<button id=\"sc-overlay-close\" title=\"Close\">&times;</button>"
                + "<img id=\"sc-overlay-img\" src=\"\" alt=\"Screenshot full view\"/>"
                + "</div>"
                // Script — uses capture-phase click listener for reliability
                + "<script>"
                + "(function(){"
                + "var overlay=document.getElementById('sc-overlay');"
                + "var oimg=document.getElementById('sc-overlay-img');"
                + "if(!overlay||!oimg)return;"
                // Close on Escape
                + "document.addEventListener('keydown',function(e){"
                + "if(e.key==='Escape'&&overlay.style.display==='flex'){"
                + "overlay.style.display='none';oimg.removeAttribute('src');"
                + "}"
                + "});"
                // Capture-phase click: intercept before any Spark handler
                + "document.addEventListener('click',function(e){"
                + "var t=e.target;"
                // Case 1: click on a.sc-zoom link (wraps thumbnail)
                + "var a=t.closest?t.closest('a.sc-zoom'):null;"
                + "if(a){"
                + "e.preventDefault();e.stopImmediatePropagation();"
                + "oimg.src=a.getAttribute('href');"
                + "overlay.style.display='flex';return;"
                + "}"
                // Case 2: click directly on a thumbnail image
                + "if(t.tagName==='IMG'&&t.classList.contains('sc-thumb')){"
                + "e.preventDefault();e.stopImmediatePropagation();"
                + "oimg.src=t.getAttribute('src');"
                + "overlay.style.display='flex';return;"
                + "}"
                // Case 3: any image with data:image src inside test log area
                + "if(t.tagName==='IMG'&&t.src&&t.src.indexOf('data:image')===0){"
                + "var parent=t.closest?t.closest('.test-content,.card-body,.detail-body'):null;"
                + "if(parent){"
                + "e.preventDefault();e.stopImmediatePropagation();"
                + "oimg.src=t.src;"
                + "overlay.style.display='flex';"
                + "}"
                + "}"
                + "},true);"
                + "})();"
                + "</script>";

        int bodyClose = html.indexOf("</body>");
        if (bodyClose >= 0) {
            return html.substring(0, bodyClose) + block + html.substring(bodyClose);
        }
        return html;
    }


    private static String getConfigOrDefault(String key, String defaultValue) {
        try {
            String value = ConfigReader.get(key);
            return (value == null || value.isBlank()) ? defaultValue : value;
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    public static ExtentTest getTest() {
        return extentTest.get();
    }

    public static void setTest(ExtentTest test) {
        extentTest.set(test);
    }

    public static void unload() {
        extentTest.remove();
    }
}