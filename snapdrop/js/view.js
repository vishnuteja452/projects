window.SnapView = {
  snapId: null,
  snapData: null,
  keyString: null,
  cryptoKey: null,
  
  async init() {
    if (!document.getElementById('loading-state')) return; // Not on view page
    
    SnapTheme.init();
    
    this.snapId = SnapUtils.getSnapIdFromUrl();
    this.keyString = SnapUtils.getKeyFromFragment();
    
    if (!this.snapId) {
      this.showError('Invalid URL');
      return;
    }
    
    if (!this.keyString) {
      this.showError('Encryption key missing from URL');
      return;
    }
    
    try {
      this.cryptoKey = await SnapCrypto.importKey(this.keyString);
      await this.loadSnap();
    } catch (err) {
      this.showError('Invalid encryption key');
    }
    
    this.bindEvents();
  },
  
  async loadSnap() {
    try {
      this.snapData = await SnapAPI.getSnap(this.snapId);
      await this.displaySnap();
    } catch (err) {
      this.hideAllStates();
      if (err.message === 'BURNED') {
        document.getElementById('burned-state').style.display = 'block';
      } else if (err.message === 'PASSWORD_REQUIRED') {
        document.getElementById('password-gate').style.display = 'block';
      } else {
        this.showError();
      }
    }
  },
  
  async handlePasswordSubmit() {
    const password = document.getElementById('password-field').value;
    if (!password) return;
    
    const btn = document.getElementById('password-submit');
    btn.disabled = true;
    btn.textContent = 'Verifying...';
    
    try {
      this.snapData = await SnapAPI.verifyPassword(this.snapId, password);
      await this.displaySnap();
    } catch (err) {
      document.getElementById('password-error').style.display = 'block';
      setTimeout(() => {
        document.getElementById('password-error').style.display = 'none';
      }, 3000);
    } finally {
      btn.disabled = false;
      btn.textContent = 'Unlock Snap';
    }
  },
  
  async displaySnap() {
    this.hideAllStates();
    document.getElementById('content-display').style.display = 'block';
    
    document.getElementById('snap-created').textContent = `Created: ${SnapUtils.timeAgo(this.snapData.created_at || new Date().toISOString())}`;
    document.getElementById('snap-expires').textContent = `Expires: ${SnapUtils.timeUntil(this.snapData.expiresAt)}`;
    document.getElementById('snap-views').textContent = `Views: ${this.snapData.viewCount || 1}`;
    
    SnapQR.generate(document.getElementById('share-qr'), location.href);
    
    if (this.snapData.burnAfterRead) {
      window.addEventListener('beforeunload', () => {
        // Best effort to burn on leave
        navigator.sendBeacon(`/api/snap/${this.snapId}`);
      });
    }
    
    if (this.snapData.type === 'text') {
      document.getElementById('text-view').style.display = 'block';
      
      const langNames = {
        'javascript': 'JavaScript', 'python': 'Python', 'htmlmixed': 'HTML',
        'css': 'CSS', 'application/json': 'JSON', 'markdown': 'Markdown',
        'xml': 'XML', 'clike': 'C/C++/Java', 'php': 'PHP', 'sql': 'SQL',
        'yaml': 'YAML', 'go': 'Go', 'rust': 'Rust', 'text/typescript': 'TypeScript',
        'plaintext': 'Plain Text'
      };
      
      document.getElementById('snap-language').textContent = langNames[this.snapData.language] || this.snapData.language;
      
      try {
        const plaintext = await SnapCrypto.decrypt(
          this.snapData.encryptedContent,
          this.snapData.iv,
          this.cryptoKey
        );
        SnapEditor.initReadonly(document.getElementById('code-display'), plaintext, this.snapData.language);
        
        document.getElementById('copy-content-btn').addEventListener('click', (e) => {
          SnapShare.copyToClipboard(plaintext, e.target);
        });
        
        document.getElementById('raw-btn').href = `/api/snap/${this.snapId}/raw#${this.keyString}`;
      } catch (err) {
        this.showError('Failed to decrypt content. Wrong key?');
      }
    } else {
      document.getElementById('file-view').style.display = 'block';
      const files = this.snapData.files || [];
      document.getElementById('file-count').textContent = `📁 ${files.length} file${files.length !== 1 ? 's' : ''} shared`;
      
      const list = document.getElementById('file-list-view');
      list.innerHTML = '';
      
      files.forEach((file, index) => {
        const item = document.createElement('div');
        item.className = 'file-item';
        
        const icon = document.createElement('span');
        icon.textContent = SnapUtils.getFileIcon(file.mimeType);
        
        const info = document.createElement('div');
        info.className = 'file-item__info';
        
        const name = document.createElement('span');
        name.className = 'file-item__name';
        name.textContent = file.name;
        
        const size = document.createElement('span');
        size.className = 'file-item__size';
        size.textContent = SnapUtils.formatSize(file.size);
        
        info.appendChild(name);
        info.appendChild(size);
        
        const btn = document.createElement('button');
        btn.className = 'btn btn--secondary btn--sm';
        btn.textContent = '⬇';
        btn.onclick = () => this.downloadFile(file);
        
        item.appendChild(icon);
        item.appendChild(info);
        item.appendChild(btn);
        list.appendChild(item);
      });
      
      document.getElementById('download-all-btn').onclick = () => {
        files.forEach(f => this.downloadFile(f));
      };
    }
  },
  
  async downloadFile(fileInfo) {
    try {
      SnapUtils.showToast(`Downloading ${fileInfo.name}...`, 'info');
      
      // In a real implementation we would fetch from R2
      // Fetch the encrypted blob directly from Vercel Blob URL
      const res = await fetch(fileInfo.url);
      const blob = await res.blob();
      
      // Read blob as base64 string for decryption
      const reader = new FileReader();
      reader.onloadend = async () => {
        const base64data = reader.result.split(',')[1];
        
        const decryptedBlob = await SnapCrypto.decryptFile(
          base64data,
          fileInfo.iv,
          fileInfo.mimeType,
          this.cryptoKey
        );
        
        const url = URL.createObjectURL(decryptedBlob);
        const a = document.createElement('a');
        a.href = url;
        a.download = fileInfo.name;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
      };
      reader.readAsDataURL(blob);
    } catch (err) {
      SnapUtils.showToast(`Failed to download ${fileInfo.name}`, 'error');
    }
  },
  
  hideAllStates() {
    ['loading-state', 'error-state', 'burned-state', 'password-gate', 'content-display'].forEach(id => {
      document.getElementById(id).style.display = 'none';
    });
  },
  
  showError(message) {
    this.hideAllStates();
    document.getElementById('error-state').style.display = 'block';
    if (message) {
      document.getElementById('error-message').textContent = message;
    }
  },
  
  bindEvents() {
    const pwSubmit = document.getElementById('password-submit');
    if (pwSubmit) {
      pwSubmit.addEventListener('click', () => this.handlePasswordSubmit());
      document.getElementById('password-field').addEventListener('keypress', (e) => {
        if (e.key === 'Enter') this.handlePasswordSubmit();
      });
    }
    
    document.getElementById('share-copy-link')?.addEventListener('click', (e) => {
      SnapShare.copyToClipboard(location.href, e.target);
    });
    
    document.getElementById('share-whatsapp-view')?.addEventListener('click', () => {
      SnapShare.shareWhatsApp(location.href);
    });
    
    document.getElementById('share-telegram-view')?.addEventListener('click', () => {
      SnapShare.shareTelegram(location.href);
    });
  }
};

document.addEventListener('DOMContentLoaded', () => SnapView.init());
