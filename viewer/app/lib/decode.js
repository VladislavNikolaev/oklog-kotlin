import pako from 'pako';

/**
 * Decode a Base64URL + gzip compressed string.
 * This is the reverse of OkLog's CompressionUtil.gzipBase64UrlSafe().
 */
export function decodeBody(encoded) {
  if (!encoded || encoded === '0') return null;

  try {
    // Base64URL → Base64 standard
    let base64 = encoded.replace(/-/g, '+').replace(/_/g, '/');
    // Add padding if needed
    while (base64.length % 4 !== 0) {
      base64 += '=';
    }

    // Base64 → bytes
    const binaryString = atob(base64);
    const bytes = new Uint8Array(binaryString.length);
    for (let i = 0; i < binaryString.length; i++) {
      bytes[i] = binaryString.charCodeAt(i);
    }

    // Gunzip
    const decompressed = pako.inflate(bytes, { to: 'string' });
    return decompressed;
  } catch (e) {
    console.error('Failed to decode body:', e);
    return null;
  }
}

/**
 * Decode the log data (metadata) from a Base64URL + gzip compressed JSON string.
 * The original used Wire protobuf, but our new version uses JSON.
 */
export function decodeLogData(encoded) {
  if (!encoded) return null;

  try {
    const json = decodeBody(encoded);
    if (!json) return null;
    return JSON.parse(json);
  } catch (e) {
    console.error('Failed to decode log data:', e);
    return null;
  }
}

/**
 * Try to pretty-print as JSON, return original string if not valid JSON.
 */
export function prettyPrintJson(str) {
  if (!str) return '';
  try {
    const parsed = JSON.parse(str);
    return JSON.stringify(parsed, null, 2);
  } catch {
    return str;
  }
}

/**
 * Body state display names (matching original OkLog enum values).
 */
const BODY_STATES = {
  1: 'Plain body',
  2: 'No body',
  3: 'Encoded body',
  4: 'Binary body',
  5: 'Charset malformed',
  PLAIN_BODY: 'Plain body',
  NO_BODY: 'No body',
  ENCODED_BODY: 'Encoded body',
  BINARY_BODY: 'Binary body',
  CHARSET_MALFORMED: 'Charset malformed',
};

export function displayBodyState(state) {
  if (!state) return null;
  return BODY_STATES[state] || String(state);
}

/**
 * Format bytes into a human-readable string.
 */
export function formatBytes(bytes) {
  if (bytes == null || bytes === 0) return '0 B';
  const k = 1024;
  const sizes = ['B', 'KB', 'MB', 'GB'];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
}
