export default function Home() {
  return (
    <div className="container">
      <div className="landing">
        <div className="landing-logo">OkLog</div>
        <p className="landing-subtitle">
          View OkHttp request &amp; response logs in your browser.
          <br />A modern, privacy-first replacement for ResponseEcho.
        </p>

        <div className="landing-card">
          <h2>Quick Start</h2>
          <p>Add the OkLog interceptor to your OkHttpClient:</p>
          <code>{`val interceptor = OkLogInterceptor.builder()
    .withAllLogData()
    .build()

val client = OkHttpClient.Builder()
    .addInterceptor(interceptor)
    .build()`}</code>

          <p>
            Every HTTP call will log a clickable URL to Logcat.
            Click it to view the full request and response details right here
            in your browser.
          </p>

          <h2>How It Works</h2>
          <p>
            OkLog intercepts your OkHttp requests and responses, compresses the
            data (gzip + Base64URL), and encodes it into a URL. When you click
            that URL, this page decodes everything <strong>client-side</strong> —
            your data never touches our server.
          </p>

          <h2>Privacy</h2>
          <p>
            All decoding happens in your browser. No request or response data is
            ever sent to or stored on the server. The Vercel app simply serves
            this static page.
          </p>
        </div>

        <p className="landing-footer">
          Inspired by{" "}
          <a
            href="https://github.com/simonpercic/OkLog"
            target="_blank"
            rel="noopener noreferrer"
          >
            OkLog by Simon Percic
          </a>
        </p>
      </div>
    </div>
  );
}
