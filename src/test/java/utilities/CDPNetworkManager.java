////package utilities;
////
////import org.openqa.selenium.WebDriver;
////import org.openqa.selenium.devtools.DevTools;
////import org.openqa.selenium.devtools.HasDevTools;
////
////import java.util.ArrayList;
////import java.util.List;
////import java.util.Optional;
////import java.util.concurrent.ConcurrentHashMap;
////import java.util.concurrent.atomic.AtomicReference;
////
////import org.openqa.selenium.devtools.v142.network.Network;
////import org.openqa.selenium.devtools.v142.network.model.*;
////
////
////public class CDPNetworkManager {
////
////
////
////    public static class SearchResult {
////        private String url;
////        private double waitedMs;
////        private double responseTimeMs;
////        private String responseBody;
////        private List<String> productUrls;
////
////        public SearchResult(String url, double waitedMs, double responseTimeMs, String responseBody, List<String> productUrls) {
////            this.url = url;
////            this.waitedMs = waitedMs;
////            this.responseTimeMs = responseTimeMs;
////            this.responseBody = responseBody;
////            this.productUrls = productUrls;
////        }
////
////        // Getters
////        public String getUrl() { return url; }
////        public double getWaitedMs() { return waitedMs; }
////        public double getResponseTimeMs() { return responseTimeMs; }
////        public String getResponseBody() { return responseBody; }
////        public List<String> getProductUrls(){return productUrls;}
////    }
////
////
////    public static SearchResult captureFirstRequestResponse(WebDriver driver,Runnable trigger,String toMatchRequest) throws InterruptedException {
////
////        DevTools devTools = ((HasDevTools)driver).getDevTools();
////        devTools.createSession();
////        devTools.send(Network.enable(Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty()));
////
////        AtomicReference<RequestId> requestIdRef = new AtomicReference<>();
////        AtomicReference<String> capturedUrl = new AtomicReference<>();
////        AtomicReference<List<String>> extractedUrls = new AtomicReference<>(new ArrayList<>());
////
////        ConcurrentHashMap<RequestId,MonotonicTime> startTimes=new ConcurrentHashMap<>();
////        ConcurrentHashMap<RequestId,String> idToUrl = new ConcurrentHashMap<>();
////
////        AtomicReference<MonotonicTime> endTime = new AtomicReference<>();
////        AtomicReference<String> responseBody = new AtomicReference<>();
////
////        devTools.addListener(Network.requestWillBeSent(), sendReqEvent -> {
////            String url = sendReqEvent.getRequest().getUrl();
////            RequestId rId = sendReqEvent.getRequestId();
////
////            idToUrl.put(rId, url);
////
////
////
////            if(requestIdRef.get()==null && url.contains(toMatchRequest)){
////                requestIdRef.set(rId);
////                capturedUrl.set(url);
////                startTimes.put(rId,sendReqEvent.getTimestamp());
////                System.out.println("[CDP] " + toMatchRequest + " REQUEST detected. id=" + rId + " url=" + url);
////            }
////
////            if(sendReqEvent.getRedirectResponse()!=null){
////                //System.out.println("[CDP] Redirected response cointains data for Request ID:"  + rId);
////                startTimes.putIfAbsent(rId,sendReqEvent.getTimestamp());
////            }
////
////        });
////
////        devTools.addListener(Network.responseReceived(), respReceived -> {
////
////            RequestId rId = respReceived.getRequestId();
////            String url = respReceived.getResponse().getUrl();
////            int status = respReceived.getResponse().getStatus();
////            //System.out.println("[CDP] responseReceived: id=" + rId + " url=" + url + " status=" + status);
////
////            if(requestIdRef.get()!=null){
////                boolean matchbyRId = requestIdRef.get().equals(rId);
////                boolean matchbyURL = (capturedUrl.get().equals(url)&&capturedUrl.get()!=null);
////
////                if(matchbyURL || matchbyRId){
////                    endTime.set(respReceived.getTimestamp());
////                }
////                try {
////                    Network.GetResponseBodyResponse bodyResponse = devTools.send(Network.getResponseBody(rId));
////                    String body = bodyResponse.getBody();
////                    responseBody.set(body);
////                    List<String> urls = extractProductUrls(body);
////                    extractedUrls.set(urls);
////                    System.out.println("[CDP] Response body captured for id=" + rId);
////                    System.out.println("[CDP] Extracted " + urls.size() + " product URLs");
////                } catch (Exception e) {
////                    System.out.println("[CDP] Could not get response body: " + e.getMessage());
////                }
////
////                if(endTime.get()!=null){
////                    System.out.println("[CDP] response Received: id=" + rId + " and End time set.");
////                }else{
////                    System.out.println("[CDP] Did not receive response for id=" + rId + "url : " + url);
////                }
////
////            }
////        });
////
////        trigger.run();
////
////        double waitedMs= 0;
////        long pollMs= 200;
////        double timeoutMs = 10000;
////
////        while(requestIdRef.get() == null && waitedMs<timeoutMs){
////            Thread.sleep(pollMs);
////            waitedMs+=pollMs;
////        }
////
////        if(requestIdRef.get()==null){
////            try{
////                devTools.clearListeners();
////            }catch(Exception ignored){}
////            try{
////                devTools.close();
////            }catch(Exception ignored){}
////            return new SearchResult(null, waitedMs, 0, null, new ArrayList<>());
////
////        }
////
////        double extraMs = 0;
////        while(endTime.get()==null && extraMs<10000){
////            Thread.sleep(100);
////            extraMs+=100;
////        }
////
////        double responseTimeMs = 0;
////        MonotonicTime start = startTimes.get(requestIdRef.get());
////        MonotonicTime finish = endTime.get();
////        // If start is null (redirect case), you can still do your URL-based fallback:
////        if (start == null && capturedUrl.get() != null) {
////            for (RequestId rid : startTimes.keySet()) {
////                String url = idToUrl.get(rid);
////                if (capturedUrl.get().equals(url)) {
////                    start = startTimes.get(rid);
////                    break;
////                }
////            }
////        }
////
////
////        if (start != null && finish != null) {
////            // MonotonicTime → Number → double seconds
////            double startSec  = ((Number) start.toJson()).doubleValue();
////            double finishSec = ((Number) finish.toJson()).doubleValue();
////
////            responseTimeMs = Math.round(finishSec - startSec);
////
////            System.out.println("Start time: " + start.toJson() + " seconds");
////            System.out.println("Finish time: " + finish.toJson() + " seconds");
////            System.out.println("Difference: " + (finishSec - startSec) + " seconds");
////            System.out.println("Difference: " + (finishSec - startSec) * 1000.0 + " milliseconds");
////        }
////        try { devTools.clearListeners(); } catch (Exception ignored) {}
////        try { devTools.close(); } catch (Exception ignored) {}
////        try { devTools.clearListeners(); } catch (Exception ignored) {}
////
////        return new SearchResult(capturedUrl.get(), waitedMs, responseTimeMs,responseBody.get(),extractedUrls.get());
////
////
////
////
////    }
////    private static List<String> extractProductUrls(String responseBody) {
////        List<String> urls = new ArrayList<>();
////        if (responseBody == null || responseBody.isEmpty()) {
////            return urls;
////        }
////
////        String pattern = "https://www\\.ubuy\\.qa/en/product[^\"]*";
////        java.util.regex.Pattern regex = java.util.regex.Pattern.compile(pattern);
////        java.util.regex.Matcher matcher = regex.matcher(responseBody);
////
////        while (matcher.find()) {
////            String foundUrl = matcher.group();
////            if (!urls.contains(foundUrl)) {  // Avoid duplicates
////                urls.add(foundUrl);
////            }
////        }
////
////        return urls;
////    }
////}
//
//package utilities;
//
//import io.opentelemetry.sdk.logs.data.Body;
//import org.openqa.selenium.WebDriver;
//import org.openqa.selenium.devtools.DevTools;
//import org.openqa.selenium.devtools.HasDevTools;
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Optional;
//import java.util.concurrent.ConcurrentHashMap;
//import java.util.concurrent.atomic.AtomicReference;
//
//import org.openqa.selenium.devtools.v142.network.Network;
//import org.openqa.selenium.devtools.v142.network.model.*;
//
//
//public class CDPNetworkManager {
//
//    public static class SearchResult {
//        private String url;
//        private double waitedMs;
//        private double responseTimeMs;
//        private String responseBody;
//        private List<String> productUrls;
//
//        public SearchResult(String url, double waitedMs, double responseTimeMs, String responseBody, List<String> productUrls) {
//            this.url = url;
//            this.waitedMs = waitedMs;
//            this.responseTimeMs = responseTimeMs;
//            this.responseBody = responseBody;
//            this.productUrls = productUrls;
//        }
//
//        // Getters
//        public String getUrl() { return url; }
//        public double getWaitedMs() { return waitedMs; }
//        public double getResponseTimeMs() { return responseTimeMs; }
//        public String getResponseBody() { return responseBody; }
//        public List<String> getProductUrls(){return productUrls;}
//    }
//
//
//    public static SearchResult captureFirstRequestResponse(WebDriver driver, Runnable trigger, String toMatchRequest) throws InterruptedException {
//
//        DevTools devTools = ((HasDevTools)driver).getDevTools();
//        devTools.createSession();
//        devTools.send(Network.enable(Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty()));
//
//        AtomicReference<RequestId> requestIdRef = new AtomicReference<>();
//        AtomicReference<String> capturedUrl = new AtomicReference<>();
//        AtomicReference<List<String>> extractedUrls = new AtomicReference<>(new ArrayList<>());
//
//        ConcurrentHashMap<RequestId,MonotonicTime> startTimes=new ConcurrentHashMap<>();
//        ConcurrentHashMap<RequestId,String> idToUrl = new ConcurrentHashMap<>();
//
//        AtomicReference<MonotonicTime> endTime = new AtomicReference<>();
//        AtomicReference<String> responseBody = new AtomicReference<>();
//        AtomicReference<Boolean> loadingFinished = new AtomicReference<>(false); // ← ADD THIS
//
//        devTools.addListener(Network.requestWillBeSent(), sendReqEvent -> {
//            String url = sendReqEvent.getRequest().getUrl();
//            RequestId rId = sendReqEvent.getRequestId();
//
//            idToUrl.put(rId, url);
//
//            if(requestIdRef.get()==null && url.contains(toMatchRequest)){
//                requestIdRef.set(rId);
//                capturedUrl.set(url);
//                startTimes.put(rId,sendReqEvent.getTimestamp());
//                System.out.println("[CDP] " + toMatchRequest + " REQUEST detected. id=" + rId + " url=" + url);
//            }
//
//            if(sendReqEvent.getRedirectResponse()!=null){
//                startTimes.putIfAbsent(rId,sendReqEvent.getTimestamp());
//            }
//        });
//
//        devTools.addListener(Network.responseReceived(), respReceived -> {
//            RequestId rId = respReceived.getRequestId();
//            String url = respReceived.getResponse().getUrl();
//            int status = respReceived.getResponse().getStatus();
//
//            if(requestIdRef.get()!=null){
//                boolean matchbyRId = requestIdRef.get().equals(rId);
//                boolean matchbyURL = (capturedUrl.get()!=null && capturedUrl.get().equals(url));
//
//                if(matchbyURL || matchbyRId){
//                    endTime.set(respReceived.getTimestamp());
//                    System.out.println("[CDP] Response received for matched request: id=" + rId + " status=" + status);
//                }
//            }
//        });
//
//        // ← ADD THIS NEW LISTENER
//        devTools.addListener(Network.loadingFinished(), loadingEvent -> {
//            RequestId rId = loadingEvent.getRequestId();
//
//            if(requestIdRef.get() != null && requestIdRef.get().equals(rId)) {
//                loadingFinished.set(true);
//                System.out.println("[CDP] Loading finished for matched request: id=" + rId);
//            }
//        });
//
//        // Run the trigger
//        trigger.run();
//
//        // Wait for request to be detected
//        double waitedMs= 0;
//        long pollMs= 200;
//        double timeoutMs = 10000;
//
//        while(requestIdRef.get() == null && waitedMs<timeoutMs){
//            Thread.sleep(pollMs);
//            waitedMs+=pollMs;
//        }
//
//        if(requestIdRef.get()==null){
//            System.out.println("[CDP] Timeout: Request not detected");
//            try{ devTools.clearListeners(); } catch(Exception ignored){}
//            try{ devTools.close(); } catch(Exception ignored){}
//            return new SearchResult(null, waitedMs, 0, null, new ArrayList<>());
//        }
//
//        // Wait for response to be received
//        double extraMs = 0;
//        while(endTime.get()==null && extraMs<10000){
//            Thread.sleep(100);
//            extraMs+=100;
//        }
//
//        // ← ADD: Wait for loading to finish
//        double loadingWaitMs = 0;
//        while(!loadingFinished.get() && loadingWaitMs < 5000) {
//            Thread.sleep(100);
//            loadingWaitMs += 100;
//        }
//
//        if(!loadingFinished.get()) {
//            System.out.println("[CDP] WARNING: Loading did not finish within timeout");
//        }
//
//        // NOW fetch the response body - it's guaranteed to be ready
//        try {
//            System.out.println("[CDP] Attempting to fetch response body for id=" + requestIdRef.get());
//            Network.GetResponseBodyResponse bodyResponse = devTools.send(Network.getResponseBody(requestIdRef.get()));
//            String body = bodyResponse.getBody();
//
//            if (bodyResponse.getBase64Encoded()) {
//                System.out.println("[CDP] Response is base64 encoded - decoding...");
//                body = new String(java.util.Base64.getDecoder().decode(body));
//            }
//
//            responseBody.set(body);
//
//            System.out.println("[CDP DEBUG] Response body length: " + body.length());
//
//            List<String> urls = extractProductUrls(body);
//            extractedUrls.set(urls);
//            System.out.println("[CDP] Response body captured. Extracted " + urls.size() + " product URLs");
//
//        } catch (Exception e) {
//            System.out.println("[CDP] ERROR: Could not get response body: " + e.getMessage());
//            e.printStackTrace();
//            responseBody.set(null);
//            extractedUrls.set(new ArrayList<>());
//        }
//
//        // Calculate response time
//        double responseTimeMs = 0;
//        MonotonicTime start = startTimes.get(requestIdRef.get());
//        MonotonicTime finish = endTime.get();
//
//        if (start == null && capturedUrl.get() != null) {
//            for (RequestId rid : startTimes.keySet()) {
//                String url = idToUrl.get(rid);
//                if (capturedUrl.get().equals(url)) {
//                    start = startTimes.get(rid);
//                    break;
//                }
//            }
//        }
//
//        if (start != null && finish != null) {
//            double startSec  = ((Number) start.toJson()).doubleValue();
//            double finishSec = ((Number) finish.toJson()).doubleValue();
//
//            responseTimeMs = Math.round((finishSec - startSec) * 1000.0);
//
//            System.out.println("[CDP] Start time: " + startSec + "s");
//            System.out.println("[CDP] Finish time: " + finishSec + "s");
//            System.out.println("[CDP] Response Time: " + responseTimeMs + "ms");
//        }
//
//        try { devTools.clearListeners(); } catch (Exception ignored) {}
//        try { devTools.close(); } catch (Exception ignored) {}
//
//        return new SearchResult(capturedUrl.get(), waitedMs, responseTimeMs, responseBody.get(), extractedUrls.get());
//    }
//
//    private static List<String> extractProductUrls(String responseBody) {
//        List<String> urls = new ArrayList<>();
//        if (responseBody == null || responseBody.isEmpty()) {
//            return urls;
//        }
//
//        // Try multiple patterns
//        String[] patterns = {
//                "https://www\\.ubuy\\.qa/en/product[^\\s\"'<>]*",  // Full product URLs
//                "https://www\\.ubuy\\.qa/en/pr_[^\\s\"'<>]*",      // Short product URLs
//                "/en/product[^\\s\"'<>]*",                          // Relative product URLs
//                "/en/pr_[^\\s\"'<>]*"                               // Relative short URLs
//        };
//
//        for (String pattern : patterns) {
//            java.util.regex.Pattern regex = java.util.regex.Pattern.compile(pattern);
//            java.util.regex.Matcher matcher = regex.matcher(responseBody);
//
//            while (matcher.find()) {
//                String foundUrl = matcher.group();
//
//                // Make relative URLs absolute
//                if (foundUrl.startsWith("/")) {
//                    foundUrl = "https://www.ubuy.qa" + foundUrl;
//                }
//
//                // Clean up HTML entities
//                foundUrl = foundUrl.replaceAll("&amp;", "&")
//                        .replaceAll("&quot;", "")
//                        .replaceAll("\"", "");
//
//                if (!urls.contains(foundUrl)) {
//                    urls.add(foundUrl);
//                    System.out.println("[CDP] Found URL: " + foundUrl);
//                }
//            }
//        }
//
//        return urls;
//    }
//}

package utilities;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.devtools.DevTools;
import org.openqa.selenium.devtools.HasDevTools;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import org.openqa.selenium.devtools.v142.network.Network;
import org.openqa.selenium.devtools.v142.network.model.*;


public class CDPNetworkManager {

    public static class SearchResult {
        private String url;
        private double waitedMs;
        private double responseTimeMs;
        private String responseBody;
        private List<String> productUrls;

        public SearchResult(String url, double waitedMs, double responseTimeMs, String responseBody, List<String> productUrls) {
            this.url = url;
            this.waitedMs = waitedMs;
            this.responseTimeMs = responseTimeMs;
            this.responseBody = responseBody;
            this.productUrls = productUrls;
        }

        // Getters
        public String getUrl() { return url; }
        public double getWaitedMs() { return waitedMs; }
        public double getResponseTimeMs() { return responseTimeMs; }
        public String getResponseBody() { return responseBody; }
        public List<String> getProductUrls(){return productUrls;}
    }


    public static SearchResult captureFirstRequestResponse(WebDriver driver, Runnable trigger, String toMatchRequest) throws InterruptedException {

        DevTools devTools = ((HasDevTools)driver).getDevTools();
        devTools.createSession();
        devTools.send(Network.enable(Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty()));

        AtomicReference<RequestId> requestIdRef = new AtomicReference<>();
        AtomicReference<String> capturedUrl = new AtomicReference<>();
        AtomicReference<List<String>> extractedUrls = new AtomicReference<>(new ArrayList<>());

        ConcurrentHashMap<RequestId,MonotonicTime> startTimes=new ConcurrentHashMap<>();
        ConcurrentHashMap<RequestId,String> idToUrl = new ConcurrentHashMap<>();

        AtomicReference<MonotonicTime> endTime = new AtomicReference<>();
        AtomicReference<String> responseBody = new AtomicReference<>();
        AtomicReference<Boolean> loadingFinished = new AtomicReference<>(false);
        AtomicReference<Boolean> bodyFetched = new AtomicReference<>(false);

        devTools.addListener(Network.requestWillBeSent(), sendReqEvent -> {
            String url = sendReqEvent.getRequest().getUrl();
            RequestId rId = sendReqEvent.getRequestId();

            idToUrl.put(rId, url);

            if(requestIdRef.get()==null && url.contains(toMatchRequest)){
                requestIdRef.set(rId);
                capturedUrl.set(url);
                startTimes.put(rId,sendReqEvent.getTimestamp());
                System.out.println("[CDP] " + toMatchRequest + " REQUEST detected. id=" + rId + " url=" + url);
            }

            if(sendReqEvent.getRedirectResponse()!=null){
                startTimes.putIfAbsent(rId,sendReqEvent.getTimestamp());
            }
        });

        devTools.addListener(Network.responseReceived(), respReceived -> {
            RequestId rId = respReceived.getRequestId();
            String url = respReceived.getResponse().getUrl();
            int status = respReceived.getResponse().getStatus();

            if(requestIdRef.get()!=null){
                boolean matchbyRId = requestIdRef.get().equals(rId);
                boolean matchbyURL = (capturedUrl.get()!=null && capturedUrl.get().equals(url));

                if(matchbyURL || matchbyRId){
                    endTime.set(respReceived.getTimestamp());
                    System.out.println("[CDP] Response received for matched request: id=" + rId + " status=" + status);
                }
            }
        });

        // Listen for loadingFinished event - this means body is ready
        devTools.addListener(Network.loadingFinished(), loadingEvent -> {
            RequestId rId = loadingEvent.getRequestId();

            if(requestIdRef.get() != null && requestIdRef.get().equals(rId) && !bodyFetched.get()) {
                loadingFinished.set(true);
                System.out.println("[CDP] Loading finished for matched request: id=" + rId);

                // Fetch body immediately when loading is finished
                try {
                    System.out.println("[CDP] Fetching response body for id=" + rId);
                    Network.GetResponseBodyResponse bodyResponse = devTools.send(Network.getResponseBody(rId));
                    String body = bodyResponse.getBody();

                    if (bodyResponse.getBase64Encoded()) {
                        System.out.println("[CDP] Response is base64 encoded - decoding...");
                        body = new String(java.util.Base64.getDecoder().decode(body));
                    }

                    responseBody.set(body);
                    bodyFetched.set(true);

                    System.out.println("[CDP DEBUG] Response body length: " + body.length());

                    List<String> urls = extractProductUrls(body);
                    extractedUrls.set(urls);
                    System.out.println("[CDP] Response body captured. Extracted " + urls.size() + " product URLs");

                } catch (Exception e) {
                    System.out.println("[CDP] ERROR in loadingFinished: Could not get response body: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });

        // Also listen for loadingFailed in case of errors
        devTools.addListener(Network.loadingFailed(), loadingFailed -> {
            RequestId rId = loadingFailed.getRequestId();
            if(requestIdRef.get() != null && requestIdRef.get().equals(rId)) {
                System.out.println("[CDP] Loading FAILED for request: id=" + rId + " error=" + loadingFailed.getErrorText());
                loadingFinished.set(true); // Set to true to stop waiting
            }
        });

        // Run the trigger
        trigger.run();

        // Wait for request to be detected
        double waitedMs= 0;
        long pollMs= 200;
        double timeoutMs = 10000;

        while(requestIdRef.get() == null && waitedMs<timeoutMs){
            Thread.sleep(pollMs);
            waitedMs+=pollMs;
        }

        if(requestIdRef.get()==null){
            System.out.println("[CDP] Timeout: Request not detected");
            try{ devTools.clearListeners(); } catch(Exception ignored){}
            try{ devTools.close(); } catch(Exception ignored){}
            return new SearchResult(null, waitedMs, 0, null, new ArrayList<>());
        }

        // Wait for response to be received
        double extraMs = 0;
        while(endTime.get()==null && extraMs<10000){
            Thread.sleep(100);
            extraMs+=100;
        }

        if(endTime.get() == null) {
            System.out.println("[CDP] WARNING: Response not received within timeout");
        }

        // Wait for loading to finish (and body to be fetched)
        double loadingWaitMs = 0;
        while(!loadingFinished.get() && loadingWaitMs < 15000) { // Increased timeout
            Thread.sleep(100);
            loadingWaitMs += 100;
        }

        if(!loadingFinished.get()) {
            System.out.println("[CDP] WARNING: Loading did not finish within timeout");
        }

        // If body wasn't fetched in the listener (edge case), try one more time
        if(!bodyFetched.get() && requestIdRef.get() != null) {
            System.out.println("[CDP] Body not fetched in listener, attempting manual fetch...");

            // Try multiple times with delays
            for(int attempt = 1; attempt <= 3; attempt++) {
                try {
                    Thread.sleep(500 * attempt); // Progressive delay
                    System.out.println("[CDP] Manual fetch attempt " + attempt + "/3");

                    Network.GetResponseBodyResponse bodyResponse = devTools.send(Network.getResponseBody(requestIdRef.get()));
                    String body = bodyResponse.getBody();

                    if (bodyResponse.getBase64Encoded()) {
                        body = new String(java.util.Base64.getDecoder().decode(body));
                    }

                    responseBody.set(body);
                    bodyFetched.set(true);

                    List<String> urls = extractProductUrls(body);
                    extractedUrls.set(urls);
                    System.out.println("[CDP] Manual fetch succeeded! Extracted " + urls.size() + " product URLs");
                    break;

                } catch (Exception e) {
                    System.out.println("[CDP] Manual fetch attempt " + attempt + " failed: " + e.getMessage());
                    if(attempt == 3) {
                        System.out.println("[CDP] All manual fetch attempts failed");
                        responseBody.set(null);
                        extractedUrls.set(new ArrayList<>());
                    }
                }
            }
        }

        // Calculate response time
        double responseTimeMs = 0;
        MonotonicTime start = startTimes.get(requestIdRef.get());
        MonotonicTime finish = endTime.get();

        if (start == null && capturedUrl.get() != null) {
            for (RequestId rid : startTimes.keySet()) {
                String url = idToUrl.get(rid);
                if (capturedUrl.get().equals(url)) {
                    start = startTimes.get(rid);
                    break;
                }
            }
        }

        if (start != null && finish != null) {
            double startSec  = ((Number) start.toJson()).doubleValue();
            double finishSec = ((Number) finish.toJson()).doubleValue();

            responseTimeMs = Math.round((finishSec - startSec) * 1000.0);

            System.out.println("[CDP] Start time: " + startSec + "s");
            System.out.println("[CDP] Finish time: " + finishSec + "s");
            System.out.println("[CDP] Response Time: " + responseTimeMs + "ms");
        } else {
            System.out.println("[CDP] WARNING: Could not calculate response time (start or finish time missing)");
        }

        try { devTools.clearListeners(); } catch (Exception ignored) {}
        try { devTools.close(); } catch (Exception ignored) {}

        return new SearchResult(capturedUrl.get(), waitedMs, responseTimeMs, responseBody.get(), extractedUrls.get());
    }

    private static List<String> extractProductUrls(String responseBody) {
        List<String> urls = new ArrayList<>();
        if (responseBody == null || responseBody.isEmpty()) {
            return urls;
        }

        // Try multiple patterns
        String[] patterns = {
                "https://www\\.ubuy\\.qa/en/product[^\\s\"'<>]*",  // Full product URLs
                "https://www\\.ubuy\\.qa/en/pr_[^\\s\"'<>]*",      // Short product URLs
                "/en/product[^\\s\"'<>]*",                          // Relative product URLs
                "/en/pr_[^\\s\"'<>]*"                               // Relative short URLs
        };

        for (String pattern : patterns) {
            java.util.regex.Pattern regex = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher matcher = regex.matcher(responseBody);

            while (matcher.find()) {
                String foundUrl = matcher.group();

                // Make relative URLs absolute
                if (foundUrl.startsWith("/")) {
                    foundUrl = "https://www.ubuy.qa" + foundUrl;
                }

                // Clean up HTML entities
                foundUrl = foundUrl.replaceAll("&amp;", "&")
                        .replaceAll("&quot;", "")
                        .replaceAll("\"", "");

                if (!urls.contains(foundUrl)) {
                    urls.add(foundUrl);
                }
            }
        }

        System.out.println("[CDP] Total unique URLs extracted: " + urls.size());
        return urls;
    }
}