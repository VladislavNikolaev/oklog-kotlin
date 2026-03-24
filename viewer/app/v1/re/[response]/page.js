"use client";

import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { decodeBody, prettyPrintJson } from "../../../lib/decode";

export default function ResponseEchoPage() {
  const params = useParams();
  const [body, setBody] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const encoded = params.response;
    if (encoded === "0") {
      setBody("No body");
    } else {
      const decoded = decodeBody(encoded);
      setBody(decoded ? prettyPrintJson(decoded) : "Failed to decode response body");
    }
    setLoading(false);
  }, [params.response]);

  if (loading) {
    return (
      <div className="container">
        <div className="loading">
          <div className="spinner"></div>
          <div className="loading-text">Decoding response…</div>
        </div>
      </div>
    );
  }

  return (
    <div className="container">
      <div className="page-header">
        <h1>Response Body</h1>
      </div>
      <div className="code-block">
        <button
          className="copy-btn"
          onClick={(e) => {
            navigator.clipboard.writeText(body || "");
            e.target.textContent = "Copied!";
            e.target.classList.add("copied");
            setTimeout(() => {
              e.target.textContent = "Copy";
              e.target.classList.remove("copied");
            }, 2000);
          }}
        >
          Copy
        </button>
        <pre>{body}</pre>
      </div>
    </div>
  );
}
