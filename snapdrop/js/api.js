window.SnapAPI = {
  BASE: '',
  
  async createSnap({ encryptedContent, iv, language, expiresIn, password, burnAfterRead, slug }) {
    const res = await fetch(`${this.BASE}/api/snap`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ encryptedContent, iv, language, expiresIn, password, burnAfterRead, slug })
    });
    if (!res.ok) {
      const err = await res.json();
      throw new Error(err.message || 'Failed to create snap');
    }
    return res.json();
  },
  
  async createDrop({ files, expiresIn, password, burnAfterRead }) {
    const res = await fetch(`${this.BASE}/api/drop`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ files, expiresIn, password, burnAfterRead })
    });
    if (!res.ok) {
      const err = await res.json();
      throw new Error(err.message || 'Failed to create drop');
    }
    return res.json();
  },
  
  async getSnap(id) {
    const res = await fetch(`${this.BASE}/api/snap/${id}`);
    if (res.status === 410) throw new Error('BURNED');
    if (res.status === 401) throw new Error('PASSWORD_REQUIRED');
    if (!res.ok) throw new Error('NOT_FOUND');
    return res.json();
  },
  
  async verifyPassword(id, password) {
    const res = await fetch(`${this.BASE}/api/snap/${id}/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password })
    });
    if (!res.ok) throw new Error('INVALID_PASSWORD');
    return res.json();
  },
  
  async deleteSnap(id) {
    await fetch(`${this.BASE}/api/snap/${id}`, { method: 'DELETE' });
  }
};
