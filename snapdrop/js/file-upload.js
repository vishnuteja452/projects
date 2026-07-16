window.SnapFileUpload = {
  files: [],
  MAX_FILES: 5,
  MAX_TOTAL_SIZE: 25 * 1024 * 1024,
  
  init() {
    const dropZone = document.getElementById('file-drop-zone');
    const input = document.getElementById('file-input');
    if (!dropZone || !input) return;
    
    dropZone.addEventListener('click', () => input.click());
    
    input.addEventListener('change', (e) => {
      if (e.target.files.length) this.addFiles(Array.from(e.target.files));
      input.value = '';
    });
    
    dropZone.addEventListener('dragover', (e) => {
      e.preventDefault();
      dropZone.classList.add('drop-zone--active');
    });
    
    ['dragleave', 'dragend'].forEach(evt => {
      dropZone.addEventListener(evt, () => dropZone.classList.remove('drop-zone--active'));
    });
    
    dropZone.addEventListener('drop', (e) => {
      e.preventDefault();
      dropZone.classList.remove('drop-zone--active');
      if (e.dataTransfer.files.length) {
        this.addFiles(Array.from(e.dataTransfer.files));
      }
    });
  },
  
  addFiles(newFiles) {
    const totalCount = this.files.length + newFiles.length;
    if (totalCount > this.MAX_FILES) {
      SnapUtils.showToast(`Maximum ${this.MAX_FILES} files allowed.`, 'error');
      return;
    }
    
    let newTotalSize = this.getTotalSize() + newFiles.reduce((sum, f) => sum + f.size, 0);
    if (newTotalSize > this.MAX_TOTAL_SIZE) {
      SnapUtils.showToast(`Total size cannot exceed 25MB.`, 'error');
      return;
    }
    
    this.files = [...this.files, ...newFiles];
    this.renderFileList();
  },
  
  removeFile(index) {
    this.files.splice(index, 1);
    this.renderFileList();
  },
  
  renderFileList() {
    const container = document.getElementById('file-list');
    if (!container) return;
    
    container.innerHTML = '';
    this.files.forEach((file, index) => {
      const item = document.createElement('div');
      item.className = 'file-item';
      
      const icon = document.createElement('span');
      icon.textContent = SnapUtils.getFileIcon(file.type);
      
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
      btn.className = 'btn btn--ghost btn--sm';
      btn.textContent = '✕';
      btn.onclick = (e) => {
        e.stopPropagation();
        this.removeFile(index);
      };
      
      item.appendChild(icon);
      item.appendChild(info);
      item.appendChild(btn);
      container.appendChild(item);
    });
  },
  
  getFiles() { return this.files; },
  clear() { this.files = []; this.renderFileList(); },
  getTotalSize() { return this.files.reduce((sum, f) => sum + f.size, 0); }
};
