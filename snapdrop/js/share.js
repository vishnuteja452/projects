window.SnapShare = {
  async copyToClipboard(text, feedbackEl) {
    try {
      await navigator.clipboard.writeText(text);
      if (feedbackEl) {
        const original = feedbackEl.textContent;
        feedbackEl.textContent = '✓ Copied!';
        feedbackEl.classList.add('copy-feedback--active');
        setTimeout(() => {
          feedbackEl.textContent = original;
          feedbackEl.classList.remove('copy-feedback--active');
        }, 2000);
      }
      SnapUtils.showToast('Copied to clipboard!', 'success');
    } catch {
      SnapUtils.showToast('Failed to copy', 'error');
    }
  },
  
  shareWhatsApp(url) {
    window.open(`https://wa.me/?text=${encodeURIComponent('Check this out: ' + url)}`, '_blank');
  },
  
  shareTelegram(url) {
    window.open(`https://t.me/share/url?url=${encodeURIComponent(url)}`, '_blank');
  },
  
  shareTwitter(url) {
    window.open(`https://twitter.com/intent/tweet?text=${encodeURIComponent('Shared via SnapDrop: ' + url)}`, '_blank');
  }
};
