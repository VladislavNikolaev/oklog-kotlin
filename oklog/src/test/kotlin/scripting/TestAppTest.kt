package scripting

import com.github.nickolaev.oklog.OkLogInterceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Test

class TestAppTest {
    @Test
    fun testRequests() {
        println("Setting up OkLog interceptor...")
        val interceptor = OkLogInterceptor.builder()
            .setBaseUrl("https://response-echo.vercel.app")
            .withAllLogData()
            .build()

        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()

        println("\nMaking first request to https://httpbin.org/get ...")
        val req1 = Request.Builder()
            .url("https://httpbin.org/get?hello=world")
            .header("X-My-Custom-Header", "Testing123")
            .build()

        client.newCall(req1).execute().use { response ->
            println("Response 1 received: \${response.code}")
        }

        println("\nMaking second request to https://httpbin.org/json ...")
        val req2 = Request.Builder()
            .url("https://httpbin.org/json")
            .build()

        client.newCall(req2).execute().use { response ->
            println("Response 2 received: \${response.code}")
        }
    }
}
