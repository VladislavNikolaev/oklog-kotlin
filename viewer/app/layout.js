import "./globals.css";

export const metadata = {
  title: "OkLog — ResponseEcho",
  description: "View OkHttp request/response logs in your browser. A modern replacement for OkLog's ResponseEcho.",
};

export default function RootLayout({ children }) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
