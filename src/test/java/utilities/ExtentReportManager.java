package utilities;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.apache.commons.mail.DefaultAuthenticator;
import org.apache.commons.mail.ImageHtmlEmail;
import org.apache.commons.mail.resolver.DataSourceUrlResolver;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.Reporter;
import testBases.baseClass;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ExtentReportManager extends baseClass implements ITestListener {

    public ExtentSparkReporter sparkReporter;
    public ExtentReports extent;
    public ExtentTest test;
    String repName;

    public void onStart(ITestContext testContext){

        String timeStamp = new SimpleDateFormat("yyyy.MM.dd.HH.mm").format(new Date());
        repName = "Test-Report" + timeStamp+".html";
        sparkReporter = new ExtentSparkReporter(System.getProperty("user.dir") + "/reports/" + repName);
        sparkReporter.config().setDocumentTitle("Automate Proxy");
        sparkReporter.config().setReportName("Proxy");
        sparkReporter.config().setTheme(Theme.DARK);

        extent = new ExtentReports();
        extent.attachReporter(sparkReporter);

        extent.setSystemInfo("User",System.getProperty("user.name"));

        String os = testContext.getCurrentXmlTest().getParameter("os");
        extent.setSystemInfo("OS",os);

        List<String> groups = testContext.getCurrentXmlTest().getIncludedGroups();
        if(!groups.isEmpty()){
            extent.setSystemInfo("Groups",groups.toString());
        }


    }

    public void onTestSuccess(ITestResult result){
        test = extent.createTest(result.getClass().getName());
        test.assignCategory(result.getMethod().getGroups());
        test.log(Status.PASS,"Successfully passed test "+result.getMethod().getMethodName());
        List<String> reporterLogs = Reporter.getOutput(result);
        for(String log : reporterLogs){
            test.log(Status.INFO, log);
        }
    }

//    public void onTestFailure(ITestResult result){
//        test = extent.createTest(result.getClass().getName());
//        test.assignCategory(result.getMethod().getGroups());
//        test.log(Status.FAIL,"Test Failed");
//
//        try{
//            WebDriver driver = (WebDriver)result.getTestContext().getAttribute("Webdriver");
//
//            baseClass bc = new baseClass();
//            bc.driver = driver;
//            String imgPath = bc.captureScreenshot(result.getName());
//            test.addScreenCaptureFromPath(imgPath);
//
//
//        }catch(Exception e){
//            System.out.println("Could not take screenshot : " + e);
//        }
//        List<String> reporterLogs = Reporter.getOutput(result);
//        for(String log : reporterLogs){
//            test.log(Status.INFO, log);
//        }
//
//    }

    public void onTestFailure(ITestResult result){
        test = extent.createTest(result.getClass().getName());
        test.assignCategory(result.getMethod().getGroups());
        test.log(Status.FAIL,"Test Failed: " + result.getMethod().getMethodName());

        try {
            WebDriver driver = (WebDriver) result.getTestContext().getAttribute("Webdriver");

            // Reuse baseClass helper just to use its screenshot method
            baseClass bc = new baseClass();
            bc.driver = driver;

            // 🔥 Take Base64 screenshot
            String base64Screenshot = bc.captureScreenshotBase64();

            // 🔥 Embed directly into Extent as Base64
            test.addScreenCaptureFromBase64String(base64Screenshot, result.getName());

        } catch(Exception e){
            System.out.println("Could not take screenshot : " + e);
            e.printStackTrace();
        }

        // Add TestNG Reporter logs
        List<String> reporterLogs = Reporter.getOutput(result);
        for(String log : reporterLogs){
            test.log(Status.INFO, log);
        }
    }

    public void onTestSkipped(ITestResult result){
        test = extent.createTest(result.getClass().getName());
        test.assignCategory(result.getMethod().getGroups());
        test.log(Status.SKIP, "Test skipped : "+result.getName());
        test.log(Status.INFO,result.getThrowable().getMessage());
    }

    @Override
    public void onFinish(ITestContext testContext) {

        extent.flush();   // Write report to HTML file

        // Auto-open the report
        String reportPath = System.getProperty("user.dir") + "/reports/" + repName;
        File reportFile = new File(reportPath);


        try {
            URL url = new  URL("file:///"+System.getProperty("user.dir")+"/reports/"+repName);

            // Create the email message
            ImageHtmlEmail email = new ImageHtmlEmail();
            email.setDataSourceResolver(new DataSourceUrlResolver(url));
            email.setHostName("smtp.googlemail.com");
            email.setSmtpPort(465);
            email.setAuthenticator(new DefaultAuthenticator(p.getProperty("sender_mail"),p.getProperty("mail_password")));
            email.setSSLOnConnect(true);
            email.setFrom(p.getProperty("sender_mail")); //Sender
            email.setSubject("Test Results");
            email.setMsg("Please find Attached Report....");
            email.addTo(p.getProperty("receiver_email1")); //Receiver
            email.addTo(p.getProperty("recevier_email2"));
            //email.attach(url, "extent report", "please check report...");
            email.attach(url, repName, "please check report...");
            email.send(); // send the email
        }
        catch(Exception e)
        {
            e.printStackTrace();
        }


    }

}