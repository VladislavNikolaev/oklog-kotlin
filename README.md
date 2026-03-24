# OkLog Kotlin

A modern, privacy-first OkHttp interceptor that logs clickable URLs to Logcat. Click the URL to instantly view the full request and response details in your browser.

This is a modern reimplementation of the legendary [OkLog by Simon Percic](https://github.com/simonpercic/OkLog), rewritten in Kotlin for OkHttp 4.x / 5.x.

## Privacy First
Unlike the original OkLog which decoded data on a Heroku server, this version uses **client-side decoding**. Your request and response data (compressed via gzip and Base64URL encoded) is sent to the Vercel viewer via URL parameters, but the server **never processes or stores it**. The Vercel app simply serves a static React page which decodes your data right in your browser.

## Features
- Pure Kotlin implementation
- Compatible with modern OkHttp 4.x and 5.x
- No Protobuf dependencies (uses standard JSON for metadata)
- Client-side decoding in the browser viewer

## Quick Start
Add the interceptor to your `OkHttpClient`:

```kotlin
import com.github.nickolaev.oklog.OkLogInterceptor
import okhttp3.OkHttpClient

// Create the interceptor
val okLogInterceptor = OkLogInterceptor.builder()
    .withAllLogData() // Include headers, body, metadata
    .build()

// Add to your client
val client = OkHttpClient.Builder()
    .addInterceptor(okLogInterceptor)
    .build()
```

When you make a request, you'll see a clickable link in Logcat:
```text
OKLOG: OKLOG - GET /api/users - https://response-echo.vercel.app/v1/r/H4sIA...
```

Clicking the link opens a beautiful viewer with Syntax Highlighting for your JSON responses, Headers, and precise timing details!

## Configuration

You can customize what gets logged via the builder:

```kotlin
val interceptor = OkLogInterceptor.builder()
    // Body settings
    .withRequestBody(true)      // Include request body
    // Metadata settings
    .withRequestHeaders(true)   // Include request headers
    .withResponseHeaders(true)  // Include response headers
    .withProtocol(true)         // Include HTTP protocol version
    // ... or just log everything!
    .withAllLogData()
    // ... or nothing but the response body
    .withNoLogData()
    .build()
```

## Custom Logger
By default, the library uses `java.util.logging.Logger`. In an Android app, you probably want to use Android's `Log` or `Timber`.

```kotlin
val interceptor = OkLogInterceptor.builder()
    .setLogger(object : OkLogLogger {
        override fun d(tag: String, message: String) {
            Log.d(tag, message)
        }
        override fun w(tag: String, message: String) {
            Log.w(tag, message)
        }
        override fun e(tag: String, message: String, throwable: Throwable?) {
            Log.e(tag, message, throwable)
        }
    })
    .build()
```

## Self-hosting the Viewer
If you want to host your own version of the viewer, grab the source code from `response-echo`, deploy it to Vercel/Netlify, and tell the interceptor where to point:

```kotlin
val interceptor = OkLogInterceptor.builder()
    .setBaseUrl("https://my-custom-viewer.com")
    .build()
```
