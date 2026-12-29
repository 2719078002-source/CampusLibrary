document.addEventListener('DOMContentLoaded', () => {
  const body = document.body;
  const indexPanel = document.querySelector('.index-panel');
  const setIndex = (open) => {
    body.classList.toggle('index-open', open);
    if (indexPanel) indexPanel.setAttribute('aria-hidden', String(!open));
  };
  document.querySelectorAll('[data-index-open]').forEach(button => button.addEventListener('click', () => setIndex(true)));
  document.querySelectorAll('[data-index-close]').forEach(button => button.addEventListener('click', () => setIndex(false)));
  document.addEventListener('keydown', event => {
    if (event.key === 'Escape') setIndex(false);
  });

  document.querySelectorAll('[data-dismiss]').forEach(button => {
    button.addEventListener('click', () => button.closest('.flash')?.remove());
  });

  document.querySelectorAll('[data-dialog-open]').forEach(button => {
    button.addEventListener('click', () => {
      const dialog = document.getElementById(button.dataset.dialogOpen);
      if (!dialog) return;
      const title = dialog.querySelector('[data-dialog-book]');
      if (title) title.textContent = button.dataset.bookTitle || '';
      const idField = dialog.querySelector('[data-dialog-id]');
      if (idField) idField.value = button.dataset.bookId || '';
      const loanField = dialog.querySelector('[data-loan-field]');
      if (loanField) loanField.value = button.dataset.loanId || '';
      const reservationField = dialog.querySelector('[data-reservation-field]');
      if (reservationField) reservationField.value = button.dataset.reservationId || '';
      if (button.hasAttribute('data-edit-book')) {
        const bookId = dialog.querySelector('[data-book-id-field]');
        if (bookId) bookId.value = button.dataset.bookId || '';
        ['title', 'author', 'category', 'publisher', 'year', 'location', 'copies'].forEach(field => {
          const input = dialog.querySelector(`[data-field-${field}]`);
          if (input) input.value = button.dataset[field] || '';
        });
        const isbn = dialog.querySelector('[data-edit-isbn]');
        if (isbn) isbn.textContent = button.dataset.isbn || '';
      }
      dialog.showModal();
    });
  });

  document.querySelectorAll('[data-dialog-close]').forEach(button => {
    button.addEventListener('click', () => button.closest('dialog')?.close());
  });
  document.querySelectorAll('dialog').forEach(dialog => {
    dialog.addEventListener('click', event => {
      const rect = dialog.getBoundingClientRect();
      const outside = event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom;
      if (outside) dialog.close();
    });
  });

  if ('serviceWorker' in navigator && location.protocol !== 'file:') {
    navigator.serviceWorker.register('/sw.js').catch(() => {});
  }
});
