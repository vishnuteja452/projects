window.SnapTheme = {
  init() {
    this.btn = document.getElementById('theme-toggle');
    const saved = localStorage.getItem('snapdrop_theme');
    const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
    
    const theme = saved || (prefersDark ? 'dark' : 'light');
    this.apply(theme);
    
    if (this.btn) {
      this.btn.addEventListener('click', () => this.toggle());
    }
  },
  
  toggle() {
    const current = this.get();
    const next = current === 'dark' ? 'light' : 'dark';
    this.apply(next);
  },
  
  apply(theme) {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('snapdrop_theme', theme);
    if (this.btn) {
      this.btn.textContent = theme === 'dark' ? '☀️' : '🌙';
    }
  },
  
  get() {
    return document.documentElement.getAttribute('data-theme') || 'dark';
  }
};
