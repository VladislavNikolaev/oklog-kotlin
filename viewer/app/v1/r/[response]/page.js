"use client";

import { useParams, useSearchParams } from "next/navigation";
import { useEffect, useState, useCallback, Suspense } from "react";
import {
  decodeBody,
  decodeLogData,
  prettyPrintJson,
  displayBodyState,
  formatBytes,
} from "../../../lib/decode";

function ResponseInfoContent() {
  const params = useParams();
  const searchParams = useSearchParams();

  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState({
    request: "body",
    response: "body",
  });

  useEffect(() => {
    const responseBodyEncoded = params.response;
    const requestBodyEncoded = searchParams.get("qb");
    const logDataEncoded = searchParams.get("d");

    const responseBody =
      responseBodyEncoded === "0"
        ? null
        : decodeBody(responseBodyEncoded);
    const requestBody = requestBodyEncoded
      ? decodeBody(requestBodyEncoded)
      : null;
    const logData = logDataEncoded ? decodeLogData(logDataEncoded) : null;

    setData({ responseBody, requestBody, logData });
    setLoading(false);
  }, [params.response, searchParams]);

  const copyToClipboard = useCallback((text, e) => {
    navigator.clipboard.writeText(text || "");
    const btn = e.target;
    btn.textContent = "Copied!";
    btn.classList.add("copied");
    setTimeout(() => {
      btn.textContent = "Copy";
      btn.classList.remove("copied");
    }, 2000);
  }, []);

  if (loading) {
    return (
      <div className="container">
        <div className="loading">
          <div className="spinner"></div>
          <div className="loading-text">Decoding request &amp; response…</div>
        </div>
      </div>
    );
  }

  const { responseBody, requestBody, logData } = data;
  const d = logData || {};

  const statusCodeClass = d.request_failed
    ? "status-failed"
    : d.response_code >= 500
    ? "status-5xx"
    : d.response_code >= 400
    ? "status-4xx"
    : d.response_code >= 300
    ? "status-3xx"
    : "";

  const prettyResponseBody = responseBody
    ? prettyPrintJson(responseBody)
    : null;
  const prettyRequestBody = requestBody ? prettyPrintJson(requestBody) : null;

  return (
    <div className="container">
      {/* Page Header */}
      <div className="page-header">
        <h1>OkLog</h1>
        <div style={{ marginTop: "8px" }}>
          {d.request_method && <span className="method">{d.request_method}</span>}
          {d.request_url && (
            <span className="url">
              <a href={d.request_url} target="_blank" rel="noopener noreferrer">
                {d.request_url}
              </a>
            </span>
          )}
          {d.protocol && <span className="protocol">{d.protocol}</span>}
        </div>
        {d.response_url &&
          d.request_url &&
          d.response_url.toLowerCase() !== d.request_url.toLowerCase() && (
            <div className="redirect-info">
              Redirected to:{" "}
              <a href={d.response_url} target="_blank" rel="noopener noreferrer">
                {d.response_url}
              </a>
            </div>
          )}
      </div>

      {/* Status Bar */}
      <div className="status-bar">
        {d.request_failed && (
          <span className="status-code status-failed">FAILED</span>
        )}
        {d.response_code > 0 && (
          <span className={`status-code ${statusCodeClass}`}>
            {d.response_code}
          </span>
        )}
        {d.response_message && (
          <span className="status-message">{d.response_message}</span>
        )}
        {d.response_duration_ms > 0 && (
          <span className="status-duration">
            <span className="value">{d.response_duration_ms}</span> ms
          </span>
        )}
      </div>

      {/* Request Panel */}
      <div className="panel">
        <div className="panel-header">
          <h2>Request</h2>
        </div>
        <div className="panel-body">
          <div className="tabs">
            <button
              className={`tab ${activeTab.request === "body" ? "active" : ""}`}
              onClick={() =>
                setActiveTab((t) => ({ ...t, request: "body" }))
              }
            >
              Body
            </button>
            <button
              className={`tab ${activeTab.request === "headers" ? "active" : ""}`}
              onClick={() =>
                setActiveTab((t) => ({ ...t, request: "headers" }))
              }
            >
              Headers
              <span className="badge">
                {d.request_headers ? d.request_headers.length : 0}
              </span>
            </button>
            <button
              className={`tab ${activeTab.request === "meta" ? "active" : ""}`}
              onClick={() =>
                setActiveTab((t) => ({ ...t, request: "meta" }))
              }
            >
              Meta
            </button>
          </div>

          {/* Request Body */}
          <div
            className={`tab-content ${
              activeTab.request === "body" ? "active" : ""
            }`}
          >
            {prettyRequestBody ? (
              <div className="code-block">
                <button
                  className="copy-btn"
                  onClick={(e) => copyToClipboard(prettyRequestBody, e)}
                >
                  Copy
                </button>
                <pre>{prettyRequestBody}</pre>
              </div>
            ) : (
              <div className="empty-state">
                {displayBodyState(d.request_body_state) || "No body"}
              </div>
            )}
          </div>

          {/* Request Headers */}
          <div
            className={`tab-content ${
              activeTab.request === "headers" ? "active" : ""
            }`}
          >
            {d.request_headers && d.request_headers.length > 0 ? (
              <table className="headers-table">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Value</th>
                  </tr>
                </thead>
                <tbody>
                  {d.request_headers.map((h, i) => (
                    <tr key={i}>
                      <td className="header-name">{h.name}</td>
                      <td className="header-value">{h.value}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <div className="empty-state">No headers captured</div>
            )}
          </div>

          {/* Request Meta */}
          <div
            className={`tab-content ${
              activeTab.request === "meta" ? "active" : ""
            }`}
          >
            <dl className="meta-list">
              {d.request_content_type && (
                <>
                  <dt>Content-Type</dt>
                  <dd>{d.request_content_type}</dd>
                </>
              )}
              {d.request_content_length != null && d.request_content_length > 0 && (
                <>
                  <dt>Content-Length</dt>
                  <dd>{formatBytes(d.request_content_length)}</dd>
                </>
              )}
              {d.request_body_state && (
                <>
                  <dt>Body State</dt>
                  <dd>{displayBodyState(d.request_body_state)}</dd>
                </>
              )}
            </dl>
          </div>
        </div>
      </div>

      {/* Response Panel */}
      <div className="panel">
        <div className="panel-header">
          <h2>Response</h2>
        </div>
        <div className="panel-body">
          <div className="tabs">
            <button
              className={`tab ${activeTab.response === "body" ? "active" : ""}`}
              onClick={() =>
                setActiveTab((t) => ({ ...t, response: "body" }))
              }
            >
              Body
            </button>
            <button
              className={`tab ${
                activeTab.response === "headers" ? "active" : ""
              }`}
              onClick={() =>
                setActiveTab((t) => ({ ...t, response: "headers" }))
              }
            >
              Headers
              <span className="badge">
                {d.response_headers ? d.response_headers.length : 0}
              </span>
            </button>
            <button
              className={`tab ${activeTab.response === "meta" ? "active" : ""}`}
              onClick={() =>
                setActiveTab((t) => ({ ...t, response: "meta" }))
              }
            >
              Meta
            </button>
          </div>

          {/* Response Body */}
          <div
            className={`tab-content ${
              activeTab.response === "body" ? "active" : ""
            }`}
          >
            {prettyResponseBody ? (
              <div className="code-block">
                <button
                  className="copy-btn"
                  onClick={(e) => copyToClipboard(prettyResponseBody, e)}
                >
                  Copy
                </button>
                <pre>{prettyResponseBody}</pre>
              </div>
            ) : (
              <div className="empty-state">
                {displayBodyState(d.response_body_state) || "No body"}
              </div>
            )}
          </div>

          {/* Response Headers */}
          <div
            className={`tab-content ${
              activeTab.response === "headers" ? "active" : ""
            }`}
          >
            {d.response_headers && d.response_headers.length > 0 ? (
              <table className="headers-table">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Value</th>
                  </tr>
                </thead>
                <tbody>
                  {d.response_headers.map((h, i) => (
                    <tr key={i}>
                      <td className="header-name">{h.name}</td>
                      <td className="header-value">{h.value}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <div className="empty-state">No headers captured</div>
            )}
          </div>

          {/* Response Meta */}
          <div
            className={`tab-content ${
              activeTab.response === "meta" ? "active" : ""
            }`}
          >
            <dl className="meta-list">
              {d.response_content_length != null && (
                <>
                  <dt>Content-Length</dt>
                  <dd>{formatBytes(d.response_content_length)}</dd>
                </>
              )}
              {d.response_body_size != null && d.response_body_size > 0 && (
                <>
                  <dt>Body Size</dt>
                  <dd>{formatBytes(d.response_body_size)}</dd>
                </>
              )}
              {d.response_body_state && (
                <>
                  <dt>Body State</dt>
                  <dd>{displayBodyState(d.response_body_state)}</dd>
                </>
              )}
            </dl>
          </div>
        </div>
      </div>
    </div>
  );
}

export default function ResponseInfoPage() {
  return (
    <Suspense
      fallback={
        <div className="container">
          <div className="loading">
            <div className="spinner"></div>
            <div className="loading-text">Loading…</div>
          </div>
        </div>
      }
    >
      <ResponseInfoContent />
    </Suspense>
  );
}
