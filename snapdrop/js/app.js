window.SnapApp = {
  init() {
    if (!document.getElementById('create-btn')) return; // Not on homepage
    
    SnapTheme.init();
    SnapEditor.init(document.getElementById('editor-container'));
    SnapFileUpload.init();
    
    this.bindTabs();
    this.bindCreateButton();
    this.bindPasswordToggle();
    this.bindModal();
    this.bindShareButtons();
  },
  
  bindTabs() {
    const tabs = document.querySelectorAll('.tab');
    tabs.forEach(tab => {
      tab.addEventListener('click', () => {
        tabs.forEach(t => t.classList.remove('tab--active'));
        document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('tab-panel--active'));
        
        tab.classList.add('tab--active');
        document.getElementById(`${tab.dataset.tab}-panel`).classList.add('tab-panel--active');
      });
    });
  },
  
  bindPasswordToggle() {
    const toggle = document.getElementById('password-toggle');
    const row = document.getElementById('password-row');
    if (toggle && row) {
      toggle.addEventListener('change', () => {
        row.style.display = toggle.checked ? 'block' : 'none';
      });
    }
  },
  
  async handleCreate() {
    const activeTab = document.querySelector('.tab--active').dataset.tab;
    const btn = document.getElementById('create-btn');
    const btnText = btn.querySelector('.btn__text');
    const btnLoading = btn.querySelector('.btn__loading');
    
    const expiresIn = document.getElementById('expiry-select').value;
    const password = document.getElementById('password-toggle').checked ? document.getElementById('password-input').value : null;
    const burnAfterRead = document.getElementById('burn-toggle').checked;
    const slug = document.getElementById('slug-input').value.trim();
    
    if (document.getElementById('password-toggle').checked && !password) {
      SnapUtils.showToast('Please enter a password', 'error');
      return;
    }
    if (slug && !/^[a-zA-Z0-9-_]+$/.test(slug)) {
      SnapUtils.showToast('Custom URL can only contain letters, numbers, hyphens, and underscores', 'error');
      return;
    }
    
    try {
      btn.disabled = true;
      btnText.style.display = 'none';
      btnLoading.style.display = 'inline-block';
      
      const key = await SnapCrypto.generateKey();
      const base64urlKey = await SnapCrypto.exportKey(key);
      
      let res;
      if (activeTab === 'text') {
        const content = SnapEditor.getContent();
        if (!content) {
          SnapUtils.showToast('Please enter some content', 'error');
          return;
        }
        
        const language = SnapEditor.getLanguage();
        const encrypted = await SnapCrypto.encrypt(content, key);
        
        res = await SnapAPI.createSnap({
          encryptedContent: encrypted.ciphertext,
          iv: encrypted.iv,
          language,
          expiresIn,
          password,
          burnAfterRead,
          slug: slug || undefined
        });
      } else {
        const files = SnapFileUpload.getFiles();
        if (files.length === 0) {
          SnapUtils.showToast('Please add at least one file', 'error');
          return;
        }
        
        const encryptedFiles = [];
        for (const file of files) {
          const enc = await SnapCrypto.encryptFile(file, key);
          encryptedFiles.push(enc);
        }
        
        res = await SnapAPI.createDrop({
          files: encryptedFiles,
          expiresIn,
          password,
          burnAfterRead,
          slug: slug || undefined
        });
      }
      
      // The server returns a URL, but we need to append the key fragment
      const fullUrl = `${res.url}#${base64urlKey}`;
      this.showResultModal(fullUrl, res.expiresAt, res.burnAfterRead);
      SnapUtils.showToast('Snap created successfully!', 'success');
      
    } catch (err) {
      SnapUtils.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
      btnText.style.display = 'inline';
      btnLoading.style.display = 'none';
    }
  },
  
  showResultModal(url, expiresAt, isBurn) {
    document.getElementById('result-url').value = url;
    SnapQR.generate(document.getElementById('result-qr'), url);
    document.getElementById('result-expiry').textContent = 'Expires ' + SnapUtils.timeUntil(expiresAt);
    document.getElementById('result-burn-warning').style.display = isBurn ? 'block' : 'none';
    document.getElementById('result-modal').style.display = 'flex';
  },
  
  bindCreateButton() {
    const btn = document.getElementById('create-btn');
    if (btn) btn.addEventListener('click', () => this.handleCreate());
  },
  
  bindModal() {
    const modal = document.getElementById('result-modal');
    if (!modal) return;
    
    document.getElementById('modal-close').addEventListener('click', () => {
      modal.style.display = 'none';
      // Reset form
      SnapEditor.setContent('');
      SnapFileUpload.clear();
    });
    
    document.getElementById('copy-url-btn').addEventListener('click', (e) => {
      SnapShare.copyToClipboard(document.getElementById('result-url').value, e.target);
    });
  },
  
  bindShareButtons() {
    const getUrl = () => document.getElementById('result-url').value;
    const wp = document.getElementById('share-whatsapp');
    const tg = document.getElementById('share-telegram');
    const tw = document.getElementById('share-twitter');
    
    if (wp) wp.addEventListener('click', () => SnapShare.shareWhatsApp(getUrl()));
    if (tg) tg.addEventListener('click', () => SnapShare.shareTelegram(getUrl()));
    if (tw) tw.addEventListener('click', () => SnapShare.shareTwitter(getUrl()));
  }
};

document.addEventListener('DOMContentLoaded', () => SnapApp.init());
