window.SnapCrypto = {
  async generateKey() {
    return await crypto.subtle.generateKey(
      { name: 'AES-GCM', length: 256 },
      true,
      ['encrypt', 'decrypt']
    );
  },
  
  async exportKey(key) {
    const raw = await crypto.subtle.exportKey('raw', key);
    return this._bufferToBase64url(new Uint8Array(raw));
  },
  
  async importKey(base64url) {
    const raw = this._base64urlToBuffer(base64url);
    return crypto.subtle.importKey(
      'raw', raw,
      { name: 'AES-GCM', length: 256 },
      false,
      ['decrypt']
    );
  },
  
  async encrypt(plaintext, key) {
    const encoder = new TextEncoder();
    const data = encoder.encode(plaintext);
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const encrypted = await crypto.subtle.encrypt(
      { name: 'AES-GCM', iv },
      key,
      data
    );
    return {
      ciphertext: this._bufferToBase64(new Uint8Array(encrypted)),
      iv: this._bufferToBase64(iv)
    };
  },
  
  async decrypt(ciphertext, iv, key) {
    const data = this._base64ToBuffer(ciphertext);
    const ivBuffer = this._base64ToBuffer(iv);
    const decrypted = await crypto.subtle.decrypt(
      { name: 'AES-GCM', iv: ivBuffer },
      key,
      data
    );
    return new TextDecoder().decode(decrypted);
  },
  
  async encryptFile(file, key) {
    const buffer = await file.arrayBuffer();
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const encrypted = await crypto.subtle.encrypt(
      { name: 'AES-GCM', iv },
      key,
      buffer
    );
    return {
      ciphertext: this._bufferToBase64(new Uint8Array(encrypted)),
      iv: this._bufferToBase64(iv),
      name: file.name,
      size: file.size,
      mimeType: file.type || 'application/octet-stream'
    };
  },
  
  async decryptFile(ciphertext, iv, mimeType, key) {
    const data = this._base64ToBuffer(ciphertext);
    const ivBuffer = this._base64ToBuffer(iv);
    const decrypted = await crypto.subtle.decrypt(
      { name: 'AES-GCM', iv: ivBuffer },
      key,
      data
    );
    return new Blob([decrypted], { type: mimeType });
  },
  
  _bufferToBase64(buffer) {
    let binary = '';
    const bytes = new Uint8Array(buffer);
    for (let i = 0; i < bytes.byteLength; i++) {
      binary += String.fromCharCode(bytes[i]);
    }
    return window.btoa(binary);
  },
  
  _base64ToBuffer(base64) {
    const binary = window.atob(base64);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) {
      bytes[i] = binary.charCodeAt(i);
    }
    return bytes.buffer;
  },
  
  _bufferToBase64url(buffer) {
    return this._bufferToBase64(buffer)
      .replace(/\+/g, '-')
      .replace(/\//g, '_')
      .replace(/=/g, '');
  },
  
  _base64urlToBuffer(base64url) {
    let base64 = base64url.replace(/-/g, '+').replace(/_/g, '/');
    while (base64.length % 4) {
      base64 += '=';
    }
    return this._base64ToBuffer(base64);
  }
};
