window.SnapEditor = {
  view: null,
  
  init(container) {
    if (!container || typeof CodeMirror === 'undefined') return;
    
    this.view = CodeMirror(container, {
      lineNumbers: true,
      theme: 'default', // we override colors in css
      mode: 'plaintext',
      placeholder: 'Paste or type your content here...',
      matchBrackets: true,
      lineWrapping: false
    });
    
    const langSelect = document.getElementById('language-select');
    if (langSelect) {
      langSelect.addEventListener('change', (e) => {
        this.view.setOption('mode', e.target.value);
      });
      
      this.view.on('change', SnapUtils.debounce(() => {
        if (langSelect.value === 'plaintext' && this.getContent().length > 10) {
          const detected = this.detectLanguage(this.getContent());
          if (detected !== 'plaintext') {
            langSelect.value = detected;
            this.view.setOption('mode', detected);
          }
        }
      }, 500));
    }
  },
  
  initReadonly(container, content, language) {
    if (!container || typeof CodeMirror === 'undefined') return;
    
    this.view = CodeMirror(container, {
      value: content,
      mode: language || 'plaintext',
      lineNumbers: true,
      readOnly: 'nocursor',
      lineWrapping: true
    });
  },
  
  getContent() {
    return this.view ? this.view.getValue() : '';
  },
  
  setContent(content) {
    if (this.view) this.view.setValue(content);
  },
  
  getLanguage() {
    const el = document.getElementById('language-select');
    return el ? el.value : 'plaintext';
  },
  
  detectLanguage(content) {
    if (/^\s*[{[<]/.test(content)) {
      if (/^\s*</.test(content)) return 'htmlmixed';
      return 'application/json';
    }
    if (/function\s*\(|=>|const\s+|let\s+|var\s+|console\./.test(content)) return 'javascript';
    if (/def\s+|import\s+|class\s+.*:/.test(content)) return 'python';
    if (/SELECT\s+|FROM\s+|WHERE\s+/i.test(content)) return 'sql';
    if (/^---/.test(content)) return 'yaml';
    return 'plaintext';
  }
};
